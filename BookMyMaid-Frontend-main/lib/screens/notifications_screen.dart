import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';

// ═══════════════════════════════════════════════════════════════════════════
// NOTIFICATIONS SCREEN
// ═══════════════════════════════════════════════════════════════════════════

class NotificationsScreen extends StatefulWidget {
  const NotificationsScreen({super.key});

  @override
  State<NotificationsScreen> createState() => _NotificationsScreenState();
}

class _NotificationsScreenState extends State<NotificationsScreen> {
  static const primaryColor = Color(0xFF7D42F1);

  List<_NotificationItem> _notifications = [];
  bool _isLoading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _loadNotifications();
  }

  Future<void> _loadNotifications() async {
    setState(() {
      _isLoading = true;
      _error = null;
    });
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) {
        if (mounted) setState(() => _isLoading = false);
        return;
      }
      final result = await AuthApi.getUserNotifications(token: token);
      if (!mounted) return;
      final rawList = result['data'];
      final items = <_NotificationItem>[];
      if (rawList is List) {
        for (final item in rawList) {
          if (item is Map<String, dynamic>) {
            items.add(_NotificationItem.fromJson(item));
          }
        }
      }
      setState(() {
        _notifications = items;
        _isLoading = false;
      });
    } catch (e) {
      if (mounted) {
        setState(() {
          _error = e.toString();
          _isLoading = false;
        });
      }
    }
  }

  /// Group notifications by date bucket (Today / Yesterday / Older)
  Map<String, List<_NotificationItem>> _grouped() {
    final now = DateTime.now();
    final todayDate = DateTime(now.year, now.month, now.day);
    final yesterdayDate = todayDate.subtract(const Duration(days: 1));

    final today = <_NotificationItem>[];
    final yesterday = <_NotificationItem>[];
    final older = <_NotificationItem>[];

    for (final n in _notifications) {
      final dt = n.parsedDate;
      if (dt == null) {
        today.add(n);
        continue;
      }
      final itemDate = DateTime(dt.year, dt.month, dt.day);
      if (itemDate == todayDate) {
        today.add(n);
      } else if (itemDate == yesterdayDate) {
        yesterday.add(n);
      } else {
        older.add(n);
      }
    }

    return {
      if (today.isNotEmpty) 'notifications.today'.tr(): today,
      if (yesterday.isNotEmpty) 'notifications.yesterday'.tr(): yesterday,
      if (older.isNotEmpty) 'notifications.older'.tr(): older,
    };
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF5F3FF),
      appBar: AppBar(
        backgroundColor: primaryColor,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.white),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'notifications.title'.tr(),
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: Colors.white,
          ),
        ),
        centerTitle: false,
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh, color: Colors.white),
            onPressed: _loadNotifications,
          ),
        ],
      ),
      body: _buildBody(),
    );
  }

  Widget _buildBody() {
    if (_isLoading) {
      return const Center(
        child: SpinKitWave(color: primaryColor, size: 32),
      );
    }

    if (_error != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.error_outline, size: 48, color: Colors.grey.shade400),
            const SizedBox(height: 12),
            Text(
              'Failed to load notifications',
              style: GoogleFonts.inter(
                fontSize: 14,
                fontWeight: FontWeight.w600,
                color: Colors.black54,
              ),
            ),
            const SizedBox(height: 12),
            TextButton(
              onPressed: _loadNotifications,
              child: const Text('Retry'),
            ),
          ],
        ),
      );
    }

    if (_notifications.isEmpty) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.notifications_off_outlined,
                size: 64, color: Colors.grey.shade300),
            const SizedBox(height: 16),
            Text(
              'notifications.empty'.tr(),
              style: GoogleFonts.inter(
                fontSize: 14,
                fontWeight: FontWeight.w600,
                color: Colors.black54,
              ),
            ),
          ],
        ),
      );
    }

    final grouped = _grouped();
    return RefreshIndicator(
      color: primaryColor,
      onRefresh: _loadNotifications,
      child: ListView(
        padding: const EdgeInsets.symmetric(vertical: 8),
        children: [
          for (final entry in grouped.entries) ...[
            _buildSectionHeader(entry.key),
            ...entry.value.map(_buildNotificationCard),
          ],
        ],
      ),
    );
  }

  Widget _buildSectionHeader(String label) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 16, 16, 8),
      child: Text(
        label,
        style: GoogleFonts.inter(
          fontSize: 13,
          fontWeight: FontWeight.w700,
          color: Colors.black54,
        ),
      ),
    );
  }

  Widget _buildNotificationCard(_NotificationItem item) {
    return Container(
      margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
      decoration: BoxDecoration(
        color: item.isUnread ? const Color(0xFFF3EEFF) : Colors.white,
        borderRadius: BorderRadius.circular(14),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 6,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: ListTile(
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        leading: Stack(
          clipBehavior: Clip.none,
          children: [
            Container(
              width: 46,
              height: 46,
              decoration: BoxDecoration(
                color: primaryColor.withOpacity(0.12),
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.notifications_outlined,
                  color: primaryColor, size: 24),
            ),
            if (item.isUnread)
              Positioned(
                top: -4,
                right: -4,
                child: Container(
                  width: 12,
                  height: 12,
                  decoration: const BoxDecoration(
                    color: primaryColor,
                    shape: BoxShape.circle,
                  ),
                ),
              ),
          ],
        ),
        title: Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Expanded(
              child: Text(
                item.title,
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w700,
                  color: Colors.black87,
                ),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
            ),
            const SizedBox(width: 8),
            Text(
              item.timeDisplay,
              style: GoogleFonts.inter(
                fontSize: 11,
                fontWeight: FontWeight.w500,
                color: primaryColor,
              ),
            ),
          ],
        ),
        subtitle: Padding(
          padding: const EdgeInsets.only(top: 4),
          child: Text(
            item.body.isNotEmpty
                ? item.body
                : 'notifications.defaultBody'.tr(),
            style: GoogleFonts.inter(
              fontSize: 12,
              color: Colors.black54,
              height: 1.4,
            ),
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
          ),
        ),
      ),
    );
  }
}

class _NotificationItem {
  final int id;
  final String title;
  final String body;
  final String timeDisplay;
  final bool isUnread;
  final DateTime? parsedDate;

  const _NotificationItem({
    required this.id,
    required this.title,
    required this.body,
    required this.timeDisplay,
    required this.isUnread,
    required this.parsedDate,
  });

  factory _NotificationItem.fromJson(Map<String, dynamic> json) {
    final createdAt = json['created_at']?.toString() ?? '';
    final parsedDate = _parseDate(createdAt);
    return _NotificationItem(
      id: json['id'] is int ? json['id'] as int : 0,
      title: json['title']?.toString() ?? '',
      body: json['message']?.toString() ?? '',
      timeDisplay: createdAt,
      isUnread: json['is_read'] == false,
      parsedDate: parsedDate,
    );
  }

  // API returns "02 Jun 2026, 04:06 PM" — parse it
  static DateTime? _parseDate(String raw) {
    try {
      return DateFormat('dd MMM yyyy, hh:mm a').parse(raw);
    } catch (_) {
      return null;
    }
  }
}
