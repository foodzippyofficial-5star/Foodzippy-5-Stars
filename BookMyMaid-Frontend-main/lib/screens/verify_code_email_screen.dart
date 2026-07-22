import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/screens/new_password_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';

class VerifyCodeEmailScreen extends StatefulWidget {
  const VerifyCodeEmailScreen({
    super.key,
    required this.email,
    this.isPartner = false,
  });

  final String email;
  final bool isPartner;

  @override
  State<VerifyCodeEmailScreen> createState() => _VerifyCodeEmailScreenState();
}

class _VerifyCodeEmailScreenState extends State<VerifyCodeEmailScreen> {
  final List<TextEditingController> _controllers = List.generate(
    5,
    (_) => TextEditingController(),
  );

  final List<FocusNode> _focusNodes = List.generate(5, (_) => FocusNode());
  bool _isVerifyingOtp = false;

  bool _isVerificationSuccess(Map<String, dynamic> response) {
    if (response['success'] == true) {
      return true;
    }

    final status = response['status']?.toString().toLowerCase().trim();
    if (status == 'success') {
      return true;
    }

    final data = response['data'];
    if (data is Map<String, dynamic> && data['otp_verified'] == true) {
      return true;
    }

    return false;
  }

  @override
  void dispose() {
    for (final controller in _controllers) {
      controller.dispose();
    }
    for (final focusNode in _focusNodes) {
      focusNode.dispose();
    }
    super.dispose();
  }

  String _maskedEmail(String email) {
    final parts = email.split('@');
    if (parts.length != 2) {
      return 'j****@gmail.com';
    }

    final name = parts[0].trim();
    final domain = parts[1].trim();

    if (name.isEmpty || domain.isEmpty) {
      return 'j****@gmail.com';
    }

    final first = name[0];
    return '$first****@$domain';
  }

  void _onCodeChanged(int index, String value) {
    if (value.length > 1) {
      _controllers[index].text = value[value.length - 1];
      _controllers[index].selection = const TextSelection.collapsed(offset: 1);
    }

    if (value.isNotEmpty && index < _focusNodes.length - 1) {
      _focusNodes[index + 1].requestFocus();
    }
  }

