import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/forgot_password_email_screen.dart';
import 'package:maid_app/screens/home_screen.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/screens/partner_verification_details.dart';

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key, this.isPartner = false});

  final bool isPartner;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _formKey = GlobalKey<FormState>();
  final _mobileController = TextEditingController();
  final _passwordController = TextEditingController();
  bool _isPasswordVisible = false;
  bool _isLoggingIn = false;

  String _asTrimmedString(dynamic value) => value?.toString().trim() ?? '';

  Map<String, dynamic>? _responseDataMap(Map<String, dynamic> response) {
    final data = response['data'];
    if (data is Map<String, dynamic>) return data;
    if (data is Map) return Map<String, dynamic>.from(data);
    return null;
  }

  String _extractStatus(Map<String, dynamic> response) {
    final data = _responseDataMap(response);
    final nestedUser = data?['user'];

    if (nestedUser is Map<String, dynamic>) {
      final status = _asTrimmedString(nestedUser['status']).toLowerCase();
      if (status.isNotEmpty) return status;
    } else if (nestedUser is Map) {
      final status = _asTrimmedString(
        Map<String, dynamic>.from(nestedUser)['status'],
      ).toLowerCase();
      if (status.isNotEmpty) return status;
    }

    final status = _asTrimmedString(data?['status']).toLowerCase();
    if (status.isNotEmpty) return status;

    return _asTrimmedString(response['status']).toLowerCase();
  }

  String _extractToken(Map<String, dynamic> response) {
    final data = _responseDataMap(response);

    final tokenFromData = _asTrimmedString(data?['token']).isNotEmpty
        ? _asTrimmedString(data?['token'])
        : _asTrimmedString(data?['api_token']).isNotEmpty
        ? _asTrimmedString(data?['api_token'])
        : _asTrimmedString(data?['access_token']).isNotEmpty
        ? _asTrimmedString(data?['access_token'])
        : _asTrimmedString(data?['bearer_token']);

    if (tokenFromData.isNotEmpty) {
      return tokenFromData;
    }

    return _asTrimmedString(response['token']).isNotEmpty
        ? _asTrimmedString(response['token'])
        : _asTrimmedString(response['api_token']).isNotEmpty
        ? _asTrimmedString(response['api_token'])
        : _asTrimmedString(response['access_token']).isNotEmpty
        ? _asTrimmedString(response['access_token'])
        : _asTrimmedString(response['bearer_token']);
  }

  String _extractPartnerName(Map<String, dynamic> response) {
    final data = _responseDataMap(response);
    final name = _asTrimmedString(data?['name']);
    if (name.isNotEmpty) return name;

    final nestedUser = data?['user'];
    if (nestedUser is Map<String, dynamic>) {
      final nestedName = _asTrimmedString(nestedUser['name']);
      if (nestedName.isNotEmpty) return nestedName;
    } else if (nestedUser is Map) {
      final nestedName = _asTrimmedString(
        Map<String, dynamic>.from(nestedUser)['name'],
      );
      if (nestedName.isNotEmpty) return nestedName;
    }

    return 'Partner';
  }

  String _extractPartnerPhone(Map<String, dynamic> response) {
    final data = _responseDataMap(response);
    final phone = _asTrimmedString(data?['phone']);
    if (phone.isNotEmpty) return phone;

    final nestedUser = data?['user'];
    if (nestedUser is Map<String, dynamic>) {
      final nestedPhone = _asTrimmedString(nestedUser['phone']);
      if (nestedPhone.isNotEmpty) return nestedPhone;
    } else if (nestedUser is Map) {
      final nestedPhone = _asTrimmedString(
        Map<String, dynamic>.from(nestedUser)['phone'],
      );
      if (nestedPhone.isNotEmpty) return nestedPhone;
    }

    return _mobileController.text.trim();
  }

  String _pickString(Map<String, dynamic> map, List<String> keys) {
    for (final key in keys) {
      final value = map[key];
      if (value == null) continue;
      final text = value.toString().trim();
      if (text.isNotEmpty) return text;
    }
    return '';
  }

  List<String> _pickStringList(Map<String, dynamic> map, List<String> keys) {
    for (final key in keys) {
      final value = map[key];
      if (value == null) continue;

      if (value is List) {
        final items = value
            .map((item) => item.toString().trim())
            .where((item) => item.isNotEmpty)
            .toList(growable: false);
        if (items.isNotEmpty) return items;
      }

      if (value is String) {
        final items = value
            .split(',')
            .map((item) => item.trim())
            .where((item) => item.isNotEmpty)
            .toList(growable: false);
        if (items.isNotEmpty) return items;
      }
    }
    return const <String>[];
  }

  bool _hasNonEmptyValue(dynamic value) {
    if (value == null) return false;
    if (value is String) return value.trim().isNotEmpty;
    if (value is num) return true;
    if (value is bool) return value;
    if (value is List) return value.isNotEmpty;
    if (value is Map) return value.isNotEmpty;
    return value.toString().trim().isNotEmpty;
  }

  bool _hasProofEvidence(dynamic data, List<String> keyTokens) {
    if (data == null) return false;

    if (data is Map) {
      for (final entry in data.entries) {
        final key = entry.key.toString().toLowerCase();
        if (keyTokens.any((token) => key.contains(token)) &&
            _hasNonEmptyValue(entry.value)) {
          return true;
        }
        if (_hasProofEvidence(entry.value, keyTokens)) return true;
      }
    } else if (data is List) {
      for (final item in data) {
        if (_hasProofEvidence(item, keyTokens)) return true;
      }
    }

    return false;
  }

  bool _isVerificationApproved(dynamic verification) {
    final isVerified = verification?.data?.isVerified == true;
    if (isVerified) return true;

    final readyToAccept = verification?.data?.isReadyToAcceptBookings == true;
    if (readyToAccept) return true;

    const approvedStatuses = {'approved', 'verified', 'completed', 'active'};
    final status =
        (verification?.data?.overallStatus ?? '').toString().trim().toLowerCase();
    if (approvedStatuses.contains(status)) return true;

    final headerTitle =
        (verification?.data?.header?.title ?? '').toString().trim().toLowerCase();
    if (approvedStatuses.contains(headerTitle)) return true;

    final headerSubtitle = (verification?.data?.header?.subtitle ?? '')
        .toString()
        .trim()
        .toLowerCase();
    if (approvedStatuses.contains(headerSubtitle)) return true;

    final bannerType =
        (verification?.data?.banner?.type ?? '').toString().trim().toLowerCase();
    if (approvedStatuses.contains(bannerType)) return true;

    final bannerTitle =
        (verification?.data?.banner?.title ?? '').toString().trim().toLowerCase();
    if (approvedStatuses.contains(bannerTitle)) return true;

    return false;
  }

  Future<void> _navigatePartnerAfterLogin({
    required String token,
    required String fallbackName,
    required String fallbackPhone,
  }) async {
    var partnerName = fallbackName.trim();
    var partnerPhone = fallbackPhone.trim();

    bool isApproved = false;
    bool profileSubmitted = false;
    bool hasProfessionalDetails = false;
    bool hasEmergencyContact = false;
    bool hasDocumentProof = false;

    try {
      final overview = await AuthApi.getPartnerProfileOverview(token: token);
      partnerName = (overview.data?.profile?.name ?? '').trim();
      partnerPhone = (overview.data?.profile?.phone ?? '').trim();
    } catch (_) {
      if (partnerName.isEmpty) partnerName = 'Partner';
    }

    if (partnerPhone.isEmpty) partnerPhone = fallbackPhone.trim();

    try {
      final verification =
          await AuthApi.getPartnerVerificationStatus(token: token);
      isApproved = _isVerificationApproved(verification);
      profileSubmitted = verification.data?.profileSubmitted == true;
    } catch (_) {
      isApproved = false;
    }

    if (!isApproved) {
      try {
        final details = await AuthApi.getPartnerProfessionalDetails(
          token: token,
        );
        final data = (details['data'] is Map<String, dynamic>)
            ? details['data'] as Map<String, dynamic>
            : <String, dynamic>{};

        final experience = _pickString(data, <String>[
          'experience',
          'exp',
        ]);
        final workingArea = _pickString(data, <String>[
          'preferred_working_area',
          'working_area',
          'preferredWorkingArea',
          'workingArea',
        ]);
        final timeSlots = _pickStringList(data, <String>[
          'preferred_time_slots',
          'preferredTimeSlots',
          'time_slots',
          'timeSlots',
        ]);
        final availableDays = _pickStringList(data, <String>[
          'available_days',
          'availableDays',
          'working_days',
          'workingDays',
        ]);
        final emergencyContact = _pickString(data, <String>[
          'emergency_contact',
          'emergencyContact',
        ]);

        hasProfessionalDetails = experience.isNotEmpty ||
            workingArea.isNotEmpty ||
            timeSlots.isNotEmpty ||
            availableDays.isNotEmpty;
        hasEmergencyContact = emergencyContact.isNotEmpty;
        hasDocumentProof = _hasProofEvidence(data, <String>[
          'id_proof',
          'idproof',
          'other_proof',
          'otherproof',
          'document',
          'proof',
          'govt',
          'government',
          'aadhar',
          'aadhaar',
          'passport',
        ]);
      } catch (_) {
        hasProfessionalDetails = false;
      }
    }

    if (!mounted) return;

    if (!isApproved &&
        (!hasProfessionalDetails || !hasEmergencyContact || !hasDocumentProof)) {
      Navigator.of(context).pushAndRemoveUntil(
        MaterialPageRoute(
          builder: (context) => PartnerVerificationDetails(
            phone: partnerPhone.isNotEmpty ? partnerPhone : fallbackPhone,
            apiToken: token,
          ),
        ),
        (route) => false,
      );
      return;
    }

    if (!isApproved && !profileSubmitted) {
      Navigator.of(context).pushAndRemoveUntil(
        MaterialPageRoute(
          builder: (context) => PartnerVerificationDetails(
            phone: partnerPhone.isNotEmpty ? partnerPhone : fallbackPhone,
            apiToken: token,
          ),
        ),
        (route) => false,
      );
      return;
    }

    try {
      await AuthApi.getPartnerProfile(token: token);
    } catch (_) {}

    Navigator.of(context).pushAndRemoveUntil(
      MaterialPageRoute(
        builder: (context) => MaidHomeScreen(
          phone: partnerPhone.isNotEmpty ? partnerPhone : fallbackPhone,
          name: partnerName.isNotEmpty ? partnerName : 'Partner',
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
  }

  bool _isPartnerRoleValue(String value) {
    const allowed = {'partner', 'approved', 'verified', 'active'};
    return allowed.contains(value);
  }

  bool _isPartnerLoginSuccess({
    required bool success,
    required String status,
    required String token,
    required Map<String, dynamic> response,
  }) {
    if (!success) {
      return false;
    }

    if (_isPartnerRoleValue(status)) {
      return true;
    }

    final data = _responseDataMap(response);
    final nestedUser = data?['user'];

    final roleCandidates = <String>[
      _asTrimmedString(data?['role']).toLowerCase(),
      _asTrimmedString(data?['type']).toLowerCase(),
      _asTrimmedString(data?['user_type']).toLowerCase(),
      _asTrimmedString(data?['account_type']).toLowerCase(),
      _asTrimmedString(response['role']).toLowerCase(),
      _asTrimmedString(response['type']).toLowerCase(),
      _asTrimmedString(response['user_type']).toLowerCase(),
      _asTrimmedString(response['account_type']).toLowerCase(),
    ];

    if (nestedUser is Map<String, dynamic>) {
      roleCandidates.addAll([
        _asTrimmedString(nestedUser['role']).toLowerCase(),
        _asTrimmedString(nestedUser['type']).toLowerCase(),
        _asTrimmedString(nestedUser['user_type']).toLowerCase(),
        _asTrimmedString(nestedUser['account_type']).toLowerCase(),
      ]);
    } else if (nestedUser is Map) {
      final nestedMap = Map<String, dynamic>.from(nestedUser);
      roleCandidates.addAll([
        _asTrimmedString(nestedMap['role']).toLowerCase(),
        _asTrimmedString(nestedMap['type']).toLowerCase(),
        _asTrimmedString(nestedMap['user_type']).toLowerCase(),
        _asTrimmedString(nestedMap['account_type']).toLowerCase(),
      ]);
    }

    if (roleCandidates.any(_isPartnerRoleValue)) {
      return true;
    }

    // Some partner login responses may omit explicit status but still return token.
    return status.isEmpty && token.isNotEmpty;
  }

  @override
  void dispose() {
    _mobileController.dispose();
    _passwordController.dispose();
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

  Future<void> _onLoginTap() async {
    if (!_formKey.currentState!.validate()) {
      return;
    }

    FocusScope.of(context).unfocus();
    if (_isLoggingIn) {
      return;
    }

    setState(() {
      _isLoggingIn = true;
    });

    try {
      final response = widget.isPartner
          ? await AuthApi.partnerLoginWithPassword(
              phone: _mobileController.text.trim(),
              password: _passwordController.text,
            )
          : await AuthApi.loginWithPassword(
              phone: _mobileController.text.trim(),
              password: _passwordController.text,
            );

      if (!mounted) {
        return;
      }

      final success = response['success'] == true;
      final status = _extractStatus(response);
      final token = _extractToken(response);
      final message =
          (response['message'] ??
                  (success ? 'Login successful.' : 'Login failed.'))
              .toString();

      if (success) {
        if (token.isNotEmpty) {
          final role = widget.isPartner ? AuthRole.partner : AuthRole.user;
          await AuthStorage.setCurrentRole(role);
          await AuthStorage.saveToken(token, role: role);
        }
      }

      if (!mounted) {
        return;
      }

      final isPartnerLoginSuccess = widget.isPartner
          ? _isPartnerLoginSuccess(
              success: success,
              status: status,
              token: token,
              response: response,
            )
          : false;
      final isUserLoginSuccess =
          !widget.isPartner && success && status == 'user';

      if (isPartnerLoginSuccess) {
        await _navigatePartnerAfterLogin(
          token: token,
          fallbackName: _extractPartnerName(response),
          fallbackPhone: _extractPartnerPhone(response),
        );
        return;
      }

      if (isUserLoginSuccess) {
        Navigator.pushAndRemoveUntil(
          context,
          MaterialPageRoute(builder: (context) => const HomeScreen()),
          (route) => false,
        );
        return;
      }

      final fallbackMessage = success
          ? (widget.isPartner
                ? 'Login allowed only for partner accounts.'
                : 'Login allowed only for user accounts.')
          : message;

      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(fallbackMessage),
          backgroundColor: const Color(0xFFD93025),
        ),
      );
    } catch (_) {
      if (!mounted) {
        return;
      }

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Unable to login. Please try again.'),
          backgroundColor: Color(0xFFD93025),
        ),
      );
    } finally {
      if (mounted) {
        setState(() {
          _isLoggingIn = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final size = MediaQuery.of(context).size;
    final headerHeight = (size.height * 0.30).clamp(220.0, 280.0).toDouble();

    return Scaffold(
      backgroundColor: const Color(0xFFF4F4F5),
      body: LayoutBuilder(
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
                    height: headerHeight,
                    padding: const EdgeInsets.fromLTRB(24, 28, 24, 36),
                    alignment: Alignment.bottomLeft,
                    decoration: const BoxDecoration(
                      gradient: LinearGradient(
                        begin: Alignment.topCenter,
                        end: Alignment.bottomCenter,
                        colors: [Color(0xFFC6B4F7), Color(0xFFF65A97)],
                      ),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        Text(
                          'Welcome back!',
                          style: GoogleFonts.poppins(
                            color: Colors.white,
                            fontSize: 18,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        const SizedBox(height: 14),
                        Text(
                          'Log In\nYour Account',
                          style: GoogleFonts.poppins(
                            color: Colors.white,
                            fontSize: 32,
                            fontWeight: FontWeight.w700,
                            height: 1.08,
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
                            'Get Professional house help\nin minutes!',
                            textAlign: TextAlign.center,
                            style: GoogleFonts.poppins(
                              fontSize: 22,
                              fontWeight: FontWeight.w700,
                              color: const Color(0xFF6B42E3),
                              height: 1.15,
                            ),
                          ),
                          const SizedBox(height: 28),
                          TextFormField(
                            controller: _mobileController,
                            keyboardType: TextInputType.number,
                            textInputAction: TextInputAction.next,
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
                          const SizedBox(height: 16),
                          TextFormField(
                            controller: _passwordController,
                            obscureText: !_isPasswordVisible,
                            textInputAction: TextInputAction.done,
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
                                padding: EdgeInsets.zero,
                                constraints: const BoxConstraints(
                                  minWidth: 40,
                                  minHeight: 40,
                                ),
                                splashRadius: 20,
                                icon: Icon(
                                  _isPasswordVisible
                                      ? Icons.visibility_outlined
                                      : Icons.visibility_off_outlined,
                                  color: _isPasswordVisible
                                      ? const Color(0xFF6B42E3)
                                      : const Color(0xFFA3A3A3),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 8),
                          Align(
                            alignment: Alignment.centerRight,
                            child: GestureDetector(
                              onTap: () {
                                Navigator.push(
                                  context,
                                  MaterialPageRoute(
                                    builder: (context) =>
                                        ForgotPasswordEmailScreen(
                                          isPartner: widget.isPartner,
                                        ),
                                  ),
                                );
                              },
                              child: Text(
                                'Forgot Password?',
                                style: GoogleFonts.poppins(
                                  color: const Color(0xFF6B42E3),
                                  fontSize: 12,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 26),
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
                                onPressed: _isLoggingIn ? null : _onLoginTap,
                                style: ElevatedButton.styleFrom(
                                  shadowColor: Colors.transparent,
                                  backgroundColor: Colors.transparent,
                                  foregroundColor: Colors.white,
                                  shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(26),
                                  ),
                                ),
                                child: Text(
                                  _isLoggingIn ? 'Logging In...' : 'Login',
                                  style: const TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 18,
                                  ),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 16),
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
                                'Don’t have a account? ',
                                style: GoogleFonts.poppins(
                                  color: const Color(0xFF1F1F1F),
                                  fontSize: 16,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                              GestureDetector(
                                onTap: () {
                                  if (Navigator.of(context).canPop()) {
                                    Navigator.of(context).pop();
                                  }
                                },
                                child: Text(
                                  'Sign up',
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
    );
  }
}
