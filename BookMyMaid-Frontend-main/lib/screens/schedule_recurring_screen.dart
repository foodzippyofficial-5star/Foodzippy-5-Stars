import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/widgets/cart_common_widgets.dart';
import 'package:maid_app/screens/maid_search_loading_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class ScheduleRecurringScreen extends StatefulWidget {
  final Map<int, int> items;
  final List<Map<String, dynamic>> services;
  final int? bookedForMemberId;
  final Map<int, int> minutesMap;

  const ScheduleRecurringScreen({
    super.key,
    required this.items,
    required this.services,
    this.bookedForMemberId,
    this.minutesMap = const {},
  });

  @override
  State<ScheduleRecurringScreen> createState() =>
      _ScheduleRecurringScreenState();
}

class _ScheduleRecurringScreenState extends State<ScheduleRecurringScreen> {
  List<String> selectedDays = [];
  String? selectedTime;
  int? selectedTimeIndex;
  DateTime? startDate;
  DateTime? endDate;
  DateTime focusedMonth = DateTime.now();
  bool _isCreatingBooking = false;

  final List<String> weekDays = [
    'Monday',
    'Tuesday',
    'Wednesday',
    'Thursday',
    'Friday',
    'Saturday',
    'Sunday',
  ];

  final List<String> timeSlots = List<String>.generate(15, (index) {
    final hour24 = 6 + index; // 6 AM to 8 PM
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    final period = hour24 >= 12 ? 'PM' : 'AM';
    return '$hour12:00 $period';
  });

  DateTime _dateOnly(DateTime date) {
    return DateTime(date.year, date.month, date.day);
  }

  DateTime _minSelectableDate() {
    final today = _dateOnly(DateTime.now());
    final selectedWeekdays = selectedDays
        .map(_weekdayFromName)
        .where((d) => d != -1)
        .toSet();

    if (selectedWeekdays.isEmpty) return today;

    for (var offset = 1; offset <= 7; offset++) {
      final candidate = today.add(Duration(days: offset));
      if (selectedWeekdays.contains(candidate.weekday)) {
        return candidate;
      }
    }

    return today.add(const Duration(days: 1));
  }

  void _ensureValidDateRange() {
    final minDate = _minSelectableDate();
    if (startDate != null && startDate!.isBefore(minDate)) {
      startDate = minDate;
    }
    if (endDate != null && startDate != null && endDate!.isBefore(startDate!)) {
      endDate = startDate;
    }
  }

  String _formatYmd(DateTime date) {
    final y = date.year.toString().padLeft(4, '0');
    final m = date.month.toString().padLeft(2, '0');
    final d = date.day.toString().padLeft(2, '0');
    return '$y-$m-$d';
  }

