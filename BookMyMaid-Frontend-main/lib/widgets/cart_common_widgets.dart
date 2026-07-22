import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/models/getavailabledates_models.dart';
import '../screens/apply_coupon_screen.dart';
import '../api/auth_api.dart';
import '../api/auth_storage.dart';
import '../api/models/getavailabletimeslots_models.dart';

// exact colors from image
const Color kPrimaryColor = Color(0xFF6E40C9);
const Color kBackgroundColor = Color(0xFFF2F2F2);
const Color kTextBlack = Color(0xFF1D1D1D);
const Color kTextGrey = Color(0xFF757575);

// ---------------------------------------------------------------------------
// 1. Service Item Card (The white card with the utensil icon and counter)
// ---------------------------------------------------------------------------
class ServiceItemCard extends StatelessWidget {
  final String name;
  final int price;
  final int quantity;
  final VoidCallback onAdd;
  final VoidCallback onRemove;
  final bool showAsMinutes;
  final VoidCallback? onDelete;

  const ServiceItemCard({
    super.key,
    required this.name,
    required this.price,
    required this.quantity,
    required this.onAdd,
    required this.onRemove,
    this.showAsMinutes = false,
    this.onDelete,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      child: Stack(
        children: [
          Container(
            padding: EdgeInsets.fromLTRB(12, onDelete != null ? 18 : 12, 12, 12),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.04),
                  blurRadius: 8,
                  offset: const Offset(0, 2),
                ),
              ],
            ),
            child: Row(
              children: [
                // Icon Box
                Container(
                  width: 48,
                  height: 48,
                  decoration: BoxDecoration(
                    color: const Color(0xFFF5F5F5),
                    borderRadius: BorderRadius.circular(8),
                  ),
                  child: Icon(
                    name.toLowerCase().contains('sweep')
                        ? Icons.cleaning_services_outlined
                        : Icons.kitchen_outlined,
                    color: Colors.grey[600],
                    size: 24,
                  ),
                ),
                const SizedBox(width: 12),

                // Name & Price
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        name,
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontWeight: FontWeight.w600,
                          fontSize: 15,
                          color: kTextBlack,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        '₹$price',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontWeight: FontWeight.w400,
                          color: kTextGrey,
                          fontSize: 13,
                        ),
                      ),
                    ],
                  ),
                ),

                // Counter / Minutes selector
                showAsMinutes
                    ? Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Container(
                            height: 36,
                            padding: const EdgeInsets.symmetric(horizontal: 2),
                            decoration: BoxDecoration(
                              color: const Color(0xFFF7F2FF),
                              borderRadius: BorderRadius.circular(20),
                              border: Border.all(
                                color: const Color(0xFFC9B3F6),
                                width: 1.4,
                              ),
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                IconButton(
                                  icon: const Icon(
                                    Icons.remove,
                                    size: 16,
                                    color: kPrimaryColor,
                                  ),
                                  onPressed: onRemove,
                                  padding: EdgeInsets.zero,
                                  constraints: const BoxConstraints(minWidth: 24),
                                ),
                                SizedBox(
                                  width: 28,
                                  child: Text(
                                    '$quantity',
                                    textAlign: TextAlign.center,
                                    style: TextStyle(
                                      fontFamily: 'CenturyGothic',
                                      color: kPrimaryColor,
                                      fontWeight: FontWeight.w700,
                                      fontSize: 16,
                                    ),
                                  ),
                                ),
                                IconButton(
                                  icon: const Icon(
                                    Icons.add,
                                    size: 16,
                                    color: kPrimaryColor,
                                  ),
                                  onPressed: onAdd,
                                  padding: EdgeInsets.zero,
                                  constraints: const BoxConstraints(minWidth: 24),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            'Minutes',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              color: kTextGrey,
                              fontSize: 11,
                              fontWeight: FontWeight.w500,
                            ),
                          ),
                        ],
                      )
                    : Container(
                        height: 32,
                        decoration: BoxDecoration(
                          color: kPrimaryColor,
                          borderRadius: BorderRadius.circular(16),
                        ),
                        child: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            IconButton(
                              icon: const Icon(
                                Icons.remove,
                                size: 16,
                                color: Colors.white,
                              ),
                              onPressed: onRemove,
                              padding: EdgeInsets.zero,
                              constraints: const BoxConstraints(minWidth: 32),
                            ),
                            Text(
                              '$quantity',
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                color: Colors.white,
                                fontWeight: FontWeight.bold,
                                fontSize: 14,
                              ),
                            ),
                            IconButton(
                              icon: const Icon(
                                Icons.add,
                                size: 16,
                                color: Colors.white,
                              ),
                              onPressed: onAdd,
                              padding: EdgeInsets.zero,
                              constraints: const BoxConstraints(minWidth: 32),
                            ),
                          ],
                        ),
                      ),
              ],
            ),
          ),
          if (onDelete != null)
            Positioned(
              top: 6,
              right: 6,
              child: GestureDetector(
                onTap: onDelete,
                child: Container(
                  width: 20,
                  height: 20,
                  decoration: BoxDecoration(
                    color: Colors.red.shade50,
                    shape: BoxShape.circle,
                  ),
                  child: Icon(
                    Icons.close,
                    size: 14,
                    color: Colors.red.shade800,
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 2. Coupon Card
// ---------------------------------------------------------------------------
class CouponCard extends StatefulWidget {
  final double orderAmount;
  final int? bookingId;
  final String? appliedCoupon;
  final Function(Map<String, dynamic>)? onCouponApplied;
  final VoidCallback? onCouponRemoved;

  const CouponCard({
    super.key,
    required this.orderAmount,
    this.bookingId,
    this.appliedCoupon,
    this.onCouponApplied,
    this.onCouponRemoved,
  });

  @override
  State<CouponCard> createState() => _CouponCardState();
}

class _CouponCardState extends State<CouponCard> {
  Future<void> _openCouponScreen() async {
    final result = await Navigator.push<dynamic>(
      context,
      MaterialPageRoute(
        builder: (context) =>
            ApplyCouponScreen(
              orderAmount: widget.orderAmount,
              bookingId: widget.bookingId,
            ),
      ),
    );
    if (result != null && widget.onCouponApplied != null) {
      if (result is Map<String, dynamic>) {
        widget.onCouponApplied!(result);
      } else if (result is String) {
        widget.onCouponApplied!({'code': result});
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.symmetric(vertical: 12),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: widget.appliedCoupon != null
            ? Border.all(color: Colors.green.shade400, width: 1.5)
            : null,
        boxShadow: [
          BoxShadow(color: Colors.black.withOpacity(0.04), blurRadius: 8),
        ],
      ),
      child: _buildDefaultState(),
    );
  }

  Widget _buildDefaultState() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        ListTile(
          visualDensity: const VisualDensity(horizontal: 0, vertical: -2),
          title: Text(
            'View all coupons',
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontWeight: FontWeight.w600,
              fontSize: 14,
            ),
          ),
          trailing: Icon(Icons.chevron_right, color: Colors.grey[400]),
          onTap: _openCouponScreen,
        ),
        if (widget.appliedCoupon != null)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
            child: Row(
              children: [
                Expanded(
                  child: Text(
                    widget.appliedCoupon!,
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 13,
                      fontWeight: FontWeight.w700,
                      color: Colors.green.shade700,
                    ),
                  ),
                ),
                GestureDetector(
                  onTap: widget.onCouponRemoved,
                  child: Text(
                    'Remove',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: Colors.red,
                      fontWeight: FontWeight.w600,
                      fontSize: 12,
                    ),
                  ),
                ),
              ],
            ),
          ),
      ],
    );
  }
}

