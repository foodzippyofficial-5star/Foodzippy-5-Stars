# Chat Integration — Android Troubleshooting Guide

> **App platform:** Android (Java)  
> **Live Server:** `https://zippy.truebasket.in`  
> **WebSocket URL:** `wss://zippy.truebasket.in/chat-ws`

---

## How to Read the Error

1. Open the chat screen in the app
2. Tap **"Something else?"**
3. Look at the **small status text** at the bottom (above the input box)
4. It shows: `Retry N [reason]`
5. Find your **reason** in the tables below and follow the fix steps

---

## Step 1 — Most Important: FCM Token Must Be Saved First

> **This is the root cause of most errors. Do this before anything else.**

The chat authentication works by comparing the Firebase FCM token stored in your app
against the one saved in the server database (`tbl_user.fcm_token`).
If they don't match → **every chat request returns 401 and fails.**

### Where to call `save_token.php`

You must call this API in **two places**:

---

#### Place 1 — After successful login

```java
// After login API returns success, get Firebase token and save it
FirebaseMessaging.getInstance().getToken()
    .addOnSuccessListener(token -> {
        if (token != null && !token.isEmpty()) {
            saveFcmTokenToServer(userId, token);
        }
    })
    .addOnFailureListener(e -> {
        Log.e("FCM", "Failed to get token: " + e.getMessage());
    });
```

---

#### Place 2 — In `onNewToken()` inside `MyFirebaseMessagingService.java`

Firebase rotates tokens automatically. If you only save once at login,
the token will go out of sync and chat will stop working after some time.

```java
public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);

        // Get saved user_id (only sync if user is logged in)
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        int userId = prefs.getInt("user_id", 0);

        if (userId > 0 && token != null && !token.isEmpty()) {
            saveFcmTokenToServer(userId, token);
        }
    }
}
```

---

#### `saveFcmTokenToServer()` — implementation

```java
private void saveFcmTokenToServer(int userId, String token) {
    String url = "https://zippy.truebasket.in/eapi/save_token.php";

    JSONObject body = new JSONObject();
    try {
        body.put("user_id", userId);
        body.put("token", token);
    } catch (JSONException e) { e.printStackTrace(); return; }

    RequestBody rb = RequestBody.create(
        body.toString(), MediaType.parse("application/json"));

    new OkHttpClient().newCall(
        new Request.Builder().url(url).post(rb).build())
        .enqueue(new Callback() {
            @Override public void onFailure(Call c, IOException e) {
                Log.e("FCM", "save_token failed: " + e.getMessage());
            }
            @Override public void onResponse(Call c, Response r) throws IOException {
                Log.d("FCM", "save_token response: " + r.body().string());
            }
        });
}
```

---

#### Expected server response

```json
{ "ResponseCode": "200", "Result": "true", "ResponseMsg": "Token saved successfully" }
```

If you see `ResponseCode: 404` → `user_id` is wrong or user doesn't exist in DB.  
If you see `ResponseCode: 500` → database error on server side.

---

## Step 2 — Verify Login Flow Saves user_id

The chat needs `user_id` from SharedPreferences. Make sure login saves it:

```java
// After login API success — save these two values
SharedPreferences.Editor editor = getSharedPreferences("user_prefs", MODE_PRIVATE).edit();
editor.putInt("user_id", userId);          // integer user ID from server
editor.putString("fcm_token", fcmToken);  // current Firebase token
editor.apply();
```

---

## Step 3 — Correct API URLs

Use these exact URLs (do not change):

```java
// Token API
private static final String WS_TOKEN_URL = "https://zippy.truebasket.in/eapi/e_chat_ws_token.php";

// Chat history API
private static final String HISTORY_URL = "https://zippy.truebasket.in/eapi/e_chat_history.php";

// WebSocket URL — must be wss:// not ws://
private static final String WS_URL = "wss://zippy.truebasket.in/chat-ws";

// FCM token save API
private static final String SAVE_TOKEN_URL = "https://zippy.truebasket.in/eapi/save_token.php";
```

---

## Step 4 — Error Reference & Fixes

### FCM Token Errors

| Status shown | Meaning | Fix |
|---|---|---|
| `Retry N [no FCM token]` | Firebase returned empty token | Check `google-services.json` is correct; ensure device has internet |
| `Retry N [FCM token error]` | Firebase threw exception | Device may not have Play Services; test on real device not emulator |

---

### API Errors (e_chat_ws_token.php)

| Status shown | Meaning | Fix |
|---|---|---|
| `Retry N [HTTP 401]` | FCM token in DB doesn't match app token | Follow **Step 1** — save token after login AND in `onNewToken()` |
| `Retry N [Invalid FCM token]` | Server explicitly rejects the token | Call `save_token.php` again and verify DB is updated |
| `Retry N [HTTP 404]` | API endpoint not found | Check `WS_TOKEN_URL` — must end with `/eapi/e_chat_ws_token.php` |
| `Retry N [HTTP 500]` | PHP crash on server | Contact backend developer |
| `Retry N [auth failed]` | Server returned `Result: false` | Check your request body has both `user_id` (int) and `token` (string) |
| `Retry N [Invalid chat session data]` | Server response missing fields | Contact backend developer — server response format issue |
| `Retry N [API: failed to connect...]` | Cannot reach server on port 443 | Test by opening `https://zippy.truebasket.in` in device browser |
| `Retry N [API: Unable to resolve host]` | DNS failure — no internet | Switch WiFi/mobile data and retry |
| `Retry N [API: timeout]` | Request took over 60 seconds | Server overloaded or very slow network |

---

### WebSocket Errors

