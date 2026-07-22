import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/services/reverb_service.dart';

class InlineChatWidget extends StatefulWidget {
  final int jobId;
  final int? partnerId;
  final int? userId;
  final bool isPartner;
  final String title;

  const InlineChatWidget({
    super.key,
    required this.jobId,
    this.partnerId,
    this.userId,
    required this.isPartner,
    required this.title,
  });

  @override
  State<InlineChatWidget> createState() => _InlineChatWidgetState();
}

class _InlineChatWidgetState extends State<InlineChatWidget> {
  static const Color _primaryColor = Color(0xFF7D42F1);

  final TextEditingController _controller = TextEditingController();
  final ScrollController _scrollController = ScrollController();

  final List<_ChatBubble> _messages = [];
  final Set<int> _messageIds = {};
  String? _token;
  int? _chatId;
  bool _isLoading = true;
  bool _isSending = false;
  bool _isConnected = false;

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
    setState(() => _isLoading = true);
    _messages.clear();
    _messageIds.clear();

    final token = widget.isPartner
        ? await AuthStorage.getPartnerToken()
        : await AuthStorage.getUserToken();

    if (token == null || token.trim().isEmpty) {
      setState(() => _isLoading = false);
      return;
    }

    _token = token;

    final Map<String, dynamic> payload;
    if (widget.isPartner) {
      // Partner side: backend identifies partner from token.
      // We must send the customer's user_id in the body.
      final resolvedUserId = widget.userId;
      if (resolvedUserId == null || resolvedUserId <= 0) {
        setState(() => _isLoading = false);
        return;
      }
      payload = {
        'type': 'user_partner',
        'user_id': resolvedUserId,
        'job_id': widget.jobId,
      };
    } else {
      // User side: backend identifies user from token.
      // We must send the partner_id in the body.
      final resolvedPartnerId = widget.partnerId;
      if (resolvedPartnerId == null || resolvedPartnerId <= 0) {
        setState(() => _isLoading = false);
        return;
      }
      payload = {
        'type': 'user_partner',
        'partner_id': resolvedPartnerId,
        'job_id': widget.jobId,
      };
    }

    final response = await AuthApi.createOrGetChat(
      token: token,
      payload: payload,
      isPartner: widget.isPartner,
    );

