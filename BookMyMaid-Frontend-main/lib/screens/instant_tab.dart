import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/widgets/cart_common_widgets.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class InstantTab extends StatelessWidget {
  final Map<int, int> items;
  final List<Map<String, dynamic>> services;
  final Function(int, int) onChangeQty;
  final Function(int)? onRemoveService;
  final VoidCallback? onAddMoreServices;
  final VoidCallback? onClearCart;
  final String? appliedCoupon;
  final Function(Map<String, dynamic>)? onCouponApplied;
  final double couponDiscount;
  final VoidCallback? onCouponRemoved;
  final String? addressLabel;
  final String? addressDetails;
  final String? contactName;
  final String? contactPhone;
  final VoidCallback? onChangeAddress;
  final bool isAddressLoading;
  final Map<int, int>? minutesMap;
  final Function(int, int)? onChangeMinutes;
  final List<int> tipOptions;
  final int selectedTipAmount;
  final ValueChanged<int> onSelectTip;

  const InstantTab({
    super.key,
    required this.items,
    required this.services,
    required this.onChangeQty,
    this.onRemoveService,
    this.onAddMoreServices,
    this.onClearCart,
    this.appliedCoupon,
    this.onCouponApplied,
    this.couponDiscount = 0,
    this.onCouponRemoved,
    this.addressLabel,
    this.addressDetails,
    this.contactName,
    this.contactPhone,
    this.onChangeAddress,
    this.isAddressLoading = false,
    this.minutesMap,
    this.onChangeMinutes,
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

  @override
  Widget build(BuildContext context) {
    const Color kTextGrey = Color(0xFF999999); // Define kTextGrey as a constant

    // Calculate totals
    double subtotal = 0;
    final useMinutes = onChangeMinutes != null && minutesMap != null;
    items.forEach((key, qty) {
      if (key < services.length) {
        final basePrice = _asIntPrice(services[key]['price']);
        final mins = minutesMap?[key] ?? 30;
        final unitPrice = useMinutes
            ? _minuteAdjustedUnitPrice(basePrice: basePrice, minutes: mins)
            : basePrice;
        subtotal += unitPrice * qty;
      }
    });
    double gst = subtotal * 0.18;
    double total = subtotal + gst;
    int totalQty = items.values.fold(0, (p, c) => p + c);
    final normalizedAppliedCoupon = (appliedCoupon ?? '').trim();
    final hasAppliedCoupon = normalizedAppliedCoupon.isNotEmpty;

    return SingleChildScrollView(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // "Review Booking" Header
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
                    '$totalQty services',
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

          // Service List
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

          // Add More Link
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

          // Coupon
          CouponCard(
            orderAmount: total,
            appliedCoupon: appliedCoupon,
            onCouponApplied: onCouponApplied,
            onCouponRemoved: onCouponRemoved,
          ),

          // Address & Contact
          if (isAddressLoading)
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 24),
              child: Center(child: SpinKitWave(color: const Color(0xFFE31E9D), size: 30.0)),
            )
          else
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
            AppliedCouponSummary(couponCode: normalizedAppliedCoupon),
            const SizedBox(height: 12),
          ],

          // Bill Details
          BillDetailsCard(
            subtotal: subtotal,
            gst: gst,
            total: total,
            discount: couponDiscount,
            tipAmount: selectedTipAmount.toDouble(),
            appliedCouponCode: appliedCoupon,
          ),

          const SizedBox(height: 100), // Bottom padding for floating button
        ],
      ),
    );
  }
}
