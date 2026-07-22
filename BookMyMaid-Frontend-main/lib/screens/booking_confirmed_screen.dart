import 'dart:async';
import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/cancel_booking_screen.dart';
import 'package:maid_app/screens/chat_room_screen.dart';
import 'package:maid_app/screens/track_your_partner.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:razorpay_flutter/razorpay_flutter.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class BookingConfirmedScreen extends StatefulWidget {
  final double totalAmount;
  final int? bookingId;
  final String? timeSlot;

  const BookingConfirmedScreen({
    super.key,
    required this.totalAmount,
    this.bookingId,
    this.timeSlot,
  });

  @override
  State<BookingConfirmedScreen> createState() => _BookingConfirmedScreenState();
}

class _BookingConfirmedScreenState extends State<BookingConfirmedScreen> {
  static const Color primaryColor = Color(0xFF7D42F1);
  static const Color lightPurpleBg = Color(0xFFF3E8FF);

  Timer? _pollTimer;
  bool _isLoading = true;

  // Data from pollBookingStatus API
  String _status = 'accepted';
  String _partnerName = '';
  String _partnerPhone = '';
  String? _partnerPhotoUrl;
  double _partnerRating = 0;
  int? _partnerId;
  String _startPin = '----';
  String _address = '';
  String _serviceTime = '';
  double _totalAmount = 0;
  double _tipAmount = 0;
  double? _serviceCharge;
  double? _gstAmount;
  // platform fee removed
  int? _etaMinutes;
  String _bookingType = '';
  List<Map<String, dynamic>> _services = [];

  @override
  void initState() {
    super.initState();
    _totalAmount = widget.totalAmount;
    final formattedSlot = _formatTimeSlot(widget.timeSlot);
    if (formattedSlot.isNotEmpty) {
      _serviceTime = formattedSlot;
    }
    _pollStatus();
    // Poll every 5 seconds
    _pollTimer = Timer.periodic(
      const Duration(seconds: 5),
      (_) => _pollStatus(),
    );
  }

  @override
  void dispose() {
    _pollTimer?.cancel();
    super.dispose();
  }

  Future<void> _pollStatus() async {
    if (widget.bookingId == null) return;

    try {
      final token = await AuthStorage.getUserToken();
      if (token == null) return;

      final response = await AuthApi.pollBookingStatus(
        token: token,
        bookingId: widget.bookingId!,
      );

      if (!mounted) return;

      if (response['success'] == true) {
        final data = response['data'] as Map<String, dynamic>? ?? {};
        final partner = data['partner'] as Map<String, dynamic>? ?? {};

        setState(() {
          _isLoading = false;
          _status = (data['status'] ?? _status).toString();
          _totalAmount = (data['total'] ?? widget.totalAmount).toDouble();
          _tipAmount = (data['tip_amount'] ?? 0).toDouble();
          _serviceCharge = (data['service_charge'] as num?)?.toDouble();
          _gstAmount = (data['gst_amount'] as num?)?.toDouble();
          _startPin = (data['start_pin'] ?? '----').toString();
          _bookingType = (data['booking_type'] ?? '').toString();
          _address = (data['address'] ?? '').toString();
          _partnerId = _parseId(
            partner['id'] ?? partner['partner_id'] ?? data['partner_id'],
          );

          if (partner.isNotEmpty) {
            _partnerName = (partner['name'] ?? '').toString();
            _partnerPhone = (partner['phone'] ?? '').toString();
            _partnerPhotoUrl = partner['photo_url']?.toString();
            _partnerRating = (partner['rating'] ?? 0).toDouble();
          }

          final rawServices = data['services'] as List<dynamic>?;
          if (rawServices != null) {
            _services = rawServices
                .map((s) => Map<String, dynamic>.from(s as Map))
                .toList();
          }

          // Use the booked time_slot (same field shown in the bookings list).
          final rawSlot = (data['time_slot'] ??
                  data['timeSlot'] ??
                  data['slot'] ??
                  '')
              .toString()
              .trim();
          final formattedTime = _formatTimeSlot(rawSlot);
          if (formattedTime.isNotEmpty) {
            _serviceTime = formattedTime;
          } else if (_serviceTime.isEmpty && data['partner_assigned_at'] != null) {
            final dt = DateTime.tryParse(
              data['partner_assigned_at'].toString(),
            );
            if (dt != null) {
              final now = DateTime.now();
              final isToday =
                  dt.year == now.year &&
                  dt.month == now.month &&
                  dt.day == now.day;
              final hour = dt.hour > 12 ? dt.hour - 12 : (dt.hour == 0 ? 12 : dt.hour);
              final amPm = dt.hour >= 12 ? 'PM' : 'AM';
              final min = dt.minute.toString().padLeft(2, '0');
              _serviceTime =
                  '${isToday ? "Today" : "${dt.day}/${dt.month}"} $hour:$min $amPm';
            }
          }
        });

        // Stop polling when completed or cancelled
        if (_status == 'completed' || _status == 'cancelled') {
          _pollTimer?.cancel();
        }
      } else {
        setState(() => _isLoading = false);
      }
    } catch (e) {
      print('[BookingConfirmed] Poll error: $e');
      if (mounted) setState(() => _isLoading = false);
    }
  }

