import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/getbookingdetails_models.dart'
    as booking_details_model;
import 'package:maid_app/screens/chat_room_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class PartnerOngoingJobScreen extends StatefulWidget {
  final int bookingId;

  const PartnerOngoingJobScreen({super.key, required this.bookingId});

  @override
  State<PartnerOngoingJobScreen> createState() =>
      _PartnerOngoingJobScreenState();
}

class _PartnerOngoingJobScreenState extends State<PartnerOngoingJobScreen> {
  static const Color _primaryColor = Color(0xFF7D42F1);
  static const Color _softPurple = Color(0xFFF2ECFF);

  booking_details_model.Data? _job;
  bool _loading = false;
  String? _error;
  bool _isStarting = false;
  bool _isCancelling = false;
  bool _isCompleting = false;

  void _openChat() {
    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => ChatRoomScreen(
          jobId: widget.bookingId,
          partnerId: null,
          isPartner: true,
          title: (_job?.customer?.name ?? 'Customer').trim().isEmpty
              ? 'Customer'
              : (_job?.customer?.name ?? 'Customer').trim(),
          subtitle: (_job?.customer?.phone ?? '').trim().isEmpty
              ? null
              : (_job?.customer?.phone ?? '').trim(),
          avatarUrl: _resolvePhotoUrl(_job?.customer?.photoUrl),
        ),
      ),
    );
  }

  @override
  void initState() {
    super.initState();
    _loadJob();
  }

  Future<void> _loadJob() async {
    if (widget.bookingId <= 0) {
      setState(() => _error = 'Missing booking id.');
      return;
    }

    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        if (!mounted) return;
        setState(() {
          _loading = false;
          _error = 'Missing partner token. Please log in again.';
        });
        return;
      }

      final response = await AuthApi.getPartnerBookingDetails(
        token: token,
        bookingId: widget.bookingId,
      );

      if (!mounted) return;

      setState(() {
        _job = response.data;
        _loading = false;
        if (response.success != true && response.data == null) {
          _error = 'Unable to load ongoing job details.';
        }
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = 'Failed to load ongoing job details.';
      });
    }
  }

  /// Show a dialog to enter the 4-digit start PIN, then call verify-pin API
  Future<void> _startJob() async {
    final pinController = TextEditingController();
    final pin = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(
          'Enter Start PIN',
          style: GoogleFonts.inter(fontWeight: FontWeight.w700),
        ),
        content: TextField(
          controller: pinController,
          keyboardType: TextInputType.number,
          maxLength: 4,
          decoration: const InputDecoration(
            hintText: '4-digit PIN from customer',
            border: OutlineInputBorder(),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cancel'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(ctx, pinController.text),
            style: ElevatedButton.styleFrom(backgroundColor: _primaryColor),
            child: const Text('Verify', style: TextStyle(color: Colors.white)),
          ),
        ],
      ),
    );

    if (pin == null || pin.length != 4) return;

    setState(() => _isStarting = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null) return;

      final response = await AuthApi.partnerVerifyStartPin(
        token: token,
        bookingId: widget.bookingId,
        pin: pin,
      );

      if (!mounted) return;

      if (response['success'] == true) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(response['message'] ?? 'Service started!'),
            backgroundColor: Colors.green,
          ),
        );
        _loadJob(); // Refresh to show in_progress state
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(response['message'] ?? 'Invalid PIN'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
        );
      }
    } finally {
      if (mounted) setState(() => _isStarting = false);
    }
  }

  /// Complete the service (mark as done)
  Future<void> _completeJob() async {
    final confirm = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(
          'Complete Service?',
          style: GoogleFonts.inter(fontWeight: FontWeight.w700),
        ),
        content: const Text('Mark this service as completed?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: const Text('No'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(ctx, true),
            style: ElevatedButton.styleFrom(backgroundColor: _primaryColor),
            child: const Text(
              'Complete',
              style: TextStyle(color: Colors.white),
            ),
          ),
        ],
      ),
    );

    if (confirm != true) return;

    setState(() => _isCompleting = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null) return;

      final response = await AuthApi.partnerCompleteService(
        token: token,
        bookingId: widget.bookingId,
      );

      if (!mounted) return;

      if (response['success'] == true) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(response['message'] ?? 'Service completed!'),
            backgroundColor: Colors.green,
          ),
        );
        Navigator.pop(context, true); // Pop with result to refresh parent
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(response['message'] ?? 'Failed to complete'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
        );
      }
    } finally {
      if (mounted) setState(() => _isCompleting = false);
    }
  }

  /// Reject/cancel the job
  Future<void> _cancelJob() async {
    final confirm = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(
          'Cancel Job?',
          style: GoogleFonts.inter(fontWeight: FontWeight.w700),
        ),
        content: const Text(
          'Are you sure you want to cancel this job? It will be returned to available jobs.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: const Text('No'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(ctx, true),
            style: ElevatedButton.styleFrom(backgroundColor: Colors.red),
            child: const Text(
              'Cancel Job',
              style: TextStyle(color: Colors.white),
            ),
          ),
        ],
      ),
    );

    if (confirm != true) return;

    setState(() => _isCancelling = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null) return;

      final response = await AuthApi.rejectPartnerBooking(
        token: token,
        bookingId: widget.bookingId,
        reason: 'partner_cancelled',
      );

      if (!mounted) return;

      if (response['success'] == true) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(response['message'] ?? 'Job cancelled'),
            backgroundColor: Colors.orange,
          ),
        );
        Navigator.pop(context, true);
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(response['message'] ?? 'Failed to cancel'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
        );
      }
    } finally {
      if (mounted) setState(() => _isCancelling = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final customerName = (_job?.customer?.name ?? 'Customer').trim();
    final customerPhone = (_job?.customer?.phone ?? '').trim();
    final service = _serviceLabel(_job);
    final dateTime = _dateTimeLabel(_job);
    final amount = (_job?.total ?? 0).toStringAsFixed(2);
    final address = (_job?.workLocation?.fullAddress ?? 'Location unavailable')
        .trim();
    final photoUrl = _resolvePhotoUrl(_job?.customer?.photoUrl);

    return Scaffold(
      backgroundColor: const Color(0xFFF7F4FF),
      appBar: AppBar(
        backgroundColor: Colors.transparent,
        elevation: 0,
        leading: IconButton(
          onPressed: () => Navigator.pop(context),
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
        ),
        title: Text(
          'Ongoing Job',
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: Colors.black87,
          ),
        ),
        centerTitle: false,
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(16, 4, 16, 22),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              // top loading indicator removed as requested
              if (_error != null)
                Container(
                  margin: const EdgeInsets.only(bottom: 12),
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(
                    color: Colors.red.shade50,
                    borderRadius: BorderRadius.circular(10),
                    border: Border.all(color: Colors.red.shade200),
                  ),
                  child: Text(
                    _error!,
                    style: GoogleFonts.inter(
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                      color: Colors.red.shade700,
                    ),
                  ),
                ),
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: const Color(0xFFFFEEE9),
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Row(
                  children: [
                    Container(
                      width: 30,
                      height: 30,
                      decoration: const BoxDecoration(
                        color: Color(0xFFFF6D45),
                        shape: BoxShape.circle,
                      ),
                      child: const Icon(
                        Icons.check,
                        color: Colors.white,
                        size: 16,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'Job Accepted!',
                            style: GoogleFonts.inter(
                              fontSize: 16,
                              fontWeight: FontWeight.w700,
                              color: const Color(0xFFDD5327),
                            ),
                          ),
                          Text(
                            'You are scheduled to start this task soon.',
                            style: GoogleFonts.inter(
                              fontSize: 12,
                              color: Colors.black54,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Row(
                  children: [
                    CircleAvatar(
                      radius: 24,
                      backgroundColor: _softPurple,
                      backgroundImage: photoUrl == null
                          ? null
                          : NetworkImage(photoUrl),
                      child: photoUrl == null
                          ? const Icon(Icons.person, color: _primaryColor)
                          : null,
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            customerName.isEmpty ? 'Customer' : customerName,
                            style: GoogleFonts.inter(
                              fontSize: 18,
                              fontWeight: FontWeight.w700,
                              color: Colors.black87,
                            ),
                          ),
                          Text(
                            customerPhone.isEmpty
                                ? 'Customer details'
                                : customerPhone,
                            style: GoogleFonts.inter(
                              fontSize: 12,
                              color: Colors.black54,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton.icon(
                      onPressed: customerPhone.isEmpty
                          ? null
                          : () async {
                              final uri = Uri(scheme: 'tel', path: customerPhone);
                              if (await canLaunchUrl(uri)) {
                                await launchUrl(uri);
                              }
                            },
                      icon: const Icon(Icons.phone, size: 16),
                      label: const Text('Call'),
                      style: OutlinedButton.styleFrom(
                        foregroundColor: _primaryColor,
                        side: BorderSide(
                          color: _primaryColor.withOpacity(0.35),
                        ),
                        backgroundColor: Colors.white,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: ElevatedButton.icon(
                      onPressed: _openChat,
                      icon: const Icon(Icons.chat_bubble, size: 16),
                      label: const Text('Chat'),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: _primaryColor,
                        foregroundColor: Colors.white,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(14),
                        ),
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              Container(
                height: 132,
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(18),
                  gradient: const LinearGradient(
                    colors: [Color(0xFF9DEAFF), Color(0xFF6CD9EF)],
                    begin: Alignment.topLeft,
                    end: Alignment.bottomRight,
                  ),
                ),
                child: const Center(
                  child: Icon(Icons.location_on, size: 64, color: Colors.white),
                ),
              ),
              const SizedBox(height: 8),
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Text(
                  address.isEmpty ? 'Location unavailable' : address,
                  style: GoogleFonts.inter(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                    color: Colors.black87,
                  ),
                ),
              ),
              const SizedBox(height: 10),
              IntrinsicHeight(
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Expanded(child: _infoCard('Task Type', service)),
                    const SizedBox(width: 10),
                    Expanded(child: _infoCard('Date & Time', dateTime)),
                  ],
                ),
              ),
              const SizedBox(height: 10),
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Estimated Earnings',
                          style: GoogleFonts.inter(
                            fontSize: 12,
                            color: Colors.black54,
                          ),
                        ),
                        Text(
                          '₹$amount',
                          style: GoogleFonts.inter(
                            fontSize: 24,
                            fontWeight: FontWeight.w700,
                            color: const Color(0xFFDB4A20),
                          ),
                        ),
                      ],
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 6,
                      ),
                      decoration: BoxDecoration(
                        color: _softPurple,
                        borderRadius: BorderRadius.circular(20),
                      ),
                      child: Text(
                        'VERIFIED',
                        style: GoogleFonts.inter(
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                          color: _primaryColor,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 16),
              // Show "Start Job" or "Complete Job" based on booking status
              if (_job?.status?.toLowerCase() != 'in_progress')
                ElevatedButton(
                  onPressed: _isStarting ? null : _startJob,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: _primaryColor,
                    foregroundColor: Colors.white,
                    elevation: 0,
                    minimumSize: const Size(double.infinity, 52),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(28),
                    ),
                  ),
                  child: _isStarting
                      ? SpinKitWave(color: Colors.white, size: 22.0)
                      : Text(
                          'Start Job',
                          style: GoogleFonts.inter(
                            fontSize: 16,
                            fontWeight: FontWeight.w700,
                            color: Colors.white,
                          ),
                        ),
                ),
              if (_job?.status?.toLowerCase() == 'in_progress')
                ElevatedButton(
                  onPressed: _isCompleting ? null : _completeJob,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: Colors.green,
                    foregroundColor: Colors.white,
                    elevation: 0,
                    minimumSize: const Size(double.infinity, 52),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(28),
                    ),
                  ),
                  child: _isCompleting
                      ? SpinKitWave(color: Colors.white, size: 22.0)
                      : Text(
                          'Complete Job',
                          style: GoogleFonts.inter(
                            fontSize: 16,
                            fontWeight: FontWeight.w700,
                            color: Colors.white,
                          ),
                        ),
                ),
              const SizedBox(height: 10),
              OutlinedButton(
                onPressed: _isCancelling ? null : _cancelJob,
                style: OutlinedButton.styleFrom(
                  minimumSize: const Size(double.infinity, 50),
                  side: BorderSide(color: _primaryColor.withOpacity(0.35)),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(28),
                  ),
                  backgroundColor: Colors.white,
                ),
                child: _isCancelling
                    ? SpinKitWave(color: _primaryColor, size: 22.0)
                    : Text(
                        'Cancel Job',
                        style: GoogleFonts.inter(
                          fontSize: 15,
                          fontWeight: FontWeight.w600,
                          color: _primaryColor,
                        ),
                      ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _infoCard(String title, String value) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(14),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: GoogleFonts.inter(fontSize: 12, color: Colors.black54),
          ),
          const SizedBox(height: 4),
          Text(
            value,
            style: GoogleFonts.inter(
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: Colors.black87,
            ),
          ),
        ],
      ),
    );
  }

  String _serviceLabel(booking_details_model.Data? data) {
    final services = data?.services ?? <booking_details_model.Service>[];
    final names = services
        .map((s) => (s.name ?? '').trim())
        .where((name) => name.isNotEmpty)
        .toList();
    if (names.isNotEmpty) return names.join(' + ');
    final serviceType = (data?.serviceType ?? '').trim();
    return serviceType.isEmpty ? 'Service' : serviceType;
  }

  String _dateTimeLabel(booking_details_model.Data? data) {
    final parsed =
        data?.scheduledDate ?? data?.startDate ?? _parseDateLabel(data?.date);
    final time = _formatTimeSlot(data?.timeSlot);

    if (parsed == null && time.isEmpty) {
      final recurringDays = _selectedDaysLabel(data?.selectedDays);
      return recurringDays ?? 'Schedule not available';
    }

    if (parsed == null) return time;

    const months = <String>[
      'Jan',
      'Feb',
      'Mar',
      'Apr',
      'May',
      'Jun',
      'Jul',
      'Aug',
      'Sep',
      'Oct',
      'Nov',
      'Dec',
    ];

    final dateLabel = '${parsed.day} ${months[parsed.month - 1]}';
    if (time.isNotEmpty) return '$dateLabel, $time';

    final derivedTime = _formatTimeOfDay(parsed);
    if (derivedTime.isNotEmpty) return '$dateLabel, $derivedTime';

    final recurringDays = _selectedDaysLabel(data?.selectedDays);
    if (recurringDays != null) return '$dateLabel, $recurringDays';
    return dateLabel;
  }

  DateTime? _parseDateLabel(dynamic raw) {
    if (raw == null) return null;
    if (raw is DateTime) return raw;
    final value = raw.toString().trim();
    if (value.isEmpty) return null;

    // Try ISO first
    final iso = DateTime.tryParse(value);
    if (iso != null) return iso;

    // Try common formats: dd-MM-yyyy, dd/MM/yyyy, yyyy-MM-dd with optional time
    // Regex covers optional time part: HH:mm or H:m:s
    final dmy = RegExp(r'^(\d{1,2})[\/-](\d{1,2})[\/-](\d{4})(?:[ T](\d{1,2}):(\d{2})(?::(\d{2}))?)?\$');
    final ymd = RegExp(r'^(\d{4})[\/-](\d{1,2})[\/-](\d{1,2})(?:[ T](\d{1,2}):(\d{2})(?::(\d{2}))?)?\$');

    var m = dmy.firstMatch(value);
    if (m != null) {
      final day = int.tryParse(m.group(1) ?? '0') ?? 0;
      final month = int.tryParse(m.group(2) ?? '0') ?? 0;
      final year = int.tryParse(m.group(3) ?? '0') ?? 0;
      final hour = int.tryParse(m.group(4) ?? '0') ?? 0;
      final minute = int.tryParse(m.group(5) ?? '0') ?? 0;
      final second = int.tryParse(m.group(6) ?? '0') ?? 0;
      if (year > 0 && month > 0 && day > 0) {
        try {
          return DateTime(year, month, day, hour, minute, second);
        } catch (_) {}
      }
    }

    m = ymd.firstMatch(value);
    if (m != null) {
      final year = int.tryParse(m.group(1) ?? '0') ?? 0;
      final month = int.tryParse(m.group(2) ?? '0') ?? 0;
      final day = int.tryParse(m.group(3) ?? '0') ?? 0;
      final hour = int.tryParse(m.group(4) ?? '0') ?? 0;
      final minute = int.tryParse(m.group(5) ?? '0') ?? 0;
      final second = int.tryParse(m.group(6) ?? '0') ?? 0;
      if (year > 0 && month > 0 && day > 0) {
        try {
          return DateTime(year, month, day, hour, minute, second);
        } catch (_) {}
      }
    }

    return null;
  }

  String? _selectedDaysLabel(List<String>? selectedDays) {
    final days = (selectedDays ?? const <String>[])
        .map((d) => d.trim())
        .where((d) => d.isNotEmpty)
        .toList();
    if (days.isEmpty) return null;
    if (days.length == 7) return 'Everyday';
    return days.join(', ');
  }

  String _formatTimeSlot(String? raw) {
    final slot = (raw ?? '').trim();
    if (slot.isEmpty) return '';

    final range = slot.split('-').map((s) => s.trim()).toList();
    if (range.length >= 2) {
      final from = _formatSingleTime(range.first);
      final to = _formatSingleTime(range[1]);
      if (from.isNotEmpty && to.isNotEmpty) return '$from - $to';
      return slot;
    }

    final single = _formatSingleTime(slot);
    return single.isEmpty ? slot : single;
  }

  String _formatSingleTime(String input) {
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

  String _formatTimeOfDay(DateTime date) {
    final hour = date.hour;
    final minute = date.minute;
    if (hour == 0 && minute == 0) return '';
    final hour12 = hour % 12 == 0 ? 12 : hour % 12;
    final amPm = hour >= 12 ? 'pm' : 'am';
    return '$hour12:${minute.toString().padLeft(2, '0')} $amPm';
  }

  String? _resolvePhotoUrl(dynamic raw) {
    if (raw is String && raw.trim().isNotEmpty) {
      return ApiConstants.resolveStorageUrl(raw.trim());
    }
    return null;
  }
}
