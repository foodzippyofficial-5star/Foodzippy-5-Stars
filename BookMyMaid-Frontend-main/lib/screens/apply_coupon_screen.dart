import 'package:flutter/material.dart';
// using app's CenturyGothic via TextStyle
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/listallcoupons_models.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class ApplyCouponScreen extends StatefulWidget {
  final double orderAmount;
  final int? bookingId;

  const ApplyCouponScreen({
    super.key,
    required this.orderAmount,
    this.bookingId,
  });

  @override
  State<ApplyCouponScreen> createState() => _ApplyCouponScreenState();
}

class _ApplyCouponScreenState extends State<ApplyCouponScreen> {
  final TextEditingController _couponController = TextEditingController();
  final Color primaryPurple = const Color(0xFF6E40C9);

  List<Coupon> _coupons = [];
  bool _isLoading = false;
  String? _applyingCode; // tracks which specific coupon code is being validated
  int? _applyingCouponIndex;

  @override
  void initState() {
    super.initState();
    _loadCoupons();
  }

  @override
  void dispose() {
    _couponController.dispose();
    super.dispose();
  }

  Future<void> _loadCoupons() async {
    setState(() => _isLoading = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      final result = await AuthApi.listCoupons(token: token);
      if (mounted) setState(() => _coupons = result.coupons ?? []);
    } catch (e) {
      debugPrint('[Coupons] Failed to load: $e');
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  Future<void> _applyCouponCode(String code, {int? couponIndex}) async {
    // Prevent concurrent validations; keep UI feedback on the originally tapped button.
    if (_applyingCouponIndex != null && _applyingCouponIndex != couponIndex) {
      return;
    }

    if (code.trim().isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please enter a coupon code'),
          backgroundColor: Colors.red,
          behavior: SnackBarBehavior.floating,
        ),
      );
      return;
    }

    final normalizedCode = code.trim().toUpperCase();
    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) return;

