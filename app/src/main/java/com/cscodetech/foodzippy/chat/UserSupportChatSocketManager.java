package com.cscodetech.foodzippy.chat;

import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.cscodetech.foodzippy.model.SupportChatMessage;
import com.cscodetech.foodzippy.model.SupportChatSession;
import com.cscodetech.foodzippy.retrofit.APIClient;

import org.json.JSONObject;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class UserSupportChatSocketManager {

    private static final String TAG = "SupportChatSocket";
    private static final String PREFERRED_WS_URL = "ws://192.168.1.59:8081";

    private final OkHttpClient client;
    private WebSocket webSocket;
    private SupportChatSession session;
    private Listener listener;
    private boolean isConnected;
    private boolean isAuthenticated;
    private boolean isJoined;
    private boolean isManualClose;
    private final List<String> connectionCandidates = new ArrayList<>();
    private int candidateIndex;

    public interface Listener {
        void onConnected();

        void onAuthOk();

        void onChatJoined();

        void onChatMessage(@NonNull SupportChatMessage message);

        void onError(@NonNull String error);

        void onDisconnected(int code, @NonNull String reason);
    }

    public UserSupportChatSocketManager() {
        client = new OkHttpClient.Builder()
                .retryOnConnectionFailure(true)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build();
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
        this.isAuthenticated = false;
        this.isJoined = false;
        this.candidateIndex = 0;

        String resolvedWsUrl = resolveWsUrl(chatSession.getWsUrl());
        connectionCandidates.clear();
        connectionCandidates.addAll(buildConnectionCandidates(chatSession.getWsUrl(), resolvedWsUrl));

        if (connectionCandidates.isEmpty()) {
            socketListener.onError("Invalid websocket URL");
            return;
        }

        connectCurrentCandidate();
    }

    private void connectCurrentCandidate() {
        if (candidateIndex < 0 || candidateIndex >= connectionCandidates.size()) {
            String message = "Unable to connect to support websocket";
            notifyError(message);
            if (!isManualClose) {
                notifyDisconnected(-1, message);
            }
            return;
        }

        String targetUrl = connectionCandidates.get(candidateIndex);
        Log.d(TAG, "Connecting websocket using url: " + targetUrl + " (" + (candidateIndex + 1) + "/" + connectionCandidates.size() + ")");

        Request request = new Request.Builder()
                .url(targetUrl)
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
                if (ws != webSocket) {
                    return;
                }
                isConnected = true;
                notifyConnected();
                sendAuth(ws);
                // Compatibility: some servers do not emit auth_ok before accepting join.
                sendJoin(ws);
            }

            @Override
            public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
                if (ws != webSocket) {
                    return;
                }
                handleIncomingMessage(ws, text);
            }

            @Override
            public void onClosing(@NonNull WebSocket ws, int code, @NonNull String reason) {
                if (ws != webSocket) {
                    return;
                }
                ws.close(code, reason);
            }

            @Override
            public void onClosed(@NonNull WebSocket ws, int code, @NonNull String reason) {
                if (ws != webSocket) {
                    return;
                }
                isConnected = false;
                if (!isManualClose) {
                    notifyDisconnected(code, reason);
                }
            }

            @Override
            public void onFailure(@NonNull WebSocket ws, @NonNull Throwable t, Response response) {
                if (ws != webSocket) {
                    return;
                }

                isConnected = false;
                String message = t.getMessage() != null ? t.getMessage() : "Socket failure";
                Log.e(TAG, "WebSocket failure on " + targetUrl + ": " + message, t);

                boolean switched = tryNextCandidateAfterFailure(message);
                if (switched) {
                    return;
                }

                notifyError(message);
                if (!isManualClose) {
                    notifyDisconnected(-1, message);
                }
            }
        });
    }

    private boolean tryNextCandidateAfterFailure(@NonNull String lastError) {
        if (isManualClose) {
            return false;
        }
        if (candidateIndex + 1 >= connectionCandidates.size()) {
            return false;
        }

        int nextIndex = candidateIndex + 1;
        String nextUrl = connectionCandidates.get(nextIndex);
        Log.w(TAG, "Retrying websocket with fallback url: " + nextUrl + " after error: " + lastError);

        candidateIndex = nextIndex;
        connectCurrentCandidate();
        return true;
    }

    public boolean sendChat(@NonNull String message, @NonNull String timestamp) {
        if (!isConnected || webSocket == null || session == null) {
            return false;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("type", "chat");
            payload.put("chat_id", session.getChatId());
            payload.put("sender_id", session.getSenderId());
            payload.put("sender_type", session.getSenderType());
            payload.put("message", message);
            payload.put("timestamp", timestamp);
            return webSocket.send(payload.toString());
        } catch (Exception e) {
            notifyError(e.getMessage() != null ? e.getMessage() : "Failed to send message");
            return false;
        }
    }

    public boolean isConnected() {
        return isConnected;
    }

    public boolean isReadyToChat() {
        return isConnected;
    }

    public void disconnect() {
        isManualClose = true;
        isConnected = false;
        isAuthenticated = false;
        isJoined = false;
        connectionCandidates.clear();
        candidateIndex = 0;
        if (webSocket != null) {
            webSocket.close(1000, "user_closed");
            webSocket = null;
        }
    }

    private List<String> buildConnectionCandidates(String rawWsUrl, String resolvedWsUrl) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        // Runbook priority: try configured LAN websocket endpoint first.
        addCandidate(unique, PREFERRED_WS_URL);
        addCandidate(unique, resolvedWsUrl);
        addCandidate(unique, rawWsUrl);

        URI baseUri = parseWsUri(!TextUtils.isEmpty(resolvedWsUrl) ? resolvedWsUrl : rawWsUrl);
        if (baseUri != null) {
            addHostVariantCandidates(unique, baseUri, baseUri.getHost());

            String apiHost = getApiHost();
            if (!TextUtils.isEmpty(apiHost) && !apiHost.equalsIgnoreCase(baseUri.getHost())) {
                addHostVariantCandidates(unique, baseUri, apiHost);
            }

            if (isLoopbackHost(baseUri.getHost())) {
                addHostVariantCandidates(unique, baseUri, "10.0.2.2");
            }
        } else {
            String apiHost = getApiHost();
            if (!TextUtils.isEmpty(apiHost)) {
                String scheme = APIClient.baseUrl != null && APIClient.baseUrl.startsWith("https") ? "wss" : "ws";
                addCandidate(unique, scheme + "://" + apiHost + ":8081/");
            }
        }

        return new ArrayList<>(unique);
    }

    private void addHostVariantCandidates(Set<String> out, URI baseUri, String host) {
        if (baseUri == null || TextUtils.isEmpty(host)) {
            return;
        }

        String path = TextUtils.isEmpty(baseUri.getPath()) ? "/" : baseUri.getPath();
        String query = baseUri.getQuery();
        String fragment = baseUri.getFragment();
        int port = baseUri.getPort();
        String preferredScheme = normalizeWsScheme(baseUri.getScheme());

        URI preferred = buildUriWithHost(preferredScheme, host, port, path, query, fragment);
        URI ws = buildUriWithHost("ws", host, port, path, query, fragment);
        URI wss = buildUriWithHost("wss", host, port, path, query, fragment);

        addCandidate(out, preferred != null ? preferred.toString() : "");
        addCandidate(out, ws != null ? ws.toString() : "");
        addCandidate(out, wss != null ? wss.toString() : "");

        if (port <= 0) {
            URI ws8081 = buildUriWithHost("ws", host, 8081, path, query, fragment);
            URI wss8081 = buildUriWithHost("wss", host, 8081, path, query, fragment);
            addCandidate(out, ws8081 != null ? ws8081.toString() : "");
            addCandidate(out, wss8081 != null ? wss8081.toString() : "");
        }
    }

    private URI parseWsUri(String input) {
        if (TextUtils.isEmpty(input)) {
            return null;
        }
        try {
            String normalized = input.trim();
            if (normalized.startsWith("//")) {
                normalized = "ws:" + normalized;
            } else if (!normalized.contains("://")) {
                normalized = "ws://" + normalized;
            }
            return new URI(normalized);
        } catch (Exception ignored) {
            return null;
        }
    }

    private URI buildUriWithHost(String scheme,
                                 String host,
                                 int port,
                                 String path,
                                 String query,
                                 String fragment) {
        if (TextUtils.isEmpty(host)) {
            return null;
        }
        try {
            return new URI(scheme, null, host, port, path, query, fragment);
        } catch (Exception ignored) {
            return null;
        }
    }

    private void addCandidate(Set<String> out, String url) {
        if (out == null || TextUtils.isEmpty(url)) {
            return;
        }
        String value = url.trim();
        if (TextUtils.isEmpty(value)) {
            return;
        }
        out.add(value);
    }

    private void sendAuth(@NonNull WebSocket ws) {
        if (session == null) {
            notifyError("Session unavailable");
            return;
        }

        try {
            JSONObject auth = new JSONObject();
            auth.put("type", "auth");
            auth.put("sender_type", session.getSenderType());
            auth.put("sender_id", session.getSenderId());
            auth.put("token", session.getSocketToken());
            ws.send(auth.toString());
        } catch (Exception e) {
            notifyError(e.getMessage() != null ? e.getMessage() : "Auth failed");
        }
    }

    private void sendJoin(@NonNull WebSocket ws) {
        if (session == null) {
            notifyError("Session unavailable");
            return;
        }
        if (isJoined) {
            return;
        }

        try {
            JSONObject join = new JSONObject();
            join.put("type", "chat_join");
            join.put("chat_id", session.getChatId());
            boolean sent = ws.send(join.toString());
            if (sent) {
                isJoined = true;
                notifyChatJoined();
            }
        } catch (Exception e) {
            notifyError(e.getMessage() != null ? e.getMessage() : "Join failed");
        }
    }

    private void handleIncomingMessage(@NonNull WebSocket ws, @NonNull String text) {
        if (TextUtils.isEmpty(text)) {
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject(text);
            String type = jsonObject.optString("type", jsonObject.optString("event", ""));

            if ("connected".equalsIgnoreCase(type)) {
                notifyConnected();
                return;
            }

            if ("auth_ok".equalsIgnoreCase(type)) {
                isAuthenticated = true;
                notifyAuthOk();
                sendJoin(ws);
                return;
            }

            if ("chat_joined".equalsIgnoreCase(type)) {
                isJoined = true;
                notifyChatJoined();
                return;
            }

            if ("error".equalsIgnoreCase(type)) {
                String message = jsonObject.optString("message", jsonObject.optString("error", "Socket error"));
                notifyError(message);
                return;
            }

            if (!"chat".equalsIgnoreCase(type)
                    && !(jsonObject.has("chat_id") && jsonObject.has("message"))) {
                return;
            }

            String fallbackChatId = session != null ? session.getChatId() : "";
            SupportChatMessage message = SupportChatMessage.fromSocketJson(jsonObject, fallbackChatId);
            if (message != null && listener != null) {
                listener.onChatMessage(message);
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to parse websocket payload: " + text, e);
        }
    }

    private void notifyConnected() {
        if (listener != null) {
            listener.onConnected();
        }
    }

    private void notifyAuthOk() {
        if (listener != null) {
            listener.onAuthOk();
        }
    }

    private void notifyChatJoined() {
        if (listener != null) {
            listener.onChatJoined();
        }
    }

    private void notifyError(@NonNull String error) {
        if (listener != null) {
            listener.onError(error);
        }
    }

    private void notifyDisconnected(int code, @NonNull String reason) {
        if (listener != null) {
            listener.onDisconnected(code, reason);
        }
    }

    private String resolveWsUrl(String rawUrl) {
        String wsUrl = rawUrl != null ? rawUrl.trim() : "";
        if (TextUtils.isEmpty(wsUrl)) {
            return wsUrl;
        }

        try {
            String normalizedInput = wsUrl;
            if (normalizedInput.startsWith("//")) {
                normalizedInput = "ws:" + normalizedInput;
            } else if (!normalizedInput.contains("://")) {
                normalizedInput = "ws://" + normalizedInput;
            }

            URI original = new URI(normalizedInput);
            String scheme = normalizeWsScheme(original.getScheme());
            String host = original.getHost();
            int port = original.getPort();
            String path = TextUtils.isEmpty(original.getPath()) ? "/" : original.getPath();

            if (TextUtils.isEmpty(host)) {
                URI fallback = buildFallbackUri(scheme, getApiHost(), port, path, original.getQuery(), original.getFragment());
                if (fallback != null) {
                    Log.w(TAG, "ws_url host missing. Using fallback: " + fallback);
                    return fallback.toString();
                }
                return normalizedInput;
            }

            if (!isLoopbackHost(host)) {
                URI rebuilt = new URI(
                        scheme,
                        original.getUserInfo(),
                        host,
                        port,
                        path,
                        original.getQuery(),
                        original.getFragment()
                );
                return rebuilt.toString();
            }

            String replacementHost = getApiHost();
            if (TextUtils.isEmpty(replacementHost) || isLoopbackHost(replacementHost) || "0.0.0.0".equals(replacementHost)) {
                replacementHost = "10.0.2.2";
            }

            URI rebuilt = new URI(
                    scheme,
                    original.getUserInfo(),
                    replacementHost,
                    port,
                    path,
                    original.getQuery(),
                    original.getFragment()
            );

            Log.w(TAG, "ws_url host '" + host + "' is not client-reachable. Using: " + rebuilt);
            return rebuilt.toString();
        } catch (Exception e) {
            Log.w(TAG, "Unable to normalize ws_url, trying best-effort fallback: " + wsUrl, e);
            String apiHost = getApiHost();
            if (!TextUtils.isEmpty(apiHost)) {
                String scheme = APIClient.baseUrl != null && APIClient.baseUrl.startsWith("https") ? "wss" : "ws";
                return scheme + "://" + apiHost + "/";
            }
            return wsUrl;
        }
    }

    private String normalizeWsScheme(String inputScheme) {
        String scheme = TextUtils.isEmpty(inputScheme) ? "ws" : inputScheme.toLowerCase();
        if ("http".equals(scheme)) {
            return "ws";
        }
        if ("https".equals(scheme)) {
            return "wss";
        }
        if (!"ws".equals(scheme) && !"wss".equals(scheme)) {
            return "ws";
        }
        return scheme;
    }

    private URI buildFallbackUri(String scheme,
                                 String host,
                                 int port,
                                 String path,
                                 String query,
                                 String fragment) {
        if (TextUtils.isEmpty(host)) {
            return null;
        }
        try {
            return new URI(scheme, null, host, port, path, query, fragment);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String getApiHost() {
        try {
            URI apiUri = new URI(APIClient.baseUrl);
            return apiUri.getHost();
        } catch (Exception e) {
            Log.w(TAG, "Unable to parse API base url host", e);
            return "";
        }
    }

    private boolean isLoopbackHost(String host) {
        if (TextUtils.isEmpty(host)) {
            return false;
        }

        String value = host.trim().toLowerCase();
        return "0.0.0.0".equals(value)
                || "127.0.0.1".equals(value)
                || "localhost".equals(value)
                || "::1".equals(value)
                || "0:0:0:0:0:0:0:1".equals(value);
    }
}