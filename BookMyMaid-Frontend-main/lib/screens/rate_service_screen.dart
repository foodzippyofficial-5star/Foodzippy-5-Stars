import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';

class RateServiceScreen extends StatefulWidget {
  final String partnerName;
  final String date;
  final String time;
  final String address;
  final String service;
  final int? bookingId;

  const RateServiceScreen({
    super.key,
    required this.partnerName,
    required this.date,
    required this.time,
    required this.address,
    required this.service,
    this.bookingId,
  });

  @override
  State<RateServiceScreen> createState() => _RateServiceScreenState();
}

class _RateServiceScreenState extends State<RateServiceScreen> {
  int _selectedRating = 0;
  bool _isSubmitting = false;
  final _reviewController = TextEditingController();
  final primaryColor = const Color(0xFF7D42F1);

  Future<void> _submitRating() async {
    if (_selectedRating <= 0) return;

    final bookingId = widget.bookingId;
    if (bookingId == null) {
            ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            'Rating submitted: $_selectedRating stars',
            style: TextStyle(fontFamily: 'CenturyGothic'),
          ),
          backgroundColor: primaryColor,
        ),
      );
      Navigator.pop(context);
      return;
    }

    setState(() => _isSubmitting = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      final result = await AuthApi.rateBooking(
        token: token,
        bookingId: bookingId,
        rating: _selectedRating,
        review: _reviewController.text.trim().isNotEmpty
            ? _reviewController.text.trim()
            : null,
      );

      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              result.message ?? 'Rating submitted!',
              style: TextStyle(fontFamily: 'CenturyGothic'),
            ),
            backgroundColor: result.success == true ? Colors.green : Colors.red,
          ),
        );
        if (result.success == true) Navigator.pop(context);
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Failed to submit rating: $e', style: TextStyle(fontFamily: 'CenturyGothic')),
            backgroundColor: Colors.red,
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final shortAddress = widget.address.isNotEmpty
        ? (widget.address.length > 23
              ? '${widget.address.substring(0, 23)}...'
              : widget.address)
        : 'Location';

    return Scaffold(
      backgroundColor: const Color(0xFFF4F4F4),
      body: SafeArea(
        child: LayoutBuilder(
          builder: (context, constraints) {
            final topAreaHeight = constraints.maxHeight * 0.52;

            return Stack(
              children: [
                Column(
                  children: [
                    Container(
                      width: double.infinity,
                      color: Colors.white,
                      padding: const EdgeInsets.fromLTRB(16, 10, 16, 12),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Row(
                                children: [
                                  Text(
                                    'Home',
                                    style: TextStyle(fontFamily: 'CenturyGothic', fontSize: 28, fontWeight: FontWeight.w700, color: primaryColor),
                                  ),
                                  Icon(
                                    Icons.keyboard_arrow_down,
                                    size: 22,
                                    color: primaryColor,
                                  ),
                                ],
                              ),
                              Text(
                                shortAddress,
                                style: TextStyle(fontFamily: 'CenturyGothic', fontSize: 13, color: primaryColor.withOpacity(0.85)),
                              ),
                            ],
                          ),
                          Row(
                            children: [
                              Container(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 10,
                                  vertical: 6,
                                ),
                                decoration: BoxDecoration(
                                  border: Border.all(
                                    color: primaryColor.withOpacity(0.35),
                                  ),
                                  borderRadius: BorderRadius.circular(16),
                                  color: Colors.white,
                                ),
                                child: Row(
                                  children: [
                                    Icon(
                                      Icons.wallet_giftcard_outlined,
                                      color: Colors.amber[700],
                                      size: 15,
                                    ),
                                    const SizedBox(width: 5),
                                    Text(
                                      'Earn\n₹100',
                                      textAlign: TextAlign.center,
                                      style: TextStyle(fontFamily: 'CenturyGothic', fontSize: 10, color: primaryColor, fontWeight: FontWeight.w600, height: 1.1),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 8),
                              CircleAvatar(
                                radius: 17,
                                backgroundColor: primaryColor,
                                child: const Icon(
                                  Icons.person_outline,
                                  color: Colors.white,
                                  size: 20,
                                ),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    Container(height: 3, color: primaryColor),
                    SizedBox(
                      height: topAreaHeight - 3,
                      child: Padding(
                        padding: const EdgeInsets.fromLTRB(16, 14, 16, 0),
                        child: ClipRRect(
                          borderRadius: BorderRadius.circular(8),
                          child: Image.asset(
                            'assets/images/Trusted, Reliable and Verified.png',
                            width: double.infinity,
                            fit: BoxFit.cover,
                            errorBuilder: (context, error, stackTrace) {
                              return Container(
                                color: primaryColor.withOpacity(0.85),
                              );
                            },
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
                Positioned(
                  left: 0,
                  right: 0,
                  bottom: 0,
                  child: Container(
                    constraints: BoxConstraints(
                      minHeight: constraints.maxHeight * 0.47,
                    ),
                    decoration: const BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.only(
                        topLeft: Radius.circular(34),
                        topRight: Radius.circular(34),
                      ),
                    ),
                    child: Column(
                      children: [
                        Align(
                          alignment: Alignment.topRight,
                          child: IconButton(
                            onPressed: () => Navigator.pop(context),
                            icon: const Icon(Icons.close, size: 20),
                            color: Colors.black87,
                          ),
                        ),
                        Text(
                          'Rate your service',
                          style: TextStyle(fontFamily: 'CenturyGothic', color: primaryColor, fontSize: 20, fontWeight: FontWeight.w700),
                        ),
                        const SizedBox(height: 10),
                        Text(
                          '${widget.date} at ${widget.time}',
                          style: TextStyle(fontFamily: 'CenturyGothic', fontSize: 14, fontWeight: FontWeight.w600, color: const Color(0xFF2A2A2A)),
                        ),
                        const SizedBox(height: 8),
                        Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 24),
                          child: Text(
                            widget.address,
                            textAlign: TextAlign.center,
                            style: TextStyle(fontFamily: 'CenturyGothic', fontSize: 13, color: const Color(0xFF8B8B8B)),
                          ),
                        ),
                        const SizedBox(height: 26),
                        Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 20),
                          child: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: List.generate(5, (index) {
                              return GestureDetector(
                                onTap: () =>
                                    setState(() => _selectedRating = index + 1),
                                child: Icon(
                                  _selectedRating > index
                                      ? Icons.star
                                      : Icons.star_border,
                                  size: 46,
                                  color: _selectedRating > index
                                      ? const Color(0xFFFFC107)
                                      : const Color(0xFF8A8A8A),
                                ),
                              );
                            }),
                          ),
                        ),
                        const SizedBox(height: 22),
                        Divider(
                          height: 1,
                          thickness: 1,
                          color: Colors.grey[300],
                        ),
                        const Spacer(),
                        Padding(
                          padding: const EdgeInsets.fromLTRB(28, 0, 28, 24),
                          child: SizedBox(
                            width: double.infinity,
                            height: 56,
                            child: DecoratedBox(
                              decoration: BoxDecoration(
                                gradient: const LinearGradient(
                                  colors: [
                                    Color(0xFF6B4BFF),
                                    Color(0xFF8A3DFF),
                                  ],
                                ),
                                borderRadius: BorderRadius.circular(16),
                              ),
                              child: ElevatedButton(
                                onPressed:
                                    (_selectedRating > 0 && !_isSubmitting)
                                    ? _submitRating
                                    : null,
                                style: ElevatedButton.styleFrom(
                                  shadowColor: Colors.transparent,
                                  backgroundColor: Colors.transparent,
                                  disabledBackgroundColor: Colors.transparent,
                                  shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(16),
                                  ),
                                ),
                                  child: Text(
                                  'Submit',
                                  style: TextStyle(fontFamily: 'CenturyGothic', color: Colors.white, fontSize: 20, fontWeight: FontWeight.w700),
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
            );
          },
        ),
      ),
    );
  }
}
