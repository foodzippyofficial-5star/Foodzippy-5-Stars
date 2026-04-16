# User App Support Chat Runbook (Android Java)

## Purpose
This document is the final implementation and run guide for integrating User App support chat with the Core PHP backend and Ratchet WebSocket server.

## Backend Status
Backend WebSocket flow is already verified from Admin web test page for:
1. Connect
2. Auth
3. Join channel

So Android Java app integration can proceed directly.

## Prerequisites

1. User must be logged in and you must have:
- user_id
- FCM token

2. Backend services must be running:
- Apache/PHP APIs (eapi)
- WebSocket server (`ws-server/server.php`)

3. WebSocket URL returned by API must be client reachable.
- Valid: `ws://192.168.1.59:8081`
- Invalid: `ws://0.0.0.0:8081`, `ws://localhost:8081`, `ws://127.0.0.1:8081`

## API Endpoints (User App)

1. Save FCM token
- `POST eapi/save_token.php`

Request:
```json
{
  "user_id": "123",
  "token": "USER_FCM_TOKEN"
}
```

2. Get socket token + ws_url
- `POST eapi/e_chat_ws_token.php`

Request:
```json
{
  "user_id": "123",
  "token": "USER_FCM_TOKEN"
}
```

Expected success:
```json
{
  "ResponseCode": "200",
  "Result": "true",
  "chat": {
    "chat_id": "user_123",
    "sender_type": "user",
    "sender_id": "123",
    "socket_token": "SHORT_LIVED_WS_TOKEN",
    "expires_at": "2026-04-15 18:00:00",
    "ws_url": "ws://192.168.1.59:8081"
  }
}
```

## Shared URL Config (Recommended)

Use one constant in Android app and avoid hardcoded mixed IPs:

```java
public final class AppConfig {
    public static final String WS_URL = "ws://192.168.1.59:8081";
    private AppConfig() {}
}
```

Use it while connecting:

```java
OkHttpClient client = new OkHttpClient();
Request request = new Request.Builder()
        .url(AppConfig.WS_URL)
        .build();
```

3. Get history
- `POST eapi/e_chat_history.php`

Request:
```json
{
  "user_id": "123",
  "token": "USER_FCM_TOKEN",
  "chat_id": "user_123",
  "limit": 150
}
```

## WebSocket Payloads

1. Auth
```json
{
  "type": "auth",
  "sender_type": "user",
  "sender_id": "123",
  "token": "SHORT_LIVED_WS_TOKEN"
}
```

2. Join
```json
{
  "type": "chat_join",
  "chat_id": "user_123"
}
```

3. Send chat
```json
{
  "type": "chat",
  "chat_id": "user_123",
  "sender_id": "123",
  "sender_type": "user",
  "message": "Hello Admin",
  "timestamp": "2026-04-15T14:00:00Z"
}
```

4. Success events to listen
- `connected`
- `auth_ok`
- `chat_joined`
- `chat`

5. Error event format
```json
{
  "type": "error",
  "message": "Database connection failed"
}
```

## Android Java Dependencies

Add in app Gradle:
```gradle
implementation "com.squareup.okhttp3:okhttp:4.12.0"
```

## Integration Steps (Frontend Developer)

1. On login success, call `eapi/save_token.php`.
2. Open support chat screen.
3. Call `eapi/e_chat_history.php` and render old messages first.
4. Call `eapi/e_chat_ws_token.php`.
5. Use returned `chat.ws_url` to create WebSocket connection.
6. On socket open, send `auth` payload.
7. After auth success, send `chat_join`.
8. On send button, send `type=chat` payload.
9. On incoming `type=chat`, append to RecyclerView.
10. On disconnect/failure, request fresh socket token and reconnect with backoff.

## Java Socket Manager (Production-ready skeleton)

```java
import okhttp3.*;
import org.json.JSONObject;

public class UserSupportChatSocketManager {
    private final OkHttpClient client = new OkHttpClient();
    private WebSocket webSocket;

    public interface Listener {
        void onConnected();
        void onAuthOk();
        void onChatJoined();
        void onChatMessage(JSONObject json);
        void onSocketError(String message);
        void onClosed();
    }

    public void connect(String wsUrl, String userId, String socketToken, String chatId, Listener listener) {
        Request request = new Request.Builder().url(wsUrl).build();
        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                listener.onConnected();
                sendAuth(userId, socketToken);
            }

            @Override
            public void onMessage(WebSocket ws, String text) {
                try {
                    JSONObject json = new JSONObject(text);
                    String type = json.optString("type", "");

                    if ("auth_ok".equals(type)) {
                        listener.onAuthOk();
                        sendJoin(chatId);
                        return;
                    }

                    if ("chat_joined".equals(type)) {
                        listener.onChatJoined();
                        return;
                    }

                    if ("chat".equals(type)) {
                        listener.onChatMessage(json);
                        return;
                    }

                    if ("error".equals(type)) {
                        listener.onSocketError(json.optString("message", "Socket error"));
                    }
                } catch (Exception e) {
                    listener.onSocketError(e.getMessage());
                }
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                listener.onSocketError(t != null ? t.getMessage() : "Socket failure");
            }

            @Override
            public void onClosed(WebSocket ws, int code, String reason) {
                listener.onClosed();
            }
        });
    }

    public void sendAuth(String userId, String socketToken) {
        if (webSocket == null) return;
        try {
            JSONObject auth = new JSONObject();
            auth.put("type", "auth");
            auth.put("sender_type", "user");
            auth.put("sender_id", userId);
            auth.put("token", socketToken);
            webSocket.send(auth.toString());
        } catch (Exception ignored) {
        }
    }

    public void sendJoin(String chatId) {
        if (webSocket == null) return;
        try {
            JSONObject join = new JSONObject();
            join.put("type", "chat_join");
            join.put("chat_id", chatId);
            webSocket.send(join.toString());
        } catch (Exception ignored) {
        }
    }

    public void sendChat(String chatId, String userId, String message) {
        if (webSocket == null) return;
        try {
            JSONObject payload = new JSONObject();
            payload.put("type", "chat");
            payload.put("chat_id", chatId);
            payload.put("sender_id", userId);
            payload.put("sender_type", "user");
            payload.put("message", message);
            payload.put("timestamp", System.currentTimeMillis());
            webSocket.send(payload.toString());
        } catch (Exception ignored) {
        }
    }

    public void disconnect() {
        if (webSocket != null) {
            webSocket.close(1000, "user_closed");
            webSocket = null;
        }
    }
}
```

## Reconnect Policy

1. Retry intervals: 2s, 4s, 8s, 16s, max 20s.
2. Before reconnecting, call `eapi/e_chat_ws_token.php` again to get a fresh socket token.
3. Rejoin same `chat_id` after auth.

## Run Checklist

1. User can open chat and load history.
2. User can connect socket and receive `auth_ok`.
3. User can join channel and receive `chat_joined`.
4. User can send message and admin receives.
5. Admin reply appears in user app realtime.
6. App reconnect works after network off/on.

## Troubleshooting

1. Error: `Database connection failed`
- Retry auth after 1-2 seconds.
- Ensure websocket server process is running.

2. Error: `Invalid or expired socket token`
- Call `e_chat_ws_token.php` again and reconnect.

3. Error: socket connect fails
- Confirm `ws_url` is reachable from device network.
- Do not use `0.0.0.0`, `localhost`, `127.0.0.1`.

4. Android cleartext blocked (ws://)
- For development, allow cleartext traffic in network security config.
- For production, move to `wss://`.
