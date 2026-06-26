# Backend Issues — WebSocket Chat Server

> **For the backend developer.**  
> These are server-side problems observed from the Android app logs and behavior.  
> The Android app is fully fixed. The issues below need to be fixed on the server.

---

## Issue 1 — `chat_joined` Event Not Sent (CRITICAL)

**Symptom in app:**  
Status shows `"Connected ✓"` permanently. Input box stays disabled. User cannot type.

**What should happen (per your own guide):**
```
→ App sends:   { type: "chat_join", chat_id: "..." }
← Server must: { type: "chat_joined" }   ← THIS IS MISSING
```

**What is actually happening:**  
Server processes the join silently — messages flow correctly, but the `chat_joined` confirmation event is never sent back. The app is waiting for this event to enable the input box.

**Fix on server:**  
After processing `chat_join`, send this back to the client:
```json
{ "type": "chat_joined", "chat_id": "..." }
```

---

## Issue 2 — `chat_joined` Not Re-Sent After Reconnect

**Symptom in app:**  
After the first session, if the WebSocket reconnects (network drop, background/foreground), `chat_joined` is not sent again by server. The app re-sends `chat_join` on every reconnect, but the server doesn't respond with `chat_joined`.

**Fix on server:**  
Every time a valid `chat_join` is received — including reconnects — respond with `chat_joined`. Do not skip it for already-known sessions.

---

## Issue 3 — `auth_ok` Timing (Observed, Low Priority)

**Symptom:**  
Occasionally the status jumps from `"Connected ✓"` directly to showing messages without going through `"Authenticated ✓"` → `"Support online ✓"`. This suggests `auth_ok` and `chat_joined` are sometimes combined or skipped.

**Expected sequence server must send:**
```
1. Client connects WebSocket
2. Client sends: { type: "auth", sender_type: "user", sender_id: <id>, token: <socket_token> }
3. Server sends: { type: "auth_ok" }
4. Client sends: { type: "chat_join", chat_id: "<id>" }
5. Server sends: { type: "chat_joined" }   ← must always happen
6. Chat messages flow bidirectionally
7. Client sends ping every 20s: { type: "ping" }
8. Server sends: { type: "pong" }
```

---

## Issue 4 — Socket Token Expiry vs FCM Token Mismatch

**Symptom in app:**  
`Retry N [HTTP 401]` — socket token request rejected.

**Root cause options:**
- `tbl_user.fcm_token` in DB is stale (doesn't match what app currently has)
- App calls `save_token.php` on every connect attempt, so if this is returning 401 or silently failing, the DB never gets updated

**Fix on server:**  
Verify `save_token.php` is correctly updating `tbl_user.fcm_token` for the given `user_id`. Add a response log or check DB after the app calls it.

---

## Quick Verification Checklist (Run on Server)

```bash
# 1. Is the WebSocket backend process running?
netstat -tlnp | grep 8080   # replace 8080 with your WS port

# 2. Check nginx is proxying WebSocket correctly
cat /etc/nginx/sites-enabled/default | grep -A 10 "chat-ws"

# 3. Test the full flow manually using wscat
npm install -g wscat
wscat -c wss://zippy.truebasket.in/chat-ws
# Then send:
{"type":"auth","sender_type":"user","sender_id":"432","token":"<socket_token>"}
# You should receive: {"type":"auth_ok"}
# Then send:
{"type":"chat_join","chat_id":"<chat_id>"}
# You MUST receive: {"type":"chat_joined"}   ← verify this comes back
```

---

## Summary Table

| Issue | Severity | Fix Location |
|---|---|---|
| `chat_joined` not sent after `chat_join` | **Critical** | WebSocket server handler |
| `chat_joined` not re-sent on reconnect | **High** | WebSocket server handler |
| `auth_ok` sequence inconsistent | Medium | WebSocket server handler |
| `save_token.php` FCM mismatch | Medium | `save_token.php` + DB check |
