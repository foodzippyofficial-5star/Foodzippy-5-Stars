import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/widgets/cart_common_widgets.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:maid_app/screens/recurring_booking_edit_screen.dart';
import 'package:maid_app/screens/booking_confirmed_screen.dart';
import 'package:maid_app/screens/maid_search_loading_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class RecurringBookingReviewScreen extends StatefulWidget {
  final Map<int, int> items;
  final List<Map<String, dynamic>> services;
  final List<String> selectedDays;
  final String selectedTime;
  final DateTime startDate;
  final DateTime endDate;

  const RecurringBookingReviewScreen({
    super.key,
    required this.items,
    required this.services,
    required this.selectedDays,
    required this.selectedTime,
    required this.startDate,
    required this.endDate,
  });

  @override
  State<RecurringBookingReviewScreen> createState() =>
      _RecurringBookingReviewScreenState();
}

class _RecurringBookingReviewScreenState
    extends State<RecurringBookingReviewScreen> {
  late List<String> selectedDays;
  late String selectedTime;
  late DateTime startDate;
  late DateTime endDate;
  String duration = '1 hr';
  bool _isBooking = false;

  String _formatYmd(DateTime date) {
    final y = date.year.toString().padLeft(4, '0');
    final m = date.month.toString().padLeft(2, '0');
    final d = date.day.toString().padLeft(2, '0');
    return '$y-$m-$d';
  }

  int? _parseServiceId(dynamic raw) {
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  Future<int?> _loadAddressId(String token) async {
    final addresses = await AuthApi.getAddresses(token: token);
    final list = addresses.data ?? [];
    if (list.isEmpty) return null;
    final selected = list.firstWhere(
      (a) => a.isDefault == true,
      orElse: () => list.first,
    );
    return selected.id;
  }

  @override
  void initState() {
    super.initState();
    selectedDays = widget.selectedDays;
    selectedTime = widget.selectedTime;
    startDate = widget.startDate;
    endDate = widget.endDate;
  }

  Future<void> _bookRecurring() async {
    setState(() => _isBooking = true);

    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) {
        throw Exception('Please login to continue');
      }

      final addressId = await _loadAddressId(token);
      if (addressId == null) {
        throw Exception('Please add an address before booking');
      }

      final visits = _calculateVisits();
      final subtotal = widget.items.keys.fold(
        0.0,
        (sum, key) =>
            sum + (widget.services[key]['price'] * widget.items[key]!),
      );
      final gst = subtotal * 0.18;
      final totalPerVisit = subtotal + gst;
      final grandTotal = totalPerVisit * visits;

      // Build services list for the API
      final servicesList = <Map<String, dynamic>>[];
      for (final key in widget.items.keys) {
        if (key >= widget.services.length) continue;
        final qty = widget.items[key] ?? 0;
        if (qty <= 0) continue;

        final s = widget.services[key];
        final serviceId = _parseServiceId(s['service_id'] ?? s['id']);
        if (serviceId == null) continue;

        servicesList.add({'service_id': serviceId, 'quantity': qty});
      }

      if (servicesList.isEmpty) {
        throw Exception('Unable to prepare services for booking');
      }

      final result = await AuthApi.createRecurringBooking(
        token: token,
        addressId: addressId,
        selectedDays: selectedDays,
        timeSlot: selectedTime,
        scheduledDate: _formatYmd(startDate),
        startDate: _formatYmd(startDate),
        endDate: _formatYmd(endDate),
        duration: duration,
        couponCode: null,
        services: servicesList,
        totalVisits: visits,
        subtotalPerVisit: subtotal,
        gstPerVisit: gst,
        totalPerVisit: totalPerVisit,
        grandTotal: grandTotal,
      );

      if (!mounted) return;

      final bookingId =
          (result.data?['id'] ?? result.data?['booking_id']) is num
          ? (result.data?['id'] ?? result.data?['booking_id']) as num
          : null;

      if (result.success == true && bookingId != null) {
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (context) => MaidSearchLoadingScreen(
              totalAmount: grandTotal,
              bookingId: bookingId.toInt(),
            ),
          ),
        );
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              result.message ?? 'Failed to create recurring booking',
            ),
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
      if (mounted) setState(() => _isBooking = false);
    }
  }

  String _formatDate(DateTime date) {
    final months = [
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
    return '${months[date.month - 1]} ${date.day}';
  }

  int _calculateVisits() {
    int visits = 0;
    DateTime current = startDate;
    while (current.isBefore(endDate) || current.isAtSameMomentAs(endDate)) {
      if (selectedDays.contains(_getDayName(current.weekday))) {
        visits++;
      }
      current = current.add(const Duration(days: 1));
    }
    return visits;
  }

  String _getDayName(int weekday) {
    const days = [
      'Monday',
      'Tuesday',
      'Wednesday',
      'Thursday',
      'Friday',
      'Saturday',
      'Sunday',
    ];
    return days[weekday - 1];
  }

  void _updateQuantity(int index, int delta) {
    setState(() {
      if (widget.items.containsKey(index)) {
        int newQty = widget.items[index]! + delta;
        if (newQty > 0) {
          widget.items[index] = newQty;
        } else {
          widget.items.remove(index);
        }
      } else if (delta > 0) {
        widget.items[index] = 1;
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final visits = _calculateVisits();

    return Scaffold(
      backgroundColor: kPrimaryColor,
      appBar: AppBar(
        backgroundColor: kPrimaryColor,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.white),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'My Cart',
          style: GoogleFonts.inter(
            color: Colors.white,
            fontSize: 18,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
        body: AppSafeArea(
          bottomPadding: false,
          child: Column(
            children: [
          // Tab Selector
          Container(
            margin: const EdgeInsets.all(16),
            padding: const EdgeInsets.all(4),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(30),
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withValues(alpha: 0.05),
                  blurRadius: 10,
                ),
              ],
            ),
            child: Row(
              children: [
                _buildTab('Instant', false),
                _buildTab('Scheduled', false),
                _buildTab('Recurring', true),
              ],
            ),
          ),

          // Content
          Expanded(
            child: Container(
              decoration: const BoxDecoration(
                color: kBackgroundColor,
                borderRadius: BorderRadius.only(
                  topLeft: Radius.circular(24),
                  topRight: Radius.circular(24),
                ),
              ),
              child: SingleChildScrollView(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          'Review booking',
                          style: GoogleFonts.inter(
                            fontSize: 16,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        Text(
                          '${widget.items.length} services per visit',
                          style: GoogleFonts.inter(
                            fontSize: 13,
                            color: kTextGrey,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 16),

                    // Service Cards
                    ...widget.items.keys.map((key) {
                      final qty = widget.items[key]!;
                      final service = widget.services[key];
                      return Container(
                        margin: const EdgeInsets.only(bottom: 12),
                        padding: const EdgeInsets.all(16),
                        decoration: BoxDecoration(
                          color: Colors.white,
                          borderRadius: BorderRadius.circular(12),
                          boxShadow: [
                            BoxShadow(
                              color: Colors.black.withValues(alpha: 0.04),
                              blurRadius: 8,
                            ),
                          ],
                        ),
                        child: Column(
                          children: [
                            Row(
                              children: [
                                Container(
                                  width: 48,
                                  height: 48,
                                  decoration: BoxDecoration(
                                    color: const Color(0xFFF5F5F5),
                                    borderRadius: BorderRadius.circular(8),
                                  ),
                                  child: Icon(
                                    Icons.cleaning_services_outlined,
                                    color: Colors.grey[600],
                                    size: 24,
                                  ),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        service['name'],
                                        style: GoogleFonts.inter(
                                          fontWeight: FontWeight.w600,
                                          fontSize: 15,
                                        ),
                                      ),
                                      const SizedBox(height: 4),
                                      Text(
                                        '₹${service['price']}',
                                        style: GoogleFonts.inter(
                                          color: kTextGrey,
                                          fontSize: 13,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 12,
                                    vertical: 6,
                                  ),
                                  decoration: BoxDecoration(
                                    color: kPrimaryColor,
                                    borderRadius: BorderRadius.circular(16),
                                  ),
                                  child: Row(
                                    children: [
                                      Text(
                                        'Added',
                                        style: GoogleFonts.inter(
                                          color: Colors.white,
                                          fontSize: 12,
                                          fontWeight: FontWeight.w500,
                                        ),
                                      ),
                                      const SizedBox(width: 4),
                                      Text(
                                        '$qty',
                                        style: GoogleFonts.inter(
                                          color: Colors.white,
                                          fontSize: 12,
                                          fontWeight: FontWeight.bold,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 16),
                            Divider(height: 1, color: Colors.grey[200]),
                            const SizedBox(height: 16),

                            // Recurring Details
                            _detailRow(
                              'Days selected:',
                              selectedDays.length == 7
                                  ? 'Everyday'
                                  : selectedDays.join(', '),
                            ),
                            const SizedBox(height: 8),
                            _detailRow('Starts at:', selectedTime),
                            const SizedBox(height: 8),
                            _detailRow('Duration:', duration),
                            const SizedBox(height: 16),

                            // Date Range Row
                            Row(
                              children: [
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        'Starts:',
                                        style: GoogleFonts.inter(
                                          fontSize: 11,
                                          color: kTextGrey,
                                        ),
                                      ),
                                      Text(
                                        _formatDate(startDate),
                                        style: GoogleFonts.inter(
                                          fontSize: 13,
                                          fontWeight: FontWeight.w600,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        'Ends:',
                                        style: GoogleFonts.inter(
                                          fontSize: 11,
                                          color: kTextGrey,
                                        ),
                                      ),
                                      Text(
                                        _formatDate(endDate),
                                        style: GoogleFonts.inter(
                                          fontSize: 13,
                                          fontWeight: FontWeight.w600,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        'Visits:',
                                        style: GoogleFonts.inter(
                                          fontSize: 11,
                                          color: kTextGrey,
                                        ),
                                      ),
                                      Text(
                                        '$visits',
                                        style: GoogleFonts.inter(
                                          fontSize: 13,
                                          fontWeight: FontWeight.w600,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                GestureDetector(
                                  onTap: () async {
                                    final result = await Navigator.push(
                                      context,
                                      MaterialPageRoute(
                                        builder: (context) =>
                                            RecurringBookingEditScreen(
                                              selectedDays: selectedDays,
                                              selectedTime: selectedTime,
                                              startDate: startDate,
                                              endDate: endDate,
                                              duration: duration,
                                            ),
                                      ),
                                    );
                                    if (result != null) {
                                      setState(() {
                                        selectedDays = result['selectedDays'];
                                        selectedTime = result['selectedTime'];
                                        startDate = result['startDate'];
                                        endDate = result['endDate'];
                                        duration = result['duration'];
                                      });
                                    }
                                  },
                                  child: Text(
                                    'Edit',
                                    style: GoogleFonts.inter(
                                      color: kPrimaryColor,
                                      fontSize: 13,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          ],
                        ),
                      );
                    }).toList(),

                    Padding(
                      padding: const EdgeInsets.symmetric(vertical: 8.0),
                      child: GestureDetector(
                        onTap: () {},
                        child: Text(
                          'Missed something? Add more services 🤔',
                          style: GoogleFonts.inter(
                            color: kPrimaryColor,
                            fontWeight: FontWeight.w500,
                            fontSize: 14,
                          ),
                        ),
                      ),
                    ),

                    const SizedBox(height: 8),
                    Text(
                      'Booking details',
                      style: GoogleFonts.inter(
                        fontSize: 16,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 12),
                    const AddressDetailsCard(),
                    const SizedBox(height: 12),

                    // Bill Details
                    Text(
                      'Bill Details',
                      style: GoogleFonts.inter(
                        fontSize: 16,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const SizedBox(height: 12),
                    BillDetailsCard(
                      subtotal: widget.items.keys.fold(
                        0.0,
                        (sum, key) =>
                            sum +
                            (widget.services[key]['price'] *
                                widget.items[key]!),
                      ),
                      gst:
                          widget.items.keys.fold(
                            0.0,
                            (sum, key) =>
                                sum +
                                (widget.services[key]['price'] *
                                    widget.items[key]!),
                          ) *
                          0.18,
                      total:
                          widget.items.keys.fold(
                            0.0,
                            (sum, key) =>
                                sum +
                                (widget.services[key]['price'] *
                                    widget.items[key]!),
                          ) *
                          1.18,
                    ),

                    const SizedBox(height: 100),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    ),
      bottomNavigationBar: AppBottomInset(
        child: Container(
          color: Colors.white,
          padding: const EdgeInsets.all(16),
          child: ElevatedButton(
            onPressed: _isBooking ? null : _bookRecurring,
            style: ElevatedButton.styleFrom(
              backgroundColor: kPrimaryColor,
              padding: const EdgeInsets.symmetric(vertical: 16),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(12),
              ),
              elevation: 0,
            ),
            child: _isBooking
                ? SpinKitWave(color: Colors.white, size: 22.0)
                : Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Text(
                        'Pay now',
                        style: GoogleFonts.inter(
                          color: Colors.white,
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                      Container(
                        height: 24,
                        width: 1,
                        color: Colors.white24,
                        margin: const EdgeInsets.symmetric(horizontal: 16),
                      ),
                      Text(
                        '₹${(widget.items.keys.fold(0.0, (sum, key) => sum + (widget.services[key]['price'] * widget.items[key]!)) * 1.18).toStringAsFixed(2)}',
                        style: GoogleFonts.inter(
                          color: Colors.white,
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                    ],
                  ),
          ),
        ),
      ),
    );
  }

  Widget _buildTab(String text, bool isSelected) {
    return Expanded(
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10),
        decoration: BoxDecoration(
          color: isSelected ? kPrimaryColor : Colors.transparent,
          borderRadius: BorderRadius.circular(24),
        ),
        alignment: Alignment.center,
        child: Text(
          text,
          style: GoogleFonts.inter(
            color: isSelected ? Colors.white : Colors.black87,
            fontWeight: FontWeight.w600,
            fontSize: 13,
          ),
        ),
      ),
    );
  }

  Widget _detailRow(String label, String value) {
    return Row(
      children: [
        Text(label, style: GoogleFonts.inter(fontSize: 13, color: kTextGrey)),
        const SizedBox(width: 8),
        Text(
          value,
          style: GoogleFonts.inter(fontSize: 13, fontWeight: FontWeight.w600),
        ),
      ],
    );
  }
}