  Future<void> _trackPartner() async {
    if (widget.bookingId == null) return;

    try {
      final token = await AuthStorage.getUserToken();
      if (token == null) return;

      final response = await AuthApi.trackPartner(
        token: token,
        bookingId: widget.bookingId!,
      );

      if (!mounted) return;

      if (response['success'] == true) {
        final data = response['data'] as Map<String, dynamic>? ?? {};
        setState(() {
          _etaMinutes = (data['eta_minutes'] as num?)?.toInt();
        });

        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              _etaMinutes != null
                  ? 'Partner is $_etaMinutes mins away'
                  : 'Partner is on the way',
            ),
            backgroundColor: primaryColor,
          ),
        );
      }
    } catch (e) {
      print('[BookingConfirmed] Track error: $e');
    }
  }

  Future<void> _callPartner() async {
    final raw = _partnerPhone.trim();
    if (raw.isEmpty) return;

    final normalized = raw.replaceAll(RegExp(r'[^0-9+]'), '');
    final uri = Uri(scheme: 'tel', path: normalized);

    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
      return;
    }

    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(content: Text('Unable to place call right now.')),
    );
  }

  String _currency(double value) => '₹${value.toStringAsFixed(2)}';

  String _serviceTimeLabel() {
    final type = _bookingType.trim().toLowerCase();
    if (type.contains('instant')) {
      return 'This is instant booking maid will arrive after 30 min of booking';
    }
    return _serviceTime.isNotEmpty ? _serviceTime : 'Pending';
  }

  String _formatTimeSlot(String? rawSlot) {
    final raw = (rawSlot ?? '').trim();
    if (raw.isEmpty) return '';

    String formatSingleTime(String input) {
      final cleaned = input.trim();
      if (cleaned.isEmpty) return '';

      final match = RegExp(
        r'^(\d{1,2})(?::(\d{2}))?(?::\d{2})?\s*([AaPp][Mm])?$',
      ).firstMatch(cleaned);
      if (match == null) return cleaned;

      final hourRaw = int.tryParse(match.group(1) ?? '');
      final minute = int.tryParse(match.group(2) ?? '0') ?? 0;
      final meridiem = (match.group(3) ?? '').toUpperCase();
      if (hourRaw == null || minute < 0 || minute > 59) return cleaned;

      if (meridiem.isNotEmpty) {
        if (hourRaw < 1 || hourRaw > 12) return cleaned;
        return '$hourRaw:${minute.toString().padLeft(2, '0')} ${meridiem.toLowerCase()}';
      }

      if (hourRaw < 0 || hourRaw > 23) return cleaned;
      final hour12 = hourRaw % 12 == 0 ? 12 : hourRaw % 12;
      final amPm = hourRaw >= 12 ? 'pm' : 'am';
      return '$hour12:${minute.toString().padLeft(2, '0')} $amPm';
    }

    if (raw.contains('-')) {
      final range = raw.split('-');
      if (range.length == 2) {
        final start = formatSingleTime(range[0]);
        final end = formatSingleTime(range[1]);
        if (start.isNotEmpty && end.isNotEmpty) {
          return '$start - $end';
        }
      }
    }

    return formatSingleTime(raw);
  }

  int? _parseId(dynamic raw) {
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  void _openChat() {
    if (widget.bookingId == null || _partnerId == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Chat is not available yet.')),
      );
      return;
    }

    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => ChatRoomScreen(
          jobId: widget.bookingId!,
          partnerId: _partnerId,
          isPartner: false,
          title: _partnerName.isNotEmpty ? _partnerName : 'Partner',
          subtitle: _partnerPhone.isNotEmpty ? _partnerPhone : null,
          avatarUrl: _partnerPhotoUrl,
        ),
      ),
    );
  }

  Future<void> _openPaymentScreen() async {
    if (widget.bookingId == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Booking id not available for payment.')),
      );
      return;
    }

    await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => BookingPaymentScreen(
          bookingId: widget.bookingId!,
          totalAmount: _totalAmount,
          serviceCharge: _serviceCharge,
          gstAmount: _gstAmount,
          tipAmount: _tipAmount,
        ),
      ),
    );
  }

  // Payment button ONLY shows when booking is completed.
  bool get _isPaymentStatus => _status == 'completed';

  String _buttonLabel() {
    if (_status == 'cancelled') return 'Cancelled';
    if (_isPaymentStatus) return 'Pay Now';
    if (_status == 'in_progress') return 'Running...';
    return 'Track your Partner';
  }

  Color _buttonColor() {
    if (_isPaymentStatus) return const Color(0xFF27AE60);
    return primaryColor;
  }

  VoidCallback? _buttonAction() {
    if (_status == 'cancelled') return null;
    if (_isPaymentStatus) return _openPaymentScreen;
    if (_status == 'in_progress') return null;
    if (widget.bookingId == null) return null;
    return () => Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) => TrackYourPartner(
              bookingId: widget.bookingId!,
              customerName: _partnerName.isNotEmpty ? _partnerName : null,
              customerPhone: _partnerPhone.isNotEmpty ? _partnerPhone : null,
              statusLabel: _status,
              totalAmount: _totalAmount,
              address: _address.isNotEmpty ? _address : null,
              etaMinutes: _etaMinutes,
              serviceCharge: _serviceCharge,
              gstAmount: _gstAmount,
            ),
          ),
        );
  }

  void _showReceiptSheet() {
    final serviceAmount = _serviceCharge ?? (_totalAmount - _tipAmount);
    final rows = <Map<String, String>>[
      {'label': 'Service Amount', 'value': _currency(serviceAmount)},
      if (_tipAmount > 0) {'label': 'Tip', 'value': _currency(_tipAmount)},
      if ((_gstAmount ?? 0) > 0)
        {'label': 'GST', 'value': _currency(_gstAmount!)},
    ];

    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (ctx) {
        return SafeArea(
          child: Padding(
            padding: const EdgeInsets.fromLTRB(16, 16, 16, 20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Center(
                  child: Container(
                    width: 44,
                    height: 4,
                    decoration: BoxDecoration(
                      color: Colors.grey[300],
                      borderRadius: BorderRadius.circular(100),
                    ),
                  ),
                ),
                const SizedBox(height: 14),
                Text(
                  'Booking Receipt',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 18,
                    fontWeight: FontWeight.w700,
                    color: Colors.black87,
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  widget.bookingId != null
                      ? 'Booking #${widget.bookingId}'
                      : 'Booking details',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 12,
                    fontWeight: FontWeight.w500,
                    color: Colors.grey[600],
                  ),
                ),
                const SizedBox(height: 16),
                for (final row in rows)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Row(
                      children: [
                        Expanded(
                          child: Text(
                            row['label']!,
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 13,
                              fontWeight: FontWeight.w500,
                              color: Colors.black87,
                            ),
                          ),
                        ),
                        Text(
                          row['value']!,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 13,
                            fontWeight: FontWeight.w600,
                            color: Colors.black87,
                          ),
                        ),
                      ],
                    ),
                  ),
                if (_services.isNotEmpty) ...[
                  const Divider(height: 22),
                  Text(
                    'Services',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 13,
                      fontWeight: FontWeight.w700,
                      color: Colors.black87,
                    ),
                  ),
                  const SizedBox(height: 8),
                  ..._services.map((service) {
                    final name = (service['name'] ?? 'Service').toString();
                    return Padding(
                      padding: const EdgeInsets.only(bottom: 6),
                      child: Text(
                        '• $name',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 12,
                          color: Colors.black87,
                        ),
                      ),
                    );
                  }),
                ],
                const Divider(height: 24),
                Row(
                  children: [
                    Text(
                      'Total Paid',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 14,
                        fontWeight: FontWeight.w700,
                        color: primaryColor,
                      ),
                    ),
                    const Spacer(),
                    Text(
                      _currency(_totalAmount),
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 16,
                        fontWeight: FontWeight.w800,
                        color: primaryColor,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final pinDigits = _startPin.padRight(4, '-').split('');
    final headerColor = _status == 'completed'
        ? const Color(0xFF4CAF50)
        : primaryColor;

    return Scaffold(
      backgroundColor: Colors.grey[50],
      body: AppSafeArea(
        bottomPadding: false,
        child: Column(
          children: [
          // Header Section
          Container(
            width: double.infinity,
            padding: const EdgeInsets.fromLTRB(16, 20, 16, 32),
            decoration: BoxDecoration(
              color: headerColor,
              borderRadius: const BorderRadius.only(
                bottomLeft: Radius.circular(30),
                bottomRight: Radius.circular(30),
              ),
            ),
            child: Column(
              children: [
                Row(
                  children: [
                    IconButton(
                      icon: const Icon(Icons.arrow_back, color: Colors.white),
                      onPressed: () => Navigator.pop(context),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Text(
                  _status == 'completed'
                      ? 'Booking Completed'
                      : _status == 'cancelled'
                      ? 'Booking Cancelled'
                      : 'Booking Confirmed',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 24,
                    fontWeight: FontWeight.w700,
                    color: Colors.white,
                  ),
                ),
                const SizedBox(height: 20),
                Container(
                  width: 80,
                  height: 80,
                  decoration: BoxDecoration(
                    color: Colors.white,
                    shape: BoxShape.circle,
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(0.1),
                        blurRadius: 10,
                        offset: const Offset(0, 4),
                      ),
                    ],
                  ),
                  child: const Icon(Icons.check, color: primaryColor, size: 48),
                ),
                const SizedBox(height: 16),
                Text(
                  _status == 'in_progress'
                      ? 'Service in progress'
                      : _status == 'completed'
                      ? 'Service completed'
                      : _status == 'cancelled'
                      ? 'This booking was cancelled'
                      : 'Your Maid is on the way',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 16,
                    fontWeight: FontWeight.w500,
                    color: Colors.white,
                  ),
                ),
              ],
            ),
          ),

          // Content Section
          Expanded(
            child: _isLoading
                ? Center(child: SpinKitWave(color: primaryColor, size: 30.0))
                : SingleChildScrollView(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        if (_partnerName.isNotEmpty) ...[
                          Text(
                            'Your Partner',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 16,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          const SizedBox(height: 12),
                          Container(
                            padding: const EdgeInsets.all(16),
                            decoration: BoxDecoration(
                              color: Colors.white,
                              borderRadius: BorderRadius.circular(16),
                              boxShadow: [
                                BoxShadow(
                                  color: Colors.black.withOpacity(0.05),
                                  blurRadius: 10,
                                ),
                              ],
                            ),
                            child: Column(
                              children: [
                                Row(
                                  children: [
                                    CircleAvatar(
                                      radius: 28,
                                      backgroundColor: Colors.grey[300],
                                      backgroundImage: _partnerPhotoUrl != null
                                          ? NetworkImage(_partnerPhotoUrl!)
                                          : null,
                                      child: _partnerPhotoUrl == null
                                          ? Icon(
                                              Icons.person,
                                              color: Colors.grey[600],
                                              size: 32,
                                            )
                                          : null,
                                    ),
                                    const SizedBox(width: 12),
                                    Expanded(
                                      child: Column(
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
                                        children: [
                                          Text(
                                            _partnerName,
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 16,
                                              fontWeight: FontWeight.w600,
                                            ),
                                          ),
                                          const SizedBox(height: 4),
                                          Row(
                                            children: [
                                              const Icon(
                                                Icons.star,
                                                color: Colors.amber,
                                                size: 14,
                                              ),
                                              const SizedBox(width: 4),
                                              Text(
                                                _partnerRating.toStringAsFixed(
                                                  1,
                                                ),
                                                style: TextStyle(
                                                  fontFamily: 'CenturyGothic',
                                                  fontSize: 12,
                                                  fontWeight: FontWeight.w600,
                                                ),
                                              ),
                                            ],
                                          ),
                                        ],
                                      ),
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 16),
                                Row(
                                  children: [
                                    Expanded(
                                      child: OutlinedButton.icon(
                                        onPressed: _partnerPhone.isNotEmpty
                                            ? _callPartner
                                            : null,
                                        icon: const Icon(
                                          Icons.call,
                                          size: 18,
                                          color: primaryColor,
                                        ),
                                        label: Text(
                                          'Call',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontWeight: FontWeight.w600,
                                            color: primaryColor,
                                          ),
                                        ),
                                        style: OutlinedButton.styleFrom(
                                          side: const BorderSide(
                                            color: primaryColor,
                                          ),
                                          shape: RoundedRectangleBorder(
                                            borderRadius: BorderRadius.circular(
                                              12,
                                            ),
                                          ),
                                          padding: const EdgeInsets.symmetric(
                                            vertical: 12,
                                          ),
                                        ),
                                      ),
                                    ),
                                    const SizedBox(width: 12),
                                    Expanded(
                                      child: ElevatedButton.icon(
                                        onPressed: _openChat,
                                        icon: const Icon(
                                          Icons.chat_bubble_outline,
                                          size: 18,
                                          color: Colors.white,
                                        ),
                                        label: Text(
                                          'Chat',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontWeight: FontWeight.w600,
                                            color: Colors.white,
                                          ),
                                        ),
                                        style: ElevatedButton.styleFrom(
                                          backgroundColor: primaryColor,
                                          elevation: 0,
                                          shape: RoundedRectangleBorder(
                                            borderRadius: BorderRadius.circular(
                                              12,
                                            ),
                                          ),
                                          padding: const EdgeInsets.symmetric(
                                            vertical: 12,
                                          ),
                                        ),
                                      ),
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 20),
                        ],

                        // // Map Tracking Section
                        // Container(
                        //   height: 180,
                        //   decoration: BoxDecoration(
                        //     color: Colors.white,
                        //     borderRadius: BorderRadius.circular(16),
                        //     boxShadow: [
                        //       BoxShadow(
                        //         color: Colors.black.withOpacity(0.05),
                        //         blurRadius: 10,
                        //       ),
                        //     ],
                        //   ),
                        //   child: Stack(
                        //     children: [
                        //       ClipRRect(
                        //         borderRadius: BorderRadius.circular(16),
                        //         child: Container(
                        //           color: Colors.grey[300],
                        //           child: Center(
                        //             child: Icon(Icons.map_outlined,
                        //                 size: 48, color: Colors.grey[500]),
                        //           ),
                        //         ),
                        //       ),
                        //       Positioned(
                        //         bottom: 0,
                        //         left: 0,
                        //         right: 0,
                        //         child: Container(
                        //           padding: const EdgeInsets.all(16),
                        //           decoration: BoxDecoration(
                        //             color: Colors.white.withOpacity(0.95),
                        //             borderRadius: const BorderRadius.only(
                        //               bottomLeft: Radius.circular(16),
                        //               bottomRight: Radius.circular(16),
                        //             ),
                        //           ),
                        //           child: Column(
                        //             children: [
                        //               Row(
                        //                 mainAxisAlignment:
                        //                     MainAxisAlignment.spaceBetween,
                        //                 children: [
                        //                   Text('Track your maid',
                        //                       style: GoogleFonts.inter(
                        //                           fontSize: 14,
                        //                           fontWeight: FontWeight.w600)),
                        //                   Text(
                        //                     _etaMinutes != null
                        //                         ? '$_etaMinutes mins away'
                        //                         : 'On the way',
                        //                     style: GoogleFonts.inter(
                        //                       fontSize: 12,
                        //                       color: primaryColor,
                        //                       fontWeight: FontWeight.w600,
                        //                     ),
                        //                   ),
                        //                 ],
                        //               ),
                        //               const SizedBox(height: 8),
                        //               LinearProgressIndicator(
                        //                 value: _status == 'in_progress'
                        //                     ? 0.9
                        //                     : _status == 'completed'
                        //                         ? 1.0
                        //                         : 0.5,
                        //                 backgroundColor: Colors.grey[200],
                        //                 valueColor:
                        //                     const AlwaysStoppedAnimation<Color>(
                        //                         primaryColor),
                        //                 minHeight: 4,
                        //                 borderRadius: BorderRadius.circular(2),
                        //               ),
                        //             ],
                        //           ),
                        //         ),
                        //       ),
                        //     ],
                        //   ),
                        // ),
                        const SizedBox(height: 20),

                        // Service Start PIN (hide once service is running or completed)
                        if (_status != 'in_progress' &&
                            _status != 'completed' &&
                            _status != 'cancelled')
                          Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(20),
                            decoration: BoxDecoration(
                              color: lightPurpleBg,
                              borderRadius: BorderRadius.circular(16),
                            ),
                            child: Column(
                              children: [
                                Text(
                                  'SERVICE START PIN',
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 14,
                                    fontWeight: FontWeight.w700,
                                    color: primaryColor,
                                    letterSpacing: 1.2,
                                  ),
                                ),
                                const SizedBox(height: 16),
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    _buildPinBox(pinDigits[0]),
                                    const SizedBox(width: 12),
                                    _buildPinBox(pinDigits[1]),
                                    const SizedBox(width: 12),
                                    _buildPinBox(pinDigits[2]),
                                    const SizedBox(width: 12),
                                    _buildPinBox(pinDigits[3]),
                                  ],
                                ),
                                const SizedBox(height: 16),
                                Text(
                                  'Share the PIN with the maid when she\ncomes to start the service',
                                  textAlign: TextAlign.center,
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 12,
                                    color: primaryColor.withValues(alpha: 0.7),
                                  ),
                                ),
                              ],
                            ),
                          ),

                        const SizedBox(height: 20),

                        if (_services.isNotEmpty) ...[
                          Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(16),
                            decoration: BoxDecoration(
                              color: Colors.white,
                              borderRadius: BorderRadius.circular(16),
                              boxShadow: [
                                BoxShadow(
                                  color: Colors.black.withOpacity(0.05),
                                  blurRadius: 10,
                                ),
                              ],
                            ),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'Booked Services',
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 13,
                                    fontWeight: FontWeight.w700,
                                    color: Colors.black87,
                                  ),
                                ),
                                const SizedBox(height: 10),
                                ..._services.map((service) {
                                  final name = (service['name'] ?? 'Service').toString();
                                  final price = service['price'];
                                  final hasPrice = price is num || double.tryParse(price?.toString() ?? '') != null;

                                  return Padding(
                                    padding: const EdgeInsets.only(bottom: 8),
                                    child: Row(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      children: [
                                        Container(
                                          width: 8,
                                          height: 8,
                                          margin: const EdgeInsets.only(top: 6),
                                          decoration: const BoxDecoration(
                                            color: primaryColor,
                                            shape: BoxShape.circle,
                                          ),
                                        ),
                                        const SizedBox(width: 10),
                                        Expanded(
                                          child: Text(
                                            name,
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 13,
                                              fontWeight: FontWeight.w500,
                                              color: Colors.black87,
                                            ),
                                          ),
                                        ),
                                        if (hasPrice)
                                          Text(
                                            price is num
                                                ? _currency(price.toDouble())
                                                : _currency(double.tryParse(price.toString()) ?? 0),
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 13,
                                              fontWeight: FontWeight.w600,
                                              color: Colors.black87,
                                            ),
                                          ),
                                      ],
                                    ),
                                  );
                                }),
                              ],
                            ),
                          ),
                          const SizedBox(height: 20),
                        ],

                        // Location Details
                        Container(
                          padding: const EdgeInsets.all(16),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(16),
                            boxShadow: [
                              BoxShadow(
                                color: Colors.black.withOpacity(0.05),
                                blurRadius: 10,
                              ),
                            ],
                          ),
                          child: Column(
                            children: [
                              Row(
                                children: [
                                  Icon(
                                    Icons.location_on_outlined,
                                    color: Colors.grey[600],
                                    size: 20,
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment:
                                          CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          'Location',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontSize: 12,
                                            color: Colors.grey[600],
                                          ),
                                        ),
                                        const SizedBox(height: 2),
                                        Text(
                                          _address.isNotEmpty
                                              ? _address
                                              : 'Loading...',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontSize: 13,
                                            fontWeight: FontWeight.w600,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  Icon(
                                    Icons.chevron_right,
                                    color: Colors.grey[400],
                                  ),
                                ],
                              ),
                              Padding(
                                padding: const EdgeInsets.symmetric(
                                  vertical: 12,
                                ),
                                child: Divider(
                                  height: 1,
                                  color: Colors.grey[200],
                                ),
                              ),
                              Row(
                                children: [
                                  Icon(
                                    Icons.access_time,
                                    color: Colors.grey[600],
                                    size: 20,
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment:
                                          CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          'Service time',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontSize: 12,
                                            color: Colors.grey[600],
                                          ),
                                        ),
                                        const SizedBox(height: 2),
                                        Text(
                                          _serviceTimeLabel(),
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontSize: 13,
                                            fontWeight: FontWeight.w600,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                ],
                              ),
                              Padding(
                                padding: const EdgeInsets.symmetric(
                                  vertical: 12,
                                ),
                                child: Divider(
                                  height: 1,
                                  color: Colors.grey[200],
                                ),
                              ),
                              Row(
                                children: [
                                  Icon(
                                    Icons.currency_rupee,
                                    color: Colors.grey[600],
                                    size: 20,
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment:
                                          CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          'Total',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontSize: 12,
                                            color: Colors.grey[600],
                                          ),
                                        ),
                                        const SizedBox(height: 2),
                                        Text(
                                          '₹${_totalAmount.toStringAsFixed(2)}',
                                          style: TextStyle(
                                            fontFamily: 'CenturyGothic',
                                            fontSize: 13,
                                            fontWeight: FontWeight.w600,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  GestureDetector(
                                    onTap: _showReceiptSheet,
                                    child: Text(
                                      'View Receipt',
                                      style: TextStyle(
                                        fontFamily: 'CenturyGothic',
                                        fontSize: 13,
                                        color: primaryColor,
                                        fontWeight: FontWeight.w600,
                                      ),
                                    ),
                                  ),
                                ],
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 100),
                      ],
                    ),
                  ),
          ),
        ],
        ),
      ),
      bottomNavigationBar: Container(
        color: Colors.white,
        padding: const EdgeInsets.all(16),
        child: SafeArea(
          child: Row(
            children: [
              if (_status != 'completed' && _status != 'cancelled')
                Expanded(
                  child: OutlinedButton(
                    onPressed: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) =>
                              CancelBookingScreen(bookingId: widget.bookingId),
                        ),
                      );
                    },
                    style: OutlinedButton.styleFrom(
                      side: BorderSide(color: primaryColor.withOpacity(0.3)),
                      backgroundColor: lightPurpleBg,
                      padding: const EdgeInsets.symmetric(vertical: 16),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                    ),
                    child: Text(
                      'Cancel',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        color: primaryColor,
                        fontWeight: FontWeight.w600,
                        fontSize: 15,
                      ),
                    ),
                  ),
                ),
              if (_status != 'completed' && _status != 'cancelled')
                const SizedBox(width: 12),
              Expanded(
                flex: 2,
                child: ElevatedButton(
                  onPressed: _buttonAction(),
                  style: ElevatedButton.styleFrom(
                    backgroundColor: _buttonColor(),
                    disabledBackgroundColor: const Color(0xFFE8E6EE),
                    disabledForegroundColor: const Color(0xFF7A7A7A),
                    padding: const EdgeInsets.symmetric(vertical: 16),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(12),
                    ),
                    elevation: 0,
                  ),
                  child: Text(
                    _buttonLabel(),
                    style: const TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: Colors.white,
                      fontWeight: FontWeight.w600,
                      fontSize: 15,
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildPinBox(String digit) {
    return Container(
      width: 50,
      height: 50,
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        boxShadow: [
          BoxShadow(color: Colors.black.withOpacity(0.05), blurRadius: 4),
        ],
      ),
      child: Center(
        child: Text(
          digit,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 24,
            fontWeight: FontWeight.w700,
            color: primaryColor,
          ),
        ),
      ),
    );
  }
}

