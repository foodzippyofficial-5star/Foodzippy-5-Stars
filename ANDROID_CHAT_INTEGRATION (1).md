# Android — Live Support Chat Integration

> **Server status:** All APIs and WebSocket fully working on live.  
> **FCM token is NOT required** to connect. Only `user_id` is needed.

---

## API Endpoints

```
POST  https://zippy.truebasket.in/eapi/e_chat_ws_token.php   ← get socket token
POST  https://zippy.truebasket.in/eapi/e_chat_history.php    ← load old messages
WSS   wss://zippy.truebasket.in/chat-ws                      ← WebSocket
```

---

## Step 1 — Add Dependency (`build.gradle`)

```gradle
implementation 'com.squareup.okhttp3:okhttp:4.12.0'
```

---

## Step 2 — Get Socket Token

Call this every time before opening WebSocket. **Never cache or reuse this token.**

**Request:**
```
POST /eapi/e_chat_ws_token.php
Content-Type: application/json

{ "user_id": 425 }
```

**Response:**
```json
{
  "ResponseCode": "200",
  "Result": "true",
  "chat": {
    "chat_id": "user_425",
    "socket_token": "abc123...",
    "ws_url": "wss://zippy.truebasket.in/chat-ws"
  }
}
```

---

## Step 3 — Complete Chat Activity

```java
public class SupportChatActivity extends AppCompatActivity {

    private static final String TOKEN_URL   = "https://zippy.truebasket.in/eapi/e_chat_ws_token.php";
    private static final String HISTORY_URL = "https://zippy.truebasket.in/eapi/e_chat_history.php";
    private static final String WS_URL      = "wss://zippy.truebasket.in/chat-ws";
    private static final MediaType JSON     = MediaType.parse("application/json");

    private OkHttpClient httpClient;
    private WebSocket    webSocket;
    private String       socketToken;
    private String       chatId;
    private int          userId;
    private boolean      intentionalClose = false;

    private EditText    inputBox;
    private ImageButton sendButton;
    private TextView    statusText;
    private LinearLayout chatContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support_chat);

        inputBox      = findViewById(R.id.inputBox);
        sendButton    = findViewById(R.id.sendButton);
        statusText    = findViewById(R.id.statusText);
        chatContainer = findViewById(R.id.chatContainer);

        userId     = getSharedPreferences("user_prefs", MODE_PRIVATE).getInt("user_id", 0);
        httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .build();

        inputBox.setEnabled(false);
        sendButton.setEnabled(false);
        sendButton.setOnClickListener(v -> sendMessage());

        startChat();
    }

    // ── 1. Get fresh socket token ─────────────────────────────────
    private void startChat() {
        runOnUiThread(() -> statusText.setText("Connecting..."));

        JSONObject body = new JSONObject();
        try { body.put("user_id", userId); }
        catch (JSONException e) { return; }

        httpClient.newCall(new Request.Builder()
            .url(TOKEN_URL)
            .post(RequestBody.create(body.toString(), JSON))
            .build()
        ).enqueue(new Callback() {
            @Override public void onFailure(Call c, IOException e) {
                scheduleReconnect();
            }
            @Override public void onResponse(Call c, Response r) throws IOException {
                try {
                    JSONObject resp = new JSONObject(r.body().string());
                    if (!"true".equals(resp.optString("Result"))) {
                        scheduleReconnect();
                        return;
                    }
                    JSONObject chat = resp.getJSONObject("chat");
                    socketToken = chat.getString("socket_token");
                    chatId      = chat.getString("chat_id");
                    loadHistory();
                    connectWebSocket();
                } catch (Exception e) {
                    scheduleReconnect();
                }
            }
        });
    }

    // ── 2. Load old messages ──────────────────────────────────────
    private void loadHistory() {
        JSONObject body = new JSONObject();
        try {
            body.put("user_id", userId);
            body.put("token",   socketToken);
            body.put("limit",   50);
        } catch (JSONException e) { return; }

        httpClient.newCall(new Request.Builder()
            .url(HISTORY_URL)
            .post(RequestBody.create(body.toString(), JSON))
            .build()
        ).enqueue(new Callback() {
            @Override public void onFailure(Call c, IOException e) { }
            @Override public void onResponse(Call c, Response r) throws IOException {
                try {
                    JSONObject resp = new JSONObject(r.body().string());
                    JSONArray  msgs = resp.optJSONArray("data");
                    if (msgs == null) return;
                    runOnUiThread(() -> {
                        for (int i = 0; i < msgs.length(); i++) {
                            try {
                                JSONObject m = msgs.getJSONObject(i);
                                displayMessage(m.optString("sender_type"), m.optString("message"));
                            } catch (JSONException ignored) {}
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
    }

    // ── 3. Connect WebSocket ──────────────────────────────────────
    private void connectWebSocket() {
        webSocket = httpClient.newWebSocket(
            new Request.Builder().url(WS_URL).build(),
            wsListener
        );
    }

    private final WebSocketListener wsListener = new WebSocketListener() {

        @Override
        public void onOpen(WebSocket ws, Response response) {
            try {
                JSONObject auth = new JSONObject();
                auth.put("type",        "auth");
                auth.put("sender_type", "user");
                auth.put("sender_id",   userId);
                auth.put("token",       socketToken);
                ws.send(auth.toString());
            } catch (JSONException e) { e.printStackTrace(); }
        }

        @Override
        public void onMessage(WebSocket ws, String text) {
            try {
                JSONObject msg  = new JSONObject(text);
                String     type = msg.optString("type");

                switch (type) {

                    case "connected":
                        // connection confirmed — auth sent in onOpen, nothing to do here
                        break;

                    case "auth_ok":
                        // auth passed — join chat room
                        JSONObject join = new JSONObject();
                        join.put("type",    "chat_join");
                        join.put("chat_id", chatId);
                        ws.send(join.toString());
                        break;

                    case "chat_joined":
                        // only NOW enable input
                        runOnUiThread(() -> {
                            inputBox.setEnabled(true);
                            sendButton.setEnabled(true);
                            statusText.setText("Connected");
                        });
                        startHeartbeat(ws);
                        break;

                    case "chat":
                        String message    = msg.optString("message");
                        String senderType = msg.optString("sender_type");
                        runOnUiThread(() -> displayMessage(senderType, message));
                        break;

                    case "pong":
                        // heartbeat reply — ignore
                        break;

                    case "error":
                        // log only — never close socket on error
                        Log.w("CHAT", "Server: " + msg.optString("message"));
                        break;
                }
            } catch (JSONException e) {
                Log.e("CHAT", "Bad JSON: " + text);
            }
        }

        @Override
        public void onFailure(WebSocket ws, Throwable t, Response response) {
            stopHeartbeat();
            runOnUiThread(() -> {
                inputBox.setEnabled(false);
                sendButton.setEnabled(false);
                statusText.setText("Reconnecting...");
            });
            if (!intentionalClose) scheduleReconnect();
        }

        @Override
        public void onClosed(WebSocket ws, int code, String reason) {
            stopHeartbeat();
            runOnUiThread(() -> {
                inputBox.setEnabled(false);
                sendButton.setEnabled(false);
            });
            if (!intentionalClose && code != 1000) scheduleReconnect();
        }
    };

    // ── Send message ──────────────────────────────────────────────
    private void sendMessage() {
        String text = inputBox.getText().toString().trim();
        if (text.isEmpty() || webSocket == null) return;

        try {
            JSONObject msg = new JSONObject();
            msg.put("type",        "chat");
            msg.put("chat_id",     chatId);
            msg.put("sender_id",   userId);
            msg.put("sender_type", "user");
            msg.put("message",     text);
            webSocket.send(msg.toString());
            displayMessage("user", text);
            inputBox.setText("");
        } catch (JSONException e) { e.printStackTrace(); }
    }

    // ── Heartbeat — ping every 20s so connection stays alive ──────
    private final Handler  heartbeatHandler  = new Handler(Looper.getMainLooper());
    private       Runnable heartbeatRunnable;

    private void startHeartbeat(WebSocket ws) {
        stopHeartbeat();
        heartbeatRunnable = new Runnable() {
            @Override public void run() {
                if (webSocket != null) {
                    try { webSocket.send(new JSONObject().put("type", "ping").toString()); }
                    catch (JSONException ignored) {}
                    heartbeatHandler.postDelayed(this, 20000);
                }
            }
        };
        heartbeatHandler.postDelayed(heartbeatRunnable, 20000);
    }

    private void stopHeartbeat() {
        if (heartbeatRunnable != null) {
            heartbeatHandler.removeCallbacks(heartbeatRunnable);
            heartbeatRunnable = null;
        }
    }

    // ── Reconnect — always goes back to startChat() for fresh token
    private void scheduleReconnect() {
        new Handler(Looper.getMainLooper()).postDelayed(this::startChat, 3000);
    }

    // ── Show message bubble ───────────────────────────────────────
    private void displayMessage(String senderType, String message) {
        boolean isMe = "user".equals(senderType);
        TextView tv  = new TextView(this);
        tv.setText(message);
        tv.setPadding(24, 12, 24, 12);
        tv.setTextSize(15f);
        tv.setBackgroundResource(isMe ? R.drawable.bubble_sent : R.drawable.bubble_received);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.gravity   = isMe ? Gravity.END : Gravity.START;
        lp.topMargin = 8;
        tv.setLayoutParams(lp);
        chatContainer.addView(tv);
    }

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
}
```

