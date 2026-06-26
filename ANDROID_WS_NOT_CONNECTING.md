# Android — WebSocket Not Connecting Fix

> **Server status:** WebSocket server is fully working. All issues are in the Android app.  
> **Problem:** WebSocket never reaches `chat_joined` state → input stays disabled → user cannot send messages.

---

## Why WebSocket Is Not Connecting

The app goes through this chain. It breaks at one of these steps:

```
Step 1 → save_token.php        (save FCM token to server DB)
Step 2 → e_chat_ws_token.php   (get socket token)
Step 3 → WebSocket connect     (wss://zippy.truebasket.in/chat-ws)
Step 4 → send auth message     (type: auth)
Step 5 → receive auth_ok       ← must happen before chat_join
Step 6 → send chat_join        (type: chat_join)
Step 7 → receive chat_joined   ← ONLY after this: enable input box
```

If any step fails → input stays disabled → user cannot type.

---

## Step 1 — Add Full Debug Logging

Add this to `onMessage` so you can see exactly what the server sends:

```java
@Override
public void onMessage(WebSocket webSocket, String text) {
    Log.d("CHAT_WS", "RECV: " + text); // ADD THIS LINE — see every server message
    
    try {
        JSONObject msg = new JSONObject(text);
        String type = msg.optString("type");
        // ... rest of your code
    } catch (JSONException e) {
        Log.e("CHAT_WS", "Bad JSON: " + text);
    }
}
```

Also log every message you SEND:

```java
private void wsSend(String json) {
    Log.d("CHAT_WS", "SENT: " + json); // ADD THIS
    if (webSocket != null) webSocket.send(json);
}
```

Check **Logcat** (filter tag `CHAT_WS`) while opening the chat screen. Find which step is failing.

---

## Step 2 — Fix: Always Save FCM Token First

The most common cause of failure is FCM token mismatch. The server rejects `e_chat_ws_token.php` with `401` if the token in the app does not match the DB.

**Call `save_token.php` BEFORE calling `e_chat_ws_token.php` every time:**

```java
private void startChat() {
    FirebaseMessaging.getInstance().getToken()
        .addOnSuccessListener(fcmToken -> {
            if (fcmToken == null || fcmToken.isEmpty()) {
                showStatus("Error: no FCM token");
                return;
            }
            saveTokenThenConnect(fcmToken);
        })
        .addOnFailureListener(e -> showStatus("FCM error: " + e.getMessage()));
}

private void saveTokenThenConnect(String fcmToken) {
    // Step 1: Save FCM token to server
    JSONObject body = new JSONObject();
    try { body.put("user_id", userId); body.put("token", fcmToken); }
    catch (JSONException e) { return; }

    RequestBody rb = RequestBody.create(body.toString(), MediaType.parse("application/json"));
    new OkHttpClient().newCall(
        new Request.Builder()
            .url("https://zippy.truebasket.in/eapi/save_token.php")
            .post(rb).build()
    ).enqueue(new Callback() {
        @Override public void onFailure(Call c, IOException e) {
            Log.e("CHAT_WS", "save_token failed: " + e.getMessage());
            getSocketTokenAndConnect(fcmToken); // still try
        }
        @Override public void onResponse(Call c, Response r) throws IOException {
            Log.d("CHAT_WS", "save_token: " + r.body().string());
            getSocketTokenAndConnect(fcmToken); // proceed
        }
    });
}
```

---

## Step 3 — Fix: Get Fresh Socket Token Every Time

**Never cache or reuse the socket token.** Get a new one before every connection attempt.

```java
private void getSocketTokenAndConnect(String fcmToken) {
    // Step 2: Get socket token
    JSONObject body = new JSONObject();
    try { body.put("user_id", userId); body.put("token", fcmToken); }
    catch (JSONException e) { return; }

    RequestBody rb = RequestBody.create(body.toString(), MediaType.parse("application/json"));
    new OkHttpClient().newCall(
        new Request.Builder()
            .url("https://zippy.truebasket.in/eapi/e_chat_ws_token.php")
            .post(rb).build()
    ).enqueue(new Callback() {
        @Override public void onFailure(Call c, IOException e) {
            showStatus("Retry [API failed: " + e.getMessage() + "]");
            scheduleReconnect();
        }
        @Override public void onResponse(Call c, Response r) throws IOException {
            try {
                JSONObject resp = new JSONObject(r.body().string());
                Log.d("CHAT_WS", "token_api response: " + resp.toString()); // LOG THIS

                if (!"true".equals(resp.optString("Result"))) {
                    showStatus("Retry [token API: " + resp.optString("ResponseMsg") + "]");
                    scheduleReconnect();
                    return;
                }

                JSONObject chat = resp.getJSONObject("chat");
                String socketToken = chat.getString("socket_token");
                String chatId      = chat.getString("chat_id");

                connectWebSocket(socketToken, chatId);

            } catch (Exception e) {
                showStatus("Retry [parse error]");
                scheduleReconnect();
            }
        }
    });
}
```

