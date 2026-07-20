Foodzippy Order Tracking WebSocket (Ratchet)

Now also supports realtime Support Chat messages.

Start server:
1) cd ws-server
2) php server.php

Optional environment variables:
- WS_HOST (default: 0.0.0.0)
- WS_PORT (default: 8081)

Message format (JSON):
1) Join room
{
  "type": "join",
  "order_id": "123",
  "client_id": "user-10"
}

2) Send rider location update
{
  "type": "location_update",
  "order_id": "123",
  "lat": 23.0225,
  "lng": 72.5714
}

Server behavior:
- Tracks client connect/disconnect.
- Each client can join one active order room at a time.
- location_update is broadcast only to clients joined in the same order_id room.

Support Chat flow (JSON):
1) Authenticate socket
{
  "type": "auth",
  "sender_type": "user|vendor|delivery|admin",
  "sender_id": "123",
  "token": "short_lived_socket_token"
}

2) Join support chat room
{
  "type": "chat_join",
  "chat_id": "user_123"
}

3) Send chat message
{
  "type": "chat",
  "chat_id": "user_123",
  "sender_id": "123",
  "sender_type": "user",
  "message": "Hello",
  "timestamp": "2026-04-15 10:30:00"
}

Chat behavior:
- Messages are persisted to MySQL `chat_messages` table.
- Messages are broadcast in realtime to all connections in that chat room.
- If chat receiver is offline, server attempts FCM push using existing project helpers.
