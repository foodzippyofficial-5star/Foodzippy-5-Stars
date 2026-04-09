package com.cscodetech.foodzippy.map;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Raw WebSocket manager for order-based live tracking.
 * Handles connect/disconnect, room join, reconnect, and message parsing.
 */
public class OrderTrackingSocketManager {

    public interface Listener {
        void onConnected();

        void onJoined();

        void onLocationUpdate(double lat, double lng, String timestamp);

        void onError(String message);

        void onDisconnected();
    }

    private static final String TAG = "OrderTrackingSocket";
    public static final String WEBSOCKET_URL = "WEBSOCKET_URL";

    private static final int MAX_BACKOFF_SECONDS = 30;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Handler reconnectHandler = new Handler(Looper.getMainLooper());

    private final OkHttpClient client;
    private final String socketUrl;
    private final Listener listener;

    private WebSocket webSocket;
    private boolean isManualDisconnect = false;
    private int reconnectAttempt = 0;
    private Runnable reconnectRunnable;

    private String lastOrderId;
    private String lastClientId;

    public OrderTrackingSocketManager(String socketUrl, Listener listener) {
        this.socketUrl = socketUrl;
        this.listener = listener;
        this.client = new OkHttpClient.Builder()
                .pingInterval(20, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    public void connect() {
        if (isEmpty(socketUrl) || WEBSOCKET_URL.equals(socketUrl)) {
            dispatchError("Invalid websocket URL. Replace WEBSOCKET_URL placeholder.");
            return;
        }

        isManualDisconnect = false;
        cancelReconnect();

        Request request = new Request.Builder().url(socketUrl).build();
        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                reconnectAttempt = 0;
                Log.d(TAG, "SOCKET CONNECTED");
                dispatchConnected();

                // Re-join after reconnect if room details are already known.
                if (!isEmpty(lastOrderId) && !isEmpty(lastClientId)) {
                    joinRoom(lastOrderId, lastClientId);
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                Log.d(TAG, "RAW MESSAGE RECEIVED: " + text);
                handleIncomingMessage(text);
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                Log.d(TAG, "SOCKET DISCONNECTED: code=" + code + ", reason=" + reason);
                dispatchDisconnected();
                if (!isManualDisconnect) {
                    scheduleReconnect();
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                String msg = t != null ? t.getMessage() : "Unknown socket failure";
                Log.d(TAG, "SOCKET DISCONNECTED: " + msg);
                dispatchError(msg);
                dispatchDisconnected();
                if (!isManualDisconnect) {
                    scheduleReconnect();
                }
            }
        });
    }

    public void disconnect() {
        isManualDisconnect = true;
        cancelReconnect();

        if (webSocket != null) {
            webSocket.close(1000, "client_close");
            webSocket = null;
        }

        client.dispatcher().executorService().shutdown();
        Log.d(TAG, "SOCKET DISCONNECTED");
    }

    public void joinRoom(String orderId, String clientId) {
        if (isEmpty(orderId)) {
            dispatchError("ORDER_ID is missing");
            return;
        }
        if (isEmpty(clientId)) {
            dispatchError("CLIENT_ID is missing");
            return;
        }

        lastOrderId = orderId.trim();
        lastClientId = clientId.trim();

        if (webSocket == null) {
            dispatchError("WebSocket not connected. joinRoom deferred until connection.");
            return;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("type", "join");
            payload.put("order_id", lastOrderId);
            payload.put("client_id", lastClientId);

            boolean sent = webSocket.send(payload.toString());
            if (sent) {
                Log.d(TAG, "JOIN SENT: order_id=" + lastOrderId + ", client_id=" + lastClientId);
            } else {
                dispatchError("Failed to send join payload");
            }
        } catch (Exception e) {
            dispatchError("Join payload error: " + e.getMessage());
        }
    }

    private void handleIncomingMessage(String messageText) {
        if (isEmpty(messageText)) {
            return;
        }

        try {
            JSONObject payload = new JSONObject(messageText);
            String type = payload.optString("type", "");

            if ("connected".equalsIgnoreCase(type)) {
                dispatchConnected();
                return;
            }

            if ("joined".equalsIgnoreCase(type)) {
                Log.d(TAG, "JOIN SUCCESS");
                dispatchJoined();
                return;
            }

            if ("error".equalsIgnoreCase(type)) {
                dispatchError(payload.optString("message", "Server error"));
                return;
            }

            if (!"location_update".equalsIgnoreCase(type)) {
                return;
            }

            String incomingOrderId = payload.optString("order_id", "");
            if (!isEmpty(lastOrderId) && !lastOrderId.equalsIgnoreCase(incomingOrderId)) {
                // Ignore updates from other rooms/orders.
                return;
            }

            if (!payload.has("lat") || !payload.has("lng")) {
                dispatchError("Invalid location_update: lat/lng missing");
                return;
            }

            double lat = safeReadDouble(payload, "lat");
            double lng = safeReadDouble(payload, "lng");
            if (Double.isNaN(lat) || Double.isNaN(lng)) {
                dispatchError("Invalid location_update: lat/lng not numeric");
                return;
            }

            if (!isValidLatitude(lat) || !isValidLongitude(lng)) {
                dispatchError("Invalid location_update: lat/lng out of range");
                return;
            }

            String timestamp = payload.optString("timestamp", "");
            Log.d(TAG, "LOCATION UPDATE RECEIVED: " + lat + ", " + lng + " ts=" + timestamp);
            dispatchLocation(lat, lng, timestamp);
        } catch (Exception e) {
            dispatchError("Message parse failed: " + e.getMessage());
        }
    }

    private void scheduleReconnect() {
        cancelReconnect();

        int cappedAttempt = Math.min(reconnectAttempt, 5);
        long baseDelayMs = (long) Math.pow(2, cappedAttempt) * 1000L;
        long delayMs = Math.min(baseDelayMs, MAX_BACKOFF_SECONDS * 1000L);
        reconnectAttempt++;

        reconnectRunnable = this::connect;
        reconnectHandler.postDelayed(reconnectRunnable, delayMs);
        Log.d(TAG, "RECONNECT ATTEMPT: " + reconnectAttempt + " in " + delayMs + "ms");
    }

    private void cancelReconnect() {
        if (reconnectRunnable != null) {
            reconnectHandler.removeCallbacks(reconnectRunnable);
            reconnectRunnable = null;
        }
    }

    private void dispatchConnected() {
        if (listener == null) {
            return;
        }
        mainHandler.post(listener::onConnected);
    }

    private void dispatchJoined() {
        if (listener == null) {
            return;
        }
        mainHandler.post(listener::onJoined);
    }

    private void dispatchLocation(double lat, double lng, String timestamp) {
        if (listener == null) {
            return;
        }
        mainHandler.post(() -> listener.onLocationUpdate(lat, lng, timestamp));
    }

    private void dispatchError(String message) {
        Log.d(TAG, "WS ERROR: " + message);
        if (listener == null) {
            return;
        }
        mainHandler.post(() -> listener.onError(message));
    }

    private void dispatchDisconnected() {
        if (listener == null) {
            return;
        }
        mainHandler.post(listener::onDisconnected);
    }

    private double safeReadDouble(JSONObject payload, String key) {
        try {
            Object value = payload.get(key);
            if (value instanceof Number) {
                return ((Number) value).doubleValue();
            }
            if (value instanceof String) {
                return Double.parseDouble(((String) value).trim());
            }
        } catch (Exception ignored) {
        }
        return Double.NaN;
    }

    private boolean isValidLatitude(double lat) {
        return !Double.isNaN(lat) && !Double.isInfinite(lat) && lat >= -90d && lat <= 90d;
    }

    private boolean isValidLongitude(double lng) {
        return !Double.isNaN(lng) && !Double.isInfinite(lng) && lng >= -180d && lng <= 180d;
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