---

## Step 4 — Fix: Correct WebSocket Connection

```java
private String currentSocketToken;
private String currentChatId;

private void connectWebSocket(String socketToken, String chatId) {
    currentSocketToken = socketToken;
    currentChatId      = chatId;

    // Step 3: Connect WebSocket — always use wss:// on live
    Request request = new Request.Builder()
        .url("wss://zippy.truebasket.in/chat-ws")
        .build();

    webSocket = new OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // no read timeout for WebSocket
        .build()
        .newWebSocket(request, wsListener);
}

private final WebSocketListener wsListener = new WebSocketListener() {

    @Override
    public void onOpen(WebSocket ws, Response response) {
        Log.d("CHAT_WS", "onOpen — sending auth");
        // Step 4: Send auth immediately after connect
        try {
            JSONObject auth = new JSONObject();
            auth.put("type",        "auth");
            auth.put("sender_type", "user");
            auth.put("sender_id",   userId);
            auth.put("token",       currentSocketToken);
            ws.send(auth.toString());
        } catch (JSONException e) { e.printStackTrace(); }
    }

    @Override
    public void onMessage(WebSocket ws, String text) {
        Log.d("CHAT_WS", "RECV: " + text);
        try {
            JSONObject msg = new JSONObject(text);
            String type = msg.optString("type");

            switch (type) {
                case "connected":
                    // Server confirmed connection — auth is already sent in onOpen
                    break;

                case "auth_ok":
                    // Step 5: Auth succeeded — now join chat room
                    Log.d("CHAT_WS", "auth_ok — sending chat_join");
                    try {
                        JSONObject join = new JSONObject();
                        join.put("type",    "chat_join");
                        join.put("chat_id", currentChatId);
                        ws.send(join.toString());
                    } catch (JSONException e) { e.printStackTrace(); }
                    break;

                case "chat_joined":
                    // Step 7: NOW enable input
                    Log.d("CHAT_WS", "chat_joined — enabling input");
                    runOnUiThread(() -> {
                        inputBox.setEnabled(true);   // enable text input
                        sendButton.setEnabled(true); // enable send button
                        showStatus("Connected");
                    });
                    startHeartbeat(ws);
                    break;

                case "pong":
                    // Heartbeat reply — ignore
                    break;

                case "chat":
                    // Incoming message from admin
                    String message   = msg.optString("message");
                    String senderType = msg.optString("sender_type");
                    runOnUiThread(() -> displayMessage(senderType, message));
                    break;

                case "error":
                    // DO NOT close socket on error — just log it
                    Log.w("CHAT_WS", "Server error: " + msg.optString("message"));
                    break;

                default:
                    Log.w("CHAT_WS", "Unknown type: " + type);
                    break;
            }
        } catch (JSONException e) {
            Log.e("CHAT_WS", "JSON error: " + e.getMessage());
        }
    }

    @Override
    public void onFailure(WebSocket ws, Throwable t, Response response) {
        Log.e("CHAT_WS", "onFailure: " + t.getMessage());
        stopHeartbeat();
        runOnUiThread(() -> {
            inputBox.setEnabled(false);
            sendButton.setEnabled(false);
            showStatus("Disconnected — reconnecting...");
        });
        if (!intentionalClose) scheduleReconnect();
    }

    @Override
    public void onClosed(WebSocket ws, int code, String reason) {
        Log.d("CHAT_WS", "onClosed: " + code + " " + reason);
        stopHeartbeat();
        runOnUiThread(() -> {
            inputBox.setEnabled(false);
            sendButton.setEnabled(false);
        });
        if (!intentionalClose && code != 1000) scheduleReconnect();
    }
};
```

---

## Step 5 — Fix: Heartbeat (Keep Connection Alive)

Without this, the connection drops after 30 seconds silently.