// ---------------------------------------------------------------------------
// 3. Applied Coupon Summary (Shown above payment details)
// ---------------------------------------------------------------------------
class AppliedCouponSummary extends StatelessWidget {
  final String couponCode;

  const AppliedCouponSummary({super.key, required this.couponCode});

  @override
  Widget build(BuildContext context) {
    final trimmedCode = couponCode.trim();
    if (trimmedCode.isEmpty) return const SizedBox.shrink();

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color: const Color(0xFFEFF8EE),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: const Color(0xFFA4D9A8), width: 1.2),
      ),
      child: Row(
        children: [
          const Icon(Icons.local_offer_rounded, color: Color(0xFF2E7D32), size: 18),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              'Applied coupon: $trimmedCode',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                color: const Color(0xFF2E7D32),
                fontWeight: FontWeight.w700,
                fontSize: 13,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 4. Bill Details Card (With the green savings text)
// ---------------------------------------------------------------------------
class BillDetailsCard extends StatelessWidget {
  final double subtotal;
  final double gst;
  final double total;
  final double discount;
  final double tipAmount;
  final String? appliedCouponCode;

  const BillDetailsCard({
    super.key,
    required this.subtotal,
    required this.gst,
    required this.total,
    this.discount = 0,
    this.tipAmount = 0.0,
    this.appliedCouponCode,
  });

  @override
  Widget build(BuildContext context) {
    final hasDiscount = discount > 0;
    final safeTip = tipAmount > 0 ? tipAmount : 0.0;
    final basePayable =
        (total - discount).clamp(0, double.infinity).toDouble();
    final payable = basePayable + safeTip;

    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        boxShadow: [
          BoxShadow(color: Colors.black.withOpacity(0.04), blurRadius: 8),
        ],
      ),
      child: Column(
        children: [
          // Top Section
          Padding(
            padding: const EdgeInsets.all(16.0),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'To pay',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontWeight: FontWeight.bold,
                        fontSize: 16,
                      ),
                    ),
                    const SizedBox(height: 4),
                    // Text(
                    //   hasDiscount
                    //       ? '₹${discount.toStringAsFixed(0)} saved on the total!'
                    //       : '₹${(total * 0.15).toStringAsFixed(0)} saved on the total!',
                    //   style: TextStyle(
                    //     fontFamily: 'CenturyGothic',
                    //     color: const Color(0xFF2E7D32),
                    //     fontSize: 12,
                    //     fontWeight: FontWeight.w500,
                    //   ),
                    // ),
                  ],
                ),
                Icon(Icons.keyboard_arrow_down, color: Colors.grey[400]),
              ],
            ),
          ),
          Divider(height: 1, color: Colors.grey[200]),
          // Bottom Section
          Padding(
            padding: const EdgeInsets.all(16.0),
            child: Column(
              children: [
                _row('Sub total', '₹${subtotal.toInt()}'),
                const SizedBox(height: 8),
                _row('GST', '₹${gst.toStringAsFixed(2)}'),
                if (hasDiscount) ...[
                  const SizedBox(height: 8),
                  _row(
                    appliedCouponCode != null && appliedCouponCode!.isNotEmpty
                        ? 'Discount (${appliedCouponCode!})'
                        : 'Discount',
                    '-₹${discount.toStringAsFixed(2)}',
                    valueColor: const Color(0xFF2E7D32),
                  ),
                ],
                if (safeTip > 0) ...[
                  const SizedBox(height: 8),
                  _row('Tip', '₹${safeTip.toStringAsFixed(2)}'),
                ],
                const SizedBox(height: 12),
                Divider(height: 1, color: Colors.grey[200]),
                const SizedBox(height: 12),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      'To pay',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontWeight: FontWeight.bold,
                        fontSize: 15,
                      ),
                    ),
                    Text(
                      '₹${payable.toStringAsFixed(2)}',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontWeight: FontWeight.bold,
                        fontSize: 15,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _row(String label, String value, {Color? valueColor}) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Text(
          label,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            color: kTextGrey,
            fontSize: 14,
          ),
        ),
        Text(
          value,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            color: valueColor ?? kTextBlack,
            fontSize: 14,
            fontWeight: FontWeight.w500,
          ),
        ),
      ],
    );
  }
}

