// ─── Request Models ────────────────────────────────────────────────────────────

bool _parseBool(dynamic value) {
  if (value is bool) return value;
  if (value is num) return value != 0;
  if (value is String) {
    final normalized = value.trim().toLowerCase();
    return normalized == 'true' || normalized == '1' || normalized == 'yes';
  }
  return false;
}

class SendOtpRequest {
  final String phone;

  const SendOtpRequest({required this.phone});

  Map<String, dynamic> toJson() => {
        'phone': phone,
      };
}

// ─── Response Models ───────────────────────────────────────────────────────────

/// Data payload inside the 200 success response for Send OTP.
class SendOtpData {
  final String phone;
  final int otpExpiresIn; // seconds
  final bool isNewUser;
  final bool needsName;

  const SendOtpData({
    required this.phone,
    required this.otpExpiresIn,
    this.isNewUser = false,
    this.needsName = false,
  });

  factory SendOtpData.fromJson(Map<String, dynamic> json) => SendOtpData(
        phone: (json['phone'] as String?) ?? '',
        otpExpiresIn: (json['expires_in'] as int?) ?? 600,
        isNewUser: _parseBool(json['is_new_user']),
        needsName: _parseBool(json['needs_name']),
      );
}

/// Top-level response for POST /auth/login (Send OTP).
///
/// Success 200:  { "success": true,  "message": "OTP sent successfully", "data": { ... } }
/// Error   422:  { "success": false, "message": "The phone field is required." }
class SendOtpResponse {
  final bool success;
  final String message;
  final SendOtpData? data;

  const SendOtpResponse({
    required this.success,
    required this.message,
    this.data,
  });

  factory SendOtpResponse.fromJson(Map<String, dynamic> json) => SendOtpResponse(
        success: (json['success'] as bool?) ?? false,
        message: (json['message'] as String?) ?? '',
        data: json['data'] != null
            ? SendOtpData.fromJson(json['data'] as Map<String, dynamic>)
            : null,
      );
}

// ─── Verify OTP ────────────────────────────────────────────────────────────

class VerifyOtpRequest {
  final String phone;
  final String phoneCode;
  final String otp;

  const VerifyOtpRequest({
    required this.phone,
    required this.phoneCode,
    required this.otp,
  });

  Map<String, dynamic> toJson() => {
        'phone': phone,
        'phone_code': phoneCode,
        'otp': otp,
      };
}

/// User data in verify OTP response
class UserData {
  final int id;
  final String? name;
  final String phone;
  final String? email;
  final String? photoUrl;
  final bool isProfileComplete;

  const UserData({
    required this.id,
    this.name,
    required this.phone,
    this.email,
    this.photoUrl,
    required this.isProfileComplete,
  });

  factory UserData.fromJson(Map<String, dynamic> json) => UserData(
        id: (json['id'] as int?) ?? 0,
        name: json['name'] as String?,
        phone: (json['phone'] as String?) ?? '',
        email: json['email'] as String?,
        photoUrl: json['photo_url'] as String?,
        isProfileComplete: (json['is_profile_complete'] as bool?) ?? false,
      );
}

/// Data payload inside the 200 success response for Verify OTP.
class VerifyOtpData {
  final String apiToken;
  final UserData user;
  final bool isNewUser;
  final bool needsName;
  final bool isNewPartner;
  // Partner onboarding fields
  final bool onboardingComplete;
  final String? onboardingStep; // "professional_details" | "id_proof" | "other_proof" | "submit_profile" | null

  const VerifyOtpData({
    required this.apiToken,
    required this.user,
    this.isNewUser = false,
    this.needsName = false,
    this.isNewPartner = false,
    this.onboardingComplete = false,
    this.onboardingStep,
  });

  factory VerifyOtpData.fromJson(Map<String, dynamic> json) => VerifyOtpData(
        apiToken: (json['token'] as String?) ??
            (json['api_token'] as String?) ??
            (json['bearer_token'] as String?) ??
            (json['access_token'] as String?) ??
            '',
        user: json['user'] != null
            ? UserData.fromJson(json['user'] as Map<String, dynamic>)
            : (json['partner'] != null
                ? UserData.fromJson(json['partner'] as Map<String, dynamic>)
                : UserData(id: 0, phone: '', isProfileComplete: false)),
        isNewUser: _parseBool(json['is_new_user']),
        needsName: _parseBool(json['needs_name']),
        isNewPartner: _parseBool(json['is_new_partner']),
        onboardingComplete: _parseBool(json['onboarding_complete']),
        onboardingStep: json['onboarding_step'] as String?,
      );
}

/// Top-level response for POST /api/auth/verify-otp (Verify OTP).
///
/// Success 200:  { "success": true,  "message": "Login successful", "data": { "api_token": "...", "user": {...} } }
/// Error   401:  { "success": false, "message": "Invalid or expired OTP." }
class VerifyOtpResponse {
  final bool success;
  final String message;
  final VerifyOtpData? data;

  const VerifyOtpResponse({
    required this.success,
    required this.message,
    this.data,
  });

  factory VerifyOtpResponse.fromJson(Map<String, dynamic> json) =>
      VerifyOtpResponse(
        success: (json['success'] as bool?) ?? false,
        message: (json['message'] as String?) ?? '',
      data: json['data'] != null
        ? VerifyOtpData.fromJson(json['data'] as Map<String, dynamic>)
        : (((json['token'] ??
                  json['api_token'] ??
                  json['bearer_token'] ??
                  json['access_token']) !=
              null ||
              json['is_new_partner'] == true ||
              json['needs_name'] == true ||
              json['is_new_user'] == true)
            ? VerifyOtpData.fromJson(json)
            : null),
      );
}