  Future<void> _onVerifyTap() async {
    final code = _controllers.map((c) => c.text).join();
    if (code.length != 5) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Please enter 5 digit verification code')),
      );
      return;
    }

    if (_isVerifyingOtp) {
      return;
    }

    FocusScope.of(context).unfocus();

    setState(() {
      _isVerifyingOtp = true;
    });

    try {
      final response = widget.isPartner
          ? await AuthApi.verifyPartnerForgotPasswordOtpEmail(
              email: widget.email.trim(),
              otp: code,
            )
          : await AuthApi.verifyForgotPasswordOtpEmail(
              email: widget.email.trim(),
              otp: code,
            );

      if (!mounted) {
        return;
      }

      final success = _isVerificationSuccess(response);
      final message =
          (response['message'] ??
                  (success ? 'OTP verified successfully.' : 'Invalid OTP.'))
              .toString();

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(message),
          backgroundColor: success ? null : const Color(0xFFD93025),
        ),
      );

      if (success) {
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (context) => NewPasswordScreen(
              email: widget.email.trim(),
              otp: code,
              isPartner: widget.isPartner,
            ),
          ),
        );
      }
    } catch (_) {
      if (!mounted) {
        return;
      }

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Unable to verify OTP. Please try again.'),
          backgroundColor: Color(0xFFD93025),
        ),
      );
    } finally {
      if (mounted) {
        setState(() {
          _isVerifyingOtp = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final topPadding = MediaQuery.of(context).padding.top;
    final headerHeight = 160.0 + topPadding;
    final maskedEmail = _maskedEmail(widget.email.trim());

    return Scaffold(
      backgroundColor: const Color(0xFFF4F4F5),
       body: AppSafeArea(
         top: false,
         child: Column(
           children: [
             Container(
               width: double.infinity,
               height: headerHeight,
               padding: EdgeInsets.fromLTRB(12, topPadding + 4, 20, 16),
               decoration: const BoxDecoration(
                 gradient: LinearGradient(
                   begin: Alignment.topCenter,
                   end: Alignment.bottomCenter,
                   colors: [Color(0xFFC6B4F7), Color(0xFFF65A97)],
                 ),
               ),
               child: Column(
                 crossAxisAlignment: CrossAxisAlignment.start,
                 children: [
                   IconButton(
                     onPressed: () => Navigator.of(context).pop(),
                     icon: const Icon(Icons.arrow_back, color: Colors.white),
                   ),
                   const Spacer(),
                   Padding(
                     padding: const EdgeInsets.only(left: 8),
                     child: Text(
                       'Verification',
                       style: GoogleFonts.poppins(
                         color: Colors.white,
                         fontSize: 30,
                         fontWeight: FontWeight.w700,
                         height: 1.08,
                       ),
                     ),
                   ),
                   const SizedBox(height: 4),
                   Padding(
                     padding: const EdgeInsets.only(left: 8),
                     child: Text(
                       'Enter Verification Code',
                       style: GoogleFonts.poppins(
                         color: Colors.white,
                         fontSize: 14,
                         fontWeight: FontWeight.w400,
                       ),
                     ),
                   ),
                 ],
               ),
             ),
             Expanded(
               child: Container(
                 width: double.infinity,
                 color: Colors.white,
                 padding: const EdgeInsets.fromLTRB(20, 36, 20, 24),
                 child: Column(
                   children: [
                     RichText(
                       textAlign: TextAlign.center,
                       text: TextSpan(
                         style: GoogleFonts.poppins(
                           color: const Color(0xFF6B42E3),
                           fontSize: 16,
                           fontWeight: FontWeight.w400,
                           height: 1.18,
                         ),
                         children: [
                           const TextSpan(text: 'Enter the '),
                           TextSpan(
                             text: '5 digit code',
                             style: GoogleFonts.poppins(
                               color: const Color(0xFF6B42E3),
                               fontSize: 14,
                               fontWeight: FontWeight.w700,
                             ),
                           ),
                           const TextSpan(text: ' send to your\n'),
                           const TextSpan(text: 'email Id '),
                           TextSpan(
                             text: maskedEmail,
                             style: GoogleFonts.poppins(
                               color: const Color(0xFF6B42E3),
                               fontSize: 14,
                               fontWeight: FontWeight.w700,
                             ),
                           ),
                         ],
                       ),
                     ),
                  const SizedBox(height: 34),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: List.generate(5, (index) {
                      return Container(
                        width: 58,
                        height: 58,
                        decoration: BoxDecoration(
                          color: const Color(0xFFF7EEFF),
                          shape: BoxShape.circle,
                          border: Border.all(
                            color: const Color(0xFF6B42E3),
                            width: 1.4,
                          ),
                        ),
                        child: Center(
                          child: SizedBox(
                            width: 18,
                            child: TextField(
                              controller: _controllers[index],
                              focusNode: _focusNodes[index],
                              keyboardType: TextInputType.number,
                              textAlign: TextAlign.center,
                              maxLength: 1,
                              onChanged: (value) =>
                                  _onCodeChanged(index, value),
                              inputFormatters: [
                                FilteringTextInputFormatter.digitsOnly,
                              ],
                              decoration: const InputDecoration(
                                counterText: '',
                                border: InputBorder.none,
                                isCollapsed: true,
                              ),
                              style: GoogleFonts.poppins(
                                color: const Color(0xFF6B42E3),
                                fontSize: 20,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ),
                        ),
                      );
                    }),
                  ),
                  const SizedBox(height: 28),
                  RichText(
                    text: TextSpan(
                      style: GoogleFonts.poppins(
                        color: const Color(0xFF6B42E3),
                        fontSize: 16,
                        fontWeight: FontWeight.w400,
                      ),
                      children: [
                        const TextSpan(text: "If you didn't receive a code, "),
                        TextSpan(
                          text: 'Resend',
                          style: GoogleFonts.poppins(
                            color: const Color(0xFF6B42E3),
                            fontSize: 16,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const Spacer(),
                  SizedBox(
                    width: double.infinity,
                    height: 52,
                    child: DecoratedBox(
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(26),
                        gradient: const LinearGradient(
                          begin: Alignment.centerLeft,
                          end: Alignment.centerRight,
                          colors: [Color(0xFF6E45E4), Color(0xFF7D43E8)],
                        ),
                      ),
                      child: ElevatedButton(
                        onPressed: _isVerifyingOtp ? null : _onVerifyTap,
                        style: ElevatedButton.styleFrom(
                          shadowColor: Colors.transparent,
                          backgroundColor: Colors.transparent,
                          foregroundColor: Colors.white,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(26),
                          ),
                        ),
                        child: Text(
                          _isVerifyingOtp ? 'Verifying...' : 'Verify',
                          style: const TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 18,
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
       )
    );
  }
}