    setState(() {
      _applyingCode = normalizedCode;
      _applyingCouponIndex = couponIndex;
    });
    try {
      final result = await AuthApi.validateCoupon(
        token: token,
        couponCode: normalizedCode,
        orderAmount: widget.orderAmount,
        bookingId: widget.bookingId,
      );

      if (!mounted) return;

      if (result.success == true) {
        Navigator.pop(context, {
          'code': normalizedCode,
          'discountType': result.data?.discountType,
          'discountValue': result.data?.discountValue,
          'maxDiscount': result.data?.maxDiscount,
        });
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(result.message ?? 'Invalid coupon code'),
            backgroundColor: Colors.red,
            behavior: SnackBarBehavior.floating,
          ),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Failed to validate coupon. Please try again.'),
            backgroundColor: Colors.red,
            behavior: SnackBarBehavior.floating,
          ),
        );
      }
    } finally {
      if (mounted) {
        setState(() {
          _applyingCode = null;
          _applyingCouponIndex = null;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: primaryPurple,
      body: AppSafeArea(
        child: Column(
          children: [
            // Header
            Padding(
              padding: const EdgeInsets.fromLTRB(16, 12, 16, 20),
              child: Row(
                children: [
                  GestureDetector(
                    onTap: () => Navigator.pop(context),
                    child: const Icon(
                      Icons.arrow_back,
                      color: Colors.white,
                      size: 24,
                    ),
                  ),
                  const SizedBox(width: 16),
                  Text(
                    'Apply Coupon',
                    style: const TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: Colors.white,
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
            ),

            // Coupon Input Field
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 20),
              child: Container(
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(30),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withOpacity(0.1),
                      blurRadius: 10,
                      offset: const Offset(0, 4),
                    ),
                  ],
                ),
                child: Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _couponController,
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 15,
                          fontWeight: FontWeight.w500,
                        ),
                        decoration: InputDecoration(
                          hintText: 'Type coupon code here',
                          hintStyle: const TextStyle(
                            fontFamily: 'CenturyGothic',
                            color: Color(0xFF9E9E9E),
                            fontSize: 15,
                            fontWeight: FontWeight.w400,
                          ),
                          border: InputBorder.none,
                          contentPadding: const EdgeInsets.symmetric(
                            horizontal: 20,
                            vertical: 16,
                          ),
                        ),
                        textCapitalization: TextCapitalization.characters,
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.only(right: 4),
                      child: ElevatedButton(
                        onPressed: _applyingCode != null
                            ? null
                            : () => _applyCouponCode(_couponController.text),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: primaryPurple,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(26),
                          ),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 28,
                            vertical: 12,
                          ),
                          elevation: 0,
                        ),
                        child:
                            (_applyingCode != null &&
                                _applyingCode ==
                                    _couponController.text.trim().toUpperCase())
                            ? SpinKitWave(color: Colors.white, size: 18.0)
                            : const Text(
                                'Apply',
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  color: Colors.white,
                                  fontSize: 15,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                      ),
                    ),
                  ],
                ),
              ),
            ),

            const SizedBox(height: 30),

            // White background area with coupon list
            Expanded(
              child: Container(
                width: double.infinity,
                decoration: const BoxDecoration(
                  color: Color(0xFFF5F5F5),
                  borderRadius: BorderRadius.only(
                    topLeft: Radius.circular(24),
                    topRight: Radius.circular(24),
                  ),
                ),
                child: Column(
                  children: [
                    const SizedBox(height: 24),
                    const Text(
                      'Available coupons',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        color: Colors.black87,
                        fontSize: 16,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const SizedBox(height: 20),
                    Expanded(
                      child: _isLoading
                          ? Center(child: SpinKitWave(color: const Color(0xFFE31E9D), size: 30.0))
                          : _coupons.isEmpty
                          ? Center(
                              child: Text(
                                'No coupons available',
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  color: Colors.grey,
                                  fontSize: 14,
                                ),
                              ),
                            )
                          : RefreshIndicator(
                              onRefresh: _loadCoupons,
                              child: ListView.builder(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 20,
                                ),
                                itemCount: _coupons.length,
                                itemBuilder: (context, index) {
                                  return _buildCouponCard(
                                    _coupons[index],
                                    index,
                                  );
                                },
                              ),
                            ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildCouponCard(Coupon coupon, int index) {
    final code = coupon.code ?? '';
    final title = coupon.title ?? '';
    final subtitle = coupon.subtitle ?? '';
    final terms = coupon.terms ?? [];
    final isApplyingThisCoupon = _applyingCouponIndex == index;
    final discountLabel = coupon.discountType == 'percentage'
        ? '${coupon.discountValue ?? 0}% off'
        : '₹${coupon.discountValue ?? 0} off';

    return Container(
      margin: const EdgeInsets.only(bottom: 16),
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: Colors.grey[200]!, width: 1),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 10,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              // Discount badge
              Container(
                width: 48,
                height: 48,
                decoration: BoxDecoration(
                  color: primaryPurple.withOpacity(0.1),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Center(
                  child: Text(
                    discountLabel,
                    textAlign: TextAlign.center,
                    style: const TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 9,
                      fontWeight: FontWeight.w700,
                      color: Color(0xFF6E40C9),
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 12),
              // Coupon Details
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    if (title.isNotEmpty)
                      Text(
                        title,
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 14,
                          fontWeight: FontWeight.w600,
                          color: Color(0xFF1D1D1D),
                          height: 1.3,
                        ),
                      ),
                    if (subtitle.isNotEmpty)
                      Text(
                        subtitle,
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 13,
                          fontWeight: FontWeight.w400,
                          color: Color(0xFF1D1D1D),
                          height: 1.3,
                        ),
                      ),
                    const SizedBox(height: 6),
                    RichText(
                      text: TextSpan(
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 13,
                          color: Color(0xFF757575),
                        ),
                        children: [
                          const TextSpan(text: 'Use code '),
                          TextSpan(
                            text: code,
                            style: const TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontWeight: FontWeight.w700,
                              color: Color(0xFF1D1D1D),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              // Apply Button
              ElevatedButton(
                onPressed: (code.isNotEmpty && !isApplyingThisCoupon)
                    ? () => _applyCouponCode(code, couponIndex: index)
                    : null,
                style: ElevatedButton.styleFrom(
                  backgroundColor: primaryPurple,
                  disabledBackgroundColor: primaryPurple,
                  disabledForegroundColor: Colors.white,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(20),
                  ),
                  padding: const EdgeInsets.symmetric(
                    horizontal: 20,
                    vertical: 8,
                  ),
                  elevation: 0,
                ),
                child: isApplyingThisCoupon
                    ? SpinKitWave(color: Colors.white, size: 14.0)
                    : const Text(
                        'Apply',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontSize: 14,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
              ),
            ],
          ),
          if (terms.isNotEmpty) ...[
            const SizedBox(height: 12),
            ...terms.map(
              (term) => Padding(
                padding: const EdgeInsets.only(bottom: 4),
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Container(
                      margin: const EdgeInsets.only(top: 6),
                      width: 4,
                      height: 4,
                      decoration: BoxDecoration(
                        color: Colors.grey[400],
                        shape: BoxShape.circle,
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        term,
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 12,
                          color: Color(0xFF9E9E9E),
                          height: 1.4,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}
