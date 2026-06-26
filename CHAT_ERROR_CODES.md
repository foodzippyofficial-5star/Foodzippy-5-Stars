# Chat Screen — Status Bar Error Reference

Status bar is shown below the chat scroll area.  
Format: **`Retry N [reason]`** — where N is the attempt number and reason is the exact failure.

---

## FCM Token Errors

| Status Text | Meaning | Fix |
|---|---|---|
| `Retry N [no FCM token]` | Firebase returned an empty token | Check Firebase setup; ensure `google-services.json` is correct |
| `Retry N [FCM token error]` | Firebase threw an exception fetching the token | Device may not have Play Services or internet at that moment |

---

## API Errors — `e_chat_ws_token.php`

These happen during the REST call that fetches the WebSocket session token.

| Status Text | Meaning | Fix |
|---|---|---|
| `Retry N [HTTP 401]` | Server rejected auth — FCM token in DB doesn't match app's token | FCM sync (`save_token.php`) is failing; check server logs |
| `Retry N [HTTP 404]` | API endpoint not found | Wrong `APPEND_URL` or the PHP file doesn't exist on server |
| `Retry N [HTTP 500]` | Server-side PHP crash | Check server error logs for `e_chat_ws_token.php` |
| `Retry N [Invalid FCM token]` | Server explicitly says the token is wrong | FCM token in `tbl_user.fcm_token` doesn't match; re-login or force sync |
| `Retry N [auth failed]` | Server returned `result: false` with no message | Check `e_chat_ws_token.php` response format matches `ChatAuthResponse.fromJson()` |
| `Retry N [Invalid chat session data]` | API returned success but session fields are missing | Server response missing `chat_id`, `sender_id`, `sender_type`, or `socket_token` |
| `Retry N [API: failed to connect to zippy.truebasket.in/...:443]` | TCP connection to HTTPS server failed during API call | Server down or device network blocking port 443 |
| `Retry N [API: Unable to resolve host 'zippy.truebasket.in']` | DNS failure during API call | Device has no internet; try switching WiFi/data |
| `Retry N [API: timeout]` | REST call took longer than 60 seconds | Server is overloaded or network is very slow |

---

## WebSocket Connection Errors

These happen after the API call succeeds and we try to open the WebSocket.

| Status Text | Meaning | Fix |
|---|---|---|
| `Retry N [WS: Unable to connect (tried all endpoints)]` | Both `wss://` (port 443) and `ws://` (port 80) failed | Server WebSocket port is closed or firewall blocking; check nginx |
| `Retry N [WS: failed to connect to zippy.truebasket.in/...:443]` | TCP refused/timeout on port 443 for WSS | Port 443 is closed for WebSocket on this device's network |
| `Retry N [WS: failed to connect to zippy.truebasket.in/...:80]` | TCP refused/timeout on port 80 for WS fallback | Neither port is reachable |
| `Retry N [WS: Expected HTTP 101 response but was '404 Not Found']` | Server doesn't have a WebSocket handler at `/chat-ws` | nginx proxy_pass for `/chat-ws` is misconfigured |
| `Retry N [WS: Expected HTTP 101 response but was '301 ...']` | Server is redirecting (HTTP → HTTPS) | Use `wss://` not `ws://`; server forces SSL redirect |
| `Retry N [WS: Expected HTTP 101 response but was '403 ...']` | Server rejected the upgrade (Origin header mismatch or IP block) | Check nginx `proxy_set_header Origin` config |
| `Retry N [WS: Invalid websocket session]` | `session.isValid()` returned false before connecting | One of `chat_id`, `sender_id`, `sender_type`, `socket_token` is empty in server response |
| `Retry N [WS: SSL handshake timed out]` | TLS negotiation failed | Server SSL cert issue or cipher suite mismatch on this Android version |

---

## Watchdog / Timeout

| Status Text | Meaning | Fix |
|---|---|---|
| `Retry N [timeout]` | WebSocket didn't reach `onOpen` within 20 seconds | Server is very slow to accept connections; check server load |

---

## Other

| Status Text | Meaning | Fix |
|---|---|---|
| `Retry N [send failed]` | `webSocket.send()` returned false | Socket disconnected mid-session; auto-reconnect will handle it |
| `Retry N [err: ...]` | Unexpected Java exception building the API request | Should not happen in normal use |
| `Missing user session. Please login again.` | `user_id` or FCM token is empty | User is not logged in; redirect to login |

---

## How to Read the Status

1. Open the chat screen
2. Tap **"Something else?"**
3. Watch the small status text at the bottom (above the input box)
4. After a few seconds it will show `Retry N [reason]`
5. The **reason in brackets** is the exact error — share it to diagnose the issue

---

## Most Common Root Causes

### wss:// not connecting despite server being up
- Device on **mobile data** while server was tested on **WiFi/laptop** — carrier may block port 443 to that IP
- Confirm by opening `https://zippy.truebasket.in` in the device browser; if it opens, port 443 works

### Auth keeps failing
- FCM token sync (`save_token.php`) is returning false — check server DB if `fcm_token` column is being updated
- User has multiple devices; old token is in DB

### Works on first install, fails after update
- FCM token rotated; sync API needs to succeed at least once before WS token is valid
