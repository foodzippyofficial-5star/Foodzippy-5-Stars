import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/booking_models.dart';
import 'package:maid_app/screens/booking_confirmed_screen.dart';
import 'package:maid_app/screens/cancel_booking_screen.dart';
import 'package:maid_app/screens/maid_search_loading_screen.dart';
import 'package:maid_app/screens/rate_service_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class BookingsScreen extends StatefulWidget {
  const BookingsScreen({super.key});

  @override
  State<BookingsScreen> createState() => _BookingsScreenState();
}

class _BookingsScreenState extends State<BookingsScreen> {
  int _selectedTab = 0; // 0=All, 1=Instant, 2=Schedule, 3=Recurring

  final List<String> tabs = ['All', 'Instant', 'Schedule', 'Recurring'];

  List<Datum> _bookings = [];
  bool _isLoading = false;

  @override
  void initState() {
    super.initState();
    _loadBookings();
  }

  Future<void> _loadBookings() async {
    setState(() => _isLoading = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      String? type;
      if (_selectedTab == 1) type = 'instant';
      if (_selectedTab == 2) type = 'scheduled';
      if (_selectedTab == 3) type = 'recurring';

      final result = await AuthApi.listBookings(token: token, type: type);
      if (mounted) setState(() => _bookings = result.data ?? []);
    } catch (e) {
      debugPrint('[Bookings] Failed to load bookings: $e');
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  Future<void> _cancelBooking(Datum booking) async {
    final bookingId = booking.bookingId;
    if (bookingId == null) return;

    await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => CancelBookingScreen(bookingId: bookingId),
      ),
    );

    // Refresh bookings list after returning (whether cancelled or kept)
    if (mounted) _loadBookings();
  }

