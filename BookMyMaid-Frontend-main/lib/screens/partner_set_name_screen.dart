import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/partner_document_upload.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/screens/partner_verification_details.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER SET NAME SCREEN
// ═══════════════════════════════════════════════════════════════════════════
//
// FLOW:
// After OTP verify → needs_name: true → This screen
// POST /api/partner/auth/set-name → returns token + onboarding_step
// Route based on onboarding_step:
//   "professional_details" → PartnerVerificationDetails
//   "id_proof"             → PartnerDocumentUpload
//   "other_proof"          → PartnerDocumentUpload
//   "submit_profile"       → MaidHomeScreen (partner pending approval)
//   null                   → MaidHomeScreen (fully approved)

class PartnerSetNameScreen extends StatefulWidget {
  final String phone;

  const PartnerSetNameScreen({super.key, required this.phone});

  @override
  State<PartnerSetNameScreen> createState() => _PartnerSetNameScreenState();
}

class _PartnerSetNameScreenState extends State<PartnerSetNameScreen> {
  final _formKey = GlobalKey<FormState>();
  final _nameController = TextEditingController();
  final _nameFocus = FocusNode();
  bool _isSubmitting = false;

  static const _purple = Color(0xFF7D42F1);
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
      final result = await AuthApi.partnerSetName(
        phone: widget.phone,
        name: _nameController.text.trim(),
      );

      if (!mounted) return;

      if (result.success == true) {
        final token = result.data?.token ?? '';
        final partnerName =
            result.data?.partner?.name ?? result.data?.user?.name ?? _nameController.text.trim();
        final onboardingStep = result.data?.onboardingStep;

        if (token.isNotEmpty) {
          await AuthStorage.saveToken(token, role: AuthRole.partner);
          await AuthStorage.setCurrentRole(AuthRole.partner);
        }

        if (!mounted) return;

        _routeToOnboardingStep(
          step: onboardingStep,
          phone: widget.phone,
          name: partnerName,
          token: token,
        );
        return;
      }

      // Show error message
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            result.message?.isNotEmpty == true
                ? result.message!
                : 'Failed to save name. Please try again.',
          ),
          backgroundColor: Colors.red,
        ),
      );
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Network error: $e'),
          backgroundColor: Colors.red,
        ),
      );
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
  }

  /// Routes to the correct onboarding screen based on [step] returned by API.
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

      case 'submit_profile':
      default:
        // null or submit_profile → go to partner dashboard (pending or approved)
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (_) => MaidHomeScreen(
              phone: phone,
              name: name,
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
  Widget build(BuildContext context) {
    final size = MediaQuery.of(context).size;
    const primaryColor = Color(0xFF7D42F1);

    return Scaffold(
      resizeToAvoidBottomInset: true,
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
          onPressed: () => Navigator.maybePop(context),
        ),
      ),
      body: Stack(
        children: [
          // Top image
          Positioned(
            top: 0,
            left: 0,
            right: 0,
            height: size.height * 0.38,
            child: Image.asset(
              'assets/images/cleaning_service.jpg',
              fit: BoxFit.cover,
              errorBuilder: (context, error, _) => Container(color: Colors.grey[200]),
            ),
          ),

          // White bottom sheet
          Align(
            alignment: Alignment.bottomCenter,
            child: SingleChildScrollView(
              physics: const ClampingScrollPhysics(),
              child: Container(
                width: double.infinity,
                constraints: BoxConstraints(minHeight: size.height * 0.65),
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
                  padding: const EdgeInsets.fromLTRB(24, 32, 24, 32),
                  child: Form(
                    key: _formKey,
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        // Title
                        Center(
                          child: Text(
                            'What\'s your name?',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 22,
                              fontWeight: FontWeight.w700,
                              color: primaryColor,
                            ),
                          ),
                        ),
                        const SizedBox(height: 8),
                        Center(
                          child: Text(
                            'This will be shown to customers when\nyou accept their booking',
                            textAlign: TextAlign.center,
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 13,
                              color: Colors.grey[600],
                            ),
                          ),
                        ),
                        const SizedBox(height: 32),

                        // Label
                        const Text(
                          'Full Name',
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 13,
                            fontWeight: FontWeight.w600,
                            color: Color(0xFF2D2D2D),
                          ),
                        ),
                        const SizedBox(height: 8),

                        // Name field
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
                            if (v.length < 2) return 'Name must be at least 2 characters';
                            return null;
                          },
                          style: const TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 15,
                            fontWeight: FontWeight.w500,
                            color: Color(0xFF2D2D2D),
                          ),
                          decoration: InputDecoration(
                            hintText: 'Enter your full name',
                            hintStyle: TextStyle(
                              fontFamily: 'CenturyGothic',
                              color: Colors.grey[400],
                              fontSize: 14,
                            ),
                            filled: true,
                            fillColor: Colors.white,
                            contentPadding: const EdgeInsets.symmetric(
                              horizontal: 20,
                              vertical: 16,
                            ),
                            prefixIcon: const Padding(
                              padding: EdgeInsets.only(left: 16, right: 8),
                              child: Icon(Icons.person_outline,
                                  color: Color(0xFFB6B6B6), size: 20),
                            ),
                            prefixIconConstraints:
                                const BoxConstraints(minWidth: 0, minHeight: 0),
                            border: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide:
                                  const BorderSide(color: _borderColor),
                            ),
                            enabledBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide:
                                  const BorderSide(color: _borderColor),
                            ),
                            focusedBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide: const BorderSide(
                                  color: _purple, width: 2),
                            ),
                            errorBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide: const BorderSide(
                                  color: Colors.red, width: 1),
                            ),
                            focusedErrorBorder: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(12),
                              borderSide: const BorderSide(
                                  color: Colors.red, width: 1.5),
                            ),
                          ),
                        ),

                        const SizedBox(height: 32),

                        // Continue button
                        SizedBox(
                          width: double.infinity,
                          height: 52,
                          child: ElevatedButton(
                            onPressed: _isSubmitting ? null : _onContinue,
                            style: ElevatedButton.styleFrom(
                              backgroundColor: primaryColor,
                              foregroundColor: Colors.white,
                              elevation: 0,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(30),
                              ),
                            ),
                            child: _isSubmitting
                                ? SpinKitWave(color: Colors.white, size: 24.0)
                                : const Text(
                                    'Continue',
                                    style: TextStyle(
                                      fontFamily: 'CenturyGothic',
                                      fontSize: 16,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                          ),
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
