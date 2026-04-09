# WebSocket Integration Guide — Delivery Boy App & User App

## Overview
This document describes how to integrate the Ratchet WebSocket server (default `ws://<HOST>:8081`) into the Delivery Boy (rider) mobile app and the Customer (user) app. The server groups clients into rooms by `order_id`. Riders publish location updates to their order room; users subscribed to that order receive location broadcasts.

---

## JSON contract
- Join room (client → server)

```json
{"type":"join","order_id":"<order_id>","client_id":"<client-id>"}
```

- Location update (rider → server)

```json
{"type":"location_update","order_id":"<order_id>","lat":<float>,"lng":<float>}
```

- Server broadcast (server → clients in same room)

```json
{"type":"location_update","status":"ok","order_id":"<order_id>","client_id":"<client-id>","lat":<float>,"lng":<float>,"timestamp":"ISO8601"}
```

- Server informational/error messages:

```json
{"type":"connected"|"joined"|"error", ...}
```

---

## 1) Prerequisites (both apps)
- WebSocket client library (Android Java: OkHttp WebSocket recommended).
- Use `wss://` + valid TLS certs in production.
- Stable server URL (host + port).
- Optionally use auth token in `join` payload; server-side validation recommended for production.

---

## 2) Delivery Boy App (rider)
**Responsibilities:** connect, join order room, send location updates, handle reconnection.

**Integration steps:**
1. Open WebSocket to `ws://HOST:8081`.
2. On `onOpen`, send join:
   ```json
   {"type":"join","order_id":"123","client_id":"rider-55"}
   ```
3. When location available and rider active for that order, send throttled updates:
   ```json
   {"type":"location_update","order_id":"123","lat":12.3456,"lng":78.9012}
   ```
4. Handle `joined` response; if `error`, retry join with backoff.
5. On disconnect, reconnect with capped exponential backoff and re-join.
6. When order finished, close socket or join another room.

**Best practices:**
- Foreground service for background location sending on Android.
- Request `ACCESS_FINE_LOCATION` at runtime.
- Throttle updates (1–5s) and/or send only when moved >10m.
- Use fused location provider; add client_id (rider id) to join.

---

## 3) Customer (User) App
**Responsibilities:** connect and join same order room; receive and display location broadcasts.

**Integration steps:**
1. When tracking screen opens, open WebSocket and send join:
   ```json
   {"type":"join","order_id":"123","client_id":"user-419"}
   ```
2. On receiving `location_update`, update map on main thread.
3. On disconnect, attempt reconnect and re-join.

**Best practices:**
- Throttle UI updates (5–10 fps). Use interpolation for smooth marker movement.
- Display last-seen timestamp if updates stop.

---

## 4) Connection lifecycle & reconnection
- Connect on screen open / service start; close on destroy unless background sending required.
- Reconnect policy: exponential backoff with jitter (1s,2s,4s,8s,... max 30s). Reset after success.
- Use `pingInterval` (OkHttp) to detect stale connections; reconnect on failure.
- On reconnect, re-send `join` for current order.

---

## 5) Security & authentication
- Use `wss://` for production.
- Recommended: include short-lived auth token in join payload (e.g., `"token":"<JWT>"`) and validate server-side.
- Alternative: pass token in `Sec-WebSocket-Protocol` or query string.

---

## 6) Error handling & UX
- Show connection/permission errors (e.g., "Waiting for rider...", "Connection lost").
- If server returns `error` (e.g., must join before sending), auto re-join and show retry UI if persistent.

---

## 7) Throttling & cost control
- Use time-based throttle (1–5s) and distance threshold (e.g., >10m).
- Minimize message size; include only necessary fields (order_id, lat, lng, optional heading).

---

## 8) Testing checklist
- Start websocket server: `cd ws-server` → `php server.php`.
- Use two test clients (rider + user) to:
  - Connect and join same order room.
  - Send `location_update` from rider and verify both user clients receive broadcasts.
- Test reconnection: kill server, restart, ensure clients reconnect and re-join.
- Verify multi-client broadcast, permission denial handling, and background behavior.

---

## 9) Minimal Android implementation notes (rider)
- Gradle dependency: `implementation 'com.squareup.okhttp3:okhttp:4.11.0'`.
- Create `OrderSocketManager` class with methods: `connect()`, `disconnect()`, `joinRoom(orderId, clientId)`, `sendLocation(lat,lng)`, `setListener(callback)`.
- Use `OkHttpClient` with `pingInterval` and `WebSocketListener` to handle events.
- Use `FusedLocationProviderClient` to obtain locations and call `sendLocation`.

---

## 10) Minimal Android implementation notes (user)
- Same `OrderSocketManager` but only `connect` + `join` + event listener for `location_update`.
- Update map marker on UI thread and smooth movement.

---

## 11) Example sequence
1. Rider connects → server responds `connected`.
2. Rider sends join for order 123 → server responds `joined`.
3. User connects and joins order 123 → server responds `joined`.
4. Rider sends `location_update` → server broadcasts to room 123; user app updates map.

---

_Last updated: 2026-03-25_