  Future<void> _openBookingDetails(Datum booking) async {
    final bookingId = booking.bookingId;
    if (bookingId == null) return;

    final statusKey = _statusKey(booking);
    final shouldOpenLoading =
        statusKey == 'pending' ||
        statusKey == 'finding' ||
        statusKey == 'searching' ||
        statusKey == 'requested';

    if (shouldOpenLoading) {
      await Navigator.push(
        context,
        MaterialPageRoute(
          builder: (context) => MaidSearchLoadingScreen(
            totalAmount: booking.total ?? 0,
            address: '',
            bookingId: bookingId,
          ),
        ),
      );
      return;
    }

    await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (context) => BookingConfirmedScreen(
          totalAmount: booking.total ?? 0,
          bookingId: bookingId,
          timeSlot: _timeText(booking),
        ),
      ),
    );
  }

  String _statusKey(Datum booking) {
    return (booking.status ?? '').trim().toLowerCase();
  }

  String _statusText(Datum booking) {
    final key = _statusKey(booking);
    if (key == 'completed') return 'Completed';
    if (key == 'cancelled' || key == 'cancel') return 'Cancelled';
    if (key == 'ongoing' ||
        key == 'confirmed' ||
        key == 'pending' ||
        key == 'finding' ||
        key == 'searching' ||
        key == 'requested' ||
        key == 'accepted') {
      return 'Ongoing';
    }

    final raw = (booking.status ?? '').trim();
    if (raw.isEmpty) return 'Unknown';
    return raw[0].toUpperCase() + raw.substring(1);
  }

  String _bookingTypeText(Datum booking) {
    final raw = (booking.bookingType ?? '').trim();
    if (raw.isEmpty) return 'N/A';
    return raw[0].toUpperCase() + raw.substring(1);
  }

  String _serviceText(Datum booking) {
    final label = (booking.serviceLabel ?? '').trim();
    if (label.isNotEmpty) return label;
    final services = booking.services ?? <Service>[];
    final names = services
        .map((s) => (s.name ?? '').trim())
        .where((s) => s.isNotEmpty)
        .toList();
    if (names.isEmpty) return '';
    return names.join(', ');
  }

  String _timeText(Datum booking) {
    final raw = (booking.timeSlot ?? '').trim();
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

  String _createdAtText(Datum booking) {
    final created = booking.createdAt;
    if (created == null) return '';
    final local = created.toLocal();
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
    final day = local.day.toString().padLeft(2, '0');
    final month = months[local.month - 1];
    final year = local.year.toString();
    final hour24 = local.hour;
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    final minute = local.minute.toString().padLeft(2, '0');
    final amPm = hour24 >= 12 ? 'pm' : 'am';
    return 'Created $day $month $year • $hour12:$minute $amPm';
  }

  Color _statusColor(String statusKey, Color primaryColor) {
    if (statusKey == 'completed') return const Color(0xFF34A853);
    if (statusKey == 'cancelled' || statusKey == 'cancel') {
      return const Color(0xFFD32F2F);
    }
    return primaryColor;
  }

  Color _cardBackgroundColor(String statusKey) {
    if (statusKey == 'completed') return const Color(0xFFF2F9F2);
    if (statusKey == 'cancelled' || statusKey == 'cancel') {
      return const Color(0xFFFFF1F1);
    }
    return const Color(0xFFFFF4FB);
  }

  Color _typeBadgeColor(Datum booking, Color primaryColor) {
    final type = (booking.bookingType ?? '').toLowerCase();
    if (type == 'scheduled') return const Color(0xFF8B66E8);
    if (type == 'recurring') return const Color(0xFF9A74F0);
    return primaryColor;
  }

  bool _isAcceptedOrLaterStatus(Datum booking) {
    final statusKey = _statusKey(booking);
    return statusKey == 'finding' ||
        statusKey == 'searching' ||
        statusKey == 'requested' ||
        statusKey == 'pending' ||
        statusKey == 'accepted' ||
        statusKey == 'confirmed' ||
        statusKey == 'ongoing' ||
        statusKey == 'in_progress' ||
        statusKey == 'completed' ||
        statusKey == 'cancelled' ||
        statusKey == 'cancel';
  }

  List<Datum> _filteredBookings() {
    final acceptedBookings = _bookings.where(_isAcceptedOrLaterStatus).toList();

    if (_selectedTab == 0) return acceptedBookings;

    return acceptedBookings.where((booking) {
      final rawType = (booking.bookingType ?? '').toLowerCase();
      if (_selectedTab == 1) return rawType == 'instant';
      if (_selectedTab == 2) return rawType == 'scheduled';
      if (_selectedTab == 3) return rawType == 'recurring';
      return true;
    }).toList();
  }

  @override
  Widget build(BuildContext context) {
    const primaryColor = Color(0xFF7D42F1);
    const pageBackground = Color(0xFFF4F3F8);
    final visibleBookings = _filteredBookings();
    return Scaffold(
      backgroundColor: pageBackground,
      body: Column(
        children: [
          // Header Section
          Container(
            width: double.infinity,
            decoration: const BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topLeft,
                end: Alignment.bottomRight,
                colors: [Color(0xFF6F37E7), Color(0xFF8A56F3)],
              ),
            ),
            child: SafeArea(
              bottom: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(12, 16, 16, 26),
                child: Row(
                  children: [
                    IconButton(
                      icon: const Icon(Icons.arrow_back, color: Colors.white),
                      onPressed: () => Navigator.pop(context),
                      padding: EdgeInsets.zero,
                      constraints: const BoxConstraints(),
                    ),
                    const SizedBox(width: 10),
                    Text(
                      'Your Bookings',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 22,
                        fontWeight: FontWeight.w600,
                        color: Colors.white,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),

          const SizedBox(height: 14),

          // Tab Selector
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: List.generate(tabs.length, (index) {
                  final isSelected = _selectedTab == index;
                  return Padding(
                    padding: EdgeInsets.only(
                      right: index < tabs.length - 1 ? 8 : 0,
                    ),
                    child: GestureDetector(
                      onTap: () {
                        setState(() => _selectedTab = index);
                        _loadBookings();
                      },
                      child: Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 18,
                          vertical: 9,
                        ),
                        decoration: BoxDecoration(
                          color: isSelected
                              ? primaryColor
                              : const Color(0xFFEDEAF4),
                          borderRadius: BorderRadius.circular(24),
                        ),
                        child: Text(
                          tabs[index],
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 14,
                            fontWeight: FontWeight.w600,
                            color: isSelected
                                ? Colors.white
                                : const Color(0xFF6E40C9),
                          ),
                        ),
                      ),
                    ),
                  );
                }),
              ),
            ),
          ),

          const SizedBox(height: 14),

          // Bookings List
          Expanded(
            child: _isLoading
                ? Center(child: SpinKitWave(color: const Color(0xFF7D42F1), size: 30.0))
                : visibleBookings.isEmpty
                ? Center(
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      crossAxisAlignment: CrossAxisAlignment.center,
                      children: [
                        Image.asset(
                          'assets/images/notebook_image-removebg-preview.png',
                          height: 150,
                          fit: BoxFit.contain,
                          alignment: Alignment.center,
                        ),
                        //  const SizedBox(height: 16),
                        Text(
                          'No bookings found',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 16,
                            color: Colors.grey[600],
                            fontWeight: FontWeight.w500,
                          ),
                        ),
                      ],
                    ),
                  )
                : RefreshIndicator(
                    onRefresh: _loadBookings,
                    child: SingleChildScrollView(
                      child: Column(
                        children: [
                          ListView.builder(
                            shrinkWrap: true,
                            physics: const NeverScrollableScrollPhysics(),
                            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
                            itemCount: visibleBookings.length,
                            itemBuilder: (context, index) {
                              final booking = visibleBookings[index];
                              return _buildBookingCard(booking, primaryColor);
                            },
                          ),
                          SizedBox(height: 45),
                        ],
                      ),
                    ),
                  ),
          ),
        ],
      ),
    );
  }

  Widget _buildBookingCard(Datum booking, Color primaryColor) {
    final statusKey = _statusKey(booking);
    final status = _statusText(booking);
    final isCancelled = statusKey == 'cancelled' || statusKey == 'cancel';
    final isOngoing =
        !isCancelled &&
        (statusKey == 'ongoing' ||
            statusKey == 'confirmed' ||
            statusKey == 'pending' ||
            statusKey == 'finding' ||
            statusKey == 'searching' ||
            statusKey == 'requested' ||
            statusKey == 'accepted');
    final isCompleted = statusKey == 'completed';
    final statusColor = _statusColor(statusKey, primaryColor);
    final cardBgColor = _cardBackgroundColor(statusKey);

    final service = _serviceText(booking);
    final hasPartnerName = (booking.customerName ?? '').trim().isNotEmpty;
    final assignedLikeStatus =
        statusKey == 'ongoing' ||
        statusKey == 'confirmed' ||
        statusKey == 'accepted' ||
        statusKey == 'in_progress' ||
        statusKey == 'completed';
    final partner = hasPartnerName
        ? booking.customerName!.trim()
        : (assignedLikeStatus ? 'Partner assigned' : 'Unassigned');
    final partnerPhoto = (booking.customerPhoto ?? '').toString();

    final bookingDate = (booking.bookingDate ?? '').trim();
    final bookingTime = (booking.bookingTime ?? '').trim();
    final serviceTime = (booking.serviceTime ?? '').trim();
    final createdAtText = _createdAtText(booking);

    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      padding: const EdgeInsets.fromLTRB(12, 12, 12, 10),
      decoration: BoxDecoration(
        color: cardBgColor,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: primaryColor.withOpacity(0.45), width: 1),
      ),
      child: Column(
        children: [
          GestureDetector(
            behavior: HitTestBehavior.opaque,
            onTap: () => _openBookingDetails(booking),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                CircleAvatar(
                  radius: 22,
                  backgroundColor: Colors.grey[200],
                  backgroundImage: partnerPhoto.isNotEmpty
                      ? NetworkImage(partnerPhoto)
                      : null,
                  child: partnerPhoto.isEmpty
                      ? Icon(Icons.person, color: Colors.grey[600], size: 26)
                      : null,
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      if (createdAtText.isNotEmpty) ...[
                        Text(
                          createdAtText,
                          style: const TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 11,
                            fontWeight: FontWeight.w600,
                            color: Color(0xFF7A7A7A),
                          ),
                        ),
                        const SizedBox(height: 4),
                      ],
                      Row(
                        children: [
                          Text(
                            status,
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 12,
                              fontWeight: FontWeight.w600,
                              color: statusColor,
                            ),
                          ),
                          const Spacer(),
                          Container(
                            padding: const EdgeInsets.symmetric(
                              horizontal: 10,
                              vertical: 4,
                            ),
                            decoration: BoxDecoration(
                              color: _typeBadgeColor(booking, primaryColor),
                              borderRadius: BorderRadius.circular(18),
                            ),
                            child: Text(
                              _bookingTypeText(booking),
                              style: const TextStyle(
                                fontFamily: 'CenturyGothic',
                                fontSize: 11,
                                fontWeight: FontWeight.w600,
                                color: Colors.white,
                              ),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 2),
                      Text(
                        partner,
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 16,
                          fontWeight: FontWeight.w700,
                          color: Color(0xFF1C1C1C),
                        ),
                      ),
                      if (service.isNotEmpty) ...[
                        const SizedBox(height: 2),
                        Text(
                          service,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 12,
                            color: Color(0xFF6E40C9),
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ],
                      const SizedBox(height: 6),
                      // Booking date + booking time row
                      if (bookingDate.isNotEmpty || bookingTime.isNotEmpty)
                        Row(
                          children: [
                            const Icon(
                              Icons.calendar_today_outlined,
                              size: 12,
                              color: Color(0xFF7D42F1),
                            ),
                            const SizedBox(width: 4),
                            if (bookingDate.isNotEmpty)
                              Text(
                                bookingDate,
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 12,
                                  fontWeight: FontWeight.w500,
                                  color: Color(0xFF2E2E2E),
                                ),
                              ),
                            if (bookingDate.isNotEmpty && bookingTime.isNotEmpty)
                              const Text(
                                '  •  ',
                                style: TextStyle(
                                  fontSize: 12,
                                  color: Color(0xFFAAAAAA),
                                ),
                              ),
                            if (bookingTime.isNotEmpty) ...[
                              const Icon(
                                Icons.access_time,
                                size: 12,
                                color: Color(0xFF7D42F1),
                              ),
                              const SizedBox(width: 3),
                              Text(
                                bookingTime,
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 12,
                                  fontWeight: FontWeight.w500,
                                  color: Color(0xFF2E2E2E),
                                ),
                              ),
                            ],
                          ],
                        ),
                      // Service time row (only if present)
                      if (serviceTime.isNotEmpty) ...[
                        const SizedBox(height: 4),
                        Row(
                          children: [
                            const Icon(
                              Icons.schedule,
                              size: 12,
                              color: Color(0xFF34A853),
                            ),
                            const SizedBox(width: 4),
                            Text(
                              'Service at  $serviceTime',
                              style: const TextStyle(
                                fontFamily: 'CenturyGothic',
                                fontSize: 12,
                                fontWeight: FontWeight.w600,
                                color: Color(0xFF34A853),
                              ),
                            ),
                          ],
                        ),
                      ],
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          if (isCancelled)
            SizedBox(
              width: double.infinity,
              height: 36,
              child: ElevatedButton(
                onPressed: null,
                style: ElevatedButton.styleFrom(
                  backgroundColor: const Color(0xFFE8E6EE),
                  foregroundColor: const Color(0xFF7A7A7A),
                  disabledBackgroundColor: const Color(0xFFE8E6EE),
                  disabledForegroundColor: const Color(0xFF7A7A7A),
                  elevation: 0, 
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(18),
                  ),
                ),
                child: Text(
                  'Cancelled',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
            )
          else
            Row(
              children: [
                Expanded(
                  child: SizedBox(
                    height: 36,
                    child: ElevatedButton(
                      onPressed: () {
                        if (isOngoing || statusKey == 'pending') {
                          _cancelBooking(booking);
                        } else {
                          Navigator.push(
                            context,
                            MaterialPageRoute(
                              builder: (context) => RateServiceScreen(
                                partnerName: partner,
                                date: bookingDate,
                                time: serviceTime.isNotEmpty ? serviceTime : bookingTime,
                                address: '',
                                service: service,
                                bookingId: booking.bookingId,
                              ),
                            ),
                          );
                        }
                      },
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFFE8E6EE),
                        foregroundColor: const Color(0xFF1D1D1D),
                        elevation: 0,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(18),
                        ),
                      ),
                      child: Text(
                        isOngoing || statusKey == 'pending' ? 'Cancel' : 'Rate',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 14,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: SizedBox(
                    height: 36,
                    child: ElevatedButton(
                      onPressed: () {
                        if (isCompleted) {
                          Navigator.of(
                            context,
                            rootNavigator: true,
                          ).popUntil((route) => route.isFirst);
                          return;
                        }
                        _openBookingDetails(booking);
                      },
                      style: ElevatedButton.styleFrom(
                        backgroundColor: primaryColor,
                        foregroundColor: Colors.white,
                        elevation: 0,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(18),
                        ),
                      ),
                      child: Text(
                        isCompleted ? 'Book Again' : 'Track partner',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 14,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ),
            // SizedBox(height: 65),
        ],
      ),
    );
  }
}
