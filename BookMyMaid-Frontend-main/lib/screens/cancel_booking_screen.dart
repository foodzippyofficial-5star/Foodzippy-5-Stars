import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class CancelBookingScreen extends StatefulWidget {
  final int? bookingId;
  const CancelBookingScreen({super.key, this.bookingId});

  @override
  State<CancelBookingScreen> createState() => _CancelBookingScreenState();
}

class _CancelBookingScreenState extends State<CancelBookingScreen> {
  String? selectedReason;
  final TextEditingController otherReasonController = TextEditingController();
  bool _isCancelling = false;

  final List<String> cancellationReasons = [
    'Change of plans',
    'Booked by mistake',
    'Maid arriving late',
    'No longer need cleaning service',
    'Found another maid/service',
    'Price related issue',
    'Other (please specify)',
  ];

  // Map display reasons to API enum values
  String _toApiReason(String displayReason) {
    switch (displayReason) {
      case 'Change of plans':
        return 'change_of_plans';
      case 'Booked by mistake':
        return 'booked_by_mistake';
      case 'Maid arriving late':
        return 'maid_arriving_late';
      case 'No longer need cleaning service':
        return 'no_longer_need_service';
      case 'Found another maid/service':
        return 'found_another_service';
      case 'Price related issue':
        return 'price_related_issue';
      default:
        return 'other';
    }
  }

  @override
  void dispose() {
    otherReasonController.dispose();
    super.dispose();
  }

  bool get isOtherSelected => selectedReason == 'Other (please specify)';