class BookingPaymentScreen extends StatefulWidget {
  final int bookingId;
  final double totalAmount;
  final double? serviceCharge;
  final double? gstAmount;
  final double tipAmount;

  const BookingPaymentScreen({
    super.key,
    required this.bookingId,
    required this.totalAmount,
    this.serviceCharge,
    this.gstAmount,
    required this.tipAmount,
  });

  @override
  State<BookingPaymentScreen> createState() => _BookingPaymentScreenState();
}

class _BookingPaymentScreenState extends State<BookingPaymentScreen> {
  static const _primaryColor = Color(0xFF7D42F1);
  static const _green = Color(0xFF27AE60);
  static const _rzpKeyId = 'rzp_test_Sv7rceeomWnFgd';

  late Razorpay _razorpay;
  bool _isProcessing = false;
  bool _paymentDone = false;
  String? _paymentId;

  @override
  void initState() {
    super.initState();
    _razorpay = Razorpay();
    _razorpay.on(Razorpay.EVENT_PAYMENT_SUCCESS, _onSuccess);
    _razorpay.on(Razorpay.EVENT_PAYMENT_ERROR, _onError);
    _razorpay.on(Razorpay.EVENT_EXTERNAL_WALLET, _onExternalWallet);
  }

  @override
  void dispose() {
    _razorpay.clear();
    super.dispose();
  }

