import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/widgets/cart_common_widgets.dart';
import 'package:maid_app/screens/payment_method_screen.dart';
import 'package:maid_app/screens/schedule_recurring_screen.dart';

class RecurringTab extends StatelessWidget {
  final Map<int, int> items;
  final List<Map<String, dynamic>> services;
  final Function(int, int) onChangeQty;
  final VoidCallback? onAddMoreServices;
  final VoidCallback? onClearCart;
  final Function(int)? onRemoveService;
  final int? selectedMemberId;
  final String? addressLabel;
  final String? addressDetails;
  final String? contactName;
  final String? contactPhone;
  final VoidCallback? onChangeAddress;
  final Map<int, int>? minutesMap;
  final Function(int, int)? onChangeMinutes;
  final String? appliedCoupon;
  final Function(Map<String, dynamic>)? onCouponApplied;
  final double couponDiscount;
  final VoidCallback? onCouponRemoved;
  final List<int> tipOptions;
  final int selectedTipAmount;
  final ValueChanged<int> onSelectTip;

  const RecurringTab({
    super.key,
    required this.items,
    required this.services,
    required this.onChangeQty,
    this.onAddMoreServices,
    this.onClearCart,
    this.onRemoveService,
    this.selectedMemberId,
    this.addressLabel,
    this.addressDetails,
    this.contactName,
    this.contactPhone,
    this.onChangeAddress,
    this.minutesMap,
    this.onChangeMinutes,
    this.appliedCoupon,
    this.onCouponApplied,
    this.couponDiscount = 0,
    this.onCouponRemoved,
    required this.tipOptions,
    required this.selectedTipAmount,
    required this.onSelectTip,
  });

  int _asIntPrice(dynamic raw) {
    if (raw is int) return raw;
    if (raw is double) return raw.round();
    if (raw is String) return int.tryParse(raw) ?? 0;
    return 0;
  }

  int _minuteAdjustedUnitPrice({required int basePrice, required int minutes}) {
    return ((basePrice * minutes) / 30).round();
  }

  double _calculateSubtotal(bool useMinutes) {
    double subtotal = 0;
    items.forEach((key, qty) {
      if (key >= services.length) return;
      final basePrice = _asIntPrice(services[key]['price']);
      final mins = minutesMap?[key] ?? 30;
      final unitPrice = useMinutes
          ? _minuteAdjustedUnitPrice(basePrice: basePrice, minutes: mins)
          : basePrice;
      subtotal += unitPrice * qty;
    });
    return subtotal;
  }