---

## Connection Flow

```
startChat()
    └─ POST /eapi/e_chat_ws_token.php  { user_id }
         └─ loadHistory()
         └─ connectWebSocket()
              └─ onOpen        → send { type:"auth", sender_type:"user", sender_id, token }
              └─ RECV connected
              └─ RECV auth_ok  → send { type:"chat_join", chat_id:"user_425" }
              └─ RECV chat_joined  → enable inputBox + startHeartbeat()
              └─ RECV chat         → displayMessage()
              └─ RECV pong         → ignore
              └─ RECV error        → log only, keep socket open
              └─ onFailure/onClosed → scheduleReconnect() → startChat()
```

---

## Rules (Do Not Break)

| Rule | Reason |
|---|---|
| Only `user_id` needed — no FCM token required | Server no longer validates FCM |
| Call `startChat()` on every reconnect | Gets a fresh socket token each time |
| Enable input ONLY after `chat_joined` | Never before — not after `auth_ok` |
| Never close socket on `error` message | Error is informational only |
| Heartbeat ping every 20s | Server closes idle connections after 30s |
| Use `chat_id` from API response | Format is `user_<id>` — never construct manually |

---

## Expected Logcat (filter tag `CHAT`)

```
RECV: {"type":"connected",...}
SENT: {"type":"auth","sender_type":"user","sender_id":425,"token":"abc..."}
RECV: {"type":"auth_ok",...}
SENT: {"type":"chat_join","chat_id":"user_425"}
RECV: {"type":"chat_joined","chat_id":"user_425",...}
← input box enabled here
SENT: {"type":"ping"}
RECV: {"type":"pong"}
```
