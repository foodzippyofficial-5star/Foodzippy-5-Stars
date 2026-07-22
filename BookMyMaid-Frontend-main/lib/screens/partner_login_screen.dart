import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/screens/verify_otp_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER LOGIN SCREEN — OTP-based Authentication
// ═══════════════════════════════════════════════════════════════════════════
//
// PARTNER LOGIN FLOW (as per LOGIN_FLOW_DOC.md):
//
// Step 1: Partner enters phone number
//         → POST /api/partner/auth/send-otp
// Step 2: Navigate to VerifyOtpScreen(userType: 'partner')
//         → POST /api/partner/auth/verify-otp
//
// Case A — New Partner (needs_name: true):
//         → PartnerSetNameScreen (enter name)
//         → POST /api/partner/auth/set-name
//         → Route by onboarding_step
//
// Case B — Existing, incomplete onboarding (onboarding_complete: false):
//         → Route directly to pending onboarding_step screen
//
// Case C — Existing, fully onboarded (onboarding_complete: true):
//         → MaidHomeScreen (Partner Dashboard)
// ═══════════════════════════════════════════════════════════════════════════

class PartnerLoginScreen extends StatefulWidget {
  const PartnerLoginScreen({super.key});

  @override
  State<PartnerLoginScreen> createState() => _PartnerLoginScreenState();
}

class _PartnerLoginScreenState extends State<PartnerLoginScreen> {
  final _formKey = GlobalKey<FormState>();
  final _mobileController = TextEditingController();
  bool _isLoading = false;

  static const _purple = Color(0xFF7D42F1);

  @override
  void dispose() {
    _mobileController.dispose();
    super.dispose();
  }

  /// Step 1: Send OTP to partner phone, then navigate to OTP verification screen.
  Future<void> _sendOtp() async {
    if (!_formKey.currentState!.validate()) return;
    if (_isLoading) return;

    setState(() => _isLoading = true);

    try {
      final phone = _mobileController.text.trim();
      final result = await AuthApi.sendPartnerOtp(phone: phone);

      if (!mounted) return;

      if (result.success) {
        // Navigate to OTP screen with userType = 'partner'
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) => VerifyOtpScreen(
              phone: phone,
              userType: 'partner',
            ),
          ),
        );
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              result.message.isNotEmpty
                  ? result.message
                  : 'Failed to send OTP. Please try again.',
            ),
            backgroundColor: Colors.red,
          ),
        );
      }
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Error: $e'),
          backgroundColor: Colors.red,
        ),
      );
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final size = MediaQuery.of(context).size;

    return Scaffold(
      resizeToAvoidBottomInset: true,
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
          onPressed: () => Navigator.pop(context),
        ),
      ),
      body: Stack(
        children: [
          // ── Top image banner ───────────────────────────────────────────
          Positioned(
            top: 0,
            left: 0,
            right: 0,
            height: size.height * 0.42,
            child: Image.asset(
              'assets/images/cleaning_service.jpg',
              fit: BoxFit.cover,
              errorBuilder: (context, error, _) =>
                  Container(color: Colors.grey[300]),
            ),
          ),

          // ── White bottom sheet ─────────────────────────────────────────
          Align(
            alignment: Alignment.bottomCenter,
            child: SingleChildScrollView(
              physics: const ClampingScrollPhysics(),
              child: Container(
                width: double.infinity,
                constraints: BoxConstraints(minHeight: size.height * 0.62),
                decoration: const BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.only(
                    topLeft: Radius.circular(30),
                    topRight: Radius.circular(30),
                  ),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black12,
                      blurRadius: 10,
                      offset: Offset(0, -5),
                    ),
                  ],
                ),
                child: Padding(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 24,
                    vertical: 32,
                  ),
                  child: Form(
                    key: _formKey,
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        // ── Headline ───────────────────────────────────
                        const Text(
                          'Join as a Service Partner',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 22,
                            fontWeight: FontWeight.w700,
                            color: _purple,
                            height: 1.2,
                          ),
                        ),
                        const SizedBox(height: 12),
                        const Text(
                          'Grow Your Business With Us',
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 16,
                            fontWeight: FontWeight.w600,
                            color: Colors.black87,
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          'Enter your mobile number to receive a\none-time verification code',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 13,
                            color: Colors.grey[600],
                          ),
                        ),
                        const SizedBox(height: 32),

                        // ── Phone number field ─────────────────────────
                        TextFormField(
                          controller: _mobileController,
                          keyboardType: TextInputType.number,
                          textInputAction: TextInputAction.done,
                          onFieldSubmitted: (_) => _sendOtp(),
                          inputFormatters: [
                            FilteringTextInputFormatter.digitsOnly,
                            LengthLimitingTextInputFormatter(10),
                          ],
                          validator: (value) {
                            if (value == null || value.isEmpty) {
                              return 'Please enter mobile number';
                            }
                            if (value.length != 10) {
                              return 'Enter a valid 10-digit mobile number';
                            }
                            return null;
                          },
                          style: const TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 16,
                            fontWeight: FontWeight.w500,
                            color: Colors.black87,
                          ),
                          decoration: InputDecoration(
                            filled: true,
                            fillColor: Colors.white,
                            hintText: 'Enter mobile number',
                            hintStyle: TextStyle(
                              fontFamily: 'CenturyGothic',
                              color: Colors.grey[500],
                              fontSize: 15,
                            ),
                            contentPadding: const EdgeInsets.symmetric(
                              horizontal: 16,
                              vertical: 16,
                            ),
                            prefixIcon: Padding(
                              padding: const EdgeInsets.fromLTRB(16, 14, 10, 14),
                              child: Text(
                                '+91',
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 16,
                                  fontWeight: FontWeight.w700,
                                  color: Colors.black,
                                ),
                              ),
                            ),
                            border: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide:
                                  BorderSide(color: Colors.grey.shade300),
                            ),
                            enabledBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide:
                                  BorderSide(color: Colors.grey.shade300),
                            ),
                            focusedBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide:
                                  const BorderSide(color: _purple, width: 2),
                            ),
                            errorBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide: const BorderSide(
                                  color: Colors.red, width: 1),
                            ),
                            focusedErrorBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide: const BorderSide(
                                  color: Colors.red, width: 2),
                            ),
                          ),
                        ),

                        const SizedBox(height: 28),

                        // ── Send OTP button ────────────────────────────
                        SizedBox(
                          width: double.infinity,
                          height: 52,
                          child: ElevatedButton(
                            onPressed: _isLoading ? null : _sendOtp,
                            style: ElevatedButton.styleFrom(
                              backgroundColor: _purple,
                              foregroundColor: Colors.white,
                              elevation: 0,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(30),
                              ),
                            ),
                            child: _isLoading
                                ? SpinKitWave(color: Colors.white, size: 24.0)
                                : const Text(
                                    'Send OTP',
                                    style: TextStyle(
                                      fontFamily: 'CenturyGothic',
                                      fontSize: 16,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                          ),
                        ),

                        const SizedBox(height: 20),

                        // ── OTP hint ───────────────────────────────────
                        Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Icon(Icons.lock_outline,
                                size: 14, color: Colors.grey[500]),
                            const SizedBox(width: 6),
                            Text(
                              'OTP will be sent to your mobile number',
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                fontSize: 12,
                                color: Colors.grey[500],
                              ),
                            ),
                          ],
                        ),
                      ],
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
