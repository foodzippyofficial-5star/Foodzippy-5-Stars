# WebSocket Connection — Debug Guide

## How to Read the Error (Status Bar)

After tapping "Something else?" in the chat screen, look at the **small text above the input box**.  
Format: `Retry N [reason]`

A **Toast popup** also appears for the first 3 failures with the exact error.

---

## Error Table

### FCM / Token Errors

| Status / Toast | Root Cause | Fix |
|---|---|---|
| `Retry N [no token from server]` | `get_token.php` returned empty `fcm_token` field | Check if `tbl_user.fcm_token` is populated for this user in DB |
| `Retry N [token fetch: Unable to resolve host]` | Phone has no internet when fetching token | Switch WiFi / mobile data |
| `Retry N [token fetch: timeout]` | Server too slow to respond | Check server load |

---

### WS-Token API Errors (`e_chat_ws_token.php`)

| Status / Toast | Root Cause | Fix |
|---|---|---|
| `Retry N [HTTP 401]` | FCM token in DB doesn't match | Re-login so `save_token.php` runs and updates `tbl_user.fcm_token` |
| `Retry N [HTTP 404]` | API file not found on server | Check URL: must be `https://zippy.truebasket.in/eapi/e_chat_ws_token.php` |
| `Retry N [HTTP 500]` | Server PHP error | Check server error log |
| `Retry N [auth failed]` | Server returned `Result: false` | Check request body has `user_id` (int) + `token` (string) |
| `Retry N [Invalid chat session data]` | Server response missing `chat_id`, `sender_id`, `sender_type`, or `socket_token` | Check `e_chat_ws_token.php` response format |
| `Retry N [API: Unable to resolve host]` | No internet during API call | Wait for network and retry |

---

### WebSocket Connection Errors

| Status / Toast | Root Cause | Fix |
|---|---|---|
| `Retry N [timeout]` | **TCP connected but server never sent HTTP 101** — nginx not upgrading the connection | See **Section A** below |
| `Retry N [WS: Unable to connect (tried all endpoints)]` | TCP connection to port 443 AND port 80 both failed | See **Section B** below |
| `Retry N [WS: Expected HTTP 101 but was '404']` | Server has no handler at `/chat-ws` | Use exact URL: `wss://zippy.truebasket.in/chat-ws` (no trailing slash) |
| `Retry N [WS: Expected HTTP 101 but was '403']` | Nginx rejected the upgrade (Origin mismatch or IP block) | Contact backend developer |
| `Retry N [WS: Expected HTTP 101 but was '301']` | Server redirecting HTTP → HTTPS | App must use `wss://` not `ws://` |
| `Retry N [WS: Invalid websocket session]` | `session.isValid()` returned false before even connecting | One of `chat_id`, `sender_id`, `sender_type`, `socket_token` is empty in server response — log raw response |
| `Retry N [WS closed 1006]` | Connection dropped abnormally — no heartbeat | Heartbeat is now implemented (ping every 20s); this should not happen |
| `Retry N [WS closed 4001]` | Server rejected auth token | `socket_token` from `e_chat_ws_token.php` is expired or invalid — refresh it |

---

## Section A — `Err: timeout` (Most Common Issue)

**What it means:**  
TCP connection to port 443 succeeded (the phone reached the server), but the server never sent back `HTTP 101 Switching Protocols` for the WebSocket upgrade within 30 seconds.

**Why it happens:**  
1. Nginx is not configured to proxy WebSocket connections at `/chat-ws`
2. Nginx requires a header your app is not sending
3. The backend WebSocket server (Python/Node) crashed but nginx is still accepting connections

**How to verify from server side:**
```bash
# On the server — check if the WS backend is running
netstat -tlnp | grep 8080   # or whatever port the WS backend uses

# Check nginx config for /chat-ws proxy
cat /etc/nginx/sites-enabled/default | grep -A 10 "chat-ws"
```

**Nginx must have this for WebSocket:**
```nginx
location /chat-ws {
    proxy_pass http://127.0.0.1:8080;   # your WS backend port
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_set_header Host $host;
    proxy_read_timeout 3600s;
}
```

---

## Section B — `WS: Unable to connect (tried all endpoints)`

**What it means:**  
TCP connection to BOTH `wss://` (port 443) AND `ws://` (port 80) failed immediately.

**How to verify on device:**
- Open `https://zippy.truebasket.in` in the phone's browser
- If it opens → port 443 is reachable, the issue is the WebSocket upgrade (see Section A)
- If it does NOT open → the phone cannot reach port 443 (carrier blocking, no internet)

---

## Quick Checklist

- [ ] `get_token.php?user_id=X` returns a non-empty `fcm_token`
- [ ] `e_chat_ws_token.php` returns `ResponseCode: 200` with `socket_token`, `chat_id`, `sender_id`, `sender_type`
- [ ] Opening `https://zippy.truebasket.in` in phone browser works
- [ ] Nginx has `proxy_http_version 1.1` + `Upgrade` + `Connection` headers for `/chat-ws`
- [ ] Backend WebSocket server process is running (not crashed)
- [ ] `wss://zippy.truebasket.in/chat-ws` works in WebSocket King **from the same phone's WiFi/data network** (not just from laptop)

---

## Test WebSocket From Phone (No Code Needed)

Install **WebSocket King** (Android) or open `https://websocketking.com` in Chrome on the phone.
Connect to: `wss://zippy.truebasket.in/chat-ws`

- If it connects → server is fine, issue is in app code
- If it also times out → server nginx config issue (Section A) or network issue

---

## Current App Flow (for reference)

```
1. GET /eapi/get_token.php?user_id={id}  → fcm_token
2. POST /eapi/e_chat_history.php          → load old messages
3. POST /eapi/e_chat_ws_token.php         → socket_token + chat_id
4. Connect wss://zippy.truebasket.in/chat-ws
   onOpen  → send { type:"auth", sender_type, sender_id, token:socket_token }
   auth_ok → send { type:"chat_join", chat_id }
   chat_joined → start heartbeat (ping every 20s), enable input box
5. Heartbeat: { type:"ping" } every 20 seconds
6. On disconnect: reconnect after 4 seconds (full flow from step 1)
```
