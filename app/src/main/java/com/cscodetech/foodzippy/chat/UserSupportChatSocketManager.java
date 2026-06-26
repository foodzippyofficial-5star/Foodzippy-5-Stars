package com.cscodetech.foodzippy.chat;

import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.cscodetech.foodzippy.model.SupportChatMessage;
import com.cscodetech.foodzippy.model.SupportChatSession;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class UserSupportChatSocketManager {

    private static final String TAG = "SupportChatSocket";
    private static final String WS_URL = "wss://zippy.truebasket.in/chat-ws";
    private static final long HEARTBEAT_INTERVAL_MS = 20_000L;

    private final OkHttpClient client;
    private final Handler heartbeatHandler = new Handler(Looper.getMainLooper());
    private Runnable heartbeatRunnable;

    private WebSocket webSocket;
    private SupportChatSession session;
    private Listener listener;

    private volatile boolean isConnected;
    private volatile boolean chatJoined;
    private boolean isManualClose;

    public interface Listener {
        void onConnected();
        void onAuthOk();
        void onChatJoined();
        void onChatMessage(@NonNull SupportChatMessage message);
        void onServerError(@NonNull String error);  // server sent type=error — informational only
        void onError(@NonNull String error);        // connection failure — triggers reconnect
        void onDisconnected(int code, @NonNull String reason);
    }

    public UserSupportChatSocketManager() {
        client = new OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).writeTimeout(30, TimeUnit.SECONDS).retryOnConnectionFailure(false).build();
    }

    public void connect(@NonNull SupportChatSession chatSession, @NonNull Listener socketListener) {
        disconnect();

        if (!chatSession.isValid()) {
            socketListener.onError("Invalid websocket session");
            return;
        }

        this.session = chatSession;
        this.listener = socketListener;
        this.isManualClose = false;
        this.isConnected = false;
        this.chatJoined = false;

        String wsUrl = resolveWsUrl(chatSession.getWsUrl());
        Log.d(TAG, "Connecting to: " + wsUrl);

        Request request = new Request.Builder().url(wsUrl).build();
        webSocket = client.newWebSocket(request, new WebSocketListener() {

            @Override
            public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
                if (ws != webSocket) return;
                isConnected = true;
                Log.d(TAG, "onOpen — sending auth");
                notifyConnected();
                sendAuth(ws);
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
                if (ws != webSocket) return;
                handleIncomingMessage(ws, text);
            }

            @Override
            public void onClosing(@NonNull WebSocket ws, int code, @NonNull String reason) {
                if (ws != webSocket) return;
                ws.close(code, reason);
            }

            @Override
            public void onClosed(@NonNull WebSocket ws, int code, @NonNull String reason) {
                if (ws != webSocket) return;
                isConnected = false;
                chatJoined = false;
                stopHeartbeat();
                Log.d(TAG, "WS closed: " + code + " " + reason);
                if (!isManualClose) notifyDisconnected(code, reason);
            }

            @Override
            public void onFailure(@NonNull WebSocket ws, @NonNull Throwable t, Response response) {
                if (ws != webSocket) return;
                isConnected = false;
                chatJoined = false;
                stopHeartbeat();
                String msg = t.getMessage() != null ? t.getMessage() : "Socket failure";
                Log.e(TAG, "WS failure: " + msg);
                if (!isManualClose) {
                    notifyError(msg);
                    notifyDisconnected(-1, msg);
                }
            }
        });
    }

    public boolean sendChat(@NonNull String message, @NonNull String timestamp) {
        if (!isConnected || webSocket == null || session == null) {
            Log.w(TAG, "sendChat blocked: isConnected=" + isConnected + " chatJoined=" + chatJoined);
            return false;
        }
        try {
            JSONObject payload = new JSONObject();
            payload.put("type", "chat");
            payload.put("chat_id", session.getChatId());
            payload.put("sender_id", parseId(session.getSenderId()));
            payload.put("sender_type", session.getSenderType());
            payload.put("message", message);
            payload.put("timestamp", timestamp);
            boolean sent = webSocket.send(payload.toString());
            Log.d(TAG, "sendChat sent=" + sent + " msg=" + message);
            return sent;
        } catch (Exception e) {
            Log.e(TAG, "sendChat error: " + e.getMessage());
            return false;
        }
    }

    public boolean isConnected() {
        return isConnected;
    }

    public boolean isReadyToChat() {
        return isConnected;
    }

    public boolean isChatJoined() {
        return chatJoined;
    }

    public void disconnect() {
        isManualClose = true;
        isConnected = false;
        chatJoined = false;
        stopHeartbeat();
        if (webSocket != null) {
            webSocket.close(1000, "user_closed");
            webSocket = null;
        }
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private void sendAuth(@NonNull WebSocket ws) {
        if (session == null) return;
        try {
            JSONObject auth = new JSONObject();
            auth.put("type", "auth");
            auth.put("sender_type", session.getSenderType());
            auth.put("sender_id", parseId(session.getSenderId()));
            auth.put("token", session.getSocketToken());
            Log.d(TAG, "SENT: " + auth);
            ws.send(auth.toString());
        } catch (Exception e) {
            Log.e(TAG, "sendAuth error: " + e.getMessage());
        }
    }

    private void sendJoin(@NonNull WebSocket ws) {
        if (session == null) return;
        try {
            JSONObject join = new JSONObject();
            join.put("type", "chat_join");
            join.put("chat_id", session.getChatId());
            Log.d(TAG, "SENT: " + join);
            ws.send(join.toString());
        } catch (Exception e) {
            Log.e(TAG, "sendJoin error: " + e.getMessage());
        }
    }

    private void handleIncomingMessage(@NonNull WebSocket ws, @NonNull String text) {
        if (TextUtils.isEmpty(text)) return;
        Log.d(TAG, "RECV: " + text);
        try {
            JSONObject obj = new JSONObject(text);
            String type = obj.optString("type", obj.optString("event", "")).toLowerCase().trim();

            switch (type) {
                case "connected":
                    // Server acknowledged connection — auth already sent in onOpen
                    notifyConnected();
                    break;

                case "auth_ok":
                    Log.d(TAG, "auth_ok — sending chat_join");
                    notifyAuthOk();
                    sendJoin(ws);
                    break;

                case "chat_joined":
                    Log.d(TAG, "chat_joined — enabling input");
                    chatJoined = true;
                    startHeartbeat();
                    notifyChatJoined();
                    break;

                case "pong":
                    // heartbeat reply — ignore
                    break;

                case "error": {
                    // Server error messages are informational — DO NOT close socket or reconnect
                    String serverErr = obj.optString("message", obj.optString("error", "Server error"));
                    Log.w(TAG, "Server error: " + serverErr);
                    notifyServerError(serverErr);
                    break;
                }

                default:
                    // Any message carrying text — display it (covers "chat", "new_message", etc.)
                    if (obj.has("message") || obj.has("msg") || obj.has("text")) {
                        String fallbackChatId = session != null ? session.getChatId() : "";
                        SupportChatMessage msg = SupportChatMessage.fromSocketJson(obj, fallbackChatId);
                        if (msg != null) {
                            notifyChatMessage(msg);
                        } else {
                            Log.w(TAG, "Message parsed to null for type=" + type);
                        }
                    } else {
                        Log.w(TAG, "Unhandled type=" + type + " raw=" + text);
                    }
                    break;
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse: " + text, e);
        }
    }

    private void startHeartbeat() {
        stopHeartbeat();
        heartbeatRunnable = new Runnable() {
            @Override
            public void run() {
                if (isConnected && webSocket != null) {
                    try {
                        webSocket.send(new JSONObject().put("type", "ping").toString());
                        Log.d(TAG, "Heartbeat ping sent");
                    } catch (Exception e) {
                        Log.w(TAG, "Heartbeat ping failed: " + e.getMessage());
                    }
                    heartbeatHandler.postDelayed(this, HEARTBEAT_INTERVAL_MS);
                }
            }
        };
        heartbeatHandler.postDelayed(heartbeatRunnable, HEARTBEAT_INTERVAL_MS);
        Log.d(TAG, "Heartbeat started");
    }

    private void stopHeartbeat() {
        if (heartbeatRunnable != null) {
            heartbeatHandler.removeCallbacks(heartbeatRunnable);
            heartbeatRunnable = null;
        }
    }

    private String resolveWsUrl(String rawUrl) {
        if (!TextUtils.isEmpty(rawUrl)) {
            String url = rawUrl.trim();
            if (url.startsWith("http://")) return "ws://" + url.substring(7);
            if (url.startsWith("https://")) return "wss://" + url.substring(8);
            return url;
        }
        return WS_URL;
    }

    /** Send numeric IDs as integers so server doesn't get "432" (string) instead of 432 (int). */
    private Object parseId(String value) {
        if (TextUtils.isEmpty(value)) return value != null ? value : "";
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return value;
        }
    }

    private void notifyConnected() {
        if (listener != null) listener.onConnected();
    }

    private void notifyAuthOk() {
        if (listener != null) listener.onAuthOk();
    }

    private void notifyChatJoined() {
        if (listener != null) listener.onChatJoined();
    }

    private void notifyChatMessage(@NonNull SupportChatMessage msg) {
        if (listener != null) listener.onChatMessage(msg);
    }

    private void notifyServerError(@NonNull String error) {
        if (listener != null) listener.onServerError(error);
    }

    private void notifyError(@NonNull String error) {
        if (listener != null) listener.onError(error);
    }

    private void notifyDisconnected(int code, @NonNull String reason) {
        if (listener != null) listener.onDisconnected(code, reason);
    }
}
