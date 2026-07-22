import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/home_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class LoginNameScreen extends StatefulWidget {
  const LoginNameScreen({super.key, required this.phone});

  final String phone;

  @override
  State<LoginNameScreen> createState() => _LoginNameScreenState();
}

class _LoginNameScreenState extends State<LoginNameScreen> {
  final _formKey = GlobalKey<FormState>();
  final _nameController = TextEditingController();
  final _nameFocus = FocusNode();
  bool _isSubmitting = false;

  static const _pink = Color(0xFFE31E9D);
  static const _borderColor = Color(0xFFE4E4E4);

  @override
  void dispose() {
    _nameController.dispose();
    _nameFocus.dispose();
    super.dispose();
  }

  Future<void> _onContinue() async {
    if (!_formKey.currentState!.validate()) return;
    FocusScope.of(context).unfocus();
    if (_isSubmitting) return;
    setState(() => _isSubmitting = true);

    try {
      final result = await AuthApi.setName(
        phone: widget.phone,
        name: _nameController.text.trim(),
      );

      if (!mounted) return;

      if (result.success == true) {
        final token = result.data?.token ?? '';
        if (token.isNotEmpty) {
          await AuthStorage.saveToken(token, role: AuthRole.user);
          await AuthStorage.setCurrentRole(AuthRole.user);
        }

        if (!mounted) return;

        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(builder: (_) => const HomeScreen()),
          (route) => false,
        );
        return;
      }

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            result.message?.isNotEmpty == true
                ? result.message!
                : 'Failed to set name. Please try again.',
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
      if (mounted) setState(() => _isSubmitting = false);
    }
  }

  InputDecoration _inputDecoration({required String hintText}) {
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
      contentPadding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
      prefixIcon: const Padding(
        padding: EdgeInsets.only(left: 16, right: 8),
        child: Icon(Icons.person_outline, color: Color(0xFFB6B6B6), size: 20),
      ),
      prefixIconConstraints: const BoxConstraints(minWidth: 0, minHeight: 0),
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: _borderColor),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: _borderColor),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: _pink, width: 1.2),
      ),
      errorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: Colors.red, width: 1),
      ),
      focusedErrorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(22),
        borderSide: const BorderSide(color: Colors.red, width: 1.2),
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
            final imageHeight =
                (constraints.maxHeight * 0.52).clamp(260.0, 420.0).toDouble();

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
                          errorBuilder: (context, e, stack) => Container(
                            color: const Color(0xFFFCE4F3),
                            child: const Center(
                              child: Icon(Icons.person, size: 80, color: _pink),
                            ),
                          ),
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
                        padding: const EdgeInsets.fromLTRB(28, 32, 28, 32),
                        child: Form(
                          key: _formKey,
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Center(
                                child: Text(
                                  'What\'s your name?',
                                  textAlign: TextAlign.center,
                                  style: TextStyle(
                                    color: _pink,
                                    fontSize: 22,
                                    fontWeight: FontWeight.w700,
                                    height: 1.2,
                                    fontFamily: 'CenturyGothic',
                                  ),
                                ),
                              ),
                              const SizedBox(height: 8),
                              const Center(
                                child: Text(
                                  'We\'ll use this to personalise your experience',
                                  textAlign: TextAlign.center,
                                  style: TextStyle(
                                    color: Color(0xFF9E9E9E),
                                    fontSize: 13,
                                    fontWeight: FontWeight.w400,
                                    fontFamily: 'CenturyGothic',
                                  ),
                                ),
                              ),
                              const SizedBox(height: 28),
                              const Text(
                                'Full Name',
                                style: TextStyle(
                                  color: Color(0xFF2D2D2D),
                                  fontSize: 13,
                                  fontWeight: FontWeight.w600,
                                  fontFamily: 'CenturyGothic',
                                ),
                              ),
                              const SizedBox(height: 8),
                              TextFormField(
                                controller: _nameController,
                                focusNode: _nameFocus,
                                textInputAction: TextInputAction.done,
                                textCapitalization: TextCapitalization.words,
                                keyboardType: TextInputType.name,
                                onFieldSubmitted: (_) => _onContinue(),
                                validator: (value) {
                                  final v = value?.trim() ?? '';
                                  if (v.isEmpty) return 'Please enter your name';
                                  if (v.length < 2) {
                                    return 'Name must be at least 2 characters';
                                  }
                                  return null;
                                },
                                style: const TextStyle(
                                  color: Color(0xFF2D2D2D),
                                  fontSize: 15,
                                  fontWeight: FontWeight.w500,
                                  fontFamily: 'CenturyGothic',
                                ),
                                decoration: _inputDecoration(
                                  hintText: 'Enter your full name',
                                ),
                              ),
                              const SizedBox(height: 32),
                              SizedBox(
                                width: double.infinity,
                                height: 50,
                                child: ElevatedButton(
                                  onPressed: _isSubmitting ? null : _onContinue,
                                  style: ElevatedButton.styleFrom(
                                    backgroundColor: _pink,
                                    foregroundColor: Colors.white,
                                    shape: RoundedRectangleBorder(
                                      borderRadius: BorderRadius.circular(30),
                                    ),
                                    elevation: 0,
                                  ),
                                  child: _isSubmitting
                                      ? SpinKitWave(color: Colors.white, size: 22.0)
                                      : const Text(
                                          'Continue',
                                          style: TextStyle(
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
      ),
    );
  }
}