  void _showSnack(String message, {bool isError = false}) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(message),
        backgroundColor: isError ? Colors.red : Colors.green,
      ),
    );
  }

  int? _parseServiceId(dynamic raw) {
    if (raw is int) return raw;
    if (raw is String) return int.tryParse(raw);
    if (raw is double) return raw.toInt();
    return null;
  }

  int? _parseDurationMinutes(dynamic raw) {
    if (raw == null) return null;
    if (raw is int) return raw;
    if (raw is double) return raw.round();
    final text = raw.toString();
    final match = RegExp(r'(\d+)').firstMatch(text);
    if (match == null) return null;
    return int.tryParse(match.group(1)!);
  }

  int _normalizeMinutes(int? rawMinutes, {int fallback = 30}) {
    final value = rawMinutes ?? fallback;
    final clamped = value.clamp(30, 90);
    final snapped = ((clamped + 15) ~/ 30) * 30;
    return snapped.clamp(30, 90);
  }

  int _minuteAdjustedUnitPrice({required int basePrice, required int minutes}) {
    return ((basePrice * minutes) / 30).round();
  }

  int? _extractBookingId(Map<String, dynamic>? data) {
    if (data == null) return null;

    final bookingContainer = data['booking'];
    final bookingMap = bookingContainer is Map<String, dynamic>
        ? bookingContainer
        : bookingContainer is Map
        ? Map<String, dynamic>.from(bookingContainer)
        : null;

    final raw =
        data['booking_id'] ??
        data['id'] ??
        data['bookingId'] ??
        bookingMap?['booking_id'] ??
        bookingMap?['id'];

    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  List<Map<String, dynamic>> _buildServicesPayload() {
    final payload = <Map<String, dynamic>>[];
    widget.items.forEach((index, qty) {
      if (qty <= 0 || index >= widget.services.length) return;
      final service = widget.services[index];
      final serviceId = _parseServiceId(service['service_id'] ?? service['id']);
      if (serviceId != null) {
        payload.add({'service_id': serviceId, 'quantity': qty});
      }
    });
    return payload;
  }

  double _asDoublePrice(dynamic raw) {
    if (raw is num) return raw.toDouble();
    if (raw is String) return double.tryParse(raw.trim()) ?? 0;
    return 0;
  }

  double _computeSubtotalPerVisit() {
    double subtotal = 0;
    widget.items.forEach((index, qty) {
      if (qty <= 0 || index >= widget.services.length) return;
      final service = widget.services[index];
      final basePrice = _asDoublePrice(
        service['price'] ?? service['unit_price'] ?? service['amount'],
      );
      
      // Get minutes for this service: from minutesMap or from service duration
      final localMinutes = widget.minutesMap[index];
      int minutes;
      if (localMinutes != null) {
        minutes = _normalizeMinutes(localMinutes);
      } else {
        final fromService = _parseDurationMinutes(service['duration']);
        minutes = _normalizeMinutes(fromService);
      }
      
      // Calculate adjusted price based on minutes: 30 min = 1x, 60 min = 2x, 90 min = 3x
      final adjustedPrice = _minuteAdjustedUnitPrice(
        basePrice: basePrice.toInt(),
        minutes: minutes,
      ).toDouble();
      
      subtotal += adjustedPrice * qty;
    });
    return subtotal;
  }

  String _formatSessionCostPerVisit() {
    final amount = _computeSubtotalPerVisit();
    final hasDecimal = amount != amount.roundToDouble();
    final formatted = hasDecimal
        ? amount.toStringAsFixed(2)
        : amount.toStringAsFixed(0);
    return '₹$formatted per visit';
  }

  int _weekdayFromName(String day) {
    switch (day.toLowerCase()) {
      case 'monday':
        return DateTime.monday;
      case 'tuesday':
        return DateTime.tuesday;
      case 'wednesday':
        return DateTime.wednesday;
      case 'thursday':
        return DateTime.thursday;
      case 'friday':
        return DateTime.friday;
      case 'saturday':
        return DateTime.saturday;
      case 'sunday':
        return DateTime.sunday;
      default:
        return -1;
    }
  }

  int _countTotalVisits(DateTime start, DateTime end, List<String> days) {
    if (end.isBefore(start)) return 0;
    final selectedWeekdays = days
        .map(_weekdayFromName)
        .where((d) => d != -1)
        .toSet();
    if (selectedWeekdays.isEmpty) return 0;

    int count = 0;
    DateTime current = DateTime(start.year, start.month, start.day);
    final last = DateTime(end.year, end.month, end.day);
    while (!current.isAfter(last)) {
      if (selectedWeekdays.contains(current.weekday)) {
        count++;
      }
      current = current.add(const Duration(days: 1));
    }
    return count;
  }

  Future<int?> _loadAddressId() async {
    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) return null;
    final addresses = await AuthApi.getAddresses(token: token);
    final list = addresses.data ?? [];
    if (list.isEmpty) return null;
    final selected = list.firstWhere(
      (a) => a.isDefault == true,
      orElse: () => list.first,
    );
    return selected.id;
  }

  Future<void> _createRecurringBooking() async {
    if (_isCreatingBooking) return;
    if (selectedDays.isEmpty ||
        selectedTime == null ||
        startDate == null ||
        endDate == null) {
      _showSnack('Please complete all selections', isError: true);
      return;
    }

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      _showSnack('Please log in to continue', isError: true);
      return;
    }

    final addressId = await _loadAddressId();
    if (addressId == null) {
      _showSnack('Please add an address before booking', isError: true);
      return;
    }

    final servicesPayload = _buildServicesPayload();
    if (servicesPayload.isEmpty) {
      _showSnack('Unable to prepare services for booking', isError: true);
      return;
    }

    final subtotalPerVisit = _computeSubtotalPerVisit();
    final gstPerVisit = subtotalPerVisit * 0.18;
    final totalPerVisit = subtotalPerVisit + gstPerVisit;
    final totalVisits = _countTotalVisits(startDate!, endDate!, selectedDays);
    final grandTotal = totalPerVisit * totalVisits;

    if (totalVisits <= 0) {
      _showSnack(
        'No recurring visits found in selected date range',
        isError: true,
      );
      return;
    }

    setState(() => _isCreatingBooking = true);
    try {
      final response = await AuthApi.createRecurringBooking(
        token: token,
        addressId: addressId,
        selectedDays: selectedDays,
        timeSlot: selectedTime!,
        scheduledDate: _formatYmd(startDate!),
        startDate: _formatYmd(startDate!),
        endDate: _formatYmd(endDate!),
        duration: '1 hr',
        couponCode: null,
        services: servicesPayload,
        totalVisits: totalVisits,
        subtotalPerVisit: subtotalPerVisit,
        gstPerVisit: gstPerVisit,
        totalPerVisit: totalPerVisit,
        grandTotal: grandTotal,
        bookedForMemberId: widget.bookedForMemberId,
      );

      if (!mounted) return;
      if (response.success == true) {
        final bookingId = _extractBookingId(response.data);
        _showSnack(response.message ?? 'Recurring booking created');
        Navigator.pushReplacement(
          context,
          MaterialPageRoute(
            builder: (_) => MaidSearchLoadingScreen(
              totalAmount: grandTotal,
              bookingId: bookingId,
            ),
          ),
        );
      } else {
        _showSnack(
          response.message ?? 'Failed to create recurring booking',
          isError: true,
        );
      }
    } catch (e) {
      _showSnack('Failed to create recurring booking: $e', isError: true);
    } finally {
      if (mounted) setState(() => _isCreatingBooking = false);
    }
  }

  @override
  Widget build(BuildContext context) {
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
          'Schedule recurring',
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            color: Colors.white,
            fontSize: 18,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Top Purple Section
          Padding(
            padding: const EdgeInsets.all(16.0),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Select days',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    color: Colors.white,
                    fontSize: 14,
                    fontWeight: FontWeight.w400,
                  ),
                ),
                const SizedBox(height: 8),
                GestureDetector(
                  onTap: () {
                    _showDaySelectionBottomSheet(context);
                  },
                  child: Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 14,
                    ),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Expanded(
                          child: Text(
                            selectedDays.isEmpty
                                ? 'Select'
                                : selectedDays.length == 7
                                ? 'Everyday'
                                : selectedDays.join(', '),
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              color: selectedDays.isEmpty
                                  ? Colors.grey[600]
                                  : Colors.black,
                              fontSize: 14,
                            ),
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                        Icon(Icons.chevron_right, color: Colors.grey[600]),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 16),
                Text(
                  'Select timings',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    color: Colors.white,
                    fontSize: 14,
                    fontWeight: FontWeight.w400,
                  ),
                ),
              ],
            ),
          ),

          // White Section with Time Slots
          Expanded(
            child: Container(
              decoration: const BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.only(
                  topLeft: Radius.circular(20),
                  topRight: Radius.circular(20),
                ),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: SingleChildScrollView(
                      padding: const EdgeInsets.all(16),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'Slot timings',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                              color: kTextBlack,
                            ),
                          ),
                          const SizedBox(height: 8),
                          Text(
                            'Professional will arrive within 30 min of the selected slot',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 12,
                              color: kTextGrey,
                            ),
                          ),
                          const SizedBox(height: 16),

                          // Time Slot Grid
                          GridView.builder(
                            shrinkWrap: true,
                            physics: const NeverScrollableScrollPhysics(),
                            gridDelegate:
                                const SliverGridDelegateWithFixedCrossAxisCount(
                                  crossAxisCount: 3,
                                  childAspectRatio: 2.5,
                                  crossAxisSpacing: 12,
                                  mainAxisSpacing: 12,
                                ),
                            itemCount: timeSlots.length,
                            itemBuilder: (context, index) {
                              final time = timeSlots[index];
                              final isSelected = selectedTimeIndex == index;

                              return GestureDetector(
                                onTap: () {
                                  setState(() {
                                    selectedTime = time;
                                    selectedTimeIndex = index;
                                  });
                                },
                                child: Container(
                                  decoration: BoxDecoration(
                                    color: isSelected
                                        ? kPrimaryColor
                                        : Colors.white,
                                    borderRadius: BorderRadius.circular(8),
                                    border: Border.all(
                                      color: isSelected
                                          ? kPrimaryColor
                                          : Colors.grey[300]!,
                                    ),
                                  ),
                                  child: Center(
                                    child: Text(
                                      time,
                                      style: TextStyle(
                                        fontFamily: 'CenturyGothic',
                                        color: isSelected
                                            ? Colors.white
                                            : kTextBlack,
                                        fontSize: 13,
                                        fontWeight: FontWeight.w500,
                                      ),
                                    ),
                                  ),
                                ),
                              );
                            },
                          ),

                          const SizedBox(height: 24),

                          Text(
                            'How long do you want this service?',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                              color: kTextBlack,
                            ),
                          ),
                          const SizedBox(height: 12),

                          GestureDetector(
                            onTap: selectedDays.isEmpty
                                ? null
                                : () {
                                    _showDateRangeBottomSheet(context);
                                  },
                            child: Container(
                              padding: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                              decoration: BoxDecoration(
                                color: selectedDays.isEmpty
                                    ? Colors.grey[100]
                                    : Colors.white,
                                borderRadius: BorderRadius.circular(8),
                                border: Border.all(color: Colors.grey[300]!),
                              ),
                              child: Row(
                                mainAxisAlignment:
                                    MainAxisAlignment.spaceBetween,
                                children: [
                                  Expanded(
                                    child: Text(
                                      startDate != null && endDate != null
                                          ? '${_formatDate(startDate!)} - ${_formatDate(endDate!)}'
                                          : 'Select date range',
                                      style: TextStyle(
                                        fontFamily: 'CenturyGothic',
                                        color: selectedDays.isEmpty
                                            ? Colors.grey[400]
                                            : startDate != null &&
                                                  endDate != null
                                            ? Colors.black
                                            : Colors.grey[600],
                                        fontSize: 14,
                                      ),
                                      overflow: TextOverflow.ellipsis,
                                    ),
                                  ),
                                  Icon(
                                    Icons.chevron_right,
                                    color: selectedDays.isEmpty
                                        ? Colors.grey[400]
                                        : Colors.grey[600],
                                  ),
                                ],
                              ),
                            ),
                          ),
                          const SizedBox(height: 8),
                          Text(
                            selectedDays.isEmpty
                                ? 'Please first select the days'
                                : 'Select the date range for your service',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 12,
                              color: kTextGrey,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),

                  // Bottom Button
                  Container(
                    padding: const EdgeInsets.all(16),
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
                    child: SafeArea(
                      child: SizedBox(
                        width: double.infinity,
                        height: 50,
                        child: ElevatedButton(
                          onPressed: _isCreatingBooking
                              ? null
                              : () async {
                                  if (selectedTime != null &&
                                      startDate != null &&
                                      endDate != null &&
                                      selectedDays.isNotEmpty) {
                                    await _createRecurringBooking();
                                  } else {
                                    String message =
                                        'Please complete all selections';
                                    if (selectedDays.isEmpty) {
                                      message = 'Please select days';
                                    } else if (startDate == null ||
                                        endDate == null) {
                                      message = 'Please select date range';
                                    } else if (selectedTime == null) {
                                      message = 'Please select a time slot';
                                    }
                                    _showSnack(message, isError: true);
                                  }
                                },
                          style: ElevatedButton.styleFrom(
                            backgroundColor: kPrimaryColor,
                            disabledBackgroundColor: kPrimaryColor.withOpacity(
                              0.5,
                            ),
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(8),
                            ),
                            elevation: 0,
                          ),
                          child: _isCreatingBooking
                              ? Row(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    const SizedBox(
                                      width: 18,
                                      height: 18,
                                      child: CircularProgressIndicator(
                                        strokeWidth: 2,
                                        valueColor:
                                            AlwaysStoppedAnimation<Color>(
                                              Colors.white,
                                            ),
                                      ),
                                    ),
                                    const SizedBox(width: 10),
                                    Text(
                                      'Booking...',
                                      style: TextStyle(
                                        fontFamily: 'CenturyGothic',
                                        color: Colors.white,
                                        fontSize: 16,
                                        fontWeight: FontWeight.w600,
                                      ),
                                    ),
                                  ],
                                )
                              : Text(
                                  'Book recurring',
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    color: Colors.white,
                                    fontSize: 16,
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                        ),
                      ),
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

  void _showDaySelectionBottomSheet(BuildContext context) {
    showModalBottomSheet(
      context: context,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.only(
          topLeft: Radius.circular(20),
          topRight: Radius.circular(20),
        ),
      ),
      builder: (context) {
        return StatefulBuilder(
          builder: (context, setModalState) {
            return Padding(
              padding: const EdgeInsets.all(20.0),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        'Select day of the week',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 16,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                      GestureDetector(
                        onTap: () => Navigator.pop(context),
                        child: Container(
                          padding: const EdgeInsets.all(4),
                          decoration: const BoxDecoration(
                            color: kPrimaryColor,
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(
                            Icons.close,
                            color: Colors.white,
                            size: 18,
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 20),

                  // Everyday option
                  GestureDetector(
                    onTap: () {
                      setModalState(() {
                        if (selectedDays.length == 7) {
                          selectedDays.clear();
                        } else {
                          selectedDays = List.from(weekDays);
                        }
                      });
                      setState(() {
                        _ensureValidDateRange();
                      });
                    },
                    child: Container(
                      margin: const EdgeInsets.only(bottom: 12),
                      padding: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 14,
                      ),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(8),
                        border: Border.all(
                          color: selectedDays.length == 7
                              ? kPrimaryColor
                              : Colors.grey[300]!,
                          width: selectedDays.length == 7 ? 2 : 1,
                        ),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            'Everyday',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 14,
                              fontWeight: FontWeight.w500,
                            ),
                          ),
                          Container(
                            width: 20,
                            height: 20,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              border: Border.all(
                                color: selectedDays.length == 7
                                    ? kPrimaryColor
                                    : Colors.grey[400]!,
                                width: 2,
                              ),
                              color: selectedDays.length == 7
                                  ? kPrimaryColor
                                  : Colors.transparent,
                            ),
                            child: selectedDays.length == 7
                                ? const Icon(
                                    Icons.circle,
                                    size: 12,
                                    color: Colors.white,
                                  )
                                : null,
                          ),
                        ],
                      ),
                    ),
                  ),

                  // Individual days
                  GridView.builder(
                    shrinkWrap: true,
                    physics: const NeverScrollableScrollPhysics(),
                    gridDelegate:
                        const SliverGridDelegateWithFixedCrossAxisCount(
                          crossAxisCount: 2,
                          childAspectRatio: 3.2,
                          crossAxisSpacing: 12,
                          mainAxisSpacing: 12,
                        ),
                    itemCount: selectedDays.isNotEmpty
                        ? weekDays.length + 1
                        : weekDays.length,
                    itemBuilder: (context, index) {
                      if (selectedDays.isNotEmpty && index == weekDays.length) {
                        return SizedBox(
                          width: double.infinity,
                          height: double.infinity,
                          child: ElevatedButton(
                            onPressed: () => Navigator.pop(context),
                            style: ElevatedButton.styleFrom(
                              backgroundColor: kPrimaryColor,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(8),
                              ),
                              elevation: 0,
                            ),
                            child: Text(
                              'Confirm',
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                color: Colors.white,
                                fontSize: 14,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ),
                        );
                      }

                      final day = weekDays[index];
                      final isSelected = selectedDays.contains(day);

                      return GestureDetector(
                        onTap: () {
                          setModalState(() {
                            if (isSelected) {
                              selectedDays.remove(day);
                            } else {
                              selectedDays.add(day);
                            }
                          });
                          setState(() {
                            _ensureValidDateRange();
                          });
                        },
                        child: Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 16,
                            vertical: 10,
                          ),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(8),
                            border: Border.all(
                              color: isSelected
                                  ? kPrimaryColor
                                  : Colors.grey[300]!,
                              width: isSelected ? 2 : 1,
                            ),
                          ),
                          child: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(
                                day,
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 14,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                              Container(
                                width: 20,
                                height: 20,
                                decoration: BoxDecoration(
                                  shape: BoxShape.circle,
                                  border: Border.all(
                                    color: isSelected
                                        ? kPrimaryColor
                                        : Colors.grey[400]!,
                                    width: 2,
                                  ),
                                  color: isSelected
                                      ? kPrimaryColor
                                      : Colors.transparent,
                                ),
                                child: isSelected
                                    ? const Icon(
                                        Icons.circle,
                                        size: 12,
                                        color: Colors.white,
                                      )
                                    : null,
                              ),
                            ],
                          ),
                        ),
                      );
                    },
                  ),
                  const SizedBox(height: 20),
                ],
              ),
            );
          },
        );
      },
    );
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
    return '${date.day.toString().padLeft(2, '0')} ${months[date.month - 1]} ${date.year}';
  }

  String _getMonthYear(DateTime date) {
    final months = [
      'January',
      'February',
      'March',
      'April',
      'May',
      'June',
      'July',
      'August',
      'September',
      'October',
      'November',
      'December',
    ];
    return '${months[date.month - 1]} ${date.year}';
  }

  bool _isDateInRange(DateTime date, DateTime? start, DateTime? end) {
    if (start == null || end == null) return false;
    return date.isAfter(start.subtract(const Duration(days: 1))) &&
        date.isBefore(end.add(const Duration(days: 1)));
  }

  int _getDaysInMonth(DateTime date) {
    return DateTime(date.year, date.month + 1, 0).day;
  }

  int _getFirstDayOfMonth(DateTime date) {
    return DateTime(date.year, date.month, 1).weekday % 7;
  }

  void _showDateRangeBottomSheet(BuildContext context) {
    final minSelectableDate = _minSelectableDate();
    DateTime? tempStartDate = startDate;
    DateTime? tempEndDate = endDate;
    DateTime tempFocusedMonth = focusedMonth;

    if (tempStartDate != null && tempStartDate.isBefore(minSelectableDate)) {
      tempStartDate = minSelectableDate;
    }
    if (tempEndDate != null && tempStartDate != null &&
        tempEndDate.isBefore(tempStartDate)) {
      tempEndDate = tempStartDate;
    }

    showModalBottomSheet(
      context: context,
      backgroundColor: Colors.white,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.only(
          topLeft: Radius.circular(20),
          topRight: Radius.circular(20),
        ),
      ),
      builder: (context) {
        return StatefulBuilder(
          builder: (context, setModalState) {
            final tempVisits = (tempStartDate != null && tempEndDate != null)
                ? _countTotalVisits(tempStartDate!, tempEndDate!, selectedDays)
                : 0;
            return Container(
              height: MediaQuery.of(context).size.height * 0.88,
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // Header
                  Text(
                    'Select date range',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 16,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const SizedBox(height: 4),
                  GestureDetector(
                    onTap: () {
                      setModalState(() {
                        tempStartDate = null;
                        tempEndDate = null;
                      });
                    },
                    child: Text(
                      'Clear',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 14,
                        color: Colors.grey[500],
                      ),
                    ),
                  ),
                  const SizedBox(height: 20),

                  // Month Navigation
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      IconButton(
                        icon: const Icon(Icons.chevron_left),
                        onPressed: () {
                          setModalState(() {
                            tempFocusedMonth = DateTime(
                              tempFocusedMonth.year,
                              tempFocusedMonth.month - 1,
                            );
                          });
                        },
                      ),
                      Text(
                        _getMonthYear(tempFocusedMonth),
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 16,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                      IconButton(
                        icon: const Icon(Icons.chevron_right),
                        onPressed: () {
                          setModalState(() {
                            tempFocusedMonth = DateTime(
                              tempFocusedMonth.year,
                              tempFocusedMonth.month + 1,
                            );
                          });
                        },
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),

                  // Week Days Header
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceAround,
                    children: ['S', 'M', 'T', 'W', 'T', 'F', 'S']
                        .map(
                          (day) => SizedBox(
                            width: 40,
                            child: Center(
                              child: Text(
                                day,
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 14,
                                  fontWeight: FontWeight.w500,
                                  color: Colors.grey[600],
                                ),
                              ),
                            ),
                          ),
                        )
                        .toList(),
                  ),
                  const SizedBox(height: 8),

                  // Calendar Grid
                  Expanded(
                    child: GridView.builder(
                      shrinkWrap: true,
                      physics: const NeverScrollableScrollPhysics(),
                      gridDelegate:
                          const SliverGridDelegateWithFixedCrossAxisCount(
                            crossAxisCount: 7,
                            childAspectRatio: 1.28,
                            crossAxisSpacing: 3,
                            mainAxisSpacing: 3,
                          ),
                      itemCount: 42, // 6 weeks
                      itemBuilder: (context, index) {
                        final firstDay = _getFirstDayOfMonth(tempFocusedMonth);
                        final daysInMonth = _getDaysInMonth(tempFocusedMonth);
                        final dayNumber = index - firstDay + 1;

                        if (dayNumber < 1 || dayNumber > daysInMonth) {
                          return const SizedBox();
                        }

                        final date = DateTime(
                          tempFocusedMonth.year,
                          tempFocusedMonth.month,
                          dayNumber,
                        );

                        final isStart =
                            tempStartDate != null &&
                            tempStartDate!.year == date.year &&
                            tempStartDate!.month == date.month &&
                            tempStartDate!.day == date.day;

                        final isEnd =
                            tempEndDate != null &&
                            tempEndDate!.year == date.year &&
                            tempEndDate!.month == date.month &&
                            tempEndDate!.day == date.day;

                        final isInRangeRaw = _isDateInRange(
                          date,
                          tempStartDate,
                          tempEndDate,
                        );
                        final isInRange = isInRangeRaw && !isStart && !isEnd;
                        final isToday =
                            DateTime.now().year == date.year &&
                            DateTime.now().month == date.month &&
                            DateTime.now().day == date.day;
                        
                        final isBeforeMinDate = date.isBefore(minSelectableDate);

                        return GestureDetector(
                          onTap: isBeforeMinDate ? null : () {
                            setModalState(() {
                              if (tempStartDate == null ||
                                  tempEndDate != null) {
                                // Start new selection from tapped date.
                                tempStartDate = date;
                                tempEndDate = null;
                              } else if (date.isBefore(tempStartDate!)) {
                                // If second tap is before start, swap to keep valid range.
                                tempEndDate = tempStartDate;
                                tempStartDate = date;
                              } else {
                                // Complete range on second tap.
                                tempEndDate = date;
                              }
                            });
                          },
                          child: Container(
                            decoration: BoxDecoration(
                              color: isStart || isEnd
                                  ? kPrimaryColor
                                  : isInRange
                                  ? const Color(0xFFE9DFFF)
                                  : Colors.transparent,
                              borderRadius: BorderRadius.circular(8),
                            ),
                            child: Center(
                              child: Text(
                                '$dayNumber',
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 14,
                                  fontWeight: isStart || isEnd
                                      ? FontWeight.bold
                                      : FontWeight.normal,
                                    color: isBeforeMinDate
                                      ? Colors.grey[400]
                                      : isStart || isEnd
                                      ? Colors.white
                                      : isToday
                                      ? kPrimaryColor
                                      : Colors.black,
                                ),
                              ),
                            ),
                          ),
                        );
                      },
                    ),
                  ),

                  // Summary Section
                  Container(
                    padding: const EdgeInsets.all(16),
                    decoration: BoxDecoration(
                      color: Colors.grey[50],
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Column(
                      children: [
                        _buildSummaryRow(
                          'Days selected',
                          selectedDays.length == 7
                              ? 'Everyday'
                              : selectedDays.join(', '),
                        ),
                        const SizedBox(height: 8),
                        _buildSummaryRow(
                          'Date range',
                          tempStartDate != null && tempEndDate != null
                              ? '${_formatDate(tempStartDate!)} - ${_formatDate(tempEndDate!)}'
                              : 'Select start and end date',
                        ),
                        const SizedBox(height: 8),
                        _buildSummaryRow('Number of services', '$tempVisits'),
                        const SizedBox(height: 8),
                        _buildSummaryRow(
                          'Session cost',
                          _formatSessionCostPerVisit(),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 16),

                  // Done Button
                  SizedBox(
                    width: double.infinity,
                    height: 50,
                    child: ElevatedButton(
                      onPressed: tempStartDate != null && tempEndDate != null && tempVisits > 0
                          ? () {
                              setState(() {
                                startDate = tempStartDate;
                                endDate = tempEndDate;
                                focusedMonth = tempFocusedMonth;
                              });
                              Navigator.pop(context);
                            }
                          : null,
                      style: ElevatedButton.styleFrom(
                        backgroundColor: kPrimaryColor,
                        disabledBackgroundColor: kPrimaryColor.withOpacity(0.5),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(8),
                        ),
                        elevation: 0,
                      ),
                      child: Text(
                        'Done',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontSize: 16,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ),
                  ),
                ],
              ),
            );
          },
        );
      },
    );
  }

  Widget _buildSummaryRow(String label, String value) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Expanded(
          child: Text(
            label,
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 13,
              color: Colors.grey[700],
            ),
          ),
        ),
        const SizedBox(width: 10),
        Expanded(
          child: Text(
            value,
            textAlign: TextAlign.right,
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 13,
              fontWeight: FontWeight.w600,
              color: Colors.black,
            ),
          ),
        ),
      ],
    );
  }
}