  @override
  Widget build(BuildContext context) {
    const primaryColor = Color(0xFF7D42F1);
    const lightPurpleBg = Color(0xFFF3E8FF);

    return Scaffold(
      backgroundColor: Colors.grey[50],
      body: SafeArea(
        child: Column(
          children: [
            // Header Section
            Container(
              width: double.infinity,
              padding: const EdgeInsets.fromLTRB(16, 20, 16, 24),
              decoration: const BoxDecoration(
                color: primaryColor,
                borderRadius: BorderRadius.only(
                  bottomLeft: Radius.circular(30),
                  bottomRight: Radius.circular(30),
                ),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      IconButton(
                        icon: const Icon(Icons.arrow_back, color: Colors.white),
                        onPressed: () => Navigator.pop(context),
                        padding: EdgeInsets.zero,
                        constraints: const BoxConstraints(),
                      ),
                      const SizedBox(width: 12),
                      Text(
                        'Cancel Booking',
                        style: GoogleFonts.inter(
                          fontSize: 20,
                          fontWeight: FontWeight.w600,
                          color: Colors.white,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Padding(
                    padding: const EdgeInsets.only(left: 8),
                    child: Text(
                      'Please tell us correct reason for cancellation. This\ninformation is only used to improve our service.',
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        color: Colors.white.withOpacity(0.9),
                        height: 1.4,
                      ),
                    ),
                  ),
                ],
              ),
            ),

            // Content Section
            Expanded(
              child: SingleChildScrollView(
                padding: const EdgeInsets.all(20),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Select Reason for cancellation',
                      style: GoogleFonts.inter(
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                        color: Colors.black87,
                      ),
                    ),
                    const SizedBox(height: 16),

                    // Radio Button List
                    ...cancellationReasons.map((reason) {
                      final isSelected = selectedReason == reason;
                      return Column(
                        children: [
                          GestureDetector(
                            onTap: () {
                              setState(() {
                                selectedReason = reason;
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
                                borderRadius: BorderRadius.circular(12),
                                border: Border.all(
                                  color: isSelected
                                      ? primaryColor
                                      : Colors.grey[300]!,
                                  width: isSelected ? 2 : 1,
                                ),
                              ),
                              child: Row(
                                children: [
                                  Container(
                                    width: 20,
                                    height: 20,
                                    decoration: BoxDecoration(
                                      shape: BoxShape.circle,
                                      border: Border.all(
                                        color: isSelected
                                            ? primaryColor
                                            : Colors.grey[400]!,
                                        width: 2,
                                      ),
                                      color: Colors.white,
                                    ),
                                    child: isSelected
                                        ? Center(
                                            child: Container(
                                              width: 10,
                                              height: 10,
                                              decoration: const BoxDecoration(
                                                shape: BoxShape.circle,
                                                color: primaryColor,
                                              ),
                                            ),
                                          )
                                        : null,
                                  ),
                                  const SizedBox(width: 12),
                                  Text(
                                    reason,
                                    style: GoogleFonts.inter(
                                      fontSize: 14,
                                      fontWeight: isSelected
                                          ? FontWeight.w600
                                          : FontWeight.w500,
                                      color: isSelected
                                          ? Colors.black87
                                          : Colors.black54,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                          // Show text field if "Other" is selected
                          if (reason == 'Other (please specify)' &&
                              isOtherSelected)
                            Container(
                              margin: const EdgeInsets.only(bottom: 12),
                              padding: const EdgeInsets.all(16),
                              decoration: BoxDecoration(
                                color: lightPurpleBg,
                                borderRadius: BorderRadius.circular(12),
                              ),
                              child: TextField(
                                controller: otherReasonController,
                                maxLines: 3,
                                decoration: InputDecoration(
                                  hintText: 'Please specify your reason...',
                                  hintStyle: GoogleFonts.inter(
                                    fontSize: 14,
                                    color: Colors.grey[500],
                                  ),
                                  border: InputBorder.none,
                                  isDense: true,
                                  contentPadding: EdgeInsets.zero,
                                ),
                                style: GoogleFonts.inter(
                                  fontSize: 14,
                                  color: Colors.black87,
                                ),
                              ),
                            ),
                        ],
                      );
                    }).toList(),

                    const SizedBox(height: 20),
                  ],
                ),
              ),
            ),

            // Bottom Buttons
            Container(
              color: Colors.white,
              padding: const EdgeInsets.all(16),
              child: SafeArea(
                child: Column(
                  children: [
                    // Keep Booking Button
                    SizedBox(
                      width: double.infinity,
                      child: OutlinedButton(
                        onPressed: () {
                          Navigator.pop(context);
                        },
                        style: OutlinedButton.styleFrom(
                          side: const BorderSide(color: primaryColor, width: 2),
                          padding: const EdgeInsets.symmetric(vertical: 16),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                        ),
                        child: Text(
                          'Keep Booking',
                          style: GoogleFonts.inter(
                            color: primaryColor,
                            fontWeight: FontWeight.w600,
                            fontSize: 15,
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(height: 12),
                    // Confirm Cancellation Button
                    SizedBox(
                      width: double.infinity,
                      child: ElevatedButton(
                        onPressed: (selectedReason == null || _isCancelling)
                            ? null
                            : () async {
                                // Validate if "Other" is selected and text is empty
                                if (isOtherSelected &&
                                    otherReasonController.text.trim().isEmpty) {
                                  ScaffoldMessenger.of(context).showSnackBar(
                                    SnackBar(
                                      content: Text(
                                        'Please specify your reason',
                                        style: GoogleFonts.inter(),
                                      ),
                                      backgroundColor: Colors.red,
                                    ),
                                  );
                                  return;
                                }

                                final reason = isOtherSelected
                                    ? otherReasonController.text.trim()
                                    : selectedReason!;

                                final apiReason = _toApiReason(selectedReason!);
                                final description = isOtherSelected
                                    ? otherReasonController.text.trim()
                                    : null;

                                // Call cancel API if bookingId is available
                                if (widget.bookingId != null) {
                                  setState(() => _isCancelling = true);
                                  try {
                                    final token = await AuthStorage.getToken();
                                    if (token == null || token.isEmpty) return;

                                    final result = await AuthApi.cancelBookingWithReason(
                                      token: token,
                                      bookingId: widget.bookingId!,
                                      reason: apiReason,
                                      description: description,
                                    );

                                    if (!mounted) return;

                                    if (result['success'] == true) {
                                      showDialog(
                                        context: context,
                                        builder: (context) => AlertDialog(
                                          shape: RoundedRectangleBorder(
                                            borderRadius: BorderRadius.circular(16),
                                          ),
                                          title: Text(
                                            'Booking Cancelled',
                                            style: GoogleFonts.inter(fontWeight: FontWeight.w700),
                                          ),
                                          content: Text(
                                            result['message'] ?? 'Your booking has been cancelled successfully.',
                                            style: GoogleFonts.inter(fontSize: 14),
                                          ),
                                          actions: [
                                            TextButton(
                                              onPressed: () {
                                                Navigator.of(context).pop();
                                                Navigator.of(context).pop();
                                                Navigator.of(context).pop();
                                              },
                                              child: Text(
                                                'OK',
                                                style: GoogleFonts.inter(
                                                  color: primaryColor,
                                                  fontWeight: FontWeight.w600,
                                                ),
                                              ),
                                            ),
                                          ],
                                        ),
                                      );
                                    } else {
                                      ScaffoldMessenger.of(context).showSnackBar(
                                        SnackBar(
                                          content: Text(result['message'] ?? 'Failed to cancel booking'),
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
                                    if (mounted) setState(() => _isCancelling = false);
                                  }
                                } else {
                                  // Fallback: no bookingId, just show dialog
                                  showDialog(
                                    context: context,
                                    builder: (context) => AlertDialog(
                                      shape: RoundedRectangleBorder(
                                        borderRadius: BorderRadius.circular(16),
                                      ),
                                      title: Text(
                                        'Booking Cancelled',
                                        style: GoogleFonts.inter(fontWeight: FontWeight.w700),
                                      ),
                                      content: Text(
                                        'Your booking has been cancelled successfully.',
                                        style: GoogleFonts.inter(fontSize: 14),
                                      ),
                                      actions: [
                                        TextButton(
                                          onPressed: () {
                                            Navigator.of(context).pop();
                                            Navigator.of(context).pop();
                                            Navigator.of(context).pop();
                                          },
                                          child: Text(
                                            'OK',
                                            style: GoogleFonts.inter(
                                              color: primaryColor,
                                              fontWeight: FontWeight.w600,
                                            ),
                                          ),
                                        ),
                                      ],
                                    ),
                                  );
                                }
                              },
                        style: ElevatedButton.styleFrom(
                          backgroundColor:
                              (selectedReason == null || _isCancelling)
                                  ? Colors.grey[300]
                                  : const Color(0xFFE91E63),
                          padding: const EdgeInsets.symmetric(vertical: 16),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                          elevation: 0,
                        ),
                        child: _isCancelling
                            ? SpinKitWave(color: Colors.white, size: 20.0)
                            : Text(
                          'Confirm Cancellation',
                          style: GoogleFonts.inter(
                            color:
                                (selectedReason == null || _isCancelling)
                                    ? Colors.grey[500]
                                    : Colors.white,
                            fontWeight: FontWeight.w600,
                            fontSize: 15,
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
      ),
    );
  }
}
