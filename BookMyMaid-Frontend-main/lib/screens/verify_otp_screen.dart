import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/Auth/login_name.dart';
import 'package:maid_app/screens/home_screen.dart';
import 'package:maid_app/screens/partner_document_upload.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/screens/partner_verification_details.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class VerifyOtpScreen extends StatefulWidget {
  final String phone;
  final String phoneCode;
  final String userType; // 'user' or 'partner'
  final String? userName;

  const VerifyOtpScreen({
    super.key,
    required this.phone,
    this.phoneCode = '+91',
    this.userType = 'user',
    this.userName,
  });

  @override
  State<VerifyOtpScreen> createState() => _VerifyOtpScreenState();
}

class _VerifyOtpScreenState extends State<VerifyOtpScreen> {
  // --- State Variables ---
  // Controllers for the 6 input boxes
  final List<TextEditingController> _controllers = List.generate(
    6,
    (index) => TextEditingController(),
  );
  // Focus nodes to manage jumping between boxes
  final List<FocusNode> _focusNodes = List.generate(6, (index) => FocusNode());

  // Resend OTP state
  bool _isResending = false;
  int _resendCountdown = 30; // seconds before resend is enabled
  Timer? _countdownTimer;

  // Verification state
  bool _isVerifying = false;

  String _formatResendCountdown(int seconds) {
    final minutes = (seconds ~/ 60).toString().padLeft(2, '0');
    final remaining = (seconds % 60).toString().padLeft(2, '0');
    return '$minutes:$remaining';
  }

  @override
  void initState() {
    super.initState();
    _startCountdown();
  }

