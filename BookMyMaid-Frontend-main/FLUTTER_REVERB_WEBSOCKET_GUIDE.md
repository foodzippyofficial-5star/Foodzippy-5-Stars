# Flutter ↔ Laravel Reverb (Pronto) WebSocket Integration Guide

This document is for the Flutter developer to connect the Flutter app to the Pronto backend real-time chat using **Laravel Reverb**.

## Backend facts (from this repo)

- **Reverb server**: `ws://<HOST>:8081` (your current local port)
- **Reverb app key**: `REVERB_APP_KEY` from backend `.env`
- **Private chat channel (Laravel name)**: `chat.{chatId}`
  - Because it is a **private** channel, Pusher/Reverb transport name becomes: `private-chat.{chatId}`
- **Event name**: `message.sent`
- **Auth endpoint (Laravel broadcasting)**: `POST /broadcasting/auth`
  - Must include `Authorization: Bearer <api_token>`

## 1) Required Flutter dependencies

Add in `pubspec.yaml`:

```yaml
dependencies:
  dio: ^5.3.0
  shared_preferences: ^2.2.0

  # Reverb uses the Pusher protocol
  pusher_channels_flutter: ^1.3.0
```

Run:

```bash
flutter pub get
```

## 2) Decide the correct IP/host for device testing

Important rule:

- If you run the app on a **real phone** or **Android emulator**, **do not use `localhost`**.
- Use your PC LAN IP (example: `192.168.1.50`).

Examples:

- **Backend API base**: `http://192.168.1.50:8000`
- **Reverb**: `ws://192.168.1.50:8081`

## 3) Backend must be running (developer machine)

Open 2 terminals in the Laravel project:

Terminal A (HTTP API):

```powershell
php artisan serve --host=0.0.0.0 --port=8000
```

Terminal B (Reverb WebSocket):

```powershell
php artisan reverb:start --host=0.0.0.0 --port=8081 --debug
```

Firewall: allow inbound TCP for **8000** and **8081** if using a phone on the same network.

## 4) Flutter config constants (example)

Create something like `lib/config/reverb_config.dart`:

```dart
class ReverbConfig {
  // Use your machine IP (NOT localhost) when testing on device.
  static const apiBase = 'http://192.168.1.50:8000';
  static const reverbHost = '192.168.1.50';
  static const reverbPort = 8081;

  // From backend .env: REVERB_APP_KEY
  static const reverbAppKey = 'wtavjyaix5afoalnp2bq';

  // Broadcasting auth endpoint on Laravel
  static const authEndpoint = '$apiBase/broadcasting/auth';
}
```

## 5) Get the user token (required for private channels)

Your app must login normally (existing API) and store:

- `api_token` (Bearer token)

In this repo, private channels are authorized in `routes/channels.php`, so without a valid token the subscription will fail.

## 6) Connect to Reverb + subscribe to a chat channel

Create `lib/services/reverb_service.dart` (example):

```dart
import 'dart:convert';
import 'package:pusher_channels_flutter/pusher_channels_flutter.dart';

import '../config/reverb_config.dart';

class ReverbService {
  final PusherChannelsFlutter _pusher = PusherChannelsFlutter.getInstance();

  bool _initialized = false;

  Future<void> init({required String bearerToken}) async {
    if (_initialized) return;

    await _pusher.init(
      apiKey: ReverbConfig.reverbAppKey,
      cluster: 'mt1', // any value is fine for self-hosted; keep consistent
      host: ReverbConfig.reverbHost,
      port: ReverbConfig.reverbPort,
      scheme: 'ws',
      // Enable logs while integrating
      logToConsole: true,

      // Laravel broadcasting auth
      authEndpoint: ReverbConfig.authEndpoint,
      headers: {
        'Authorization': 'Bearer $bearerToken',
        'Accept': 'application/json',
      },
    );

    await _pusher.connect();
    _initialized = true;
  }

  /// Subscribe to: private-chat.{chatId} and listen to event: message.sent
  Future<void> subscribeToChat({
    required int chatId,
    required void Function(Map<String, dynamic> data) onMessage,
  }) async {
    final channelName = 'private-chat.$chatId';

    await _pusher.subscribe(
      channelName: channelName,
      onEvent: (event) {
        // event.eventName should be "message.sent"
        if (event.eventName == 'message.sent') {
          final data = jsonDecode(event.data ?? '{}');
          if (data is Map<String, dynamic>) {
            onMessage(data);
          }
        }
      },
    );
  }

  Future<void> unsubscribeFromChat(int chatId) async {
    await _pusher.unsubscribe(channelName: 'private-chat.$chatId');
  }

  Future<void> disconnect() async {
    await _pusher.disconnect();
    _initialized = false;
  }
}
```

## 7) How to test end-to-end (Flutter + Backend)

### A) Confirm backend is broadcasting

1. Ensure `php artisan reverb:start --debug` is running.
2. Ensure the backend test page works:
   - Open `http://127.0.0.1:8000/websocket-test`
   - Set Port = `8081`
   - Connect + Send test event

### B) Test Flutter receives `message.sent` in a real chat

1. In Flutter, login and get `api_token`.
2. Call backend API to create/get a chat:
   - `POST /api/chats/create-or-get`
3. Take returned `chatId`.
4. Call `ReverbService.init(bearerToken: api_token)`.
5. Subscribe to `private-chat.{chatId}`.
6. From another client (Postman / another phone / partner login), send a message:
   - `POST /api/chats/{chatId}/messages`
7. Flutter should receive `message.sent` and the payload includes:
   - `id`, `chat_id`, `sender_id`, `sender_type`, `sender_name`, `message`, `message_type`, `file_url`, `created_at`

## 8) Common issues (fast fixes)

- **Works in browser test page but Flutter doesn’t connect**
  - Device cannot reach `localhost`. Use PC IP (example `192.168.x.x`) for both API and Reverb host.
  - Allow firewall inbound on ports **8000** and **8081**.

- **Subscribe fails / 401 / 403**
  - Missing/invalid `Authorization: Bearer <api_token>` on `/broadcasting/auth`.
  - Ensure the user has access to that chat (channel authorization in `routes/channels.php`).

- **Connected + subscribed but no events**
  - Ensure you’re listening to the correct **event name**: `message.sent`
  - Ensure the channel is correct: `private-chat.{chatId}`
  - Ensure backend is broadcasting on `PrivateChannel('chat.{chatId}')` (this repo does).

## 9) Channel + event mapping (important)

- Backend channel definition: `chat.{chatId}` (Laravel)
- Transport channel name: `private-chat.{chatId}` (what Flutter subscribes to)
- Event name: `message.sent`