    final parsedChatId = _extractChatId(response);
    if (parsedChatId == null || parsedChatId <= 0) {
      setState(() => _isLoading = false);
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

    final messagesResponse = await AuthApi.getChatMessages(
      token: _token!,
      chatId: _chatId!,
      isPartner: widget.isPartner,
      limit: 20,
    );

    final rawMessages = _extractMessages(messagesResponse);
    if (rawMessages.isEmpty) return;

    final history = <_ChatBubble>[];
    for (final raw in rawMessages) {
      final bubble = _buildBubbleFromPayload(raw);
      if (bubble != null) {
        history.add(bubble);
      }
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
        return messages
            .whereType<Map>()
            .map((m) => Map<String, dynamic>.from(m))
            .toList();
      }
    }
    return [];
  }

  _ChatBubble? _buildBubbleFromPayload(Map<String, dynamic> data) {
    final text = _resolveMessageText(data);
    if (text.isEmpty) return null;

    final id = _parseId(data['id'] ?? data['message_id']);
    if (id != null && _messageIds.contains(id)) return null;

    final senderType = data['sender_type']?.toString().toLowerCase() ?? '';
    final isMe =
        widget.isPartner ? senderType == 'partner' : senderType == 'user';
    final createdAt = _parseDateTime(data['created_at'] ?? data['createdAt']);
    final time = _formatTime(createdAt ?? DateTime.now());

    final bubble = _ChatBubble(
      id: id,
      text: text,
      isMe: isMe,
      time: time,
    );

    if (id != null) {
      _messageIds.add(id);
    }

    return bubble;
  }

  String _resolveMessageText(Map<String, dynamic> data) {
    final text = data['message']?.toString().trim() ?? '';
    return text.isNotEmpty ? text : '';
  }

  int? _extractChatId(Map<String, dynamic> response) {
    final data = response['data'];
    if (data is Map<String, dynamic>) {
      final dataId = _parseId(data['chat_id'] ?? data['chatId'] ?? data['id']);
      if (dataId != null && dataId > 0) return dataId;
    }
    return null;
  }

  void _handleIncomingMessage(Map<String, dynamic> data) {
    final bubble = _buildBubbleFromPayload(data);
    if (bubble == null) return;

    if (mounted) {
      setState(() {
        _messages.add(bubble);
      });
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
    );

    setState(() {
      _messages.add(bubble);
      _controller.clear();
    });
    _scrollToBottom();

    await AuthApi.sendChatMessage(
      token: _token!,
      chatId: _chatId!,
      message: text,
      isPartner: widget.isPartner,
      messageType: 'text',
    );

    if (mounted) {
      setState(() {
        _isSending = false;
      });
    }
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
    if (raw is String && raw.trim().isNotEmpty) {
      return DateTime.tryParse(raw.trim());
    }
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
    if (_isLoading) {
      return Container(
        height: 300,
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: _primaryColor.withValues(alpha: 0.2),
          ),
        ),
        child: Center(
          child: CircularProgressIndicator(
            color: _primaryColor,
            strokeWidth: 2,
          ),
        ),
      );
    }

    return Container(
      height: 300,
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: _primaryColor.withValues(alpha: 0.2)),
      ),
      child: Column(
        children: [
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: _primaryColor.withValues(alpha: 0.05),
              borderRadius: const BorderRadius.vertical(
                top: Radius.circular(12),
              ),
            ),
            child: Row(
              children: [
                Text(
                  widget.title,
                  style: const TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                    color: _primaryColor,
                  ),
                ),
                const Spacer(),
                if (_isConnected)
                  Container(
                    width: 8,
                    height: 8,
                    decoration: const BoxDecoration(
                      color: Color(0xFF2E7D32),
                      shape: BoxShape.circle,
                    ),
                  ),
              ],
            ),
          ),
          Expanded(
            child: _messages.isEmpty
                ? Center(
                    child: Text(
                      'No messages yet',
                      style: TextStyle(
                        fontSize: 12,
                        color: Colors.grey[400],
                      ),
                    ),
                  )
                : ListView.builder(
                    controller: _scrollController,
                    padding: const EdgeInsets.fromLTRB(12, 10, 12, 10),
                    itemCount: _messages.length,
                    itemBuilder: (context, index) {
                      return _buildMessageBubble(_messages[index]);
                    },
                  ),
          ),
          Padding(
            padding: const EdgeInsets.all(8),
            child: Row(
              children: [
                Expanded(
                  child: Container(
                    decoration: BoxDecoration(
                      color: Colors.grey[100],
                      borderRadius: BorderRadius.circular(20),
                    ),
                    child: TextField(
                      controller: _controller,
                      minLines: 1,
                      maxLines: 2,
                      style: const TextStyle(fontSize: 12),
                      decoration: const InputDecoration(
                        hintText: 'Type message...',
                        hintStyle: TextStyle(fontSize: 12),
                        border: InputBorder.none,
                        contentPadding: EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 8,
                        ),
                      ),
                      onSubmitted: (_) => _sendMessage(),
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Container(
                  width: 36,
                  height: 36,
                  decoration: const BoxDecoration(
                    color: _primaryColor,
                    shape: BoxShape.circle,
                  ),
                  child: IconButton(
                    icon: const Icon(Icons.send, color: Colors.white, size: 16),
                    onPressed: _isSending ? null : _sendMessage,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildMessageBubble(_ChatBubble message) {
    final bubbleColor = message.isMe ? _primaryColor : Colors.grey[200];
    final textColor = message.isMe ? Colors.white : Colors.black87;
    final align =
        message.isMe ? CrossAxisAlignment.end : CrossAxisAlignment.start;
    final radius = BorderRadius.only(
      topLeft: const Radius.circular(12),
      topRight: const Radius.circular(12),
      bottomLeft: Radius.circular(message.isMe ? 12 : 2),
      bottomRight: Radius.circular(message.isMe ? 2 : 12),
    );

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Column(
        crossAxisAlignment: align,
        children: [
          Container(
            constraints: const BoxConstraints(maxWidth: 220),
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            decoration: BoxDecoration(
              color: bubbleColor,
              borderRadius: radius,
            ),
            child: Text(
              message.text,
              style: TextStyle(
                fontSize: 12,
                color: textColor,
                height: 1.3,
              ),
            ),
          ),
          const SizedBox(height: 2),
          Text(
            message.time,
            style: TextStyle(fontSize: 10, color: Colors.grey[500]),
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
  });

  int? id;
  final String text;
  final bool isMe;
  final String time;
}
