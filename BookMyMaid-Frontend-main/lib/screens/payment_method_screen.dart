import 'package:flutter/material.dart';
import 'package:razorpay_flutter/razorpay_flutter.dart';

const Color _primary = Color(0xFF6E40C9);
const Color _bg = Color(0xFFF5F5F5);
const Color _white = Colors.white;

enum PaymentMethod { razorpay, upi, cod }

class PaymentMethodScreen extends StatefulWidget {
  final double totalAmount;

  const PaymentMethodScreen({super.key, required this.totalAmount});

  @override
  State<PaymentMethodScreen> createState() => _PaymentMethodScreenState();
}

class _PaymentMethodScreenState extends State<PaymentMethodScreen> {
  PaymentMethod _selected = PaymentMethod.razorpay;
  bool _isProcessing = false;
  late Razorpay _razorpay;

  static const String _rzpKeyId = 'rzp_test_Sv7rceeomWnFgd';

  static const List<_PayOption> _options = [
    _PayOption(
      method: PaymentMethod.razorpay,
      title: 'Razorpay',
      subtitle: 'Cards, UPI, Netbanking & more',
      fallbackIcon: Icons.credit_card_rounded,
      iconColor: Color(0xFF2D6BD8),
    ),
    _PayOption(
      method: PaymentMethod.upi,
      title: 'UPI',
      subtitle: 'GPay, PhonePe, Paytm & BHIM',
      fallbackIcon: Icons.account_balance_wallet_rounded,
      iconColor: Color(0xFF1A9E40),
    ),
    _PayOption(
      method: PaymentMethod.cod,
      title: 'Cash on Delivery',
      subtitle: 'Pay in cash when the maid arrives',
      fallbackIcon: Icons.money_rounded,
      iconColor: Color(0xFFF59E0B),
    ),
  ];

  @override
  void initState() {
    super.initState();
    _razorpay = Razorpay();
    _razorpay.on(Razorpay.EVENT_PAYMENT_SUCCESS, _onPaymentSuccess);
    _razorpay.on(Razorpay.EVENT_PAYMENT_ERROR, _onPaymentError);
    _razorpay.on(Razorpay.EVENT_EXTERNAL_WALLET, _onExternalWallet);
  }

  @override
  void dispose() {
    _razorpay.clear();
    super.dispose();
  }