| Status shown | Meaning | Fix |
|---|---|---|
| `Retry N [WS: Unable to connect (tried all endpoints)]` | Both wss:// and ws:// failed | Make sure `WS_URL = "wss://zippy.truebasket.in/chat-ws"` exactly |
| `Retry N [WS: Expected HTTP 101 but was '404 Not Found']` | Server has no handler at `/chat-ws` | Use exact URL: `wss://zippy.truebasket.in/chat-ws` (not `/ws` or `/websocket`) |
| `Retry N [WS: Expected HTTP 101 but was '301']` | Server redirecting HTTP → HTTPS | Change `ws://` to `wss://` in your WS_URL |
| `Retry N [WS: Expected HTTP 101 but was '403']` | Server blocked the upgrade | Contact backend developer |
| `Retry N [WS: Invalid websocket session]` | `session.isValid()` is false | One of `chat_id`, `sender_id`, `sender_type`, `socket_token` is empty in server response — log the full token API response |
| `Retry N [WS: SSL handshake timed out]` | TLS negotiation failed | Try on different device or Android version; may be cipher suite issue |
| `Retry N [timeout]` | `onOpen` didn't fire within 20 seconds | Server is slow or network unstable |

---

### Other Errors

| Status shown | Meaning | Fix |
|---|---|---|
| `Retry N [send failed]` | `webSocket.send()` returned false | Socket dropped mid-session — auto-reconnect will handle it |
| `Missing user session. Please login again.` | `user_id` or FCM token is empty in SharedPreferences | User is not logged in — redirect to login screen |

---

## Step 5 — Correct Connection Sequence

The app must follow this exact order every time the chat screen opens:

```
1. Read user_id from SharedPreferences
   → If empty: redirect to login

2. Get Firebase token from FirebaseMessaging.getInstance().getToken()
   → If empty: show error, retry

3. POST https://zippy.truebasket.in/eapi/save_token.php
   { user_id, token }
   → Wait for 200 OK (ensures token is in sync before chat starts)

4. POST https://zippy.truebasket.in/eapi/e_chat_ws_token.php
   { user_id, token }
   → On success: get socket_token + chat_id

5. POST https://zippy.truebasket.in/eapi/e_chat_history.php
   { user_id, token, limit: 100 }
   → Load old messages into chat UI

6. Connect WebSocket: wss://zippy.truebasket.in/chat-ws
   → onOpen:       send { type: "auth", sender_type: "user", sender_id, token: socket_token }
   → auth_ok:      send { type: "chat_join", chat_id }
   → chat_joined:  start heartbeat (ping every 20s), enable input box
   → chat message: append bubble in UI

7. Heartbeat — send every 20 seconds to keep connection alive:
   { type: "ping" }

8. On disconnect (onFailure / onClosed with code ≠ 1000):
   Wait 3 seconds → go back to Step 4
```

---

## Step 6 — Heartbeat (Required)

The server proxy closes idle connections after ~30 seconds.
You **must** send a ping every 20 seconds or the connection will drop.

```java
private static final int HEARTBEAT_INTERVAL_MS = 20000;
private final Handler mainHandler = new Handler(Looper.getMainLooper());
private Runnable heartbeatRunnable;

private void startHeartbeat() {
    heartbeatRunnable = new Runnable() {
        @Override public void run() {
            if (webSocket != null) {
                try {
                    JSONObject ping = new JSONObject();
                    ping.put("type", "ping");
                    webSocket.send(ping.toString());
                } catch (JSONException e) { e.printStackTrace(); }
                mainHandler.postDelayed(this, HEARTBEAT_INTERVAL_MS);
            }
        }
    };
    mainHandler.postDelayed(heartbeatRunnable, HEARTBEAT_INTERVAL_MS);
}

private void stopHeartbeat() {
    if (heartbeatRunnable != null) {
        mainHandler.removeCallbacks(heartbeatRunnable);
        heartbeatRunnable = null;
    }
}
```

Start heartbeat when `chat_joined` is received. Stop it in `onDestroy()`.

---

## Step 7 — Auto-Reconnect (Required)

```java
@Override
public void onFailure(WebSocket ws, Throwable t, Response response) {
    stopHeartbeat();
    if (!intentionalClose) {
        mainHandler.postDelayed(() -> getWsTokenAndConnect(), 3000);
    }
}

@Override
public void onClosed(WebSocket ws, int code, String reason) {
    stopHeartbeat();
    if (!intentionalClose && code != 1000) {
        mainHandler.postDelayed(() -> getWsTokenAndConnect(), 3000);
    }
}
```

---

## Quick Checklist Before Testing

- [ ] `google-services.json` is in the `app/` folder
- [ ] Firebase is initialized in `Application` class or `MainActivity`
- [ ] `save_token.php` is called after login
- [ ] `save_token.php` is called inside `onNewToken()` in `FirebaseMessagingService`
- [ ] `WS_URL = "wss://zippy.truebasket.in/chat-ws"` (exact, no trailing slash)
- [ ] `user_id` and `fcm_token` are saved in `SharedPreferences` after login
- [ ] Heartbeat ping is sent every 20 seconds
- [ ] Auto-reconnect is implemented in `onFailure` and `onClosed`
- [ ] `intentionalClose = true` is set before calling `webSocket.close()` in `onDestroy()`

---

## Test on Real Device

> Always test on a **real Android device**, not an emulator.  
> Firebase FCM does not work reliably on Android emulators.  
> Use a device with an active internet connection (mobile data or WiFi).

---

## Contact Backend Developer If

- `HTTP 500` on any API → server-side error
- `WS: Expected HTTP 101 but was '403'` → server configuration issue
- `WS: Expected HTTP 101 but was '404'` → wrong WebSocket path on server
- Token saves successfully but `e_chat_ws_token.php` still returns 401