```java
private static final int HEARTBEAT_MS = 20000;
private Handler heartbeatHandler = new Handler(Looper.getMainLooper());
private Runnable heartbeatRunnable;

private void startHeartbeat(WebSocket ws) {
    stopHeartbeat();
    heartbeatRunnable = new Runnable() {
        @Override public void run() {
            if (webSocket != null) {
                try {
                    webSocket.send(new JSONObject().put("type", "ping").toString());
                    Log.d("CHAT_WS", "SENT ping");
                } catch (JSONException ignored) {}
                heartbeatHandler.postDelayed(this, HEARTBEAT_MS);
            }
        }
    };
    heartbeatHandler.postDelayed(heartbeatRunnable, HEARTBEAT_MS);
}

private void stopHeartbeat() {
    if (heartbeatRunnable != null) {
        heartbeatHandler.removeCallbacks(heartbeatRunnable);
        heartbeatRunnable = null;
    }
}
```

---

## Step 6 — Fix: Reconnect Always Fetches Fresh Token

```java
private void scheduleReconnect() {
    new Handler(Looper.getMainLooper()).postDelayed(() -> startChat(), 3000);
    //                                                    ^^^^^^^^^^
    //                                    Goes back to Step 1 (save token + get fresh socket token)
    //                                    NEVER call connectWebSocket() directly on reconnect
}
```

---

## Step 7 — Fix: Send Message

```java
sendButton.setOnClickListener(v -> {
    String text = inputBox.getText().toString().trim();
    if (text.isEmpty()) return;
    if (webSocket == null) { showStatus("Not connected"); return; }

    try {
        JSONObject msg = new JSONObject();
        msg.put("type",        "chat");
        msg.put("chat_id",     currentChatId);
        msg.put("sender_id",   userId);
        msg.put("sender_type", "user");
        msg.put("message",     text);
        webSocket.send(msg.toString());
        Log.d("CHAT_WS", "SENT chat: " + text);
        inputBox.setText("");
    } catch (JSONException e) { e.printStackTrace(); }
});
```

---

## Step 8 — onDestroy

```java
@Override
protected void onDestroy() {
    super.onDestroy();
    intentionalClose = true;
    stopHeartbeat();
    if (webSocket != null) {
        webSocket.close(1000, "User left");
        webSocket = null;
    }
}
```

---

## Complete Call Order (Summary)

```
onCreate / onResume
    └─ startChat()
         └─ FirebaseMessaging.getToken()
              └─ saveTokenThenConnect(fcmToken)         ← save_token.php
                   └─ getSocketTokenAndConnect(fcmToken) ← e_chat_ws_token.php
                        └─ connectWebSocket(token, chatId)
                             └─ onOpen → send auth
                             └─ auth_ok → send chat_join
                             └─ chat_joined → ENABLE INPUT + startHeartbeat()
                             └─ chat → show message bubble
                             └─ pong → ignore
                             └─ error → log only, DO NOT close socket
                             └─ onFailure/onClosed → scheduleReconnect() → startChat()
```

---

## Logcat Debug Checklist

Run app, open Logcat, filter `CHAT_WS`. You should see:

```
SENT: {"type":"auth","sender_type":"user","sender_id":418,"token":"..."}
RECV: {"type":"connected",...}
RECV: {"type":"auth_ok",...}
SENT: {"type":"chat_join","chat_id":"user_418"}
RECV: {"type":"chat_joined","chat_id":"user_418",...}
← input box should be enabled here
SENT: {"type":"ping"}  ← every 20 seconds
RECV: {"type":"pong"}
```

**If you see this instead:**
```
RECV: {"type":"error","message":"Invalid or expired socket token"}
```
→ Token is wrong or expired. Check `save_token.php` is called before `e_chat_ws_token.php`.

**If you see:**
```
RECV: {"type":"error","message":"Unknown message type"}
```
→ Server ping handler not uploaded yet. Upload `ws-server/src/OrderRoomSocketServer.php` to live and restart.

**If `RECV: auth_ok` appears but NO `RECV: chat_joined`:**
→ `chat_join` message is not being sent after `auth_ok`. Check the `auth_ok` case in your switch statement.

---

## API URLs (Use Exactly)

```java
static final String SAVE_TOKEN_URL  = "https://zippy.truebasket.in/eapi/save_token.php";
static final String WS_TOKEN_URL    = "https://zippy.truebasket.in/eapi/e_chat_ws_token.php";
static final String HISTORY_URL     = "https://zippy.truebasket.in/eapi/e_chat_history.php";
static final String WS_URL          = "wss://zippy.truebasket.in/chat-ws";
```