  void _onSuccess(PaymentSuccessResponse res) {
    if (!mounted) return;
    setState(() {
      _isProcessing = false;
      _paymentDone = true;
      _paymentId = res.paymentId;
    });
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text('Payment successful! ID: ${res.paymentId}'),
        backgroundColor: _green,
      ),
    );
  }

  void _onError(PaymentFailureResponse res) {
    if (!mounted) return;
    setState(() => _isProcessing = false);
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(res.message?.isNotEmpty == true ? res.message! : 'Payment failed. Try again.'),
        backgroundColor: Colors.red,
      ),
    );
  }

  void _onExternalWallet(ExternalWalletResponse res) {
    if (!mounted) return;
    setState(() => _isProcessing = false);
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('Wallet selected: ${res.walletName}')),
    );
  }

  void _startPayment() {
    setState(() => _isProcessing = true);
    final options = <String, dynamic>{
      'key': _rzpKeyId,
      'amount': (widget.totalAmount * 100).toInt(),
      'currency': 'INR',
      'name': 'Book My Maid',
      'description': 'Booking #${widget.bookingId}',
      'prefill': {'contact': '', 'email': ''},
      'theme': {'color': '#7D42F1'},
    };
    try {
      _razorpay.open(options);
    } catch (e) {
      setState(() => _isProcessing = false);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Could not open payment: $e')),
      );
    }
  }

  String _currency(double v) => '₹${v.toStringAsFixed(2)}';

  @override
  Widget build(BuildContext context) {
    final rows = <Map<String, String>>[
      {'label': 'Service Amount', 'value': _currency(widget.serviceCharge ?? (widget.totalAmount - widget.tipAmount))},
      if (widget.tipAmount > 0) {'label': 'Tip', 'value': _currency(widget.tipAmount)},
      if ((widget.gstAmount ?? 0) > 0) {'label': 'GST', 'value': _currency(widget.gstAmount!)},
    ];

    return Scaffold(
      backgroundColor: Colors.grey[50],
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        iconTheme: const IconThemeData(color: Colors.black87),
        title: const Text(
          'Payment',
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: Colors.black87,
          ),
        ),
      ),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // ── Payment success banner ──────────────────────────────
            if (_paymentDone) ...[
              Container(
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: _green.withValues(alpha: 0.1),
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: _green),
                ),
                child: Row(
                  children: [
                    const Icon(Icons.check_circle, color: _green, size: 28),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text('Payment Successful!',
                              style: TextStyle(fontFamily: 'CenturyGothic', fontWeight: FontWeight.w700, color: _green, fontSize: 15)),
                          if (_paymentId != null)
                            Text('ID: $_paymentId',
                                style: const TextStyle(fontFamily: 'CenturyGothic', fontSize: 11, color: Colors.black54)),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 16),
            ],

            // ── Amount card ─────────────────────────────────────────
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(14),
                border: Border.all(color: Colors.grey.shade200),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Booking #${widget.bookingId}',
                    style: const TextStyle(fontFamily: 'CenturyGothic', fontSize: 13, fontWeight: FontWeight.w600, color: Colors.black54),
                  ),
                  const SizedBox(height: 14),
                  for (final row in rows)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 10),
                      child: Row(
                        children: [
                          Expanded(
                            child: Text(
                              row['label']!,
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                fontSize: 14,
                                color: Colors.black87,
                              ),
                            ),
                          ),
                          Text(
                            row['value']!,
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                              color: Colors.black87,
                            ),
                          ),
                        ],
                      ),
                    ),
                  const Divider(height: 24),
                  Row(
                    children: [
                      const Text(
                        'Total Amount',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 15,
                          fontWeight: FontWeight.w700,
                          color: _primaryColor,
                        ),
                      ),
                      const Spacer(),
                      Text(
                        _currency(widget.totalAmount),
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 17,
                          fontWeight: FontWeight.w800,
                          color: _primaryColor,
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const Spacer(),
            // ── Pay / Success button ────────────────────────────────
            ElevatedButton(
              onPressed: _paymentDone ? () => Navigator.pop(context) : (_isProcessing ? null : _startPayment),
              style: ElevatedButton.styleFrom(
                backgroundColor: _paymentDone ? _green : _primaryColor,
                disabledBackgroundColor: _primaryColor.withValues(alpha: 0.6),
                padding: const EdgeInsets.symmetric(vertical: 16),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(12),
                ),
                elevation: 0,
              ),
              child: _isProcessing
                  ? const SizedBox(
                      height: 22,
                      width: 22,
                      child: CircularProgressIndicator(color: Colors.white, strokeWidth: 2.5),
                    )
                  : Text(
                      _paymentDone ? 'Done' : 'Pay ₹${widget.totalAmount.toStringAsFixed(0)}',
                      style: const TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 16,
                        fontWeight: FontWeight.w700,
                        color: Colors.white,
                      ),
                    ),
            ),
            const SizedBox(height: 8),
            if (!_paymentDone)
              TextButton(
                onPressed: () => Navigator.pop(context),
                child: const Text(
                  'Pay Later',
                  style: TextStyle(fontFamily: 'CenturyGothic', color: Colors.black54),
                ),
              ),
          ],
        ),
      ),
    );
  }
}