// ---------------------------------------------------------------------------
// 5. Booking Details (Address & Contact)
// ---------------------------------------------------------------------------
class AddressDetailsCard extends StatelessWidget {
  final String? scheduledFor;
  final VoidCallback? onChangeSlot;
  final String? addressLabel;
  final String? addressDetails;
  final String? contactName;
  final String? contactPhone;
  final VoidCallback? onChangeAddress;

  const AddressDetailsCard({
    super.key,
    this.scheduledFor,
    this.onChangeSlot,
    this.addressLabel,
    this.addressDetails,
    this.contactName,
    this.contactPhone,
    this.onChangeAddress,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        boxShadow: [
          BoxShadow(color: Colors.black.withOpacity(0.04), blurRadius: 8),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Booking details',
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontWeight: FontWeight.bold,
              fontSize: 16,
            ),
          ),
          const SizedBox(height: 16),

          // Scheduled For row (only shown in Scheduled tab when slot selected)
          if (scheduledFor != null) ...[
            Row(
              children: [
                const Icon(
                  Icons.access_time_rounded,
                  size: 20,
                  color: Colors.black54,
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Scheduled for',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontWeight: FontWeight.w600,
                          fontSize: 14,
                        ),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        scheduledFor!,
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: kTextGrey,
                          fontSize: 13,
                        ),
                      ),
                    ],
                  ),
                ),
                GestureDetector(
                  onTap: onChangeSlot,
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Text(
                        'Change slot',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: kPrimaryColor,
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                      const SizedBox(width: 2),
                      const Icon(
                        Icons.chevron_right,
                        size: 10,
                        color: kPrimaryColor,
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 16),
          ],

          InkWell(
            onTap: onChangeAddress,
            borderRadius: BorderRadius.circular(8),
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 4),
              child: Builder(
                builder: (_) {
                  final hasLabel =
                      addressLabel != null && addressLabel!.trim().isNotEmpty;
                  final hasDetails = addressDetails != null &&
                      addressDetails!.trim().isNotEmpty;
                  final hasSelection = hasLabel || hasDetails;

                  final titleText = hasSelection
                      ? (hasLabel ? addressLabel!.trim() : 'Address')
                      : 'Select address';
                  final subtitleText = hasSelection
                      ? (hasDetails ? addressDetails!.trim() : null)
                      : 'Tap to choose a delivery address';
                  final actionLabel = hasSelection ? 'Change' : 'Select';

                  return Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(
                        Icons.location_on_outlined,
                        size: 20,
                        color: Colors.black54,
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              titleText,
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                fontWeight: FontWeight.w600,
                                fontSize: 14,
                                color: hasSelection
                                    ? kTextBlack
                                    : kPrimaryColor,
                              ),
                            ),
                            if (subtitleText != null) ...[
                              const SizedBox(height: 2),
                              Text(
                                subtitleText,
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  color: kTextGrey,
                                  fontSize: 13,
                                ),
                              ),
                            ],
                          ],
                        ),
                      ),
                      const SizedBox(width: 8),
                      if (onChangeAddress != null)
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 10,
                            vertical: 6,
                          ),
                          decoration: BoxDecoration(
                            color: kPrimaryColor.withOpacity(0.1),
                            borderRadius: BorderRadius.circular(20),
                          ),
                          child: Text(
                            actionLabel,
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              color: kPrimaryColor,
                              fontSize: 12,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        )
                      else
                        const Icon(
                          Icons.chevron_right,
                          size: 20,
                          color: Colors.black45,
                        ),
                    ],
                  );
                },
              ),
            ),
          ),
          const SizedBox(height: 16),
          if ((contactName != null && contactName!.trim().isNotEmpty) ||
              (contactPhone != null && contactPhone!.trim().isNotEmpty))
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Icon(
                  Icons.person_outline,
                  size: 20,
                  color: Colors.black54,
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      if (contactName != null &&
                          contactName!.trim().isNotEmpty)
                        Text(
                          contactName!,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontWeight: FontWeight.w600,
                            fontSize: 14,
                          ),
                        ),
                      if (contactPhone != null &&
                          contactPhone!.trim().isNotEmpty) ...[
                        const SizedBox(height: 2),
                        Text(
                          contactPhone!,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            color: kTextGrey,
                            fontSize: 13,
                          ),
                        ),
                      ],
                    ],
                  ),
                ),
              ],
            ),
        ],
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 6. Tip Section (Shown under booking details)
// ---------------------------------------------------------------------------
class TipSection extends StatelessWidget {
  final List<int> options;
  final int selectedAmount;
  final ValueChanged<int> onSelect;

