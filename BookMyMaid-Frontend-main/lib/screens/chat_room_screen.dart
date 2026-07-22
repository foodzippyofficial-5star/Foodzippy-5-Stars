import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/services/reverb_service.dart';

class ChatRoomScreen extends StatefulWidget {
  final int jobId;
  /// For USER side: pass the partner's id.
  final int? partnerId;
  /// For PARTNER side: pass the customer's user id.
  final int? userId;
  final bool isPartner;
  final String title;
  final String? subtitle;
  final String? avatarUrl;

  const ChatRoomScreen({
    super.key,
    required this.jobId,
    this.partnerId,
    this.userId,
    required this.isPartner,
    required this.title,
    this.subtitle,
    this.avatarUrl,
  });

  @override
  State<ChatRoomScreen> createState() => _ChatRoomScreenState();
}

class _ChatRoomScreenState extends State<ChatRoomScreen> {
  static const Color _primaryColor = Color(0xFF7D42F1);
  static const Color _bgColor = Color(0xFFF7F5FB);

  final TextEditingController _controller = TextEditingController();
  final ScrollController _scrollController = ScrollController();

  final List<_ChatBubble> _messages = [];
  final Set<int> _messageIds = {};
  String? _token;
  int? _chatId;
  bool _isLoading = true;
  bool _isSending = false;
  bool _isConnected = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _initChat();
  }

  @override
  void dispose() {
    _controller.dispose();
    _scrollController.dispose();
    if (_chatId != null) {
      ReverbService.instance.unsubscribeFromChat(_chatId!);
    }
    super.dispose();
  }

  Future<void> _initChat() async {
    setState(() {
      _isLoading = true;
      _error = null;
    });

    _messages.clear();
    _messageIds.clear();

    final token = widget.isPartner
        ? await AuthStorage.getPartnerToken()
        : await AuthStorage.getUserToken();

    if (token == null || token.trim().isEmpty) {
      setState(() {
        _error = 'Missing auth token. Please log in again.';
        _isLoading = false;
      });
      return;
    }

    _token = token;

    // Build payload based on who is calling:
    // Partner → backend reads partner from token, needs customer user_id in body
    // User    → backend reads user from token, needs partner_id in body
    final Map<String, dynamic> payload;
    if (widget.isPartner) {
      final uid = widget.userId;
      if (uid == null || uid <= 0) {
        setState(() {
          _error = 'Customer id not available. Please try again.';
          _isLoading = false;
        });
        return;
      }
      payload = {'type': 'user_partner', 'user_id': uid, 'job_id': widget.jobId};
    } else {
      final pid = widget.partnerId;
      if (pid == null || pid <= 0) {
        setState(() {
          _error = 'Partner id not available. Please try again.';
          _isLoading = false;
        });
        return;
      }
      payload = {'type': 'user_partner', 'partner_id': pid, 'job_id': widget.jobId};
    }

    final response = await AuthApi.createOrGetChat(
      token: token,
      payload: payload,
      isPartner: widget.isPartner,
    );

    final parsedChatId = _extractChatId(response);

    if (parsedChatId == null || parsedChatId <= 0) {
      final msg = _extractErrorMessage(response) ?? 'Unable to open chat. Please try again.';
      setState(() {
        _error = msg;
        _isLoading = false;
      });
      return;
    }

    _chatId = parsedChatId;

    await ReverbService.instance.init(
      bearerToken: token,
      onConnectionChanged: (connected) {
        if (!mounted) return;
        setState(() => _isConnected = connected);
      },
    );
    await ReverbService.instance.subscribeToChat(
      chatId: parsedChatId,
      onMessage: _handleIncomingMessage,
    );

    await _loadHistory();

    if (!mounted) return;
    setState(() {
      _isConnected = ReverbService.instance.isConnected;
      _isLoading = false;
    });
  }

  Future<void> _loadHistory() async {
    if (_token == null || _chatId == null) return;

    final response = await AuthApi.getChatMessages(
      token: _token!,
      chatId: _chatId!,
      isPartner: widget.isPartner,
    );

    final rawMessages = _extractMessages(response);
    if (rawMessages.isEmpty) return;

    final history = <_ChatBubble>[];
    for (final raw in rawMessages) {
      final bubble = _buildBubbleFromPayload(raw);
      if (bubble != null) history.add(bubble);
    }

    if (!mounted || history.isEmpty) return;

    setState(() {
      if (_messages.isEmpty) {
        _messages.addAll(history);
      } else {
        _messages.insertAll(0, history);
      }
    });
    _scrollToBottom();
  }

  List<Map<String, dynamic>> _extractMessages(Map<String, dynamic> response) {
    final data = response['data'];
    if (data is Map<String, dynamic>) {
      final messages = data['messages'];
      if (messages is List) {
        return messages.whereType<Map>().map((m) => Map<String, dynamic>.from(m)).toList();
      }
    }
    final direct = response['messages'];
    if (direct is List) {
      return direct.whereType<Map>().map((m) => Map<String, dynamic>.from(m)).toList();
    }
    return [];
  }

  _ChatBubble? _buildBubbleFromPayload(Map<String, dynamic> data) {
    final text = _resolveMessageText(data);
    if (text.isEmpty) return null;

    final id = _parseId(data['id'] ?? data['message_id']);
    if (id != null && _messageIds.contains(id)) return null;

    final senderType = data['sender_type']?.toString().toLowerCase() ?? '';
    final isMe = widget.isPartner ? senderType == 'partner' : senderType == 'user';
    final createdAt = _parseDateTime(data['created_at'] ?? data['createdAt']);
    final time = _formatTime(createdAt ?? DateTime.now());
    final isRead = data['is_read'] == true;
    final status = isMe
        ? (isRead ? _MessageStatus.read : _MessageStatus.delivered)
        : _MessageStatus.read;

    final bubble = _ChatBubble(id: id, text: text, isMe: isMe, time: time, status: status);
    if (id != null) _messageIds.add(id);
    return bubble;
  }

  String _resolveMessageText(Map<String, dynamic> data) {
    final text = data['message']?.toString().trim() ?? '';
    if (text.isNotEmpty) return text;
    if (data['message_type']?.toString().toLowerCase() == 'image') return 'Image';
    return '';
  }

  Map<String, dynamic>? _extractMessagePayload(Map<String, dynamic> response) {
    final data = response['data'];
    if (data is Map<String, dynamic>) {
      final nested = data['message'];
      if (nested is Map<String, dynamic>) return Map<String, dynamic>.from(nested);
      return Map<String, dynamic>.from(data);
    }
    final direct = response['message'];
    if (direct is Map<String, dynamic>) return Map<String, dynamic>.from(direct);
    return null;
  }

  int? _extractChatId(Map<String, dynamic> response) {
    final direct = _parseId(response['chat_id'] ?? response['chatId'] ?? response['id']);
    if (direct != null && direct > 0) return direct;

    final chat = response['chat'];
    if (chat is Map<String, dynamic>) {
      final nested = _parseId(chat['id'] ?? chat['chat_id']);
      if (nested != null && nested > 0) return nested;
    }

    final data = response['data'];
    if (data is Map<String, dynamic>) {
      final dataId = _parseId(data['chat_id'] ?? data['chatId'] ?? data['id']);
      if (dataId != null && dataId > 0) return dataId;

      final dataChat = data['chat'];
      if (dataChat is Map<String, dynamic>) {
        final dcId = _parseId(dataChat['id'] ?? dataChat['chat_id']);
        if (dcId != null && dcId > 0) return dcId;
      }
    }

    return null;
  }

  String? _extractErrorMessage(Map<String, dynamic> response) {
    final message = response['message'] ?? response['error'] ?? response['msg'];
    if (message is String && message.trim().isNotEmpty) return message.trim();

    final errors = response['errors'];
    if (errors is Map<String, dynamic>) {
      for (final value in errors.values) {
        if (value is String && value.trim().isNotEmpty) return value.trim();
        if (value is List && value.isNotEmpty) {
          final first = value.first.toString().trim();
          if (first.isNotEmpty) return first;
        }
      }
    }
    return null;
  }

  void _handleIncomingMessage(Map<String, dynamic> data) {
    final bubble = _buildBubbleFromPayload(data);
    if (bubble == null) return;

    _messages.add(bubble);
    if (mounted) {
      setState(() {});
      _scrollToBottom();
    }
  }

  Future<void> _sendMessage() async {
    final text = _controller.text.trim();
    if (text.isEmpty || _isSending) return;
    if (_token == null || _chatId == null) return;

    setState(() => _isSending = true);

    final bubble = _ChatBubble(
      text: text,
      isMe: true,
      time: _formatTime(DateTime.now()),
      status: _MessageStatus.sending,
    );

    setState(() {
      _messages.add(bubble);
      _controller.clear();
    });
    _scrollToBottom();

    final response = await AuthApi.sendChatMessage(
      token: _token!,
      chatId: _chatId!,
      message: text,
      isPartner: widget.isPartner,
      messageType: 'text',
    );

    final success = response['success'] == true;
    final payload = _extractMessagePayload(response);
    if (payload != null) {
      final id = _parseId(payload['id'] ?? payload['message_id']);
      final createdAt = _parseDateTime(payload['created_at']);
      final isRead = payload['is_read'] == true;
      if (id != null) {
        bubble.id = id;
        _messageIds.add(id);
      }
      if (createdAt != null) bubble.time = _formatTime(createdAt);
      bubble.status = isRead ? _MessageStatus.read : _MessageStatus.delivered;
    } else {
      bubble.status = success ? _MessageStatus.delivered : _MessageStatus.failed;
    }

    if (mounted) setState(() => _isSending = false);
  }

  void _scrollToBottom() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_scrollController.hasClients) {
        _scrollController.animateTo(
          _scrollController.position.maxScrollExtent,
          duration: const Duration(milliseconds: 250),
          curve: Curves.easeOut,
        );
      }
    });
  }

  String _formatTime(DateTime time) {
    final hour = time.hour % 12 == 0 ? 12 : time.hour % 12;
    final minute = time.minute.toString().padLeft(2, '0');
    final suffix = time.hour >= 12 ? 'PM' : 'AM';
    return '$hour:$minute $suffix';
  }

  DateTime? _parseDateTime(dynamic raw) {
    if (raw == null) return null;
    if (raw is DateTime) return raw;
    if (raw is String && raw.trim().isNotEmpty) return DateTime.tryParse(raw.trim());
    return null;
  }

  int? _parseId(dynamic raw) {
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: _bgColor,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0.6,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
          onPressed: () => Navigator.pop(context),
        ),
        title: Row(
          children: [
            CircleAvatar(
              radius: 18,
              backgroundColor: _primaryColor.withValues(alpha: 0.12),
              backgroundImage:
                  widget.avatarUrl == null ? null : NetworkImage(widget.avatarUrl!),
              child: widget.avatarUrl == null
                  ? const Icon(Icons.person, color: _primaryColor, size: 18)
                  : null,
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    widget.title,
                    style: const TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 16,
                      fontWeight: FontWeight.w700,
                      color: Colors.black87,
                    ),
                  ),
                  Text(
                    widget.subtitle ??
                        (_isConnected ? 'Online' : 'Connecting...'),
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 11,
                      color: _isConnected
                          ? const Color(0xFF2E7D32)
                          : Colors.grey[500],
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
      body: Column(
        children: [
          if (_isLoading)
            const LinearProgressIndicator(minHeight: 2, color: _primaryColor),
          if (_error != null)
            Container(
              margin: const EdgeInsets.all(12),
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: const Color(0xFFFFEBEE),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Row(
                children: [
                  const Icon(Icons.error_outline, color: Colors.red, size: 18),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      _error!,
                      style: const TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 12,
                        color: Colors.red,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                  TextButton(
                    onPressed: _initChat,
                    child: const Text(
                      'Retry',
                      style: TextStyle(
                        color: _primaryColor,
                        fontFamily: 'CenturyGothic',
                        fontSize: 12,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          Expanded(
            child: _messages.isEmpty && !_isLoading
                ? Center(
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Icon(Icons.chat_bubble_outline,
                            size: 48, color: Colors.grey[300]),
                        const SizedBox(height: 12),
                        Text(
                          'No messages yet\nSay hello!',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 14,
                            color: Colors.grey[400],
                          ),
                        ),
                      ],
                    ),
                  )
                : ListView.builder(
                    controller: _scrollController,
                    padding: const EdgeInsets.fromLTRB(16, 10, 16, 10),
                    itemCount: _messages.length,
                    itemBuilder: (context, index) =>
                        _MessageBubble(message: _messages[index]),
                  ),
          ),
          SafeArea(
            child: Container(
              color: Colors.white,
              padding: const EdgeInsets.fromLTRB(12, 8, 12, 14),
              child: Row(
                children: [
                  Expanded(
                    child: Container(
                      decoration: BoxDecoration(
                        color: const Color(0xFFF5F5F5),
                        borderRadius: BorderRadius.circular(22),
                      ),
                      child: TextField(
                        controller: _controller,
                        minLines: 1,
                        maxLines: 4,
                        textCapitalization: TextCapitalization.sentences,
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 14,
                          color: Colors.black87,
                        ),
                        decoration: const InputDecoration(
                          hintText: 'Type your message...',
                          hintStyle: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 13,
                            color: Colors.grey,
                          ),
                          border: InputBorder.none,
                          contentPadding: EdgeInsets.symmetric(
                            horizontal: 16,
                            vertical: 12,
                          ),
                        ),
                        onSubmitted: (_) => _sendMessage(),
                      ),
                    ),
                  ),
                  const SizedBox(width: 10),
                  GestureDetector(
                    onTap: _isSending ? null : _sendMessage,
                    child: Container(
                      width: 46,
                      height: 46,
                      decoration: BoxDecoration(
                        color: _isSending
                            ? _primaryColor.withValues(alpha: 0.5)
                            : _primaryColor,
                        shape: BoxShape.circle,
                      ),
                      child: const Icon(Icons.send, color: Colors.white, size: 20),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _ChatBubble {
  _ChatBubble({
    this.id,
    required this.text,
    required this.isMe,
    required this.time,
    required this.status,
  });

  int? id;
  final String text;
  final bool isMe;
  String time;
  _MessageStatus status;
}

enum _MessageStatus { sending, delivered, read, failed }

class _MessageBubble extends StatelessWidget {
  const _MessageBubble({required this.message});

  final _ChatBubble message;

  @override
  Widget build(BuildContext context) {
    final isMe = message.isMe;
    final bubbleColor = isMe ? const Color(0xFF7D42F1) : Colors.white;
    final textColor = isMe ? Colors.white : Colors.black87;
    final align = isMe ? CrossAxisAlignment.end : CrossAxisAlignment.start;
    final radius = BorderRadius.only(
      topLeft: const Radius.circular(16),
      topRight: const Radius.circular(16),
      bottomLeft: Radius.circular(isMe ? 16 : 4),
      bottomRight: Radius.circular(isMe ? 4 : 16),
    );

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Column(
        crossAxisAlignment: align,
        children: [
          Container(
            constraints: const BoxConstraints(maxWidth: 280),
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            decoration: BoxDecoration(
              color: bubbleColor,
              borderRadius: radius,
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withValues(alpha: 0.06),
                  blurRadius: 6,
                  offset: const Offset(0, 2),
                ),
              ],
            ),
            child: Text(
              message.text,
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 14,
                color: textColor,
                height: 1.4,
              ),
            ),
          ),
          const SizedBox(height: 4),
          Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                message.time,
                style: TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 11,
                  color: Colors.grey[500],
                ),
              ),
              if (isMe) ...[
                const SizedBox(width: 4),
                Icon(
                  message.status == _MessageStatus.sending
                      ? Icons.access_time
                      : message.status == _MessageStatus.failed
                          ? Icons.error_outline
                          : Icons.done_all,
                  size: 14,
                  color: message.status == _MessageStatus.read
                      ? const Color(0xFF7D42F1)
                      : message.status == _MessageStatus.failed
                          ? Colors.red
                          : Colors.grey[500],
                ),
              ],
            ],
          ),
        ],
      ),
    );
  }
}
