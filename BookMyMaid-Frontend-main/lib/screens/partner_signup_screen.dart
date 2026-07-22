import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/login_screen.dart';
import 'package:maid_app/screens/partner_verification_details.dart';
import 'package:maid_app/screens/verify_otp_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';

class PartnerSignupScreen extends StatefulWidget {
  const PartnerSignupScreen({super.key});

  @override
  State<PartnerSignupScreen> createState() => _PartnerSignupScreenState();
}

class _PartnerSignupScreenState extends State<PartnerSignupScreen> {
  final _formKey = GlobalKey<FormState>();
  final _nameController = TextEditingController();
  final _emailController = TextEditingController();
  final _passwordController = TextEditingController();
  final _confirmPasswordController = TextEditingController();
  final _mobileController = TextEditingController();
  bool _isPasswordVisible = false;
  bool _isConfirmPasswordVisible = false;
  bool _isSigningUp = false;

  String _asTrimmedString(dynamic value) => value?.toString().trim() ?? '';

  String _extractPartnerToken(Map<String, dynamic> response) {
    final data = response['data'];
    if (data is Map) {
      final tokenFromData = _asTrimmedString(data['api_token']).isNotEmpty
          ? _asTrimmedString(data['api_token'])
          : _asTrimmedString(data['token']);
      if (tokenFromData.isNotEmpty) {
        return tokenFromData;
      }
    }

    final tokenFromRoot = _asTrimmedString(response['api_token']).isNotEmpty
        ? _asTrimmedString(response['api_token'])
        : _asTrimmedString(response['token']);
    return tokenFromRoot;
  }

  String _extractPartnerPhone(Map<String, dynamic> response) {
    final data = response['data'];
    if (data is Map) {
      final phone = _asTrimmedString(data['phone']);
      if (phone.isNotEmpty) {
        return phone;
      }
    }
    return _mobileController.text.trim();
  }

  @override
  void dispose() {
    _nameController.dispose();
    _emailController.dispose();
    _passwordController.dispose();
    _confirmPasswordController.dispose();
    _mobileController.dispose();
    super.dispose();
  }