  const TipSection({
    super.key,
    required this.options,
    required this.selectedAmount,
    required this.onSelect,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color: const Color(0xFFF7F4FF),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: kPrimaryColor.withOpacity(0.2)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Add tip for your maid',
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: kTextBlack,
            ),
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: options.map((amount) {
              final isSelected = selectedAmount == amount;
              final label = amount == 0 ? 'No tip' : '₹$amount';
              return ChoiceChip(
                label: Text(
                  label,
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontWeight: FontWeight.w600,
                    fontSize: 12,
                    color: kPrimaryColor,
                  ),
                ),
                selected: isSelected,
                onSelected: (_) => onSelect(amount),
                selectedColor: kPrimaryColor.withOpacity(0.15),
                backgroundColor: Colors.white,
                side: BorderSide(
                  color: isSelected
                      ? kPrimaryColor
                      : kPrimaryColor.withOpacity(0.3),
                ),
                showCheckmark: false,
                padding: const EdgeInsets.symmetric(horizontal: 10),
              );
            }).toList(),
          ),
          const SizedBox(height: 6),
          Text(
            'Selected tip: ₹$selectedAmount - Tip will be added during payment.',
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 11.5,
              color: kTextGrey,
            ),
          ),
        ],
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 5. Time Slot Bottom Sheet
// ---------------------------------------------------------------------------
class TimeSlotBottomSheet extends StatefulWidget {
  final int serviceId;
  const TimeSlotBottomSheet({super.key, required this.serviceId});