  void _onPaymentSuccess(PaymentSuccessResponse response) {
    if (!mounted) return;
    setState(() => _isProcessing = false);
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text('Payment successful! ID: ${response.paymentId}'),
        backgroundColor: Colors.green,
      ),
    );
    Navigator.pop(context, {
      'success': true,
      'payment_id': response.paymentId,
      'order_id': response.orderId,
      'signature': response.signature,
      'method': _selected.name,
    });
  }

  void _onPaymentError(PaymentFailureResponse response) {
    if (!mounted) return;
    setState(() => _isProcessing = false);
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          response.message?.isNotEmpty == true
              ? response.message!
              : 'Payment failed. Please try again.',
        ),
        backgroundColor: Colors.red,
      ),
    );
  }

  void _onExternalWallet(ExternalWalletResponse response) {
    if (!mounted) return;
    setState(() => _isProcessing = false);
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text('External wallet selected: ${response.walletName}'),
      ),
    );
  }

  void _openRazorpay() {
    setState(() => _isProcessing = true);
    final options = <String, dynamic>{
      'key': _rzpKeyId,
      'amount': (widget.totalAmount * 100).toInt(), // paise
      'currency': 'INR',
      'name': 'Book My Maid',
      'description': 'Home Service Payment',
      'prefill': {
        'contact': '',
        'email': '',
      },
      'theme': {
        'color': '#6E40C9',
      },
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

  void _onConfirmTap() {
    if (_isProcessing) return;

    if (_selected == PaymentMethod.razorpay || _selected == PaymentMethod.upi) {
      _openRazorpay();
    } else {
      // COD
      Navigator.pop(context, {
        'success': true,
        'method': 'cod',
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final payable = widget.totalAmount;
    return Scaffold(
      backgroundColor: _bg,
      body: Column(
        children: [
          // ── Header ────────────────────────────────────────────────
          Container(
            color: _primary,
            child: SafeArea(
              bottom: false,
              child: Padding(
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
                    const SizedBox(width: 14),
                    const Text(
                      'Payment',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        color: Colors.white,
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),

          Expanded(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // ── Amount card ──────────────────────────────────
                  Container(
                    width: double.infinity,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 20,
                      vertical: 16,
                    ),
                    decoration: BoxDecoration(
                      color: _primary,
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text(
                              'Amount to Pay',
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                color: Colors.white70,
                                fontSize: 13,
                              ),
                            ),
                            const SizedBox(height: 4),
                            Text(
                              '₹${payable.toStringAsFixed(0)}',
                              style: const TextStyle(
                                fontFamily: 'CenturyGothic',
                                color: Colors.white,
                                fontSize: 28,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ],
                        ),
                        Container(
                          padding: const EdgeInsets.all(12),
                          decoration: BoxDecoration(
                            color: Colors.white.withValues(alpha: 0.15),
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(
                            Icons.lock_outline_rounded,
                            color: Colors.white,
                            size: 22,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 24),

                  // ── Section title ────────────────────────────────
                  const Text(
                    'SELECT PAYMENT METHOD',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 12,
                      fontWeight: FontWeight.w700,
                      color: Color(0xFF9E9E9E),
                      letterSpacing: 0.8,
                    ),
                  ),
                  const SizedBox(height: 12),

                  // ── Payment options ──────────────────────────────
                  ...List.generate(_options.length, (i) {
                    final opt = _options[i];
                    final isSelected = _selected == opt.method;
                    return GestureDetector(
                      onTap: () => setState(() => _selected = opt.method),
                      child: AnimatedContainer(
                        duration: const Duration(milliseconds: 220),
                        margin: const EdgeInsets.only(bottom: 12),
                        padding: const EdgeInsets.symmetric(
                          horizontal: 16,
                          vertical: 14,
                        ),
                        decoration: BoxDecoration(
                          color: _white,
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(
                            color: isSelected
                                ? _primary
                                : const Color(0xFFE8E4EF),
                            width: isSelected ? 2 : 1.2,
                          ),
                          boxShadow: [
                            BoxShadow(
                              color: Colors.black.withValues(alpha: 0.04),
                              blurRadius: 8,
                              offset: const Offset(0, 2),
                            ),
                          ],
                        ),
                        child: Row(
                          children: [
                            Container(
                              width: 46,
                              height: 46,
                              decoration: BoxDecoration(
                                color: opt.iconColor.withValues(alpha: 0.10),
                                borderRadius: BorderRadius.circular(10),
                              ),
                              child: Center(
                                child: Icon(
                                  opt.fallbackIcon,
                                  color: opt.iconColor,
                                  size: 24,
                                ),
                              ),
                            ),
                            const SizedBox(width: 14),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(
                                    opt.title,
                                    style: const TextStyle(
                                      fontFamily: 'CenturyGothic',
                                      fontSize: 15,
                                      fontWeight: FontWeight.w700,
                                      color: Color(0xFF1D1D1D),
                                    ),
                                  ),
                                  const SizedBox(height: 2),
                                  Text(
                                    opt.subtitle,
                                    style: const TextStyle(
                                      fontFamily: 'CenturyGothic',
                                      fontSize: 12,
                                      color: Color(0xFF9E9E9E),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            AnimatedContainer(
                              duration: const Duration(milliseconds: 220),
                              width: 22,
                              height: 22,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                border: Border.all(
                                  color: isSelected
                                      ? _primary
                                      : const Color(0xFFBFB6CF),
                                  width: 2,
                                ),
                              ),
                              child: isSelected
                                  ? Center(
                                      child: Container(
                                        width: 10,
                                        height: 10,
                                        decoration: const BoxDecoration(
                                          shape: BoxShape.circle,
                                          color: _primary,
                                        ),
                                      ),
                                    )
                                  : null,
                            ),
                          ],
                        ),
                      ),
                    );
                  }),

                  const SizedBox(height: 8),

                  // ── Secure note ──────────────────────────────────
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: const [
                      Icon(
                        Icons.verified_user_outlined,
                        size: 14,
                        color: Color(0xFF9E9E9E),
                      ),
                      SizedBox(width: 6),
                      Text(
                        '100% Secure & Encrypted Payment',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 12,
                          color: Color(0xFF9E9E9E),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 100),
                ],
              ),
            ),
          ),
        ],
      ),

      // ── Confirm button ───────────────────────────────────────────
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
          child: ElevatedButton(
            onPressed: _isProcessing ? null : _onConfirmTap,
            style: ElevatedButton.styleFrom(
              backgroundColor: _primary,
              disabledBackgroundColor: _primary.withValues(alpha: 0.6),
              padding: const EdgeInsets.symmetric(vertical: 16),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(14),
              ),
              elevation: 0,
            ),
            child: _isProcessing
                ? const SizedBox(
                    height: 22,
                    width: 22,
                    child: CircularProgressIndicator(
                      color: Colors.white,
                      strokeWidth: 2.5,
                    ),
                  )
                : Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Icon(
                        Icons.lock_outline_rounded,
                        color: Colors.white,
                        size: 18,
                      ),
                      const SizedBox(width: 8),
                      Text(
                        _selected == PaymentMethod.cod
                            ? 'Confirm Cash on Delivery'
                            : 'Pay ₹${payable.toStringAsFixed(0)}',
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontWeight: FontWeight.w700,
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
}

class _PayOption {
  final PaymentMethod method;
  final String title;
  final String subtitle;
  final IconData fallbackIcon;
  final Color iconColor;

  const _PayOption({
    required this.method,
    required this.title,
    required this.subtitle,
    required this.fallbackIcon,
    required this.iconColor,
  });
}
