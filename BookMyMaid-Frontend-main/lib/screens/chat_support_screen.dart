import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'dart:async';

import '../api/auth_api.dart';
import '../api/auth_storage.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// MESSAGE STATUS ENUM
// ═══════════════════════════════════════════════════════════════════════════

enum MessageStatus {
  sent,      // Single tick (gray)
  delivered, // Double tick (gray)
  read,      // Double tick (purple)
}

// ═══════════════════════════════════════════════════════════════════════════
// CHAT MESSAGE MODEL
// ═══════════════════════════════════════════════════════════════════════════

class ChatMessage {
  final String text;
  final bool isSupport;
  final String time;
  MessageStatus status;

  ChatMessage({
    required this.text,
    required this.isSupport,
    required this.time,
    required this.status,
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// CHAT SUPPORT SCREEN - Live Chat with Support Assistant
// ═══════════════════════════════════════════════════════════════════════════

class ChatSupportScreen extends StatefulWidget {
  const ChatSupportScreen({super.key});

  @override
  State<ChatSupportScreen> createState() => _ChatSupportScreenState();
}

class _ChatSupportScreenState extends State<ChatSupportScreen> {
  static const primaryColor = Color(0xFF7D42F1);

  final TextEditingController _messageController = TextEditingController();
  final ScrollController _scrollController = ScrollController();
  final List<ChatMessage> _messages = [];
  String? _token;
  String _agentName = 'Support Assistant';
  String _agentStatus = 'Online';
  bool _isLoading = true;
  bool _isSending = false;
  bool _isTyping = false;
  bool _showEmojiPicker = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _fetchChatMessages();
  }

  @override
  void dispose() {
    _messageController.dispose();
    _scrollController.dispose();
    super.dispose();
  }

  String _getCurrentTime() {
    final now = DateTime.now();
    final hour = now.hour.toString().padLeft(2, '0');
    final minute = now.minute.toString().padLeft(2, '0');
    return '$hour:$minute';
  }

  String _formatTime(DateTime dateTime) {
    final hour = dateTime.hour.toString().padLeft(2, '0');
    final minute = dateTime.minute.toString().padLeft(2, '0');
    return '$hour:$minute';
  }

  Future<void> _fetchChatMessages({bool showLoader = true}) async {
    if (!mounted) return;

    if (showLoader) {
      setState(() {
        _isLoading = true;
        _error = null;
      });
    }

    try {
      final token = _token ?? await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        setState(() {
          _error = 'Authentication token missing.';
          _isLoading = false;
        });
        return;
      }

      _token = token;
      final response =
          await AuthApi.getPartnerSupportChatMessages(token: token);

      if (response.success != true || response.data == null) {
        setState(() {
          _error = 'Unable to load chat messages.';
          _isLoading = false;
        });
        return;
      }

      final data = response.data!;
      final loadedMessages = data.messages ?? [];

      setState(() {
        _agentName = data.agent?.name ?? _agentName;
        _agentStatus = data.agent?.status ?? _agentStatus;
        _messages
          ..clear()
          ..addAll(loadedMessages.map((m) {
            final isSupport = (m.senderType ?? '').toLowerCase() != 'user';
            final time = m.createdAt != null
                ? _formatTime(m.createdAt!)
                : _getCurrentTime();
            final status = m.isRead == true
                ? MessageStatus.read
                : MessageStatus.delivered;

            return ChatMessage(
              text: m.message ?? '',
              isSupport: isSupport,
              time: time,
              status: status,
            );
          }));
        _isLoading = false;
        _isTyping = false;
        _error = null;
      });

      _scrollToBottom();
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = 'Something went wrong. Please try again.';
        _isLoading = false;
      });
    }
  }

  void _addMessage({
    required String text,
    required bool isSupport,
    required String time,
    required MessageStatus status,
  }) {
    setState(() {
      _messages.add(
        ChatMessage(
          text: text,
          isSupport: isSupport,
          time: time,
          status: status,
        ),
      );
    });

    // Auto-scroll to bottom
    Future.delayed(const Duration(milliseconds: 100), () {
      if (_scrollController.hasClients) {
        _scrollController.animateTo(
          _scrollController.position.maxScrollExtent,
          duration: const Duration(milliseconds: 300),
          curve: Curves.easeOut,
        );
      }
    });
  }

  void _scrollToBottom() {
    Future.delayed(const Duration(milliseconds: 150), () {
      if (_scrollController.hasClients) {
        _scrollController.animateTo(
          _scrollController.position.maxScrollExtent,
          duration: const Duration(milliseconds: 300),
          curve: Curves.easeOut,
        );
      }
    });
  }

  Future<void> _sendMessage() async {
    final text = _messageController.text.trim();
    if (text.isEmpty) return;

    if (_token == null || _token!.trim().isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('You need to log in again.')),
      );
      await _fetchChatMessages(showLoader: true);
      return;
    }

    // Hide emoji picker if shown
    if (_showEmojiPicker) {
      setState(() {
        _showEmojiPicker = false;
      });
    }

    // Add user message with sent status
    final messageIndex = _messages.length;
    _addMessage(
      text: text,
      isSupport: false,
      time: _getCurrentTime(),
      status: MessageStatus.sent,
    );

    _messageController.clear();
    setState(() {
      _isTyping = true;
      _isSending = true;
    });

    try {
      final response = await AuthApi.sendPartnerSupportChatMessage(
        token: _token!,
        message: text,
      );

      final success = response['success'] == true;

      if (mounted && messageIndex < _messages.length) {
        setState(() {
          _messages[messageIndex].status =
              success ? MessageStatus.read : MessageStatus.sent;
        });
      }

      if (success) {
        await _fetchChatMessages(showLoader: false);
      } else {
        if (mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('Could not send message.')),
          );
        }
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Something went wrong. Try again.')),
        );
      }
    } finally {
      if (mounted) {
        setState(() {
          _isTyping = false;
          _isSending = false;
        });
      }
    }
  }

  void _showAttachmentOptions() {
    showModalBottomSheet(
      context: context,
      backgroundColor: Colors.transparent,
      builder: (context) => Container(
        decoration: const BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.only(
            topLeft: Radius.circular(20),
            topRight: Radius.circular(20),
          ),
        ),
        padding: const EdgeInsets.symmetric(vertical: 24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            // Title
            Container(
              width: 40,
              height: 4,
              decoration: BoxDecoration(
                color: Colors.grey[300],
                borderRadius: BorderRadius.circular(2),
              ),
            ),
            const SizedBox(height: 20),
            Text(
              'Attach file',
              style: GoogleFonts.inter(
                fontSize: 16,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
            ),
            const SizedBox(height: 24),
            // Options
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                // Camera
                _buildAttachmentOption(
                  icon: Icons.camera_alt,
                  label: 'Camera',
                  color: const Color(0xFFE3D5FF),
                  iconColor: primaryColor,
                  onTap: () {
                    Navigator.pop(context);
                    ScaffoldMessenger.of(context).showSnackBar(
                      const SnackBar(
                        content: Text('Camera feature coming soon!'),
                      ),
                    );
                  },
                ),
                // Gallery
                _buildAttachmentOption(
                  icon: Icons.image,
                  label: 'Gallery',
                  color: const Color(0xFFD5E8FF),
                  iconColor: Colors.blue,
                  onTap: () {
                    Navigator.pop(context);
                    ScaffoldMessenger.of(context).showSnackBar(
                      const SnackBar(
                        content: Text('Gallery feature coming soon!'),
                      ),
                    );
                  },
                ),
                // Document
                _buildAttachmentOption(
                  icon: Icons.insert_drive_file,
                  label: 'Document',
                  color: const Color(0xFFFFE5D5),
                  iconColor: Colors.orange,
                  onTap: () {
                    Navigator.pop(context);
                    ScaffoldMessenger.of(context).showSnackBar(
                      const SnackBar(
                        content: Text('Document picker coming soon!'),
                      ),
                    );
                  },
                ),
              ],
            ),
            const SizedBox(height: 24),
            // Cancel
            TextButton(
              onPressed: () => Navigator.pop(context),
              child: Text(
                'Cancel',
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w500,
                  color: Colors.grey[600],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildAttachmentOption({
    required IconData icon,
    required String label,
    required Color color,
    required Color iconColor,
    required VoidCallback onTap,
  }) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Column(
        children: [
          Container(
            width: 64,
            height: 64,
            decoration: BoxDecoration(
              color: color,
              shape: BoxShape.circle,
            ),
            child: Icon(
              icon,
              color: iconColor,
              size: 28,
            ),
          ),
          const SizedBox(height: 8),
          Text(
            label,
            style: GoogleFonts.inter(
              fontSize: 13,
              fontWeight: FontWeight.w500,
              color: Colors.black87,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildEmojiPicker() {
    final emojis = [
      '😀', '😃', '😄', '😁', '😆', '😅', '🤣', '😂',
      '🙂', '🙃', '😉', '😊', '😇', '🥰', '😍', '🤩',
      '😘', '😗', '😚', '😙', '😋', '😛', '😜', '🤪',
      '😝', '🤑', '🤗', '🤭', '🤫', '🤔', '🤐', '🤨',
      '😐', '😑', '😶', '😏', '😒', '🙄', '😬', '🤥',
      '😌', '😔', '😪', '🤤', '😴', '😷', '🤒', '🤕',
      '🤢', '🤮', '🤧', '🥵', '🥶', '😵', '🤯', '🤠',
      '🥳', '😎', '🤓', '🧐', '😕', '😟', '🙁', '☹️',
      '😮', '😯', '😲', '😳', '🥺', '😦', '😧', '😨',
      '😰', '😥', '😢', '😭', '😱', '😖', '😣', '😞',
      '👍', '👎', '👌', '✌️', '🤞', '🤟', '🤘', '🤙',
      '👋', '🤚', '✋', '🖐️', '👏', '🙌', '👐', '🤲',
      '🙏', '💪', '🦾', '🦿', '🦵', '🦶', '👂', '🦻',
      '❤️', '🧡', '💛', '💚', '💙', '💜', '🖤', '🤍',
      '💔', '❣️', '💕', '💞', '💓', '💗', '💖', '💘',
      '🎉', '🎊', '🎈', '🎁', '🏆', '🥇', '🥈', '🥉',
    ];

    return GridView.builder(
      padding: const EdgeInsets.all(8),
      gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
        crossAxisCount: 8,
        mainAxisSpacing: 4,
        crossAxisSpacing: 4,
      ),
      itemCount: emojis.length,
      itemBuilder: (context, index) {
        return InkWell(
          onTap: () {
            final currentText = _messageController.text;
            final selection = _messageController.selection;
            final newText = currentText.replaceRange(
              selection.start,
              selection.end,
              emojis[index],
            );
            _messageController.text = newText;
            _messageController.selection = TextSelection.collapsed(
              offset: selection.start + emojis[index].length,
            );
          },
          child: Center(
            child: Text(
              emojis[index],
              style: const TextStyle(fontSize: 24),
            ),
          ),
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.grey[100],
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 1,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
          onPressed: () => Navigator.pop(context),
        ),
        title: Row(
          children: [
            // Support Avatar
            Container(
              width: 40,
              height: 40,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                border: Border.all(
                  color: Colors.green,
                  width: 2,
                ),
              ),
              child: ClipOval(
                child: Container(
                  color: primaryColor.withOpacity(0.2),
                  child: const Icon(
                    Icons.support_agent,
                    color: primaryColor,
                    size: 24,
                  ),
                ),
              ),
            ),
            const SizedBox(width: 12),
            // Support Name and Status
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    _agentName,
                    style: GoogleFonts.inter(
                      fontSize: 16,
                      fontWeight: FontWeight.w600,
                      color: Colors.black87,
                    ),
                  ),
                  Text(
                    _agentStatus,
                    style: GoogleFonts.inter(
                      fontSize: 12,
                      fontWeight: FontWeight.w400,
                      color: Colors.green,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
        actions: [
          IconButton(
            icon: const Icon(Icons.more_vert, color: Colors.black87),
            onPressed: () {
              // More options menu
            },
          ),
        ],
      ),
      body: Column(
        children: [
          // ═══════════════════════════════════════════════════════════════
          // DATE DIVIDER
          // ═══════════════════════════════════════════════════════════════
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 16.0),
            child: Center(
              child: Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 6,
                ),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(12),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withOpacity(0.05),
                      blurRadius: 4,
                      offset: const Offset(0, 2),
                    ),
                  ],
                ),
                child: Text(
                  'TODAY',
                  style: GoogleFonts.inter(
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    color: Colors.black54,
                    letterSpacing: 0.5,
                  ),
                ),
              ),
            ),
          ),

          // ═══════════════════════════════════════════════════════════════
          // MESSAGES LIST
          // ═══════════════════════════════════════════════════════════════
          Expanded(
            child: _isLoading
                ? Center(child: SpinKitWave(color: primaryColor, size: 30.0))
                : _error != null
                    ? Center(
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text(
                              _error!,
                              style: GoogleFonts.inter(
                                fontSize: 14,
                                fontWeight: FontWeight.w500,
                                color: Colors.black87,
                              ),
                              textAlign: TextAlign.center,
                            ),
                            const SizedBox(height: 12),
                            ElevatedButton(
                              onPressed: () => _fetchChatMessages(),
                              child: const Text('Retry'),
                            ),
                          ],
                        ),
                      )
                    : ListView.builder(
                        controller: _scrollController,
                        padding: const EdgeInsets.symmetric(
                          horizontal: 16,
                          vertical: 8,
                        ),
                        itemCount: _messages.length,
                        itemBuilder: (context, index) {
                          return _buildMessageBubble(_messages[index]);
                        },
                      ),
          ),

          // ═══════════════════════════════════════════════════════════════
          // TYPING INDICATOR
          // ═══════════════════════════════════════════════════════════════
          if (_isTyping)
            Padding(
              padding: const EdgeInsets.only(left: 56, bottom: 8),
              child: Align(
                alignment: Alignment.centerLeft,
                child: Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 12,
                    vertical: 8,
                  ),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(8),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Icon(
                        Icons.support_agent,
                        size: 14,
                        color: primaryColor.withOpacity(0.5),
                      ),
                      const SizedBox(width: 6),
                      Text(
                        'Support is typing...',
                        style: GoogleFonts.inter(
                          fontSize: 12,
                          fontWeight: FontWeight.w400,
                          color: Colors.black54,
                          fontStyle: FontStyle.italic,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),

          // ═══════════════════════════════════════════════════════════════
          // MESSAGE INPUT
          // ═══════════════════════════════════════════════════════════════
          Container(
            decoration: BoxDecoration(
              color: Colors.white,
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.05),
                  blurRadius: 10,
                  offset: const Offset(0, -2),
                ),
              ],
            ),
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            child: Row(
              children: [
                // Attachment Button
                IconButton(
                  icon: Icon(
                    Icons.attach_file,
                    color: Colors.grey[600],
                  ),
                  onPressed: _showAttachmentOptions,
                ),
                // Message Input Field
                Expanded(
                  child: Container(
                    decoration: BoxDecoration(
                      color: Colors.grey[100],
                      borderRadius: BorderRadius.circular(24),
                    ),
                    child: Row(
                      children: [
                        Expanded(
                          child: TextField(
                            controller: _messageController,
                            decoration: InputDecoration(
                              hintText: 'Type your message...',
                              hintStyle: GoogleFonts.inter(
                                fontSize: 14,
                                fontWeight: FontWeight.w400,
                                color: Colors.grey[500],
                              ),
                              border: InputBorder.none,
                              contentPadding: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 10,
                              ),
                            ),
                            style: GoogleFonts.inter(
                              fontSize: 14,
                              fontWeight: FontWeight.w400,
                              color: Colors.black87,
                            ),
                            maxLines: null,
                            textCapitalization: TextCapitalization.sentences,
                            onSubmitted: (_) => _sendMessage(),
                          ),
                        ),
                        // Emoji Button
                        IconButton(
                          icon: Icon(
                            _showEmojiPicker
                                ? Icons.keyboard
                                : Icons.emoji_emotions_outlined,
                            color: Colors.grey[600],
                          ),
                          onPressed: () {
                            setState(() {
                              _showEmojiPicker = !_showEmojiPicker;
                            });
                          },
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                // Send Button
                Container(
                  width: 44,
                  height: 44,
                  decoration: const BoxDecoration(
                    color: primaryColor,
                    shape: BoxShape.circle,
                  ),
                  child: IconButton(
                    icon: const Icon(
                      Icons.send,
                      color: Colors.white,
                      size: 20,
                    ),
                    onPressed: _isSending ? null : _sendMessage,
                  ),
                ),
              ],
            ),
          ),

          // ═══════════════════════════════════════════════════════════════
          // EMOJI PICKER
          // ═══════════════════════════════════════════════════════════════
          if (_showEmojiPicker)
            Container(
              height: 250,
              color: Colors.grey[100],
              child: _buildEmojiPicker(),
            ),
        ],
      ),
    );
  }

  Widget _buildMessageBubble(ChatMessage message) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: Row(
        mainAxisAlignment:
            message.isSupport ? MainAxisAlignment.start : MainAxisAlignment.end,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Support Avatar (left side)
          if (message.isSupport) ...[
            Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                color: primaryColor.withOpacity(0.1),
                shape: BoxShape.circle,
              ),
              child: const Icon(
                Icons.support_agent,
                color: primaryColor,
                size: 18,
              ),
            ),
            const SizedBox(width: 8),
          ],

          // Message Bubble
          Flexible(
            child: Column(
              crossAxisAlignment: message.isSupport
                  ? CrossAxisAlignment.start
                  : CrossAxisAlignment.end,
              children: [
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 12,
                  ),
                  decoration: BoxDecoration(
                    color: message.isSupport
                        ? Colors.white
                        : const Color(0xFF7D42F1),
                    borderRadius: BorderRadius.only(
                      topLeft: const Radius.circular(16),
                      topRight: const Radius.circular(16),
                      bottomLeft: Radius.circular(message.isSupport ? 4 : 16),
                      bottomRight: Radius.circular(message.isSupport ? 16 : 4),
                    ),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(0.05),
                        blurRadius: 4,
                        offset: const Offset(0, 2),
                      ),
                    ],
                  ),
                  child: Text(
                    message.text,
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w400,
                      color: message.isSupport ? Colors.black87 : Colors.white,
                      height: 1.4,
                    ),
                  ),
                ),
                const SizedBox(height: 4),
                // Timestamp and Status
                Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      message.time,
                      style: GoogleFonts.inter(
                        fontSize: 11,
                        fontWeight: FontWeight.w400,
                        color: Colors.grey[500],
                      ),
                    ),
                    if (!message.isSupport) ...[
                      const SizedBox(width: 4),
                      Icon(
                        message.status == MessageStatus.sent
                            ? Icons.done
                            : Icons.done_all,
                        size: 14,
                        color: message.status == MessageStatus.read
                            ? primaryColor
                            : Colors.grey[500],
                      ),
                    ],
                  ],
                ),
              ],
            ),
          ),

          // User Avatar (right side)
          if (!message.isSupport) ...[
            const SizedBox(width: 8),
            Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                color: Colors.grey[300],
                shape: BoxShape.circle,
              ),
              child: const Icon(
                Icons.person,
                color: Colors.grey,
                size: 18,
              ),
            ),
          ],
        ],
      ),
    );
  }
}