  @override
  State<TimeSlotBottomSheet> createState() => _TimeSlotBottomSheetState();
}

class _TimeSlotBottomSheetState extends State<TimeSlotBottomSheet> {
  int _selectedDateIndex = 0;
  String? _selectedTimeSlot;
  DateTime _selectedDate = DateTime.now();

  List<AvailableSlot> _slots = [];
  bool _isLoadingSlots = false;

  List<AvailableDate> _availableDates = [];
  bool _isLoadingDates = false;

  @override
  void initState() {
    super.initState();
    _loadAvailableDates(DateTime.now(), syncSlots: true);
  }

  bool _isSameDate(DateTime? a, DateTime? b) {
    if (a == null || b == null) return false;
    return a.year == b.year && a.month == b.month && a.day == b.day;
  }

  Future<void> _loadAvailableDates(
    DateTime month, {
    DateTime? preferredDate,
    bool syncSlots = false,
  }) async {
    setState(() => _isLoadingDates = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final monthStr =
          '${month.year}-${month.month.toString().padLeft(2, '0')}';
      final result = await AuthApi.getAvailableDates(
        token: token,
        month: monthStr,
        serviceId: widget.serviceId,
      );
      if (mounted) {
        final dates = result.data?.availableDates ?? [];

        int selectedIndex = -1;
        DateTime resolvedDate = preferredDate ?? _selectedDate;

        if (dates.isNotEmpty) {
          // Keep current/picked date selected when present; otherwise pick first available date.
          selectedIndex = dates.indexWhere(
            (d) => _isSameDate(d.date, preferredDate ?? _selectedDate),
          );
          if (selectedIndex == -1 && preferredDate == null) {
            selectedIndex = dates.indexWhere((d) => d.hasAvailability == true);
            if (selectedIndex == -1) {
              selectedIndex = 0;
            }
          }
          if (selectedIndex != -1) {
            resolvedDate = dates[selectedIndex].date ?? resolvedDate;
          }
        }

        setState(() {
          _availableDates = dates;
          _selectedDateIndex = selectedIndex;
          _selectedDate = resolvedDate;
        });

        if (syncSlots) {
          await _loadSlots(resolvedDate);
        }
      }
    } catch (e) {
      debugPrint('[AvailableDates] Failed to load dates: $e');
    } finally {
      if (mounted) setState(() => _isLoadingDates = false);
    }
  }