  void _startCountdown() {
    _resendCountdown = 30;
    _countdownTimer?.cancel();
    _countdownTimer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (!mounted) {
        timer.cancel();
        return;
      }
      setState(() {
        if (_resendCountdown > 0) {
          _resendCountdown--;
        } else {
          timer.cancel();
        }
      });
    });
  }

  Future<void> _resendOtp() async {
    if (_isResending || _resendCountdown > 0) return;
    setState(() => _isResending = true);
    try {
      final result = widget.userType == 'partner'
          ? await AuthApi.resendPartnerOtp(
              phone: widget.phone,
              phoneCode: widget.phoneCode,
            )
          : await AuthApi.resendOtp(
              phone: widget.phone,
              phoneCode: widget.phoneCode,
            );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(result.message),
          backgroundColor: result.success ? Colors.green : Colors.red,
        ),
      );
      if (result.success) _startCountdown();
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Network error: $e'),
          backgroundColor: Colors.red,
        ),
      );
    } finally {
      if (mounted) setState(() => _isResending = false);
    }
  }

  Future<void> _verifyOtp() async {
    String otp = _controllers.map((c) => c.text).join();

    // Validation
    if (otp.length != 6) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please enter full 6-digit code'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    setState(() => _isVerifying = true);
    try {
      final result = widget.userType == 'partner'
          ? await AuthApi.verifyPartnerOtp(phone: widget.phone, otp: otp)
          : await AuthApi.verifyOtp(
              phone: widget.phone,
              phoneCode: widget.phoneCode,
              otp: otp,
            );

      if (!mounted) return;

      if (result.success) {
        // Save token locally for all future API calls
        final token = result.data?.apiToken ?? '';
        final role = widget.userType == 'partner'
            ? AuthRole.partner
            : AuthRole.user;
        await AuthStorage.setCurrentRole(role);
        if (token.isNotEmpty) {
          await AuthStorage.saveToken(token, role: role);
        }

        // Navigate to appropriate screen based on user type
        if (widget.userType == 'partner') {
          final needsName = result.data?.needsName ?? false;
          final isNewPartner = result.data?.isNewPartner ?? false;
          final onboardingComplete = result.data?.onboardingComplete ?? false;
          final onboardingStep = result.data?.onboardingStep;
          final partnerName = (result.data?.user.name ?? '').trim();
          final partnerPhoneRaw =
              (result.data?.user.phone ?? widget.phone).trim();
          final partnerPhone =
              partnerPhoneRaw.isNotEmpty ? partnerPhoneRaw : widget.phone;

          if (!mounted) return;

          // ── Case A: New partner — start full onboarding flow ─────────
          // result.data == null also treated as new: no data means state unknown
          if (isNewPartner || needsName || result.data == null) {
            Navigator.of(context).pushAndRemoveUntil(
              MaterialPageRoute(
                builder: (_) => PartnerVerificationDetails(
                  phone: partnerPhone,
                  apiToken: token,
                ),
              ),
              (route) => false,
            );
            return;
          }

          // ── Case B: Existing partner — onboarding incomplete ─────────
          if (!onboardingComplete) {
            _routeToOnboardingStep(
              step: onboardingStep,
              phone: partnerPhone,
              name: partnerName,
              token: token,
            );
            return;
          }

          // ── Case C: Fully onboarded — go to Partner Dashboard ────────
          Navigator.of(context).pushAndRemoveUntil(
            MaterialPageRoute(
              builder: (_) => MaidHomeScreen(
                phone: partnerPhone,
                name: partnerName,
                services: const <String>[],
                experience: '',
                availableDays: const <String>[],
                timeSlot: '',
                workingArea: '',
                emergencyContact: '',
              ),
            ),
            (route) => false,
          );
        } else {
          // User flow
          final isNewUser = result.data?.isNewUser ?? false;
          final needsName = result.data?.needsName ?? false;

          if (!mounted) return;

          if (isNewUser || needsName) {
            // New user who hasn't set their name yet
            Navigator.of(context).pushAndRemoveUntil(
              MaterialPageRoute(
                builder: (_) => LoginNameScreen(phone: widget.phone),
              ),
              (route) => false,
            );
            return;
          }

          // Existing user — go straight to home
          Navigator.of(context).pushAndRemoveUntil(
            MaterialPageRoute(builder: (_) => const HomeScreen()),
            (route) => false,
          );
        }
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(result.message), backgroundColor: Colors.red),
        );
      }
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Network error: $e'),
          backgroundColor: Colors.red,
        ),
      );
    } finally {
      if (mounted) setState(() => _isVerifying = false);
    }
  }

  /// Routes partner to the correct onboarding screen based on [step].
  ///
  /// step values (from LOGIN_FLOW_DOC.md):
  ///   "professional_details" → PartnerVerificationDetails
  ///   "id_proof" / "other_proof" → PartnerDocumentUpload
  ///   "submit_profile" / null → MaidHomeScreen (dashboard)
  void _routeToOnboardingStep({
    required String? step,
    required String phone,
    required String name,
    required String token,
  }) {
    switch (step) {
      case 'professional_details':
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (_) => PartnerVerificationDetails(
              phone: phone,
              apiToken: token,
            ),
          ),
          (route) => false,
        );
        break;
      case 'id_proof':
      case 'other_proof':
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (_) => PartnerDocumentUpload(
              phone: phone,
              name: name,
              services: const [],
              experience: '',
              availableDays: const [],
              timeSlot: '',
              workingArea: '',
              fromProfile: false,
            ),
          ),
          (route) => false,
        );
        break;
      default: // "submit_profile" or null → Partner Dashboard
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (_) => MaidHomeScreen(
              phone: phone,
              name: name.isNotEmpty ? name : 'Partner',
              services: const [],
              experience: '',
              availableDays: const [],
              timeSlot: '',
              workingArea: '',
              emergencyContact: '',
            ),
          ),
          (route) => false,
        );
        break;
    }
  }

  @override
  void dispose() {
    _countdownTimer?.cancel();
    for (var controller in _controllers) {
      controller.dispose();
    }
    for (var node in _focusNodes) {
      node.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final size = MediaQuery.of(context).size;

    const primaryColor = Color(0xFFE31E9D);
    const accentPurple = Color(0xFF8B5CF6);
    const lightPink = Color(0xFFFAD1E6);

    return Scaffold(
      resizeToAvoidBottomInset: true,
      body: Stack(
        children: [
          // --- 1. Top Image Section ---
          Positioned(
            top: 0,
            left: 0,
            right: 0,
            height: size.height * 0.55,
            child: Image.asset(
              'assets/images/Rectangle 312.png',
              fit: BoxFit.cover,
              errorBuilder: (context, error, stackTrace) =>
                  Container(color: Colors.grey[300]),
            ),
          ),

          // --- 2. Bottom Sheet Section ---
          Align(
            alignment: Alignment.bottomCenter,
            child: SingleChildScrollView(
              child: Container(
                width: double.infinity,
                // Ensure it covers enough height
                constraints: BoxConstraints(minHeight: size.height * 0.48),
                decoration: const BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.only(
                    topLeft: Radius.circular(36),
                    topRight: Radius.circular(36),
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
                  padding: const EdgeInsets.fromLTRB(24, 28, 24, 28),
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      // --- Title Section ---
                      const Text(
                        'Verify Code',
                        style: TextStyle(
                          fontSize: 22,
                          fontWeight: FontWeight.w700,
                          color: primaryColor,
                          fontFamily: 'CenturyGothic',
                        ),
                      ),
                      const SizedBox(height: 10),
                      const Text(
                        'Enter OTP to continue',
                        style: TextStyle(
                          fontSize: 16,
                          fontWeight: FontWeight.w600,
                          color: Color(0xFF1F1F1F),
                          fontFamily: 'CenturyGothic',
                        ),
                      ),
                      const SizedBox(height: 6),
                      const Text(
                        'Please enter 6-Digit Code -Sent to\nyour SMS',
                        textAlign: TextAlign.center,
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w400,
                          color: primaryColor,
                          fontFamily: 'CenturyGothic',
                        ),
                      ),
                      const SizedBox(height: 28),

                      // --- 3. Custom OTP Row ---
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: List.generate(6, (index) {
                          return SizedBox(
                            width: 44,
                            height: 48,
                            child: TextFormField(
                              controller: _controllers[index],
                              focusNode: _focusNodes[index],
                              textAlign: TextAlign.center,
                              keyboardType: TextInputType.number,

                              // Formatting
                              inputFormatters: [
                                LengthLimitingTextInputFormatter(
                                  1,
                                ), // Limit to 1 digit
                                FilteringTextInputFormatter.digitsOnly,
                              ],

                              // Logic to jump focus
                              onChanged: (value) {
                                if (value.isNotEmpty) {
                                  // If last box, unfocus (hide keyboard)
                                  if (index == 5) {
                                    _focusNodes[index].unfocus();
                                  } else {
                                    // Move to next
                                    _focusNodes[index + 1].requestFocus();
                                  }
                                } else {
                                  // If user deletes, move back (optional but good UX)
                                  if (index > 0) {
                                    _focusNodes[index - 1].requestFocus();
                                  }
                                }
                              },

                              // Styling the Box
                              style: const TextStyle(
                                fontSize: 18,
                                fontWeight: FontWeight.w600,
                                color: accentPurple,
                                fontFamily: 'CenturyGothic',
                              ),
                              decoration: InputDecoration(
                                filled: true,
                                fillColor: lightPink,
                                contentPadding:
                                    EdgeInsets.zero, // Centers text vertically
                                border: OutlineInputBorder(
                                  borderRadius: BorderRadius.circular(14),
                                  borderSide: const BorderSide(
                                    color: accentPurple,
                                    width: 1.2,
                                  ),
                                ),
                                focusedBorder: OutlineInputBorder(
                                  borderRadius: BorderRadius.circular(14),
                                  borderSide: const BorderSide(
                                    color: accentPurple,
                                    width: 2,
                                  ),
                                ),
                              ),
                            ),
                          );
                        }),
                      ),

                      const SizedBox(height: 24),

                      // --- 4. Resend OTP Row ---
                      _isResending
                          ? SpinKitWave(color: const Color(0xFFE31E9D), size: 16.0)
                          : GestureDetector(
                              onTap:
                                  _resendCountdown == 0 ? _resendOtp : null,
                              child: Text(
                                _resendCountdown > 0
                                    ? 'Resent OTP (${_formatResendCountdown(_resendCountdown)})'
                                    : 'Resend OTP',
                                style: TextStyle(
                                  fontSize: 13,
                                  fontWeight: FontWeight.w600,
                                  color: _resendCountdown == 0
                                      ? accentPurple
                                      : accentPurple.withValues(alpha: 0.7),
                                  fontFamily: 'CenturyGothic',
                                ),
                              ),
                            ),

                      const SizedBox(height: 28),

                      // --- 5. Continue Button ---
                      SizedBox(
                        width: double.infinity,
                        height: 52,
                        child: ElevatedButton(
                          onPressed: _isVerifying ? null : _verifyOtp,
                          style: ElevatedButton.styleFrom(
                            backgroundColor: primaryColor,
                            foregroundColor: Colors.white,
                            elevation: 0,
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(30),
                            ),
                          ),
                          child: _isVerifying
                              ? SpinKitWave(color: Colors.white, size: 24.0)
                              : Text(
                                  'Continue',
                                  style: const TextStyle(
                                    fontSize: 16,
                                    fontWeight: FontWeight.w600,
                                    fontFamily: 'CenturyGothic',
                                  ),
                                ),
                        ),
                      ),

                      const SizedBox(height: 20),
                    ],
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