  @override
  Widget build(BuildContext context) {
    final useMinutes = onChangeMinutes != null && minutesMap != null;
    final subtotal = _calculateSubtotal(useMinutes);
    final gst = subtotal * 0.18;
    final total = subtotal + gst;
    final normalizedAppliedCoupon = (appliedCoupon ?? '').trim();
    final hasAppliedCoupon = normalizedAppliedCoupon.isNotEmpty;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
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
              Row(
                children: [
                  Text(
                    '${items.length} service per visit',
                    style: GoogleFonts.inter(fontSize: 13, color: kTextGrey),
                  ),
                  const SizedBox(width: 8),
                  GestureDetector(
                    onTap: onClearCart,
                    child: Container(
                      padding: const EdgeInsets.all(6),
                      decoration: BoxDecoration(
                        color: Colors.red.shade50,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Icon(
                        Icons.delete_outline,
                        size: 18,
                        color: Colors.red.shade400,
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: 12),

          // --- UNIQUE RECURRING CARD (Clickable) ---
          // Material(
          //   color: Colors.transparent,
          //   child: InkWell(
          //     onTap: () async {
          //       print('Card tapped - Navigating to ScheduleRecurringScreen');
          //       final method = await Navigator.push<PaymentMethod>(
          //         context,
          //         MaterialPageRoute(
          //           builder: (_) => PaymentMethodScreen(
          //             totalAmount: total,
          //           ),
          //         ),
          //       );

          //       if (method == null) return;

          //       final result = await Navigator.push(
          //         context,
          //         MaterialPageRoute(
          //           builder: (context) => ScheduleRecurringScreen(
          //             items: items,
          //             services: services,
          //             bookedForMemberId: selectedMemberId,
          //           ),
          //         )
          //       );
          //       if (result != null) {
          //         // Handle selected time slot
          //         ScaffoldMessenger.of(context).showSnackBar(
          //           SnackBar(
          //             content: Text('Time slot selected: $result'),
          //             backgroundColor: Colors.green,
          //             behavior: SnackBarBehavior.floating,
          //           ),
          //         );
          //       }
          //     },
          //     borderRadius: BorderRadius.circular(12),
          //     child: Ink(
          //       padding: const EdgeInsets.all(16),
          //       decoration: BoxDecoration(
          //         color: Colors.white,
          //         borderRadius: BorderRadius.circular(12),
          //         border: Border.all(color: Colors.grey.shade200),
          //       ),
          //       child: Row(
          //         crossAxisAlignment: CrossAxisAlignment.start,
          //         children: [
          //           Expanded(
          //             child: Column(
          //               crossAxisAlignment: CrossAxisAlignment.start,
          //               children: [
          //                 Text(
          //                   'Select frequency & time for recurring services',
          //                   style: GoogleFonts.inter(
          //                     fontWeight: FontWeight.w700,
          //                     fontSize: 14,
          //                   ),
          //                 ),
          //                 const SizedBox(height: 4),
          //                 Text(
          //                   'Save up to 25 per service with auto-scheduled bookings',
          //                   style: GoogleFonts.inter(
          //                     color: kTextGrey,
          //                     fontSize: 12,
          //                   ),
          //                 ),
          //                 const SizedBox(height: 12),
          //                 _checkItem('Select days of your choice'),
          //                 const SizedBox(height: 4),
          //                 _checkItem('Priority service, same slot, no hassle'),
          //               ],
          //             ),
          //           ),
          //           Container(
          //             padding: const EdgeInsets.all(8),
          //             decoration: BoxDecoration(
          //               color: const Color(0xFFF3EFFF),
          //               borderRadius: BorderRadius.circular(8),
          //             ),
          //             child: const Icon(
          //               Icons.calendar_month_outlined,
          //               color: kPrimaryColor,
          //               size: 20,
          //             ),
          //           ),
          //         ],
          //       ),
          //     ),
          //   ),
          // ),
          const SizedBox(height: 20),

          // Services
          ...items.keys.map((key) {
            final qty = items[key]!;
            final service = services[key];
            final mins = minutesMap?[key] ?? 30;
            final basePrice = _asIntPrice(service['price']);
            final displayPrice = useMinutes
                ? _minuteAdjustedUnitPrice(basePrice: basePrice, minutes: mins)
                : basePrice;
            return ServiceItemCard(
              name: service['name'],
              price: displayPrice,
              quantity: useMinutes ? mins : qty,
              showAsMinutes: useMinutes,
              onDelete: onRemoveService != null
                  ? () => onRemoveService!(key)
                  : null,
              onAdd: useMinutes
                  ? () => onChangeMinutes!(key, 1)
                  : () => onChangeQty(key, 1),
              onRemove: useMinutes
                  ? () => onChangeMinutes!(key, -1)
                  : () => onChangeQty(key, -1),
            );
          }).toList(),

          Padding(
            padding: const EdgeInsets.symmetric(vertical: 8.0),
            child: GestureDetector(
              onTap: onAddMoreServices,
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

          CouponCard(
            orderAmount: total,
            appliedCoupon: appliedCoupon,
            onCouponApplied: onCouponApplied,
            onCouponRemoved: onCouponRemoved,
          ),
          AddressDetailsCard(
            addressLabel: addressLabel,
            addressDetails: addressDetails,
            contactName: contactName,
            contactPhone: contactPhone,
            onChangeAddress: onChangeAddress,
          ),

          const SizedBox(height: 12),
          TipSection(
            options: tipOptions,
            selectedAmount: selectedTipAmount,
            onSelect: onSelectTip,
          ),

          const SizedBox(height: 12),

          if (hasAppliedCoupon) ...[
            const SizedBox(height: 12),
            AppliedCouponSummary(couponCode: normalizedAppliedCoupon),
          ],

          const SizedBox(height: 12),

          // Bill Details Card
          BillDetailsCard(
            subtotal: subtotal,
            gst: gst,
            total: total,
            discount: couponDiscount,
            tipAmount: selectedTipAmount.toDouble(),
            appliedCouponCode: appliedCoupon,
          ),

          const SizedBox(height: 100),
        ],
      ),
    );
  }

  Widget _checkItem(String text) {
    return Row(
      children: [
        const Icon(Icons.check_circle, size: 14, color: Colors.grey),
        const SizedBox(width: 8),
        Expanded(
          child: Text(
            text,
            style: GoogleFonts.inter(fontSize: 12, color: kTextBlack),
          ),
        ),
      ],
    );
  }
}