  Future<void> _loadSlots(DateTime date) async {
    setState(() {
      _isLoadingSlots = true;
      _slots = [];
      _selectedTimeSlot = null;
    });
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final dateStr =
          '${date.year}-${date.month.toString().padLeft(2, '0')}-${date.day.toString().padLeft(2, '0')}';
      final result = await AuthApi.getAvailableTimeSlots(
        token: token,
        date: dateStr,
        serviceId: widget.serviceId,
      );
      if (mounted) {
        setState(() => _slots = result.data?.availableSlots ?? []);
      }
    } catch (e) {
      debugPrint('[TimeSlot] Failed to load slots: $e');
    } finally {
      if (mounted) setState(() => _isLoadingSlots = false);
    }
  }

  String _shortDay(String? day) {
    if (day == null || day.isEmpty) return '';
    return day.substring(0, day.length >= 3 ? 3 : day.length);
  }

  Future<void> _showDatePicker() async {
    final picked = await showDatePicker(
      context: context,
      initialDate: _selectedDate,
      firstDate: DateTime.now(),
      lastDate: DateTime.now().add(const Duration(days: 365)),
      builder: (context, child) {
        return Theme(
          data: Theme.of(context).copyWith(
            colorScheme: const ColorScheme.light(
              primary: kPrimaryColor,
              onPrimary: Colors.white,
              surface: Colors.white,
              onSurface: Colors.black,
            ),
          ),
          child: child!,
        );
      },
    );
    if (picked != null) {
      // Reload available dates if month changed
      if (picked.year != _selectedDate.year ||
          picked.month != _selectedDate.month) {
        await _loadAvailableDates(
          picked,
          preferredDate: picked,
          syncSlots: true,
        );
      } else {
        setState(() {
          _selectedDate = picked;
          _selectedDateIndex = _availableDates.indexWhere(
            (d) => _isSameDate(d.date, picked),
          );
        });
        _loadSlots(picked);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      height: MediaQuery.of(context).size.height * 0.75,
      decoration: const BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.only(
          topLeft: Radius.circular(24),
          topRight: Radius.circular(24),
        ),
      ),
      child: Column(
        children: [
          // Header
          Padding(
            padding: const EdgeInsets.all(20),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  'Select start time of service',
                  style: GoogleFonts.inter(
                    fontSize: 16,
                    fontWeight: FontWeight.w600,
                    color: kPrimaryColor,
                  ),
                ),
                Row(
                  children: [
                    GestureDetector(
                      onTap: () => Navigator.pop(context),
                      child: Container(
                        width: 32,
                        height: 32,
                        decoration: const BoxDecoration(
                          color: kPrimaryColor,
                          shape: BoxShape.circle,
                        ),
                        child: const Icon(
                          Icons.close,
                          color: Colors.white,
                          size: 20,
                        ),
                      ),
                    ),
                    const SizedBox(width: 12),
                    GestureDetector(
                      onTap: _showDatePicker,
                      child: Container(
                        width: 32,
                        height: 32,
                        decoration: BoxDecoration(
                          color: kPrimaryColor,
                          borderRadius: BorderRadius.circular(8),
                        ),
                        child: const Icon(
                          Icons.calendar_month,
                          color: Colors.white,
                          size: 18,
                        ),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),

          // Date Tabs — driven by available-dates API
          SizedBox(
            height: 80,
            child: _isLoadingDates
                ? const Center(
                    child: CircularProgressIndicator(color: kPrimaryColor),
                  )
                : _availableDates.isEmpty
                ? Center(
                    child: Text(
                      'No available dates this month',
                      style: GoogleFonts.inter(
                        color: Colors.grey,
                        fontSize: 13,
                      ),
                    ),
                  )
                : ListView.builder(
                    scrollDirection: Axis.horizontal,
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    itemCount: _availableDates.length,
                    itemBuilder: (context, index) {
                      final d = _availableDates[index];
                      final hasAvail = d.hasAvailability == true;
                      final isSelected = _selectedDateIndex == index;
                      return GestureDetector(
                        onTap: hasAvail
                            ? () {
                                setState(() {
                                  _selectedDateIndex = index;
                                  _selectedDate = d.date ?? _selectedDate;
                                });
                                _loadSlots(d.date ?? _selectedDate);
                              }
                            : null,
                        child: AnimatedContainer(
                          duration: const Duration(milliseconds: 300),
                          curve: Curves.easeInOut,
                          width: 80,
                          margin: const EdgeInsets.only(right: 12),
                          decoration: BoxDecoration(
                            color: isSelected
                                ? kPrimaryColor.withOpacity(0.1)
                                : hasAvail
                                ? Colors.grey[100]
                                : Colors.grey[50],
                            borderRadius: BorderRadius.circular(12),
                            border: Border.all(
                              color: isSelected
                                  ? kPrimaryColor
                                  : Colors.transparent,
                              width: 2,
                            ),
                          ),
                          child: Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              AnimatedDefaultTextStyle(
                                duration: const Duration(milliseconds: 300),
                                curve: Curves.easeInOut,
                                style: GoogleFonts.inter(
                                  fontSize: 14,
                                  fontWeight: FontWeight.w600,
                                  color: isSelected
                                      ? kPrimaryColor
                                      : hasAvail
                                      ? Colors.black87
                                      : Colors.grey[400]!,
                                ),
                                child: Text(d.displayDate ?? ''),
                              ),
                              const SizedBox(height: 4),
                              AnimatedDefaultTextStyle(
                                duration: const Duration(milliseconds: 300),
                                curve: Curves.easeInOut,
                                style: GoogleFonts.inter(
                                  fontSize: 12,
                                  color: isSelected
                                      ? kPrimaryColor
                                      : hasAvail
                                      ? Colors.grey[600]!
                                      : Colors.grey[400]!,
                                ),
                                child: Text(_shortDay(d.day)),
                              ),
                            ],
                          ),
                        ),
                      );
                    },
                  ),
          ),

          const SizedBox(height: 20),

          // Time Slots
          Expanded(
            child: _isLoadingSlots
                ? const Center(
                    child: CircularProgressIndicator(color: kPrimaryColor),
                  )
                : _slots.isEmpty
                ? Center(
                    child: Text(
                      'No slots available for this date',
                      style: GoogleFonts.inter(
                        color: Colors.grey,
                        fontSize: 14,
                      ),
                    ),
                  )
                : Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 20),
                    child: GridView.builder(
                      gridDelegate:
                          const SliverGridDelegateWithFixedCrossAxisCount(
                            crossAxisCount: 3,
                            childAspectRatio: 2.5,
                            crossAxisSpacing: 12,
                            mainAxisSpacing: 12,
                          ),
                      itemCount: _slots.length,
                      itemBuilder: (context, index) {
                        final slot = _slots[index];
                        final isAvailable = slot.available == true;
                        final isSelected = _selectedTimeSlot == slot.time;

                        return GestureDetector(
                          onTap: isAvailable
                              ? () => setState(
                                  () => _selectedTimeSlot = slot.time,
                                )
                              : null,
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 250),
                            curve: Curves.easeInOut,
                            decoration: BoxDecoration(
                              color: isSelected
                                  ? kPrimaryColor
                                  : isAvailable
                                  ? Colors.white
                                  : Colors.grey[100],
                              borderRadius: BorderRadius.circular(25),
                              border: Border.all(
                                color: isSelected
                                    ? kPrimaryColor
                                    : isAvailable
                                    ? Colors.grey[300]!
                                    : Colors.grey[200]!,
                                width: 1,
                              ),
                            ),
                            alignment: Alignment.center,
                            child: AnimatedDefaultTextStyle(
                              duration: const Duration(milliseconds: 250),
                              curve: Curves.easeInOut,
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                fontSize: 13,
                                fontWeight: FontWeight.w500,
                                color: isSelected
                                    ? Colors.white
                                    : isAvailable
                                    ? Colors.black87
                                    : Colors.grey[400]!,
                              ),
                              child: Text(slot.time ?? ''),
                            ),
                          ),
                        );
                      },
                    ),
                  ),
          ),

          // Info text
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
            child: Text(
              'Professional will arrive within 30 min of the selected slot',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 12,
                color: Colors.grey[600],
              ),
              textAlign: TextAlign.center,
            ),
          ),

          // Full-width Confirm Button
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 25),
            child: SafeArea(
              child: SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: _selectedTimeSlot != null
                      ? () => Navigator.pop(
                        context, {
                          'time': _selectedTimeSlot,
                          'date': _selectedDate,
                        })
                      : null,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: kPrimaryColor,
                    disabledBackgroundColor: Colors.grey[300],
                    padding: const EdgeInsets.symmetric(vertical: 16),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(12),
                    ),
                    elevation: 0,
                  ),
                  child: Text(
                    _selectedTimeSlot != null
                        ? 'Confirm – $_selectedTimeSlot'
                        : 'Select a time slot',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: _selectedTimeSlot != null
                          ? Colors.white
                          : Colors.grey[600],
                      fontWeight: FontWeight.bold,
                      fontSize: 16,
                    ),
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
