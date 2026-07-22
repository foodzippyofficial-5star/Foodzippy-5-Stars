import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/models/getbookingdetails_models.dart'
    as booking_details_model;
import 'package:maid_app/api/models/getnearbyjobs_models.dart'
    as nearby_jobs_model;
import 'package:maid_app/screens/chat_room_screen.dart';
import 'package:maid_app/screens/partner_ongoing_job_screen.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class PartnerJobDetailsScreen extends StatefulWidget {
  final int bookingId;
  final nearby_jobs_model.Datum? job;

  const PartnerJobDetailsScreen({super.key, required this.bookingId, this.job});

  @override
  State<PartnerJobDetailsScreen> createState() =>
      _PartnerJobDetailsScreenState();
}

class _PartnerJobDetailsScreenState extends State<PartnerJobDetailsScreen> {
  booking_details_model.GetBookingDetails? _details;
  bool _loading = false;
  bool _actionLoading = false;
  bool _startJobLoading = false;
  String? _error;

  static const Color _primaryColor = Color(0xFF7B61FF);
  static const Color _softPurple = Color(0xFFF3E8FF);

  @override
  void initState() {
    super.initState();
    _loadDetails();
  }

  Future<void> _loadDetails() async {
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

      final details = await AuthApi.getPartnerBookingDetails(
        token: token,
        bookingId: widget.bookingId,
      );

      if (!mounted) return;

      setState(() {
        _details = details;
        _loading = false;
        if (details.success != true && details.data == null) {
          _error = 'Unable to load job details.';
        }
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = 'Failed to load job details.';
      });
    }
  }


  Future<void> _acceptBooking() async {
    if (_actionLoading || widget.bookingId <= 0) return;

    setState(() => _actionLoading = true);

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        if (!mounted) return;
        setState(() => _actionLoading = false);
        _showSnack('Missing partner token. Please log in again.');
        return;
      }

      final response = await AuthApi.acceptPartnerBooking(
        token: token,
        bookingId: widget.bookingId,
      );

      if (!mounted) return;

      final responseData = response['data'];
      final acceptedStatus = (responseData is Map<String, dynamic>)
          ? (responseData['status'] ?? '').toString().toLowerCase().trim()
          : '';
      final acceptedBookingId = (responseData is Map<String, dynamic>)
          ? ((responseData['booking_id'] is num)
                ? (responseData['booking_id'] as num).toInt()
                : int.tryParse(
                        (responseData['booking_id'] ?? '').toString().trim(),
                      ) ??
                      widget.bookingId)
          : widget.bookingId;

      final success =
          response['success'] == true ||
          response['status'] == 'success' ||
          response['status'] == 'accepted' ||
          acceptedStatus == 'accepted';

      setState(() => _actionLoading = false);

      if (success) {
        _showSnack('Job accepted.');
        await _loadDetails();
        if (!mounted) return;
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) => PartnerOngoingJobScreen(
              bookingId: acceptedBookingId > 0
                  ? acceptedBookingId
                  : widget.bookingId,
            ),
          ),
        );
        return;
      }

      _showSnack((response['message'] ?? 'Unable to accept job.').toString());
    } catch (e) {
      if (!mounted) return;
      setState(() => _actionLoading = false);
      _showSnack('Failed to accept job.'); 
    }
  }

  Future<void> _startJobWithPin() async {
    if (_startJobLoading || widget.bookingId <= 0) return;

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
            onPressed: () => Navigator.pop(ctx, pinController.text.trim()),
            style: ElevatedButton.styleFrom(backgroundColor: _primaryColor),
            child: const Text(
              'Verify PIN',
              style: TextStyle(color: Colors.white),
            ),
          ),
        ],
      ),
    );

    if (pin == null || pin.length != 4 || int.tryParse(pin) == null) {
      if (pin != null) {
        _showSnack('Please enter valid 4-digit PIN.');
      }
      return;
    }

    setState(() => _startJobLoading = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        if (!mounted) return;
        setState(() => _startJobLoading = false);
        _showSnack('Missing partner token. Please log in again.');
        return;
      }

      final response = await AuthApi.partnerVerifyStartPin(
        token: token,
        bookingId: widget.bookingId,
        pin: pin,
      );

      if (!mounted) return;
      setState(() => _startJobLoading = false);

      if (response['success'] == true) {
        _showSnack(
          (response['message'] ?? 'Job started successfully.').toString(),
        );
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) =>
                PartnerOngoingJobScreen(bookingId: widget.bookingId),
          ),
        );
        return;
      }

      _showSnack((response['message'] ?? 'Invalid PIN.').toString());
    } catch (_) {
      if (!mounted) return;
      setState(() => _startJobLoading = false);
      _showSnack('Failed to verify PIN.');
    }
  }

  void _showSnack(String message) {
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  void _openChat() {
    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => ChatRoomScreen(
          jobId: widget.bookingId,
          userId: _details?.data?.customer?.id,
          isPartner: true,
          title: (_details?.data?.customer?.name ?? 'Customer').trim().isEmpty
              ? 'Customer'
              : (_details?.data?.customer?.name ?? 'Customer').trim(),
          subtitle: (_details?.data?.customer?.phone ?? '').trim().isEmpty
              ? null
              : (_details?.data?.customer?.phone ?? '').trim(),
          avatarUrl: _resolvePhotoUrl(_details?.data?.customer?.photoUrl),
        ),
      ),
    );
  }

  Future<void> _callCustomer(String? rawPhone) async {
    final cleaned = (rawPhone ?? '').trim();
    if (cleaned.isEmpty) {
      _showSnack('Customer phone number not available.');
      return;
    }

    final normalized = cleaned.replaceAll(RegExp(r'[^0-9+]'), '');
    final uri = Uri(scheme: 'tel', path: normalized);

    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
      return;
    }

    if (!mounted) return;
    _showSnack('Unable to place call right now.');
  }

  @override
  Widget build(BuildContext context) {
    final details = _details?.data;
    final status = (details?.status ?? widget.job?.status ?? '')
        .trim()
        .toLowerCase();
    final isAccepted = status == 'accepted';
    final isCompleted = status == 'completed';
    final showPendingActions =
        status.isEmpty || status == 'pending' || status == 'accepted';

    final serviceLabel = _servicesLabel(
      detailedServices: details?.services,
      nearbyServices: widget.job?.services,
      serviceType: details?.serviceType,
    );
    final dateLabel = _dateLabel(details, widget.job);
    final timeLabel = _timeSlotLabel(details?.timeSlot ?? widget.job?.timeSlot);
    final total = details?.total ?? widget.job?.total ?? 0;

    final address =
        (details?.workLocation?.fullAddress ?? widget.job?.address ?? '')
            .trim();

    final customerName =
        (details?.customer?.name ?? widget.job?.customerName ?? 'Customer')
            .trim();
    final customerPhoto =
        details?.customer?.photoUrl ?? widget.job?.customerPhoto;
    final customerPhone = (details?.customer?.phone ?? '').trim();

    final resolvedName = customerName.isEmpty ? 'Customer' : customerName;
    final resolvedAddress = address.isEmpty ? 'Location unavailable' : address;
    final resolvedPhotoUrl = _resolvePhotoUrl(customerPhoto);

    // Payment breakdown (approx 5% convenience tax)
    final double baseFee = total > 0
        ? double.parse((total / 1.05).toStringAsFixed(0))
        : 0;
    final double convTax = total > 0 ? (total - baseFee) : 0;

    // Booking type check
    final bookingType =
        (details?.bookingType ?? widget.job?.bookingType ?? '')
            .trim()
            .toLowerCase();
    final isInstant = bookingType == 'instant';

    // Timeline label: instant gets a fixed message, others get date + slot
    final String timelineLabel = isInstant
        ? 'Instant booking — reach within 30 minutes'
        : (dateLabel.isNotEmpty && timeLabel != 'Schedule not available'
              ? '$dateLabel, $timeLabel'
              : (dateLabel.isNotEmpty ? dateLabel : timeLabel));

    return Scaffold(
      backgroundColor: const Color(0xFFF6F2FF),
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0.5,
        leading: Padding(
          padding: const EdgeInsets.only(left: 12),
          child: Center(
            child: GestureDetector(
              onTap: () => Navigator.pop(context),
              child: Container(
                width: 36,
                height: 36,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  border: Border.all(color: _primaryColor, width: 1.5),
                ),
                child: const Icon(
                  Icons.arrow_back_ios_new,
                  color: _primaryColor,
                  size: 16,
                ),
              ),
            ),
          ),
        ),
        title: Text(
          'Job Details',
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: _primaryColor,
          ),
        ),
        centerTitle: true,
      ),
      body: SafeArea(
        child: Column(
          children: [
            // Removed top loading indicator per request
            if (_error != null)
              Container(
                width: double.infinity,
                padding: const EdgeInsets.symmetric(
                  horizontal: 16,
                  vertical: 10,
                ),
                color: _softPurple,
                child: Text(
                  _error!,
                  style: GoogleFonts.inter(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: _primaryColor,
                  ),
                ),
              ),
            Expanded(
              child: SingleChildScrollView(
                padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    _buildClientCard(
                      context,
                      resolvedName,
                      resolvedPhotoUrl,
                      customerPhone,
                    ),
                    const SizedBox(height: 14),
                    _buildChatButton(
                      context,
                      customerName: (details?.customer?.name ?? 'Customer').trim(),
                      customerId: details?.customer?.id,
                    ),
                    const SizedBox(height: 14),
                    _buildServiceInfoCard(
                      serviceLabel,
                      timelineLabel,
                      resolvedAddress,
                      isInstant: isInstant,
                    ),
                    const SizedBox(height: 14),
                    _buildMapCard(context, resolvedAddress),
                    if (isCompleted) ...[
                      const SizedBox(height: 14),
                      _buildFeedbackCard(resolvedName),
                      const SizedBox(height: 14),
                      _buildPaymentCard(baseFee, convTax, total),
                      const SizedBox(height: 14),
                      _buildDownloadInvoiceButton(),
                    ],
                    if (!isCompleted && showPendingActions) ...[
                      const SizedBox(height: 14),
                      _buildActionButtons(isAccepted),
                    ],
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildChatButton(
    BuildContext context, {
    required String customerName,
    required int? customerId,
  }) {
    return GestureDetector(
      onTap: () {
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) => ChatRoomScreen(
              jobId: widget.bookingId,
              userId: customerId,
              isPartner: true,
              title: customerName,
            ),
          ),
        );
      },
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        decoration: BoxDecoration(
          color: const Color(0xFF7B61FF),
          borderRadius: BorderRadius.circular(12),
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: const [
            Icon(Icons.chat_bubble_outline, color: Colors.white, size: 18),
            SizedBox(width: 8),
            Text(
              'Chat with Customer',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 14,
                fontWeight: FontWeight.w700,
                color: Colors.white,
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildClientCard(
    BuildContext context,
    String name,
    String? imageUrl,
    String phone,
  ) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: _primaryColor.withValues(alpha: 0.4)),
      ),
      child: Row(
        children: [
          CircleAvatar(
            radius: 22,
            backgroundColor: _softPurple,
            backgroundImage: imageUrl == null ? null : NetworkImage(imageUrl),
            child: imageUrl == null
                ? const Icon(Icons.person, color: _primaryColor, size: 22)
                : null,
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Text(
              name,
              style: GoogleFonts.inter(
                fontSize: 15,
                fontWeight: FontWeight.w700,
                color: _primaryColor,
              ),
            ),
          ),
          // ── Call button ──────────────────────────────────────────────
          InkWell(
            onTap: () => _callCustomer(phone),
            borderRadius: BorderRadius.circular(10),
            child: Container(
              padding: const EdgeInsets.all(8),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(10),
                border: Border.all(color: _primaryColor.withValues(alpha: 0.4)),
              ),
              child: const Icon(
                Icons.call_outlined,
                color: _primaryColor,
                size: 18,
              ),
            ),
          ),
          const SizedBox(width: 8),
          // ── Chat button ──────────────────────────────────────────────
          InkWell(
            onTap: _openChat,
            borderRadius: BorderRadius.circular(10),
            child: Container(
              padding: const EdgeInsets.all(8),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(10),
                border: Border.all(color: _primaryColor.withValues(alpha: 0.4)),
              ),
              child: const Icon(
                Icons.chat_bubble_outline,
                color: _primaryColor,
                size: 18,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildServiceInfoCard(
    String serviceType,
    String timeline,
    String address, {
    bool isInstant = false,
  }) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        children: [
          _buildInfoRow(
            Icons.cleaning_services_outlined,
            'Service Type',
            serviceType,
          ),
          const Padding(
            padding: EdgeInsets.symmetric(vertical: 10),
            child: Divider(height: 1, color: Color(0xFFE9D5FF)),
          ),
          isInstant
              ? _buildInstantTimelineRow(timeline)
              : _buildInfoRow(Icons.access_time_outlined, 'Timeline', timeline),
          const Padding(
            padding: EdgeInsets.symmetric(vertical: 10),
            child: Divider(height: 1, color: Color(0xFFE9D5FF)),
          ),
          _buildInfoRow(Icons.location_on_outlined, 'Work Address', address),
        ],
      ),
    );
  }

  Widget _buildInstantTimelineRow(String message) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          width: 34,
          height: 34,
          decoration: BoxDecoration(
            color: const Color(0xFFFFF3E0),
            borderRadius: BorderRadius.circular(10),
          ),
          child: const Icon(
            Icons.bolt,
            size: 18,
            color: Color(0xFFE65100),
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text(
                'Timeline',
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w500,
                  color: Colors.black45,
                ),
              ),
              const SizedBox(height: 3),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                decoration: BoxDecoration(
                  color: const Color(0xFFFFF3E0),
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: const Color(0xFFE65100), width: 1),
                ),
                child: Row(
                  children: [
                    const Icon(Icons.bolt, size: 14, color: Color(0xFFE65100)),
                    const SizedBox(width: 6),
                    Expanded(
                      child: Text(
                        message,
                        style: const TextStyle(
                          fontSize: 13,
                          fontWeight: FontWeight.w700,
                          color: Color(0xFFE65100),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }


  Widget _buildInfoRow(IconData icon, String title, String value) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          width: 34,
          height: 34,
          decoration: BoxDecoration(
            color: _softPurple,
            borderRadius: BorderRadius.circular(10),
          ),
          child: Icon(icon, size: 16, color: _primaryColor),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: GoogleFonts.inter(
                  fontSize: 11,
                  fontWeight: FontWeight.w500,
                  color: Colors.black45,
                ),
              ),
              const SizedBox(height: 3),
              Text(
                value,
                style: GoogleFonts.inter(
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                  color: _primaryColor,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildMapCard(BuildContext context, String address) {
    return GestureDetector(
      onTap: () {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(SnackBar(content: Text('Opening map for: $address')));
      },
      child: Container(
        height: 140,
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(16),
          gradient: const LinearGradient(
            colors: [Color(0xFFB0A7F5), Color(0xFF8B80E8)],
            begin: Alignment.topLeft,
            end: Alignment.bottomRight,
          ),
        ),
        child: Center(
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 8),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(20),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.location_on, color: _primaryColor, size: 16),
                const SizedBox(width: 6),
                Text(
                  'View on Map',
                  style: GoogleFonts.inter(
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                    color: _primaryColor,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildFeedbackCard(String clientName) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: const Color(0xFFFCF0FF),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: const Color(0xFFE9D5FF)),
      ),
      child: Column(
        children: [
          Text(
            'CLIENT FEEDBACK',
            style: GoogleFonts.inter(
              fontSize: 12,
              fontWeight: FontWeight.w700,
              color: const Color(0xFFCF0B94),
              letterSpacing: 1.2,
            ),
          ),
          const SizedBox(height: 10),
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(
              5,
              (i) => const Padding(
                padding: EdgeInsets.symmetric(horizontal: 2),
                child: Icon(Icons.star, color: Color(0xFFFFBB00), size: 26),
              ),
            ),
          ),
          const SizedBox(height: 10),
          Text(
            '$clientName rated you 5 stars',
            style: GoogleFonts.inter(
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: Colors.black87,
            ),
          ),
          const SizedBox(height: 6),
          Text(
            '"Excellent work, very punctual and professional"',
            textAlign: TextAlign.center,
            style: GoogleFonts.inter(
              fontSize: 12,
              fontWeight: FontWeight.w400,
              color: _primaryColor,
              fontStyle: FontStyle.italic,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildPaymentCard(double baseFee, double convTax, double total) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Payment Summary',
            style: GoogleFonts.inter(
              fontSize: 15,
              fontWeight: FontWeight.w700,
              color: Colors.black87,
            ),
          ),
          const SizedBox(height: 12),
          const Divider(height: 1, color: Color(0xFFEEEEEE)),
          const SizedBox(height: 12),
          _buildPaymentRow(
            'Base Service Fee',
            '₹${baseFee.toStringAsFixed(0)}',
            false,
          ),
          const SizedBox(height: 10),
          _buildPaymentRow(
            'Convenience Tax',
            '₹${convTax.toStringAsFixed(0)}',
            false,
          ),
          const SizedBox(height: 12),
          const Divider(height: 1, color: Color(0xFFEEEEEE)),
          const SizedBox(height: 12),
          _buildPaymentRow(
            'Total Earning',
            '₹${total.toStringAsFixed(0)}',
            true,
          ),
        ],
      ),
    );
  }

  Widget _buildPaymentRow(String label, String amount, bool isTotal) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Text(
          label,
          style: GoogleFonts.inter(
            fontSize: 13,
            fontWeight: isTotal ? FontWeight.w700 : FontWeight.w500,
            color: isTotal ? Colors.black87 : Colors.black54,
          ),
        ),
        Text(
          amount,
          style: GoogleFonts.inter(
            fontSize: 13,
            fontWeight: isTotal ? FontWeight.w700 : FontWeight.w500,
            color: isTotal ? _primaryColor : Colors.black87,
          ),
        ),
      ],
    );
  }

  Widget _buildDownloadInvoiceButton() {
    return OutlinedButton.icon(
      onPressed: () {},
      icon: const Icon(Icons.download_outlined, size: 18),
      label: Text(
        'Download Invoice',
        style: GoogleFonts.inter(fontSize: 14, fontWeight: FontWeight.w600),
      ),
      style: OutlinedButton.styleFrom(
        foregroundColor: _primaryColor,
        side: const BorderSide(color: _primaryColor, width: 1.5),
        padding: const EdgeInsets.symmetric(vertical: 14),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(30)),
      ),
    );
  }

  Widget _buildActionButtons(bool isAccepted) {
    return Row(
      children: [
        Expanded(
          child: OutlinedButton.icon(
            onPressed: () async {
              final confirm = await showDialog<bool>(
                context: context,
                builder: (ctx) => AlertDialog(
                  title: Text(
                    'Decline Job?',
                    style: GoogleFonts.inter(fontWeight: FontWeight.w700),
                  ),
                  content: const Text(
                    'Are you sure you want to decline this job?',
                  ),
                  actions: [
                    TextButton(
                      onPressed: () => Navigator.pop(ctx, false),
                      child: const Text('Cancel'),
                    ),
                    ElevatedButton(
                      onPressed: () => Navigator.pop(ctx, true),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: Colors.red,
                      ),
                      child: const Text(
                        'Decline',
                        style: TextStyle(color: Colors.white),
                      ),
                    ),
                  ],
                ),
              );
              if (confirm != true) return;
              try {
                final token = await AuthStorage.getPartnerToken();
                if (token == null) return;
                final result = await AuthApi.rejectPartnerBooking(
                  token: token,
                  bookingId: widget.bookingId,
                  reason: 'not_interested',
                );
                if (!context.mounted) return;
                ScaffoldMessenger.of(context).showSnackBar(
                  SnackBar(
                    content: Text(result['message'] ?? 'Job declined'),
                    backgroundColor: result['success'] == true
                        ? Colors.orange
                        : Colors.red,
                  ),
                );
                if (result['success'] == true) {
                  Navigator.of(context).popUntil((route) => route.isFirst);
                }
              } catch (e) {
                if (context.mounted) {
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(
                      content: Text('Error: $e'),
                      backgroundColor: Colors.red,
                    ),
                  );
                }
              }
            },
            icon: const Icon(Icons.close, size: 18),
            label: const Text('Cancel Job'),
            style: OutlinedButton.styleFrom(
              foregroundColor: _primaryColor,
              side: const BorderSide(color: _primaryColor),
              padding: const EdgeInsets.symmetric(vertical: 12),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(26),
              ),
            ),
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: ElevatedButton.icon(
            onPressed: (_actionLoading || _startJobLoading)
                ? null
                : (isAccepted ? _startJobWithPin : _acceptBooking),
            icon: (_actionLoading || _startJobLoading)
                ? SpinKitWave(color: Colors.white, size: 16.0)
                : const Icon(Icons.check, size: 18),
            label: Text(
              _actionLoading
                  ? 'Accepting...'
                  : (_startJobLoading
                        ? 'Starting...'
                        : (isAccepted ? 'Start Job' : 'Accept Job')),
            ),
            style: ElevatedButton.styleFrom(
              backgroundColor: _primaryColor,
              foregroundColor: Colors.white,
              padding: const EdgeInsets.symmetric(vertical: 12),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(26),
              ),
            ),
          ),
        ),
      ],
    );
  }

  String _servicesLabel({
    List<booking_details_model.Service>? detailedServices,
    List<nearby_jobs_model.Service>? nearbyServices,
    String? serviceType,
  }) {
    final serviceTypeLabel = (serviceType ?? '').trim();
    if (serviceTypeLabel.isNotEmpty) return serviceTypeLabel;

    final detailedNames =
        (detailedServices ?? <booking_details_model.Service>[])
            .map((service) => (service.name ?? '').trim())
            .where((name) => name.isNotEmpty)
            .toList();
    if (detailedNames.isNotEmpty) return detailedNames.join(' + ');

    final nearbyNames = (nearbyServices ?? <nearby_jobs_model.Service>[])
        .map((service) => (service.name ?? '').trim())
        .where((name) => name.isNotEmpty)
        .toList();
    return nearbyNames.isEmpty ? 'Service details' : nearbyNames.join(' + ');
  }

  String _dateLabel(
    booking_details_model.Data? details,
    nearby_jobs_model.Datum? fallback,
  ) {
    final scheduledDate =
        details?.scheduledDate ??
        _parseDate(details?.date) ??
        fallback?.scheduledDate;
    final startDate = details?.startDate;
    final endDate = details?.endDate;

    if (scheduledDate != null) {
      return _formatDate(scheduledDate);
    }

    if (startDate != null && endDate != null) {
      return '${_formatDate(startDate)} - ${_formatDate(endDate)}';
    }

    if (startDate != null) {
      return _formatDate(startDate);
    }

    return '';
  }

  String? _selectedDaysLabel(List<String>? selectedDays) {
    final days = (selectedDays ?? <String>[])
        .map((d) => d.trim())
        .where((d) => d.isNotEmpty)
        .toList();
    if (days.isEmpty) return null;
    if (days.length == 7) return 'Everyday';
    return days.join(', ');
  }

  String _prettyText(String? raw, {String fallback = ''}) {
    final value = (raw ?? '').trim();
    if (value.isEmpty) return fallback;
    return value.split('_').where((part) => part.trim().isNotEmpty)
        .map((part) {
          final p = part.trim();
          return '${p[0].toUpperCase()}${p.substring(1).toLowerCase()}';
        })
        .join(' ');
  }

  String _formatDate(DateTime? date) {
    if (date == null) return 'Schedule not available';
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
    return '${date.day} ${months[date.month - 1]} ${date.year}';
  }

  DateTime? _parseDate(dynamic raw) {
    if (raw == null) return null;
    if (raw is DateTime) return raw;
    if (raw is String && raw.trim().isNotEmpty) {
      return DateTime.tryParse(raw);
    }
    return null;
  }

  String _timeSlotLabel(dynamic raw) {
    final slot = raw?.toString().trim() ?? '';
    return slot.isEmpty ? 'Schedule not available' : slot;
  }

  String? _resolvePhotoUrl(dynamic raw) {
    if (raw == null) return null;
    if (raw is String && raw.trim().isNotEmpty) {
      return ApiConstants.resolveStorageUrl(raw.trim());
    }
    return null;
  }
}