  InputDecoration _inputDecoration({
    required String hintText,
    Widget? prefixIcon,
    Widget? suffixIcon,
  }) {
    const borderColor = Color(0xFFCFCFCF);

    return InputDecoration(
      hintText: hintText,
      hintStyle: GoogleFonts.poppins(
        color: const Color(0xFFA3A3A3),
        fontSize: 16,
        fontWeight: FontWeight.w400,
      ),
      filled: true,
      fillColor: Colors.transparent,
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
      prefixIcon: prefixIcon,
      suffixIcon: suffixIcon,
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: const BorderSide(color: borderColor, width: 1.2),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: const BorderSide(color: borderColor, width: 1.2),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: const BorderSide(color: Color(0xFF7A45E6), width: 1.4),
      ),
      errorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: const BorderSide(color: Colors.red, width: 1.2),
      ),
      focusedErrorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(16),
        borderSide: const BorderSide(color: Colors.red, width: 1.4),
      ),
    );
  }

  Future<void> _onSignUpTap() async {
    if (!_formKey.currentState!.validate()) {
      return;
    }

    if (_isSigningUp) {
      return;
    }

    FocusScope.of(context).unfocus();

    setState(() {
      _isSigningUp = true;
    });

    try {
      final response = await AuthApi.partnerSignup(
        name: _nameController.text.trim(),
        phone: _mobileController.text.trim(),
        email: _emailController.text.trim(),
        password: _passwordController.text,
        passwordConfirmation: _confirmPasswordController.text,
      );

      if (!mounted) {
        return;
      }

      final success = response['success'] == true;
      final message =
          (response['message'] ??
                  (success
                      ? 'Partner signup successful.'
                      : 'Partner signup failed.'))
              .toString();

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(message),
          backgroundColor: success ? null : const Color(0xFFD93025),
        ),
      );

      if (success) {
        final partnerPhone = _extractPartnerPhone(response);
        var partnerToken = _extractPartnerToken(response);

        // If signup response has no token, try immediate password login.
        if (partnerToken.isEmpty) {
          try {
            final autoLoginResponse = await AuthApi.partnerLoginWithPassword(
              phone: partnerPhone,
              password: _passwordController.text,
            );
            if (autoLoginResponse['success'] == true) {
              partnerToken = _extractPartnerToken(autoLoginResponse);
            }
          } catch (_) {
            // Ignore and continue with OTP verification fallback.
          }
        }

        if (partnerToken.isNotEmpty) {
          await AuthStorage.setCurrentRole(AuthRole.partner);
          await AuthStorage.saveToken(partnerToken, role: AuthRole.partner);

          if (!mounted) {
            return;
          }

          Navigator.pushReplacement(
            context,
            MaterialPageRoute(
              builder: (context) => PartnerVerificationDetails(
                phone: partnerPhone,
                apiToken: partnerToken,
              ),
            ),
          );
          return;
        }

        final otpResult = await AuthApi.sendPartnerOtp(
          phone: partnerPhone,
        );

        if (!mounted) {
          return;
        }

        if (otpResult.success) {
          Navigator.pushReplacement(
            context,
            MaterialPageRoute(
              builder: (context) => VerifyOtpScreen(
                phone: partnerPhone,
                phoneCode: '+91',
                userType: 'partner',
              ),
            ),
          );
          return;
        }

        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              otpResult.message.isNotEmpty
                  ? otpResult.message
                  : 'Account created, but unable to start verification. Please try logging in.',
            ),
            backgroundColor: const Color(0xFFD93025),
          ),
        );
      }
    } catch (_) {
      if (!mounted) {
        return;
      }

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Unable to sign up. Please try again.'),
          backgroundColor: Color(0xFFD93025),
        ),
      );
    } finally {
      if (mounted) {
        setState(() {
          _isSigningUp = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final topPadding = MediaQuery.of(context).padding.top;

    return Scaffold(
      backgroundColor: const Color(0xFFF4F4F5),
       body: AppSafeArea(
         top: false,
         child: LayoutBuilder(
           builder: (context, constraints) {
             return SingleChildScrollView(
               physics: const ClampingScrollPhysics(),
               padding: EdgeInsets.only(
                 bottom: MediaQuery.of(context).viewInsets.bottom,
               ),
               child: ConstrainedBox(
                 constraints: BoxConstraints(minHeight: constraints.maxHeight),
                 child: Column(
                   children: [
                     Container(
                       width: double.infinity,
                       height: 170 + topPadding,
                       padding: EdgeInsets.fromLTRB(12, topPadding + 2, 24, 28),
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
                             icon: const Icon(
                               Icons.arrow_back,
                               color: Colors.white,
                             ),
                           ),
                           const Spacer(),
                           Padding(
                             padding: const EdgeInsets.only(left: 15),
                             child: Text(
                               'Create Partner\nAccount',
                               style: GoogleFonts.poppins(
                                 color: Colors.white,
                                 fontSize: 32,
                                 fontWeight: FontWeight.w700,
                                 height: 1.08,
                               ),
                             ),
                           ),
                         ],
                       ),
                     ),
                     Container(
                       width: double.infinity,
                       color: const Color(0xFFF7F7F8),
                       padding: const EdgeInsets.fromLTRB(22, 34, 22, 32),
                       child: Form(
                         key: _formKey,
                         child: Column(
                           mainAxisSize: MainAxisSize.min,
                           children: [
                             Text(
                               'Join as service partner\nin minutes!',
                               textAlign: TextAlign.center,
                               style: GoogleFonts.poppins(
                                 fontSize: 25,
                                 fontWeight: FontWeight.w700,
                                 color: const Color(0xFF6B42E3),
                                 height: 1.15,
                               ),
                             ),
                             const SizedBox(height: 28),
                             TextFormField(
                               controller: _nameController,
                               textInputAction: TextInputAction.next,
                               validator: (value) {
                                 if (value == null || value.trim().isEmpty) {
                                   return 'Please enter name';
                                 }
                                 return null;
                               },
                               style: GoogleFonts.poppins(
                                 color: const Color(0xFF333333),
                                 fontSize: 16,
                                 fontWeight: FontWeight.w500,
                               ),
                               decoration: _inputDecoration(hintText: 'Name'),
                             ),
                          const SizedBox(height: 16),
                          TextFormField(
                            controller: _emailController,
                            keyboardType: TextInputType.emailAddress,
                            textInputAction: TextInputAction.next,
                            validator: (value) {
                              if (value == null || value.trim().isEmpty) {
                                return 'Please enter email address';
                              }
                              if (!RegExp(
                                r'^[^@\s]+@[^@\s]+\.[^@\s]+$',
                              ).hasMatch(value.trim())) {
                                return 'Please enter valid email address';
                              }
                              return null;
                            },
                            style: GoogleFonts.poppins(
                              color: const Color(0xFF333333),
                              fontSize: 16,
                              fontWeight: FontWeight.w500,
                            ),
                            decoration: _inputDecoration(
                              hintText: 'Email Address',
                            ),
                          ),
                          const SizedBox(height: 16),
                          TextFormField(
                            controller: _passwordController,
                            obscureText: !_isPasswordVisible,
                            textInputAction: TextInputAction.next,
                            validator: (value) {
                              if (value == null || value.isEmpty) {
                                return 'Please enter password';
                              }
                              if (value.length < 6) {
                                return 'Password must be at least 6 characters';
                              }
                              return null;
                            },
                            style: GoogleFonts.poppins(
                              color: const Color(0xFF333333),
                              fontSize: 16,
                              fontWeight: FontWeight.w500,
                            ),
                            decoration: _inputDecoration(
                              hintText: 'Password',
                              suffixIcon: IconButton(
                                onPressed: () {
                                  setState(() {
                                    _isPasswordVisible = !_isPasswordVisible;
                                  });
                                },
                                icon: Icon(
                                  _isPasswordVisible
                                      ? Icons.visibility_outlined
                                      : Icons.visibility_off_outlined,
                                  color: _isPasswordVisible
                                      ? const Color(0xFF6B42E3)
                                      : const Color(0xFFB0B0B0),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 16),
                          TextFormField(
                            controller: _confirmPasswordController,
                            obscureText: !_isConfirmPasswordVisible,
                            textInputAction: TextInputAction.next,
                            validator: (value) {
                              if (value == null || value.isEmpty) {
                                return 'Please confirm password';
                              }
                              if (value != _passwordController.text) {
                                return 'Passwords do not match';
                              }
                              return null;
                            },
                            style: GoogleFonts.poppins(
                              color: const Color(0xFF333333),
                              fontSize: 16,
                              fontWeight: FontWeight.w500,
                            ),
                            decoration: _inputDecoration(
                              hintText: 'Confirm Password',
                              suffixIcon: IconButton(
                                onPressed: () {
                                  setState(() {
                                    _isConfirmPasswordVisible =
                                        !_isConfirmPasswordVisible;
                                  });
                                },
                                icon: Icon(
                                  _isConfirmPasswordVisible
                                      ? Icons.visibility_outlined
                                      : Icons.visibility_off_outlined,
                                  color: _isConfirmPasswordVisible
                                      ? const Color(0xFF6B42E3)
                                      : const Color(0xFFB0B0B0),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 16),
                          TextFormField(
                            controller: _mobileController,
                            keyboardType: TextInputType.number,
                            textInputAction: TextInputAction.done,
                            inputFormatters: [
                              FilteringTextInputFormatter.digitsOnly,
                              LengthLimitingTextInputFormatter(10),
                            ],
                            validator: (value) {
                              if (value == null || value.isEmpty) {
                                return 'Please enter mobile number';
                              }
                              if (value.length != 10) {
                                return 'Number must be exactly 10 digits';
                              }
                              return null;
                            },
                            style: GoogleFonts.poppins(
                              color: const Color(0xFF333333),
                              fontSize: 16,
                              fontWeight: FontWeight.w500,
                            ),
                            decoration:
                                _inputDecoration(
                                  hintText: 'Enter mobile number',
                                  prefixIcon: Padding(
                                    padding: const EdgeInsets.fromLTRB(
                                      14,
                                      13,
                                      8,
                                      13,
                                    ),
                                    child: Text(
                                      '+91',
                                      style: GoogleFonts.poppins(
                                        color: const Color(0xFF1F1F1F),
                                        fontSize: 18,
                                        fontWeight: FontWeight.w700,
                                      ),
                                    ),
                                  ),
                                ).copyWith(
                                  prefixIconConstraints: const BoxConstraints(
                                    minWidth: 78,
                                    minHeight: 0,
                                  ),
                                ),
                          ),
                          const SizedBox(height: 36),
                          SizedBox(
                            width: double.infinity,
                            height: 52,
                            child: DecoratedBox(
                              decoration: BoxDecoration(
                                borderRadius: BorderRadius.circular(26),
                                gradient: const LinearGradient(
                                  begin: Alignment.centerLeft,
                                  end: Alignment.centerRight,
                                  colors: [
                                    Color(0xFF6E45E4),
                                    Color(0xFF7D43E8),
                                  ],
                                ),
                              ),
                              child: ElevatedButton(
                                onPressed: _isSigningUp ? null : _onSignUpTap,
                                style: ElevatedButton.styleFrom(
                                  shadowColor: Colors.transparent,
                                  backgroundColor: Colors.transparent,
                                  foregroundColor: Colors.white,
                                  shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(26),
                                  ),
                                ),
                                child: Text(
                                  _isSigningUp ? 'Signing Up...' : 'Sign Up',
                                  style: const TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 18,
                                  ),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 18),
                          Row(
                            children: [
                              const Expanded(
                                child: Divider(
                                  color: Color(0xFFB8B8B8),
                                  thickness: 1,
                                  endIndent: 10,
                                ),
                              ),
                              Text(
                                'Already have a account? ',
                                style: GoogleFonts.poppins(
                                  color: const Color(0xFF1F1F1F),
                                  fontSize: 16,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                              GestureDetector(
                                onTap: () {
                                  Navigator.pushReplacement(
                                    context,
                                    MaterialPageRoute(
                                      builder: (context) =>
                                          const LoginScreen(isPartner: true),
                                    ),
                                  );
                                },
                                child: Text(
                                  'Login',
                                  style: GoogleFonts.poppins(
                                    color: const Color(0xFF6B42E3),
                                    fontSize: 16,
                                    fontWeight: FontWeight.w700,
                                  ),
                                ),
                              ),
                              const Expanded(
                                child: Divider(
                                  color: Color(0xFFB8B8B8),
                                  thickness: 1,
                                  indent: 10,
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 12),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          );
        },
      ),
       )
    );
  }
}
