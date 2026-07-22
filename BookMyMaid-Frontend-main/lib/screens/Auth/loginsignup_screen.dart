import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/verify_otp_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';

class RoleAuthScreen extends StatefulWidget {
  const RoleAuthScreen({super.key, required this.isPartner});

  final bool isPartner;

  @override
  State<RoleAuthScreen> createState() => _RoleAuthScreenState();
}

class _RoleAuthScreenState extends State<RoleAuthScreen> {
  final _formKey = GlobalKey<FormState>();
  final _phoneController = TextEditingController();
  bool _isSending = false;

  @override
  void dispose() {
    _phoneController.dispose();
    super.dispose();
  }

  Future<void> _onContinue() async {
    if (!_formKey.currentState!.validate()) return;
    FocusScope.of(context).unfocus();
    if (_isSending) return;
    setState(() => _isSending = true);

    try {
      final phone = _phoneController.text.trim();
      final role = widget.isPartner ? AuthRole.partner : AuthRole.user;
      await AuthStorage.setCurrentRole(role);

      final response = widget.isPartner
          ? await AuthApi.sendPartnerOtp(phone: phone)
          : await AuthApi.sendOtp(phone: phone);

      if (!mounted) return;

      if (response.success) {
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) => VerifyOtpScreen(
              phone: phone,
              phoneCode: '+91',
              userType: widget.isPartner ? 'partner' : 'user',
            ),
          ),
        );
        return;
      }

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            response.message.isNotEmpty
                ? response.message
                : 'Unable to send OTP. Please try again.',
          ),
          backgroundColor: const Color(0xFFD93025),
        ),
      );
    } catch (_) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Network error. Please try again.'),
          backgroundColor: Color(0xFFD93025),
        ),
      );
    } finally {
      if (mounted) setState(() => _isSending = false);
    }
  }

  InputDecoration _inputDecoration({required String hintText, Widget? prefix}) {
    const borderColor = Color(0xFFE4E4E4);

    return InputDecoration(
      hintText: hintText,
      hintStyle: const TextStyle(
        color: Color(0xFFB6B6B6),
        fontSize: 14,
        fontWeight: FontWeight.w400,
        fontFamily: 'CenturyGothic',
      ),
      filled: true,
      fillColor: Colors.white,
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      prefixIcon: prefix,
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: borderColor),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: borderColor),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: Color(0xFFE31E9D), width: 1.2),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF4F4F5),
      body: AppSafeArea(
        top: false,
        child: LayoutBuilder(
          builder: (context, constraints) {
            final imageHeight = (constraints.maxHeight * 0.52)
                .clamp(260.0, 420.0)
                .toDouble();

            return Stack(
              children: [
                SingleChildScrollView(
                  physics: const ClampingScrollPhysics(),
                  child: Column(
                    children: [
                      SizedBox(
                        width: double.infinity,
                        height: imageHeight,
                        child: Image.asset(
                          'assets/images/Rectangle 312.png',
                          fit: BoxFit.cover,
                          alignment: Alignment.topCenter,
                        ),
                      ),
                      Container(
                        width: double.infinity,
                        decoration: const BoxDecoration(
                          color: Colors.white,
                          borderRadius: BorderRadius.only(
                            topLeft: Radius.circular(40),
                            topRight: Radius.circular(40),
                          ),
                        ),
                        padding: const EdgeInsets.fromLTRB(28, 28, 28, 24),
                        child: Form(
                          key: _formKey,
                          child: Column(
                            children: [
                              const Text(
                                'Get Professional house help\nin minutes!',
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  color: Color(0xFFE31E9D),
                                  fontSize: 20,
                                  fontWeight: FontWeight.w700,
                                  height: 1.2,
                                  fontFamily: 'CenturyGothic',
                                ),
                              ),
                              const SizedBox(height: 10),
                              const Text(
                                'Log in or Sign up',
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  color: Color(0xFFE31E9D),
                                  fontSize: 16,
                                  fontWeight: FontWeight.w700,
                                  fontFamily: 'CenturyGothic',
                                ),
                              ),
                              const SizedBox(height: 24),
                              // TextFormField(
                              //   controller: _nameController,
                              //   textInputAction: TextInputAction.next,
                              //   style: const TextStyle(
                              //     color: Color(0xFF2D2D2D),
                              //     fontSize: 14,
                              //     fontWeight: FontWeight.w500,
                              //     fontFamily: 'CenturyGothic',
                              //   ),
                              //   decoration: _inputDecoration(hintText: 'Name'),
                              // ),
                            const SizedBox(height: 14),
                            TextFormField(
                              controller: _phoneController,
                              keyboardType: TextInputType.number,
                              textInputAction: TextInputAction.done,
                              inputFormatters: [
                                FilteringTextInputFormatter.digitsOnly,
                                LengthLimitingTextInputFormatter(10),
                              ],
                              validator: (value) {
                                final trimmed = value?.trim() ?? '';
                                if (trimmed.isEmpty) {
                                  return 'Please enter mobile number';
                                }
                                if (trimmed.length != 10) {
                                  return 'Number must be exactly 10 digits';
                                }
                                return null;
                              },
                              style: const TextStyle(
                                color: Color(0xFF2D2D2D),
                                fontSize: 14,
                                fontWeight: FontWeight.w500,
                                fontFamily: 'CenturyGothic',
                              ),
                              decoration: _inputDecoration(
                                hintText: 'Enter mobile number',
                                prefix: Padding(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 14,
                                    vertical: 12,
                                  ),
                                  child: Text(
                                    '+91',
                                    style: const TextStyle(
                                      color: Color(0xFF1F1F1F),
                                      fontSize: 14,
                                      fontWeight: FontWeight.w700,
                                      fontFamily: 'CenturyGothic',
                                    ),
                                  ),
                                ),
                              ).copyWith(
                                prefixIconConstraints: const BoxConstraints(
                                  minWidth: 56,
                                  minHeight: 0,
                                ),
                              ),
                            ),
                            const SizedBox(height: 24),
                            SizedBox(
                              width: double.infinity,
                              height: 48,
                              child: ElevatedButton(
                                onPressed: _isSending ? null : _onContinue,
                                style: ElevatedButton.styleFrom(
                                  backgroundColor: const Color(0xFFE31E9D),
                                  foregroundColor: Colors.white,
                                  shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(30),
                                  ),
                                  elevation: 0,
                                ),
                                child: Text(
                                  _isSending ? 'Please wait...' : 'Continue',
                                  style: const TextStyle(
                                    fontSize: 16,
                                    fontWeight: FontWeight.w600,
                                    fontFamily: 'CenturyGothic',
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
              Positioned(
                top: 8,
                left: 8,
                child: SafeArea(
                  child: Material(
                    color: Colors.white,
                    shape: const CircleBorder(),
                    elevation: 2,
                    child: IconButton(
                      onPressed: () => Navigator.of(context).maybePop(),
                      icon: const Icon(Icons.arrow_back, size: 20),
                      color: const Color(0xFF1F1F1F),
                    ),
                  ),
                ),
              ),
            ],
          );
        },
      ),
      )
    );
  }
}
