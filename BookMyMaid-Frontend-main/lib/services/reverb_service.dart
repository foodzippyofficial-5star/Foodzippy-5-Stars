import 'dart:convert';
import 'package:pusher_channels_flutter/pusher_channels_flutter.dart';
import 'package:http/http.dart' as http;
import '../config/reverb_config.dart';

class ReverbService {
  ReverbService._();

  static final ReverbService instance = ReverbService._();

  final PusherChannelsFlutter _pusher = PusherChannelsFlutter.getInstance();
  bool _initialized = false;
  String? _currentToken;

  bool get isConnected => _pusher.connectionState == 'CONNECTED';

  Future<void> init({
    required String bearerToken,
    void Function(bool isConnected)? onConnectionChanged,
  }) async {
    final trimmedToken = bearerToken.trim();
    if (trimmedToken.isEmpty) return;

    if (_initialized && _currentToken == trimmedToken) {
      onConnectionChanged?.call(isConnected);
      return;
    }

    if (_initialized && _currentToken != trimmedToken) {
      await disconnect();
    }

    _currentToken = trimmedToken;

    await _pusher.init(
      apiKey: ReverbConfig.reverbAppKey,
      cluster: ReverbConfig.reverbCluster,
      useTLS: ReverbConfig.useTLS,
      logToConsole: false,
      onConnectionStateChange: (current, previous) {
        onConnectionChanged?.call(current == 'CONNECTED');
      },
      onError: (message, code, error) {
        onConnectionChanged?.call(false);
      },
      onAuthorizer: (channelName, socketId, options) async {
        final uri = Uri.parse(ReverbConfig.authEndpoint);
        final headers = <String, String>{
          'Authorization': 'Bearer $trimmedToken',
          'Accept': 'application/json',
          'Content-Type': 'application/x-www-form-urlencoded',
        };
        if (ReverbConfig.apiHostHeader.trim().isNotEmpty) {
          headers['Host'] = ReverbConfig.apiHostHeader.trim();
        }

        final response = await http.post(
          uri,
          headers: headers,
          body: {
            'socket_id': socketId,
            'channel_name': channelName,
          },
        );

        if (response.statusCode < 200 || response.statusCode >= 300) {
          return <String, dynamic>{};
        }

        final decoded = jsonDecode(response.body);
        return decoded is Map<String, dynamic>
            ? decoded
            : <String, dynamic>{};
      },
    );

    await _pusher.connect();
    _initialized = true;
  }

  Future<void> subscribeToChat({
    required int chatId,
    required void Function(Map<String, dynamic> data) onMessage,
  }) async {
    final channelName = 'private-chat.$chatId';

    await _pusher.subscribe(
      channelName: channelName,
      onEvent: (event) {
        if (event.eventName == 'message.sent') {
          final raw = event.data ?? '{}';
          try {
            final decoded = jsonDecode(raw);
            if (decoded is Map<String, dynamic>) {
              onMessage(decoded);
            }
          } catch (_) {
            // Ignore invalid payloads.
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
    _currentToken = null;
  }
}
