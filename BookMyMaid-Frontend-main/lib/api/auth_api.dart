import 'dart:convert';
import 'dart:io';
import 'package:http/http.dart' as http;
import 'models/auth_models.dart';
import 'models/uploadphoto_model.dart' as upload_photo_model;
import 'models/list_addressmodels.dart';
import 'models/listallservices_models.dart';
import 'models/servicedetails_models.dart' hide Duration;
import 'models/servicedurations&Pricing_models.dart' as service_durations_model;
import 'models/Viewcart_models.dart';
import 'models/booking_models.dart';
import 'models/coupon_models.dart';
import 'models/cart_action_models.dart';
import 'models/profile_completion_model.dart';
import 'models/singleaddress_model.dart';
import 'models/listallcoupons_models.dart';
import 'models/listmember_models.dart' as members_model;
import 'models/getlistmemberaddresses_models.dart' as member_addresses_model;
import 'models/getsinglemember_models.dart' as single_member_model;
import 'models/getavailabletimeslots_models.dart';
import 'models/getavailabledates_models.dart';
import 'models/Partnergetprofile_models.dart' as partner_profile_model;
import 'models/getverificationstatus_models.dart'
    as partner_verification_status_model;
import 'models/gethelpsupport_models.dart' as help_support_model;
import 'models/getsupportchatmessages_models.dart' as support_chat_model;
import 'models/getMainDashboard_models.dart' as partner_dashboard_model;
import 'models/getrecentpayments_models.dart' as recent_payments_model;
import 'models/partner_earnings_models.dart' as partner_earnings_new_model;
import 'models/getjobrequests_models.dart' as job_requests_model;
import 'models/getnearbyjobs_models.dart';
import 'models/getmyjobs_models.dart' as my_jobs_model;
import 'models/getbookingdetails_models.dart';
import 'models/profileoverview_models.dart' as profile_overview_model;
import '../screens/getearningoverview_models.dart' as partner_earnings_model;
import '../screens/getupcomingjobs_models.dart' as upcoming_jobs_model;
import 'models/home_models.dart';
import 'api_constants.dart';
import 'auth_storage.dart';
import '../screens/Auth/AuthModel/set_name_model.dart';

class AuthApi {
  static const Map<String, String> _headers = {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
  };

  /// POST /api/auth/send-otp
  ///
  /// Sends a one-time password to [phone] with optional [name].
  /// [phoneCode] is kept for backward compatibility with existing callers.
  static Future<SendOtpResponse> sendOtp({required String phone}) async {
    // print(
    //   '[API] Calling sendOtp for phone: $phone (phoneCode ignored for this endpoint: $phoneCode)',
    // );

    final payload = <String, dynamic>{'phone': phone};

    final body = jsonEncode(payload);
    // final headers = Map<String, String>.from(_headers);
    final endpoints = <String>[
      ApiConstants.sendOtpWithName,
      ApiConstants.sendOtp,
      '${ApiConstants.baseUrl}/auth/send-otp',
      // '${ApiConstants.baseUrl}/auth/login',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = '${ApiConstants.baseUrl}/api/auth/send-otp';
      final response = await http
          .post(
            Uri.parse('${ApiConstants.baseUrl}/api/auth/send-otp'),
            body: {"phone": phone},
          )
          .timeout(const Duration(seconds: 30));

      print('[API] sendOtp endpoint: $endpoint');
      print('[API] sendOtp status: ${response.statusCode}');
      print('[API] sendOtp body: ${response.body}');

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          final json = jsonDecode(response.body) as Map<String, dynamic>;
          return SendOtpResponse.fromJson(json);
        } catch (_) {
          return SendOtpResponse(
            success: false,
            message: 'Invalid server response format (${response.statusCode}).',
          );
        }
      }

      if (response.statusCode != 404 || i == endpoints.length - 1) {
        return SendOtpResponse(
          success: false,
          message:
              'Login API failed (${response.statusCode}). Please try again.',
        );
      }
    }

    return const SendOtpResponse(
      success: false,
      message: 'Login API endpoint not found.',
    );
  }

  /// POST /api/auth/verify-otp
  ///
  /// Verifies the [otp] code sent to [phone].
  static Future<VerifyOtpResponse> verifyOtp({
    required String phone,
    String phoneCode = '+91',
    required String otp,
  }) async {
    print('[API] Calling verifyOtp for phone: $phone');

    final body = jsonEncode({
      'phone': phone,
      'phone_code': phoneCode,
      'otp': otp,
    });

    final response = await http
        .post(Uri.parse(ApiConstants.verifyOtp), headers: _headers, body: body)
        .timeout(const Duration(seconds: 30));

    print('[API] verifyOtp status: ${response.statusCode}');
    print('[API] verifyOtp body: ${response.body}');

    final json = jsonDecode(response.body) as Map<String, dynamic>;
    return VerifyOtpResponse.fromJson(json);
  }

  /// POST /partner/auth/verify-otp
  ///
  /// Verifies partner OTP using phone + otp and returns auth token.
  static Future<VerifyOtpResponse> verifyPartnerOtp({
    required String phone,
    required String otp,
  }) async {
    print('[API] Calling verifyPartnerOtp for phone: $phone');

    final body = jsonEncode({'phone': phone, 'otp': otp});

    final endpoints = <String>[
      ApiConstants.partnerVerifyOtp,
      '${ApiConstants.baseUrl}/api/partner/auth/verify-otp',
      '${ApiConstants.baseUrl}/partner/auth/verify-otp',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .post(Uri.parse(endpoint), headers: _headers, body: body)
          .timeout(const Duration(seconds: 30));

      print('[API] verifyPartnerOtp endpoint: $endpoint');
      print('[API] verifyPartnerOtp status: ${response.statusCode}');
      print('[API] verifyPartnerOtp body: ${response.body}');

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        final json = jsonDecode(response.body) as Map<String, dynamic>;
        return VerifyOtpResponse.fromJson(json);
      }

      if (response.statusCode != 404 || i == endpoints.length - 1) {
        return VerifyOtpResponse(
          success: false,
          message:
              'Partner verify OTP failed (${response.statusCode}). Please try again.',
        );
      }
    }

    return const VerifyOtpResponse(
      success: false,
      message: 'Partner verify OTP endpoint not found.',
    );
  }

  /// POST /api/auth/login (resend)
  ///
  /// Resends OTP to [phone].
  /// [phoneCode] defaults to '+91'.
  static Future<SendOtpResponse> resendOtp({
    required String phone,
    String phoneCode = '+91',
  }) async {
    print(
      '[API] Calling resendOtp for phone: $phone (phoneCode ignored for this endpoint: $phoneCode)',
    );

    final body = jsonEncode({'phone': phone});
    final resolvedToken = (await AuthStorage.getToken())?.trim() ?? '';
    final headers = Map<String, String>.from(_headers);
    if (resolvedToken.isNotEmpty) {
      headers['Authorization'] = 'Bearer $resolvedToken';
    }
    final endpoints = <String>[
      ApiConstants.resendOtp,
      '${ApiConstants.baseUrl}/auth/resend-otp',
      ApiConstants.sendOtpWithName,
      ApiConstants.sendOtp,
      '${ApiConstants.baseUrl}/auth/login',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .post(Uri.parse(endpoint), headers: headers, body: body)
          .timeout(const Duration(seconds: 30));

      print('[API] resendOtp endpoint: $endpoint');
      print('[API] resendOtp status: ${response.statusCode}');
      print('[API] resendOtp body: ${response.body}');

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          final json = jsonDecode(response.body) as Map<String, dynamic>;
          return SendOtpResponse.fromJson(json);
        } catch (_) {
          return SendOtpResponse(
            success: false,
            message: 'Invalid server response format (${response.statusCode}).',
          );
        }
      }

      if (response.statusCode != 404 || i == endpoints.length - 1) {
        return SendOtpResponse(
          success: false,
          message:
              'Resend OTP API failed (${response.statusCode}). Please try again.',
        );
      }
    }

    return const SendOtpResponse(
      success: false,
      message: 'Resend OTP API endpoint not found.',
    );
  }

  /// POST /partner/auth/resend-otp
  ///
  /// Resends partner OTP to [phone].
  /// [phoneCode] defaults to '+91'.
  static Future<SendOtpResponse> resendPartnerOtp({
    required String phone,
    String phoneCode = '+91',
  }) async {
    print(
      '[API] Calling resendPartnerOtp for phone: $phone (phoneCode ignored for this endpoint: $phoneCode)',
    );

    final body = jsonEncode({'phone': phone});
    final resolvedToken =
        (await AuthStorage.getToken(role: AuthRole.partner))?.trim() ?? '';
    final headers = Map<String, String>.from(_headers);
    if (resolvedToken.isNotEmpty) {
      headers['Authorization'] = 'Bearer $resolvedToken';
    }
    final endpoints = <String>[
      ApiConstants.partnerResendOtp,
      '${ApiConstants.baseUrl}/partner/auth/resend-otp',
      ApiConstants.partnerSendOtpWithName,
      ApiConstants.partnerSendOtp,
      '${ApiConstants.baseUrl}/partner/auth/login',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .post(Uri.parse(endpoint), headers: headers, body: body)
          .timeout(const Duration(seconds: 30));

      print('[API] resendPartnerOtp endpoint: $endpoint');
      print('[API] resendPartnerOtp status: ${response.statusCode}');
      print('[API] resendPartnerOtp body: ${response.body}');

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          final json = jsonDecode(response.body) as Map<String, dynamic>;
          return SendOtpResponse.fromJson(json);
        } catch (_) {
          return SendOtpResponse(
            success: false,
            message: 'Invalid server response format (${response.statusCode}).',
          );
        }
      }

      if (response.statusCode != 404 || i == endpoints.length - 1) {
        return SendOtpResponse(
          success: false,
          message:
              'Resend OTP API failed (${response.statusCode}). Please try again.',
        );
      }
    }

    return const SendOtpResponse(
      success: false,
      message: 'Partner resend OTP API endpoint not found.',
    );
  }

  /// POST /auth/signup
  ///
  /// Registers a new user account.
  static Future<Map<String, dynamic>> signup({
    required String name,
    required String email,
    required String phone,
    required String password,
    required String passwordConfirmation,
  }) async {
    print('[API] Calling signup for email: $email, phone: $phone');

    final body = jsonEncode({
      'name': name,
      'email': email,
      'phone': phone,
      'password': password,
      'password_confirmation': passwordConfirmation,
    });

    final endpoints = <String>[
      ApiConstants.userSignup,
      '${ApiConstants.baseUrl}/api/auth/signup',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] signup socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] signup client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] signup endpoint: $endpoint');
      print('[API] signup status: ${response.statusCode}');
      print('[API] signup body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          final decoded = jsonDecode(trimmed);
          if (decoded is Map<String, dynamic>) {
            if (decoded['success'] is bool) {
              return decoded;
            }

            return {
              ...decoded,
              'success':
                  response.statusCode >= 200 && response.statusCode < 300,
            };
          }

          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Signup successful.'
            : 'Signup failed (${response.statusCode}).',
      };
    }

    return {'success': false, 'message': 'Signup endpoint not found.'};
  }

  /// POST /api/partner/auth/signup
  ///
  /// Registers a new partner account.
  static Future<Map<String, dynamic>> partnerSignup({
    required String name,
    required String phone,
    required String email,
    required String password,
    required String passwordConfirmation,
  }) async {
    print('[API] Calling partnerSignup for email: $email, phone: $phone');

    final body = jsonEncode({
      'name': name,
      'phone': phone,
      'email': email,
      'password': password,
      'password_confirmation': passwordConfirmation,
    });

    final endpoints = <String>[
      ApiConstants.partnerSignup,
      '${ApiConstants.baseUrl}/partner/auth/signup',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] partnerSignup socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] partnerSignup client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] partnerSignup endpoint: $endpoint');
      print('[API] partnerSignup status: ${response.statusCode}');
      print('[API] partnerSignup body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          final decoded = jsonDecode(trimmed);
          if (decoded is Map<String, dynamic>) {
            if (decoded['success'] is bool) {
              return decoded;
            }

            return {
              ...decoded,
              'success':
                  response.statusCode >= 200 && response.statusCode < 300,
            };
          }

          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Partner signup successful.'
            : 'Partner signup failed (${response.statusCode}).',
      };
    }

    return {'success': false, 'message': 'Partner signup endpoint not found.'};
  }

  /// POST /api/auth/login
  ///
  /// Logs in user with phone and password.
  static Future<Map<String, dynamic>> loginWithPassword({
    required String phone,
    required String password,
  }) async {
    print('[API] Calling loginWithPassword for phone: $phone');

    final body = jsonEncode({'phone': phone, 'password': password});

    final endpoints = <String>[
      ApiConstants.userLogin,
      '${ApiConstants.baseUrl}/auth/login',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] loginWithPassword socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] loginWithPassword client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] loginWithPassword endpoint: $endpoint');
      print('[API] loginWithPassword status: ${response.statusCode}');
      print('[API] loginWithPassword body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Login successful.'
            : 'Login failed (${response.statusCode}).',
      };
    }

    return {'success': false, 'message': 'Login endpoint not found.'};
  }

  /// POST /api/partner/auth/login
  ///
  /// Logs in partner with phone and password.
  static Future<Map<String, dynamic>> partnerLoginWithPassword({
    required String phone,
    required String password,
  }) async {
    print('[API] Calling partnerLoginWithPassword for phone: $phone');

    final body = jsonEncode({'phone': phone, 'password': password});

    final endpoints = <String>[
      ApiConstants.partnerSendOtp,
      '${ApiConstants.baseUrl}/partner/auth/login',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] partnerLoginWithPassword socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] partnerLoginWithPassword client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] partnerLoginWithPassword endpoint: $endpoint');
      print('[API] partnerLoginWithPassword status: ${response.statusCode}');
      print('[API] partnerLoginWithPassword body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Partner login successful.'
            : 'Partner login failed (${response.statusCode}).',
      };
    }

    return {'success': false, 'message': 'Partner login endpoint not found.'};
  }

  /// POST /api/auth/forgot-password/send-otp
  ///
  /// Sends OTP to user's email for forgot-password flow.
  static Future<Map<String, dynamic>> sendForgotPasswordOtpEmail({
    required String email,
  }) async {
    print('[API] Calling sendForgotPasswordOtpEmail for email: $email');

    final body = jsonEncode({'email': email});

    final endpoints = <String>[
      ApiConstants.forgotPasswordSendOtp,
      '${ApiConstants.baseUrl}/auth/forgot-password/send-otp',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] sendForgotPasswordOtpEmail socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] sendForgotPasswordOtpEmail client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] sendForgotPasswordOtpEmail endpoint: $endpoint');
      print('[API] sendForgotPasswordOtpEmail status: ${response.statusCode}');
      print('[API] sendForgotPasswordOtpEmail body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'OTP sent successfully.'
            : 'Failed to send OTP (${response.statusCode}).',
      };
    }

    return {
      'success': false,
      'message': 'Forgot password send-otp endpoint not found.',
    };
  }

  /// POST /api/partner/auth/forgot-password/send-otp
  ///
  /// Sends OTP to partner email for forgot-password flow.
  static Future<Map<String, dynamic>> sendPartnerForgotPasswordOtpEmail({
    required String email,
  }) async {
    print('[API] Calling sendPartnerForgotPasswordOtpEmail for email: $email');

    final body = jsonEncode({'email': email});

    final endpoints = <String>[
      ApiConstants.partnerForgotPasswordSendOtp,
      '${ApiConstants.baseUrl}/partner/auth/forgot-password/send-otp',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print(
          '[API] sendPartnerForgotPasswordOtpEmail socket error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print(
          '[API] sendPartnerForgotPasswordOtpEmail client error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] sendPartnerForgotPasswordOtpEmail endpoint: $endpoint');
      print(
        '[API] sendPartnerForgotPasswordOtpEmail status: ${response.statusCode}',
      );
      print('[API] sendPartnerForgotPasswordOtpEmail body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'OTP sent to email successfully.'
            : 'Failed to send OTP (${response.statusCode}).',
      };
    }

    return {
      'success': false,
      'message': 'Partner forgot password send-otp endpoint not found.',
    };
  }

  /// POST /api/auth/forgot-password/verify-otp
  ///
  /// Verifies OTP for forgot-password flow using email + otp.
  static Future<Map<String, dynamic>> verifyForgotPasswordOtpEmail({
    required String email,
    required String otp,
  }) async {
    print('[API] Calling verifyForgotPasswordOtpEmail for email: $email');

    final body = jsonEncode({'email': email, 'otp': otp});

    final endpoints = <String>[
      ApiConstants.forgotPasswordVerifyOtp,
      '${ApiConstants.baseUrl}/auth/forgot-password/verify-otp',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print(
          '[API] verifyForgotPasswordOtpEmail socket error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print(
          '[API] verifyForgotPasswordOtpEmail client error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] verifyForgotPasswordOtpEmail endpoint: $endpoint');
      print(
        '[API] verifyForgotPasswordOtpEmail status: ${response.statusCode}',
      );
      print('[API] verifyForgotPasswordOtpEmail body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'OTP verified successfully.'
            : 'Failed to verify OTP (${response.statusCode}).',
      };
    }

    return {
      'success': false,
      'message': 'Forgot password verify-otp endpoint not found.',
    };
  }

  /// POST /api/partner/auth/forgot-password/verify-otp
  ///
  /// Verifies OTP for partner forgot-password flow using email + otp.
  static Future<Map<String, dynamic>> verifyPartnerForgotPasswordOtpEmail({
    required String email,
    required String otp,
  }) async {
    print(
      '[API] Calling verifyPartnerForgotPasswordOtpEmail for email: $email',
    );

    final body = jsonEncode({'email': email, 'otp': otp});

    final endpoints = <String>[
      ApiConstants.partnerForgotPasswordVerifyOtp,
      '${ApiConstants.baseUrl}/partner/auth/forgot-password/verify-otp',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print(
          '[API] verifyPartnerForgotPasswordOtpEmail socket error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print(
          '[API] verifyPartnerForgotPasswordOtpEmail client error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] verifyPartnerForgotPasswordOtpEmail endpoint: $endpoint');
      print(
        '[API] verifyPartnerForgotPasswordOtpEmail status: ${response.statusCode}',
      );
      print('[API] verifyPartnerForgotPasswordOtpEmail body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'OTP verified successfully.'
            : 'Failed to verify OTP (${response.statusCode}).',
      };
    }

    return {
      'success': false,
      'message': 'Partner forgot password verify-otp endpoint not found.',
    };
  }

  /// POST /api/auth/forgot-password/reset-password
  ///
  /// Resets user's password with email + otp + new password fields.
  static Future<Map<String, dynamic>> resetForgotPassword({
    required String email,
    required String otp,
    required String newPassword,
    required String newPasswordConfirmation,
  }) async {
    print('[API] Calling resetForgotPassword for email: $email');

    final body = jsonEncode({
      'email': email,
      'otp': otp,
      'new_password': newPassword,
      'new_password_confirmation': newPasswordConfirmation,
    });

    final endpoints = <String>[
      ApiConstants.forgotPasswordResetPassword,
      '${ApiConstants.baseUrl}/auth/forgot-password/reset-password',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] resetForgotPassword socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] resetForgotPassword client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] resetForgotPassword endpoint: $endpoint');
      print('[API] resetForgotPassword status: ${response.statusCode}');
      print('[API] resetForgotPassword body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Password changed successfully.'
            : 'Failed to reset password (${response.statusCode}).',
      };
    }

    return {
      'success': false,
      'message': 'Forgot password reset endpoint not found.',
    };
  }

  /// POST /api/partner/auth/forgot-password/reset-password
  ///
  /// Resets partner password with email + otp + new password fields.
  static Future<Map<String, dynamic>> resetPartnerForgotPassword({
    required String email,
    required String otp,
    required String newPassword,
    required String newPasswordConfirmation,
  }) async {
    print('[API] Calling resetPartnerForgotPassword for email: $email');

    final body = jsonEncode({
      'email': email,
      'otp': otp,
      'new_password': newPassword,
      'new_password_confirmation': newPasswordConfirmation,
    });

    final endpoints = <String>[
      ApiConstants.partnerForgotPasswordResetPassword,
      '${ApiConstants.baseUrl}/partner/auth/forgot-password/reset-password',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _headers, body: body)
            .timeout(const Duration(seconds: 30));

        if (response.statusCode == 405) {
          response = await http
              .put(Uri.parse(endpoint), headers: _headers, body: body)
              .timeout(const Duration(seconds: 30));
        }
      } on SocketException catch (e) {
        print('[API] resetPartnerForgotPassword socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {
          'success': false,
          'message': 'Network error. Please try again.',
        };
      } on http.ClientException catch (e) {
        print('[API] resetPartnerForgotPassword client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error. Please try again.'};
      }

      print('[API] resetPartnerForgotPassword endpoint: $endpoint');
      print('[API] resetPartnerForgotPassword status: ${response.statusCode}');
      print('[API] resetPartnerForgotPassword body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        try {
          return jsonDecode(trimmed) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Password changed successfully.'
            : 'Failed to reset password (${response.statusCode}).',
      };
    }

    return {
      'success': false,
      'message': 'Partner forgot password reset endpoint not found.',
    };
  }

  /// POST /api/partner/auth/login
  ///
  /// Sends a one-time password to partner [phone].
  static Future<SendOtpResponse> sendPartnerOtp({required String phone}) async {
    // print(
    //   '[API] Calling sendPartnerOtp for phone: $phone (phoneCode ignored for this endpoint: $phoneCode)',
    // );

    final payload = <String, dynamic>{'phone': phone};
    final body = jsonEncode(payload);
    final endpoints = <String>[
      ApiConstants.partnerSendOtpWithName,
      ApiConstants.partnerSendOtp,
      '${ApiConstants.baseUrl}/api/partner/auth/send-otp',
      //'${ApiConstants.baseUrl}/partner/auth/send-otp',
      '${ApiConstants.baseUrl}/partner/auth/login',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .post(
            Uri.parse('${ApiConstants.baseUrl}/api/partner/auth/send-otp'),
            body: {"phone": phone},
          )
          .timeout(const Duration(seconds: 30));

      print('[API] sendPartnerOtp endpoint: $endpoint');
      print('[API] sendPartnerOtp status: ${response.statusCode}');
      print('[API] sendPartnerOtp body: ${response.body}');

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          final json = jsonDecode(response.body) as Map<String, dynamic>;
          return SendOtpResponse.fromJson(json);
        } catch (_) {
          return SendOtpResponse(
            success: false,
            message: 'Invalid server response format (${response.statusCode}).',
          );
        }
      }

      if (response.statusCode != 404 || i == endpoints.length - 1) {
        return SendOtpResponse(
          success: false,
          message:
              'Partner login API failed (${response.statusCode}). Please try again.',
        );
      }
    }

    return const SendOtpResponse(
      success: false,
      message: 'Partner login API endpoint not found.',
    );
  }

  /// GET /api/user/profile
  ///
  /// Fetches the logged-in user's profile using [token] as Bearer token.
  static Future<Map<String, dynamic>> getProfile({
    required String token,
  }) async {
    print('[API] Calling getProfile');

    final response = await http
        .get(
          Uri.parse(ApiConstants.userProfile),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getProfile status: ${response.statusCode}');
    print('[API] getProfile body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /partner/profile
  ///
  /// Fetches the logged-in partner's profile using [token] as Bearer token.
  static Future<Map<String, dynamic>> getPartnerProfileRaw({
    required String token,
  }) async {
    print('[API] Calling getPartnerProfileRaw');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing token', 'data': null};
    }

    final endpoints = <String>[
      ApiConstants.partnerProfile,
      '${ApiConstants.baseUrl}/api/partner/profile',
    ];

    Map<String, dynamic>? lastParsed;

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerProfileRaw socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return lastParsed ?? {'success': false, 'message': 'Network error'};
      } on http.ClientException catch (e) {
        print('[API] getPartnerProfileRaw client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return lastParsed ?? {'success': false, 'message': 'Client error'};
      }

      print('[API] getPartnerProfileRaw endpoint: $endpoint');
      print('[API] getPartnerProfileRaw status: ${response.statusCode}');
      print('[API] getPartnerProfileRaw body: ${response.body}');

      final statusOk = response.statusCode >= 200 && response.statusCode < 300;

      if (response.body.trim().isEmpty) {
        lastParsed = {
          'success': statusOk,
          'message': statusOk
              ? 'Partner profile fetched.'
              : 'Partner profile API failed (${response.statusCode}).',
          'data': null,
        };

        if (statusOk) return lastParsed;

        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }

        return lastParsed;
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          final decoded = jsonDecode(response.body);
          if (decoded is Map<String, dynamic>) {
            decoded.putIfAbsent('success', () => statusOk);
            lastParsed = decoded;

            if (decoded['success'] == true || statusOk) {
              return decoded;
            }
          }
        } catch (_) {
          lastParsed = {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      if (lastParsed != null) {
        return lastParsed;
      }

      return {
        'success': false,
        'message':
            'Partner profile API failed (${response.statusCode}). Please try again.',
      };
    }

    return lastParsed ??
        {
          'success': false,
          'message': 'Partner profile API endpoint not found.',
        };
  }

  static Future<partner_profile_model.GetProfile> getPartnerProfile({
    required String token,
  }) async {
    print('[API] Calling getPartnerProfile');

    final raw = await getPartnerProfileRaw(token: token);

    try {
      return partner_profile_model.GetProfile.fromJson(raw);
    } catch (_) {
      return partner_profile_model.GetProfile(success: raw['success'] == true);
    }
  }

  /// GET /partner/profile/overview
  ///
  /// Fetches partner profile overview using [token] as Bearer token.
  static Future<profile_overview_model.ProfileOverview>
  getPartnerProfileOverview({required String token}) async {
    print('[API] Calling getPartnerProfileOverview');

    if (token.trim().isEmpty) {
      return profile_overview_model.ProfileOverview(success: false);
    }

    final endpoints = <String>[
      ApiConstants.partnerProfileOverview,
      '${ApiConstants.baseUrl}/api/partner/profile/overview',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerProfileOverview socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return profile_overview_model.ProfileOverview(success: false);
      } on http.ClientException catch (e) {
        print('[API] getPartnerProfileOverview client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return profile_overview_model.ProfileOverview(success: false);
      }

      print('[API] getPartnerProfileOverview endpoint: $endpoint');
      print('[API] getPartnerProfileOverview status: ${response.statusCode}');
      print('[API] getPartnerProfileOverview body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return profile_overview_model.ProfileOverview(success: false);
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return profile_overview_model.profileOverviewFromJson(response.body);
        } catch (_) {
          return profile_overview_model.ProfileOverview(success: false);
        }
      }

      if (response.statusCode != 404 || i == endpoints.length - 1) {
        return profile_overview_model.ProfileOverview(success: false);
      }
    }

    return profile_overview_model.ProfileOverview(success: false);
  }

  /// GET /partner/dashboard
  ///
  /// Fetches the partner main dashboard data using [token] as Bearer token.
  static Future<partner_dashboard_model.GetMainDashboard> getPartnerDashboard({
    required String token,
  }) async {
    print('[API] Calling getPartnerDashboard');

    if (token.trim().isEmpty) {
      return partner_dashboard_model.GetMainDashboard(success: false);
    }

    final endpoints = <String>[
      ApiConstants.partnerDashboard,
      '${ApiConstants.baseUrl}/api/partner/dashboard',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerDashboard socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return partner_dashboard_model.GetMainDashboard(success: false);
      } on http.ClientException catch (e) {
        print('[API] getPartnerDashboard client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return partner_dashboard_model.GetMainDashboard(success: false);
      }

      print('[API] getPartnerDashboard endpoint: $endpoint');
      print('[API] getPartnerDashboard status: ${response.statusCode}');
      print('[API] getPartnerDashboard body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return partner_dashboard_model.GetMainDashboard(success: false);
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return partner_dashboard_model.getMainDashboardFromJson(
            response.body,
          );
        } catch (_) {
          return partner_dashboard_model.GetMainDashboard(success: false);
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return partner_dashboard_model.GetMainDashboard(success: false);
    }

    return partner_dashboard_model.GetMainDashboard(success: false);
  }

  /// GET /partner/earnings
  ///
  /// Fetches the partner earnings overview using [token] as Bearer token.
  static Future<partner_earnings_model.GetEarningsOverviewMyEarningsTab>
  getPartnerEarningsOverview({required String token}) async {
    print('[API] Calling getPartnerEarningsOverview');

    if (token.trim().isEmpty) {
      return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
        success: false,
      );
    }

    final endpoints = <String>[
      ApiConstants.partnerEarnings,
      '${ApiConstants.baseUrl}/api/partner/earnings',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerEarningsOverview socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
          success: false,
        );
      } on http.ClientException catch (e) {
        print('[API] getPartnerEarningsOverview client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
          success: false,
        );
      }

      print('[API] getPartnerEarningsOverview endpoint: $endpoint');
      print('[API] getPartnerEarningsOverview status: ${response.statusCode}');
      print('[API] getPartnerEarningsOverview body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
          success: false,
        );
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return partner_earnings_model
              .getEarningsOverviewMyEarningsTabFromJson(response.body);
        } catch (_) {
          return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
            success: false,
          );
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
        success: false,
      );
    }

    return partner_earnings_model.GetEarningsOverviewMyEarningsTab(
      success: false,
    );
  }

  /// GET /api/partner/earnings
  ///
  /// Unified earnings endpoint â€” returns summary, weekly overview and recent payments.
  static Future<partner_earnings_new_model.PartnerEarningsResponse>
  getPartnerEarnings({required String token}) async {
    if (token.trim().isEmpty) {
      return partner_earnings_new_model.PartnerEarningsResponse(success: false);
    }

    final url = ApiConstants
        .partnerEarnings; // http://apipronto.lioraparis.me/api/partner/earnings
    http.Response response;
    try {
      response = await http
          .get(Uri.parse(url), headers: _authHeaders(token))
          .timeout(const Duration(seconds: 30));
    } on SocketException {
      return partner_earnings_new_model.PartnerEarningsResponse(success: false);
    } on http.ClientException {
      return partner_earnings_new_model.PartnerEarningsResponse(success: false);
    }

    if (response.body.trim().isEmpty) {
      return partner_earnings_new_model.PartnerEarningsResponse(success: false);
    }

    try {
      final decoded = jsonDecode(response.body) as Map<String, dynamic>;
      return partner_earnings_new_model.PartnerEarningsResponse.fromJson(
        decoded,
      );
    } catch (_) {
      return partner_earnings_new_model.PartnerEarningsResponse(success: false);
    }
  }

  /// GET /partner/earnings/recent-payments
  ///
  /// Fetches recent partner payment entries using [token] as Bearer token.
  static Future<recent_payments_model.GetRecentPayments>
  getPartnerRecentPayments({required String token}) async {
    print('[API] Calling getPartnerRecentPayments');

    if (token.trim().isEmpty) {
      return recent_payments_model.GetRecentPayments(success: false, data: []);
    }

    final endpoints = <String>[
      ApiConstants.partnerRecentPayments,
      '${ApiConstants.baseUrl}/api/partner/earnings/recent-payments',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerRecentPayments socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return recent_payments_model.GetRecentPayments(
          success: false,
          data: [],
        );
      } on http.ClientException catch (e) {
        print('[API] getPartnerRecentPayments client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return recent_payments_model.GetRecentPayments(
          success: false,
          data: [],
        );
      }

      print('[API] getPartnerRecentPayments endpoint: $endpoint');
      print('[API] getPartnerRecentPayments status: ${response.statusCode}');
      print('[API] getPartnerRecentPayments body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return recent_payments_model.GetRecentPayments(
          success: false,
          data: [],
        );
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return recent_payments_model.getRecentPaymentsFromJson(response.body);
        } catch (_) {
          return recent_payments_model.GetRecentPayments(
            success: false,
            data: [],
          );
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return recent_payments_model.GetRecentPayments(success: false, data: []);
    }

    return recent_payments_model.GetRecentPayments(success: false, data: []);
  }

  /// GET /partner/job-requests
  ///
  /// Fetches partner job request cards using [token] as Bearer token.
  static Future<job_requests_model.GetJobRequests> getPartnerJobRequests({
    required String token,
  }) async {
    print('[API] Calling getPartnerJobRequests');

    if (token.trim().isEmpty) {
      return job_requests_model.GetJobRequests(success: false, data: []);
    }

    final endpoints = <String>[
      ApiConstants.partnerJobRequests,
      '${ApiConstants.baseUrl}/api/partner/job-requests',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerJobRequests socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return job_requests_model.GetJobRequests(success: false, data: []);
      } on http.ClientException catch (e) {
        print('[API] getPartnerJobRequests client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return job_requests_model.GetJobRequests(success: false, data: []);
      }

      print('[API] getPartnerJobRequests endpoint: $endpoint');
      print('[API] getPartnerJobRequests status: ${response.statusCode}');
      print('[API] getPartnerJobRequests body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return job_requests_model.GetJobRequests(success: false, data: []);
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return job_requests_model.getJobRequestsFromJson(response.body);
        } catch (_) {
          return job_requests_model.GetJobRequests(success: false, data: []);
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return job_requests_model.GetJobRequests(success: false, data: []);
    }

    return job_requests_model.GetJobRequests(success: false, data: []);
  }

  /// GET /partner/upcoming-jobs
  ///
  /// Fetches partner upcoming jobs using [token] as Bearer token.
  static Future<upcoming_jobs_model.GetUpcomingJobs> getPartnerUpcomingJobs({
    required String token,
  }) async {
    print('[API] Calling getPartnerUpcomingJobs');

    if (token.trim().isEmpty) {
      return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
    }

    final endpoints = <String>[ApiConstants.partnerUpcomingJobs];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerUpcomingJobs socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
      } on http.ClientException catch (e) {
        print('[API] getPartnerUpcomingJobs client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
      }

      print('[API] getPartnerUpcomingJobs endpoint: $endpoint');
      print('[API] getPartnerUpcomingJobs status: ${response.statusCode}');
      print('[API] getPartnerUpcomingJobs body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return upcoming_jobs_model.getUpcomingJobsFromJson(response.body);
        } catch (_) {
          return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
    }

    return upcoming_jobs_model.GetUpcomingJobs(success: false, data: []);
  }

  /// GET /api/partner/bookings/nearby
  ///
  /// Fetches nearby partner bookings using [token] as Bearer token.
  static Future<GetNearbyJobs> getPartnerNearbyJobs({
    required String token,
  }) async {
    print('[API] Calling getPartnerNearbyJobs');

    if (token.trim().isEmpty) {
      return GetNearbyJobs(success: false, count: 0, data: []);
    }

    final endpoints = <String>[ApiConstants.partnerNearbyBookings];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerNearbyJobs socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return GetNearbyJobs(success: false, count: 0, data: []);
      } on http.ClientException catch (e) {
        print('[API] getPartnerNearbyJobs client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return GetNearbyJobs(success: false, count: 0, data: []);
      }

      print('[API] getPartnerNearbyJobs endpoint: $endpoint');
      print('[API] getPartnerNearbyJobs status: ${response.statusCode}');
      print('[API] getPartnerNearbyJobs body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return GetNearbyJobs(success: false, count: 0, data: []);
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return getNearbyJobsFromJson(response.body);
        } catch (_) {
          return GetNearbyJobs(success: false, count: 0, data: []);
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return GetNearbyJobs(success: false, count: 0, data: []);
    }

    return GetNearbyJobs(success: false, count: 0, data: []);
  }

  /// GET /partner/bookings/my-jobs?tab=upcoming
  ///
  /// Fetches partner jobs by [tab] using [token] as Bearer token.
  static Future<my_jobs_model.GetMyJobs> getPartnerMyJobs({
    required String token,
    required String tab,
  }) async {
    print('[API] Calling getPartnerMyJobs tab: $tab');

    if (token.trim().isEmpty) {
      return my_jobs_model.GetMyJobs(success: false, count: 0, data: []);
    }

    final encodedTab = Uri.encodeComponent(tab);
    final endpoints = <String>[
      ApiConstants.partnerMyJobs(tab: encodedTab),
      '${ApiConstants.baseUrl}/partner/bookings/my-jobs?tab=$encodedTab',
      '${ApiConstants.baseUrl}/partner/bookings/my-jobs?status=$encodedTab',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerMyJobs socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return my_jobs_model.GetMyJobs(success: false, count: 0, data: []);
      } on http.ClientException catch (e) {
        print('[API] getPartnerMyJobs client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return my_jobs_model.GetMyJobs(success: false, count: 0, data: []);
      }

      print('[API] getPartnerMyJobs endpoint: $endpoint');
      print('[API] getPartnerMyJobs status: ${response.statusCode}');
      print('[API] getPartnerMyJobs body: ${response.body}');

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      if (response.body.trim().isEmpty) {
        return my_jobs_model.GetMyJobs(
          success: response.statusCode >= 200 && response.statusCode < 300,
          count: 0,
          data: [],
        );
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return my_jobs_model.getMyJobsFromJson(response.body);
        } catch (_) {
          return my_jobs_model.GetMyJobs(success: false, count: 0, data: []);
        }
      }

      return my_jobs_model.GetMyJobs(success: false, count: 0, data: []);
    }

    return my_jobs_model.GetMyJobs(success: false, count: 0, data: []);
  }

  /// GET /partner/bookings/my-jobs?tab=ongoing
  ///
  /// Fetches partner ongoing jobs using [token] as Bearer token.
  static Future<my_jobs_model.GetMyJobs> getPartnerOngoingJobs({
    required String token,
  }) {
    return getPartnerMyJobs(token: token, tab: 'ongoing');
  }

  /// GET /partner/bookings/my-jobs?tab=completed
  ///
  /// Fetches partner completed jobs using [token] as Bearer token.
  static Future<my_jobs_model.GetMyJobs> getPartnerCompletedJobs({
    required String token,
  }) {
    return getPartnerMyJobs(token: token, tab: 'completed');
  }

  /// GET /partner/bookings/{id}
  ///
  /// Fetches partner booking details using [token] as Bearer token.
  static Future<GetBookingDetails> getPartnerBookingDetails({
    required String token,
    required int bookingId,
  }) async {
    print('[API] Calling getPartnerBookingDetails for id: $bookingId');

    if (token.trim().isEmpty) {
      return GetBookingDetails(success: false);
    }

    final endpoints = <String>[
      ApiConstants.partnerBookingDetails(bookingId),
      '${ApiConstants.baseUrl}/api/partner/bookings/$bookingId',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerBookingDetails socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return GetBookingDetails(success: false);
      } on http.ClientException catch (e) {
        print('[API] getPartnerBookingDetails client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return GetBookingDetails(success: false);
      }

      print('[API] getPartnerBookingDetails endpoint: $endpoint');
      print('[API] getPartnerBookingDetails status: ${response.statusCode}');
      print('[API] getPartnerBookingDetails body: ${response.body}');

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      if (response.body.trim().isEmpty) {
        return GetBookingDetails(
          success: response.statusCode >= 200 && response.statusCode < 300,
        );
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return getBookingDetailsFromJson(response.body);
        } catch (_) {
          return GetBookingDetails(success: false);
        }
      }

      return GetBookingDetails(success: false);
    }

    return GetBookingDetails(success: false);
  }

  /// POST /partner/bookings/{id}/accept
  ///
  /// Accepts a partner booking using [token] as Bearer token.
  static Future<Map<String, dynamic>> acceptPartnerBooking({
    required String token,
    required int bookingId,
  }) async {
    print('[API] Calling acceptPartnerBooking for id: $bookingId');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing partner token.'};
    }

    final endpoints = <String>[
      ApiConstants.partnerBookingAccept(bookingId),
      '${ApiConstants.baseUrl}/api/partner/bookings/$bookingId/accept',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] acceptPartnerBooking socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error.'};
      } on http.ClientException catch (e) {
        print('[API] acceptPartnerBooking client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error.'};
      }

      print('[API] acceptPartnerBooking endpoint: $endpoint');
      print('[API] acceptPartnerBooking status: ${response.statusCode}');
      print('[API] acceptPartnerBooking body: ${response.body}');

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      if (response.body.trim().isEmpty) {
        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
        };
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {'success': false, 'message': 'Invalid server response.'};
        }
      }

      return {'success': false, 'message': 'Unexpected server response.'};
    }

    return {'success': false, 'message': 'Failed to accept booking.'};
  }

  /// POST /partner/bookings/{id}/reject
  ///
  /// Rejects a partner booking using [token] as Bearer token.
  static Future<Map<String, dynamic>> rejectPartnerBooking({
    required String token,
    required int bookingId,
    required String reason,
  }) async {
    print('[API] Calling rejectPartnerBooking for id: $bookingId');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing partner token.'};
    }

    final trimmedReason = reason.trim();
    if (trimmedReason.isEmpty) {
      return {'success': false, 'message': 'Rejection reason is required.'};
    }

    final endpoints = <String>[
      ApiConstants.partnerBookingReject(bookingId),
      '${ApiConstants.baseUrl}/api/partner/bookings/$bookingId/reject',
    ];

    final methods = <String>['POST'];
    final body = jsonEncode({'reason': trimmedReason});

    Map<String, dynamic>? lastJsonError;

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      for (int j = 0; j < methods.length; j++) {
        final method = methods[j];
        http.Response? response;

        try {
          final request = http.Request(method, Uri.parse(endpoint));
          request.headers.addAll({..._authHeaders(token)});
          request.body = body;
          final streamed = await request.send().timeout(
            const Duration(seconds: 30),
          );
          response = await http.Response.fromStream(streamed);
        } on SocketException catch (e) {
          print(
            '[API] rejectPartnerBooking socket error on $method $endpoint: $e',
          );
          if (i < endpoints.length - 1 || j < methods.length - 1) continue;
          return {'success': false, 'message': 'Network error.'};
        } on http.ClientException catch (e) {
          print(
            '[API] rejectPartnerBooking client error on $method $endpoint: $e',
          );
          if (i < endpoints.length - 1 || j < methods.length - 1) continue;
          return {'success': false, 'message': 'Network error.'};
        }

        print('[API] rejectPartnerBooking endpoint: $endpoint');
        print('[API] rejectPartnerBooking method: $method');
        print('[API] rejectPartnerBooking status: ${response.statusCode}');
        print('[API] rejectPartnerBooking body: ${response.body}');

        if (response.body.trim().isEmpty) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
          };
        }

        if (response.body.trimLeft().startsWith('{')) {
          try {
            final decoded = jsonDecode(response.body) as Map<String, dynamic>;
            final isSuccess =
                decoded['success'] == true ||
                decoded['status'] == 'success' ||
                decoded['status'] == 'rejected' ||
                response.statusCode == 200 ||
                response.statusCode == 201;

            if (isSuccess) return decoded;
            lastJsonError = decoded;
          } catch (_) {
            lastJsonError = {
              'success': false,
              'message': 'Invalid server response.',
            };
          }
        }

        if (response.statusCode == 404 || response.statusCode == 405) {
          continue;
        }

        if (lastJsonError != null) return lastJsonError;
        return {'success': false, 'message': 'Unexpected server response.'};
      }
    }

    return lastJsonError ??
        {
          'success': false,
          'message': 'Reject endpoint not found. Please verify backend route.',
        };
  }

  /// GET /partner/verification-status
  ///
  /// Fetches the logged-in partner verification status using [token] as Bearer token.
  static Future<partner_verification_status_model.GetVerificationStatus>
  getPartnerVerificationStatus({required String token}) async {
    print('[API] Calling getPartnerVerificationStatus');

    if (token.trim().isEmpty) {
      return partner_verification_status_model.GetVerificationStatus(
        success: false,
      );
    }

    final endpoints = <String>[
      // IP-hosted endpoints (Host header still set for virtual host routing).
      ApiConstants.partnerVerificationStatus,
      '${ApiConstants.baseUrl}/api/partner/verification-status',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print(
          '[API] getPartnerVerificationStatus socket error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return partner_verification_status_model.GetVerificationStatus(
          success: false,
        );
      } on http.ClientException catch (e) {
        print(
          '[API] getPartnerVerificationStatus client error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return partner_verification_status_model.GetVerificationStatus(
          success: false,
        );
      }

      print('[API] getPartnerVerificationStatus endpoint: $endpoint');
      print(
        '[API] getPartnerVerificationStatus status: ${response.statusCode}',
      );
      print('[API] getPartnerVerificationStatus body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return partner_verification_status_model.GetVerificationStatus(
          success: false,
        );
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return partner_verification_status_model
              .getVerificationStatusFromJson(response.body);
        } catch (_) {
          return partner_verification_status_model.GetVerificationStatus(
            success: false,
          );
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return partner_verification_status_model.GetVerificationStatus(
        success: false,
      );
    }

    return partner_verification_status_model.GetVerificationStatus(
      success: false,
    );
  }

  /// GET /partner/help-support
  ///
  /// Fetches partner help & support data using [token] as Bearer token.
  static Future<help_support_model.GetHelpSupport> getPartnerHelpSupport({
    required String token,
  }) async {
    print('[API] Calling getPartnerHelpSupport');

    if (token.trim().isEmpty) {
      return help_support_model.GetHelpSupport(success: false);
    }

    final endpoints = <String>[
      ApiConstants.partnerHelpSupport,
      '${ApiConstants.baseUrl}/api/partner/help-support',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] getPartnerHelpSupport socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return help_support_model.GetHelpSupport(success: false);
      } on http.ClientException catch (e) {
        print('[API] getPartnerHelpSupport client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return help_support_model.GetHelpSupport(success: false);
      }

      print('[API] getPartnerHelpSupport endpoint: $endpoint');
      print('[API] getPartnerHelpSupport status: ${response.statusCode}');
      print('[API] getPartnerHelpSupport body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return help_support_model.GetHelpSupport(success: false);
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return help_support_model.getHelpSupportFromJson(response.body);
        } catch (_) {
          return help_support_model.GetHelpSupport(success: false);
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return help_support_model.GetHelpSupport(success: false);
    }

    return help_support_model.GetHelpSupport(success: false);
  }

  /// GET /partner/support/chat
  ///
  /// Fetches partner support chat messages using [token] as Bearer token.
  static Future<support_chat_model.GetSupportChatMessages>
  getPartnerSupportChatMessages({required String token}) async {
    print('[API] Calling getPartnerSupportChatMessages');

    if (token.trim().isEmpty) {
      return support_chat_model.GetSupportChatMessages(success: false);
    }

    final endpoints = <String>[
      ApiConstants.partnerSupportChat,
      '${ApiConstants.baseUrl}/api/partner/support/chat',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .get(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print(
          '[API] getPartnerSupportChatMessages socket error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return support_chat_model.GetSupportChatMessages(success: false);
      } on http.ClientException catch (e) {
        print(
          '[API] getPartnerSupportChatMessages client error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return support_chat_model.GetSupportChatMessages(success: false);
      }

      print('[API] getPartnerSupportChatMessages endpoint: $endpoint');
      print(
        '[API] getPartnerSupportChatMessages status: ${response.statusCode}',
      );
      print('[API] getPartnerSupportChatMessages body: ${response.body}');

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return support_chat_model.GetSupportChatMessages(success: false);
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return support_chat_model.getSupportChatMessagesFromJson(
            response.body,
          );
        } catch (_) {
          return support_chat_model.GetSupportChatMessages(success: false);
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return support_chat_model.GetSupportChatMessages(success: false);
    }

    return support_chat_model.GetSupportChatMessages(success: false);
  }

  /// POST /partner/support/chat
  ///
  /// Sends a chat [message] to support using [token] as Bearer token.
  static Future<Map<String, dynamic>> sendPartnerSupportChatMessage({
    required String token,
    required String message,
  }) async {
    print('[API] Calling sendPartnerSupportChatMessage');

    final trimmedMessage = message.trim();
    if (token.trim().isEmpty || trimmedMessage.isEmpty) {
      return {'success': false, 'message': 'Missing token or message'};
    }

    final endpoints = <String>[
      ApiConstants.partnerSupportChat,
      '${ApiConstants.baseUrl}/api/partner/support/chat',
    ];

    final body = jsonEncode({'message': trimmedMessage});

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .post(Uri.parse(endpoint), headers: _authHeaders(token), body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print(
          '[API] sendPartnerSupportChatMessage socket error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {'success': false};
      } on http.ClientException catch (e) {
        print(
          '[API] sendPartnerSupportChatMessage client error on $endpoint: $e',
        );
        if (i < endpoints.length - 1) continue;
        return {'success': false};
      }

      print('[API] sendPartnerSupportChatMessage endpoint: $endpoint');
      print(
        '[API] sendPartnerSupportChatMessage status: ${response.statusCode}',
      );
      print('[API] sendPartnerSupportChatMessage body: ${response.body}');

      final statusOk = response.statusCode >= 200 && response.statusCode < 300;

      if (response.body.trim().isEmpty) {
        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }
        return {'success': statusOk};
      }

      try {
        final decoded = jsonDecode(response.body);
        if (decoded is Map<String, dynamic>) {
          return decoded;
        }
      } catch (_) {
        // Fall through to generic response
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {'success': statusOk};
    }

    return {'success': false};
  }

  /// POST /api/chats/create-or-get
  ///
  /// Creates or fetches a chat and returns the payload with chat id.
  static Future<Map<String, dynamic>> createOrGetChat({
    required String token,
    required Map<String, dynamic> payload,
    bool isPartner = false,
  }) async {
    print('[API] Calling createOrGetChat');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing token'};
    }

    final body = jsonEncode(payload);
    final endpoints = isPartner
        ? <String>[
            '${ApiConstants.baseUrl}/api/partner/chats/create-or-get',
            '${ApiConstants.baseUrl}/partner/chats/create-or-get',
            ApiConstants.createOrGetChat,
          ]
        : <String>[
            ApiConstants.createOrGetChat,
            '${ApiConstants.baseUrl}/api/partner/chats/create-or-get',
            '${ApiConstants.baseUrl}/partner/chats/create-or-get',
          ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      try {
        final response = await http
            .post(Uri.parse(endpoint), headers: _authHeaders(token), body: body)
            .timeout(const Duration(seconds: 30));

        print('[API] createOrGetChat endpoint: $endpoint');
        print('[API] createOrGetChat status: ${response.statusCode}');
        print('[API] createOrGetChat body: ${response.body}');

        if (response.statusCode == 401 || response.statusCode == 403) {
          if (i < endpoints.length - 1) continue;
        }

        if (response.body.trim().isEmpty) {
          if (response.statusCode == 404 && i < endpoints.length - 1) {
            continue;
          }
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
            'message': response.statusCode == 401 || response.statusCode == 403
                ? 'Unauthorized - invalid token'
                : null,
          }..removeWhere((key, value) => value == null);
        }

        final decoded = jsonDecode(response.body);
        if (decoded is Map<String, dynamic>) {
          // Laravel returns HTTP 200 with a "route not found" body for unknown routes
          if (_isRouteNotFound(decoded) && i < endpoints.length - 1) continue;
          return decoded;
        }

        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }

        return {'success': false, 'message': 'Invalid response format'};
      } catch (e) {
        print('[API] createOrGetChat error: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error'};
      }
    }

    return {
      'success': false,
      'message': 'Chat service is not available yet. Please try again later.',
    };
  }

  /// GET /api/chats/{chatId}/messages
  ///
  /// Fetches chat messages using [token] as Bearer token.
  static Future<Map<String, dynamic>> getChatMessages({
    required String token,
    required int chatId,
    required bool isPartner,
    int page = 1,
    int limit = 50,
  }) async {
    print('[API] Calling getChatMessages');

    if (token.trim().isEmpty || chatId <= 0) {
      return {'success': false, 'message': 'Missing chatId or token'};
    }

    final endpoints = isPartner
        ? <String>[
            ApiConstants.partnerChatMessages(chatId),
            ApiConstants.chatMessages(chatId),
          ]
        : <String>[
            ApiConstants.chatMessages(chatId),
            ApiConstants.partnerChatMessages(chatId),
          ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final uri = Uri.parse(endpoint).replace(
        queryParameters: {'page': page.toString(), 'limit': limit.toString()},
      );

      try {
        final response = await http
            .get(uri, headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));

        print('[API] getChatMessages endpoint: $endpoint');
        print('[API] getChatMessages status: ${response.statusCode}');
        print('[API] getChatMessages body: ${response.body}');

        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }

        if (response.body.trim().isEmpty) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
          };
        }

        final decoded = jsonDecode(response.body);
        if (decoded is Map<String, dynamic>) {
          if (_isRouteNotFound(decoded) && i < endpoints.length - 1) continue;
          return decoded;
        }

        return {'success': false, 'message': 'Invalid response format'};
      } catch (e) {
        print('[API] getChatMessages error: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error'};
      }
    }

    return {'success': false, 'message': 'Chat messages endpoint not found'};
  }

  /// POST /api/chats/{chatId}/messages
  ///
  /// Sends a message to a chat using [token] as Bearer token.
  static Future<Map<String, dynamic>> sendChatMessage({
    required String token,
    required int chatId,
    required String message,
    bool isPartner = false,
    String messageType = 'text',
  }) async {
    print('[API] Calling sendChatMessage');

    final trimmed = message.trim();
    if (token.trim().isEmpty || chatId <= 0 || trimmed.isEmpty) {
      return {'success': false, 'message': 'Missing chatId or message'};
    }

    final body = jsonEncode({'message': trimmed, 'message_type': messageType});

    final endpoints = isPartner
        ? <String>[
            ApiConstants.partnerChatMessages(chatId),
            ApiConstants.chatMessages(chatId),
          ]
        : <String>[
            ApiConstants.chatMessages(chatId),
            ApiConstants.partnerChatMessages(chatId),
          ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      try {
        final response = await http
            .post(Uri.parse(endpoint), headers: _authHeaders(token), body: body)
            .timeout(const Duration(seconds: 30));

        print('[API] sendChatMessage endpoint: $endpoint');
        print('[API] sendChatMessage status: ${response.statusCode}');
        print('[API] sendChatMessage body: ${response.body}');

        if (response.statusCode == 404 && i < endpoints.length - 1) {
          continue;
        }

        if (response.body.trim().isEmpty) {
          return {
            'success': response.statusCode >= 200 && response.statusCode < 300,
          };
        }

        final decoded = jsonDecode(response.body);
        if (decoded is Map<String, dynamic>) {
          if (_isRouteNotFound(decoded) && i < endpoints.length - 1) continue;
          return decoded;
        }
        return {'success': false, 'message': 'Invalid response format'};
      } catch (e) {
        print('[API] sendChatMessage error: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error'};
      }
    }

    return {'success': false, 'message': 'Chat message endpoint not found'};
  }

  /// PUT /partner/location
  ///
  /// Updates partner location and availability using [token] as Bearer token.
  static Future<Map<String, dynamic>> updatePartnerLocation({
    required String token,
    required double latitude,
    required double longitude,
    required bool isOnline,
  }) async {
    print('[API] Calling updatePartnerLocation');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing token'};
    }

    final body = jsonEncode({
      'latitude': latitude,
      'longitude': longitude,
      'is_online': isOnline,
    });

    final endpoints = <String>[
      ApiConstants.partnerLocation,
      '${ApiConstants.baseUrl}/api/partner/location',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      late final http.Response response;
      try {
        response = await http
            .put(Uri.parse(endpoint), headers: _authHeaders(token), body: body)
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] updatePartnerLocation socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error'};
      } on http.ClientException catch (e) {
        print('[API] updatePartnerLocation client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error'};
      }

      print('[API] updatePartnerLocation endpoint: $endpoint');
      print('[API] updatePartnerLocation status: ${response.statusCode}');
      print('[API] updatePartnerLocation body: ${response.body}');

      final statusOk = response.statusCode >= 200 && response.statusCode < 300;

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      if (response.body.trim().isEmpty) {
        return {'success': statusOk};
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          final parsed = jsonDecode(response.body) as Map<String, dynamic>;
          parsed.putIfAbsent(
            'success',
            () => response.statusCode >= 200 && response.statusCode < 300,
          );

          final hasMessage =
              (parsed['message']?.toString().trim().isNotEmpty ?? false);

          if (!hasMessage && parsed['success'] != true) {
            if (parsed['error'] != null) {
              parsed['message'] = parsed['error'].toString();
            } else if (parsed['errors'] is Map) {
              final errors = parsed['errors'] as Map<dynamic, dynamic>;
              final firstError = errors.values
                  .map((v) {
                    if (v is List && v.isNotEmpty) {
                      return v.first.toString();
                    }
                    return v?.toString() ?? '';
                  })
                  .firstWhere((e) => e.trim().isNotEmpty, orElse: () => '');
              parsed['message'] = firstError.trim().isNotEmpty
                  ? firstError
                  : 'Partner profile update failed (${response.statusCode}).';
            } else {
              parsed['message'] =
                  'Partner profile update failed (${response.statusCode}).';
            }
          }

          return parsed;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      return {'success': statusOk};
    }

    return {'success': false};
  }

  /// PUT /partner/professional-details
  ///
  /// Updates logged-in partner professional details using [token] as Bearer token.
  static Future<Map<String, dynamic>> updatePartnerProfessionalDetails({
    required String token,
    String? experience,
    List<String>? availableDays,
    List<String>? preferredTimeSlots,
    String? preferredWorkingArea,
    String? accountHolderName,
    String? bankName,
    String? accountNumber,
    String? ifscCode,
    String? branchName,
  }) async {
    print('[API] Calling updatePartnerProfessionalDetails');

    final payload = <String, dynamic>{};

    final trimmedExperience = (experience ?? '').trim();
    if (trimmedExperience.isNotEmpty) {
      payload['experience'] = trimmedExperience;
    }

    if (availableDays != null) {
      payload['available_days'] = availableDays;
    }

    if (preferredTimeSlots != null) {
      payload['preferred_time_slots'] = preferredTimeSlots;
    }

    final trimmedArea = (preferredWorkingArea ?? '').trim();
    if (trimmedArea.isNotEmpty) {
      payload['preferred_working_area'] = trimmedArea;
    }

    final trimmedAccountHolder = (accountHolderName ?? '').trim();
    if (trimmedAccountHolder.isNotEmpty) {
      payload['account_holder_name'] = trimmedAccountHolder;
    }

    final trimmedBankName = (bankName ?? '').trim();
    if (trimmedBankName.isNotEmpty) {
      payload['bank_name'] = trimmedBankName;
    }

    final trimmedAccountNumber = (accountNumber ?? '').trim();
    if (trimmedAccountNumber.isNotEmpty) {
      payload['account_number'] = trimmedAccountNumber;
    }

    final trimmedIfsc = (ifscCode ?? '').trim();
    if (trimmedIfsc.isNotEmpty) {
      payload['ifsc_code'] = trimmedIfsc;
    }

    final trimmedBranch = (branchName ?? '').trim();
    if (trimmedBranch.isNotEmpty) {
      payload['branch_name'] = trimmedBranch;
    }

    if (payload.isEmpty) {
      return {
        'success': false,
        'message': 'No professional detail fields to update.',
      };
    }

    final body = jsonEncode(payload);

    final endpoints = <String>[
      ApiConstants.partnerProfessionalDetails,
      '${ApiConstants.baseUrl}/api/partner/professional-details',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .put(Uri.parse(endpoint), headers: _authHeaders(token), body: body)
          .timeout(const Duration(seconds: 30));

      print('[API] updatePartnerProfessionalDetails endpoint: $endpoint');
      print(
        '[API] updatePartnerProfessionalDetails status: ${response.statusCode}',
      );
      print('[API] updatePartnerProfessionalDetails body: ${response.body}');

      if (response.body.trim().isEmpty) {
        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
          'message': 'Professional details updated.',
        };
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': false,
        'message':
            'Professional details API failed (${response.statusCode}). Please try again.',
      };
    }

    return {
      'success': false,
      'message': 'Professional details API endpoint not found.',
    };
  }

  /// GET /partner/professional-details
  ///
  /// Fetches logged-in partner professional details using [token] as Bearer token.
  static Future<Map<String, dynamic>> getPartnerProfessionalDetails({
    required String token,
  }) async {
    print('[API] Calling getPartnerProfessionalDetails');

    final endpoints = <String>[
      ApiConstants.partnerProfessionalDetails,
      '${ApiConstants.baseUrl}/api/partner/professional-details',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .get(Uri.parse(endpoint), headers: _authHeaders(token))
          .timeout(const Duration(seconds: 30));

      print('[API] getPartnerProfessionalDetails endpoint: $endpoint');
      print(
        '[API] getPartnerProfessionalDetails status: ${response.statusCode}',
      );
      print('[API] getPartnerProfessionalDetails body: ${response.body}');

      if (response.body.trim().isEmpty) {
        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
          'message': 'Professional details fetched.',
          'data': null,
        };
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': false,
        'message':
            'Professional details fetch API failed (${response.statusCode}). Please try again.',
      };
    }

    return {
      'success': false,
      'message': 'Professional details fetch API endpoint not found.',
    };
  }

  /// PUT /partner/professional-details/emergency-contact
  ///
  /// Updates partner emergency contact details using [token] as Bearer token.
  static Future<Map<String, dynamic>> updatePartnerEmergencyContact({
    required String token,
    required String emergencyContact,
    required String emergencyContactName,
  }) async {
    print('[API] Calling updatePartnerEmergencyContact');

    final body = jsonEncode({
      'emergency_contact': emergencyContact,
      'emergency_contact_name': emergencyContactName,
    });

    final endpoints = <String>[
      ApiConstants.partnerEmergencyContact,
      '${ApiConstants.baseUrl}/api/partner/professional-details/emergency-contact',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .put(Uri.parse(endpoint), headers: _authHeaders(token), body: body)
          .timeout(const Duration(seconds: 30));

      print('[API] updatePartnerEmergencyContact endpoint: $endpoint');
      print(
        '[API] updatePartnerEmergencyContact status: ${response.statusCode}',
      );
      print('[API] updatePartnerEmergencyContact body: ${response.body}');

      if (response.body.trim().isEmpty) {
        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
          'message': 'Emergency contact updated.',
        };
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message': 'Invalid server response format.',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': false,
        'message':
            'Failed to update emergency contact (${response.statusCode}).',
      };
    }

    return {'success': false, 'message': 'Failed to update emergency contact.'};
  }

  /// POST /partner/professional-details/id-proof
  ///
  /// Uploads logged-in partner ID proof using [token] as Bearer token.
  static Future<Map<String, dynamic>> uploadPartnerProfessionalIdProof({
    required String token,
    required File idProof,
    String idProofType = 'aadhar',
  }) async {
    print('[API] Calling uploadPartnerProfessionalIdProof');

    final path = idProof.path.toLowerCase();
    final isValidImage =
        path.endsWith('.jpg') ||
        path.endsWith('.jpeg') ||
        path.endsWith('.png');
    if (!isValidImage) {
      throw Exception(
        'Only JPG, JPEG, and PNG files are allowed for ID proof.',
      );
    }

    final endpoints = <String>[
      // IP host (primary)
      ApiConstants.partnerProfessionalIdProof,
      // IP host with /api prefix
      '${ApiConstants.baseUrl}/api/partner/professional-details/id-proof',
      // Domain host fallbacks (if DNS works on device)
      'http://api.prontobe.com/partner/professional-details/id-proof',
      'http://api.prontobe.com/api/partner/professional-details/id-proof',
    ];

    String? lastExceptionMessage;

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final request = http.MultipartRequest('POST', Uri.parse(endpoint));

      request.headers.addAll({'Authorization': 'Bearer $token'});
      request.fields['id_proof_type'] = idProofType;
      request.files.add(
        await http.MultipartFile.fromPath('id_proof', idProof.path),
      );

      http.Response response;
      try {
        final streamedResponse = await request.send().timeout(
          const Duration(seconds: 30),
        );
        response = await http.Response.fromStream(streamedResponse);
      } on SocketException catch (e) {
        print(
          '[API] uploadPartnerProfessionalIdProof socket error on $endpoint: $e',
        );
        lastExceptionMessage = e.toString();
        continue;
      } on http.ClientException catch (e) {
        print(
          '[API] uploadPartnerProfessionalIdProof client error on $endpoint: $e',
        );
        lastExceptionMessage = e.toString();
        continue;
      } catch (e) {
        print(
          '[API] uploadPartnerProfessionalIdProof unexpected error on $endpoint: $e',
        );
        lastExceptionMessage = e.toString();
        continue;
      }

      print('[API] uploadPartnerProfessionalIdProof endpoint: $endpoint');
      print(
        '[API] uploadPartnerProfessionalIdProof status: ${response.statusCode}',
      );
      print('[API] uploadPartnerProfessionalIdProof body: ${response.body}');

      if (response.body.trim().isEmpty) {
        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
          'message': 'ID proof uploaded.',
        };
      }

      final isJsonResponse = response.body.trimLeft().startsWith('{');
      if (isJsonResponse) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': false,
        'message':
            'ID proof API failed (${response.statusCode}). Please try again.',
      };
    }

    return {
      'success': false,
      'message': lastExceptionMessage != null
          ? 'ID proof upload failed. $lastExceptionMessage'
          : 'ID proof API endpoint not found.',
    };
  }

  /// PUT /partner/profile
  ///
  /// Updates the logged-in partner profile fields.
  static Future<Map<String, dynamic>> updatePartnerProfile({
    required String token,
    String? name,
    String? gender,
    int? age,
    String? bio,
    List<int>? services,
  }) async {
    print('[API] Calling updatePartnerProfile');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing token'};
    }

    final payload = <String, dynamic>{};

    final trimmedName = (name ?? '').trim();
    if (trimmedName.isNotEmpty) {
      payload['name'] = trimmedName;
    }

    final trimmedGender = (gender ?? '').trim();
    if (trimmedGender.isNotEmpty) {
      payload['gender'] = trimmedGender;
    }

    if (age != null && age > 0) {
      payload['age'] = age;
    }

    final trimmedBio = (bio ?? '').trim();
    if (trimmedBio.isNotEmpty) {
      payload['bio'] = trimmedBio;
    }

    if (services != null) {
      payload['services'] = services;
    }

    if (payload.isEmpty) {
      return {'success': false, 'message': 'No profile fields to update.'};
    }

    final endpoints = <String>[
      ApiConstants.updatePartnerProfile,
      '${ApiConstants.baseUrl}/api/partner/profile',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .put(
              Uri.parse(endpoint),
              headers: _authHeaders(token),
              body: jsonEncode(payload),
            )
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] updatePartnerProfile socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Network error'};
      } on http.ClientException catch (e) {
        print('[API] updatePartnerProfile client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return {'success': false, 'message': 'Client error'};
      }

      print('[API] updatePartnerProfile endpoint: $endpoint');
      print('[API] updatePartnerProfile status: ${response.statusCode}');
      print('[API] updatePartnerProfile body: ${response.body}');

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      if (response.body.trim().isEmpty) {
        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
        };
      }

      if (response.body.trimLeft().startsWith('{')) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return {'success': false, 'message': 'Partner profile update failed.'};
  }

  /// GET /api/user/members
  ///
  /// Fetches all members linked to the logged-in user.
  static Future<members_model.ListMembers> getMembers({
    required String token,
  }) async {
    print('[API] Calling getMembers');

    final response = await http
        .get(
          Uri.parse(ApiConstants.userMembers),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getMembers status: ${response.statusCode}');
    print('[API] getMembers body: ${response.body}');

    return members_model.listMembersFromJson(response.body);
  }

  /// GET /api/user/members/{id}
  ///
  /// Fetches one member by [memberId] linked to the logged-in user.
  static Future<single_member_model.GetSingleMember> getSingleMember({
    required String token,
    required int memberId,
  }) async {
    print('[API] Calling getSingleMember for id: $memberId');

    final response = await http
        .get(
          Uri.parse(ApiConstants.getSingleUserMember(memberId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getSingleMember status: ${response.statusCode}');
    print('[API] getSingleMember body: ${response.body}');

    return single_member_model.getSingleMemberFromJson(response.body);
  }

  /// GET /api/user/members/{id}/addresses
  ///
  /// Fetches all saved addresses linked to a specific member.
  static Future<member_addresses_model.ListMemberAddress> getMemberAddresses({
    required String token,
    required int memberId,
  }) async {
    print('[API] Calling getMemberAddresses for memberId: $memberId');

    final endpoints = <String>[
      ApiConstants.getUserMemberAddresses(memberId),
      '${ApiConstants.baseUrl}/user/members/$memberId/addresses',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .get(Uri.parse(endpoint), headers: _authHeaders(token))
          .timeout(const Duration(seconds: 30));

      print('[API] getMemberAddresses endpoint: $endpoint');
      print('[API] getMemberAddresses status: ${response.statusCode}');
      print('[API] getMemberAddresses body: ${response.body}');

      if (response.body.trim().isNotEmpty &&
          response.body.trimLeft().startsWith('{')) {
        try {
          return member_addresses_model.listMemberAddressFromJson(
            response.body,
          );
        } catch (_) {
          return member_addresses_model.ListMemberAddress(
            success: false,
            data: [],
            count: 0,
          );
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return member_addresses_model.ListMemberAddress(
        success: response.statusCode >= 200 && response.statusCode < 300,
        data: [],
        count: 0,
      );
    }

    return member_addresses_model.ListMemberAddress(
      success: false,
      data: [],
      count: 0,
    );
  }

  /// POST /api/user/members/{id}/addresses
  ///
  /// Saves a new address for a specific member.
  static Future<Map<String, dynamic>> saveMemberAddress({
    required String token,
    required int memberId,
    required String label,
    required String city,
    required String state,
    required String pincode,
    String area = '',
    String locality = '',
    String postalCode = '',
    String address = '',
    String apartment = '',
    String floor = '',
    String buildingName = '',
    double? latitude,
    double? longitude,
    bool isDefault = false,
  }) async {
    print('[API] Calling saveMemberAddress for memberId: $memberId');

    final payload = jsonEncode({
      'label': label,
      'city': city,
      'state': state,
      if (area.isNotEmpty) 'area': area,
      if (locality.isNotEmpty) 'locality': locality,
      if (postalCode.isNotEmpty)
        'postal_code': postalCode
      else if (pincode.isNotEmpty)
        'postal_code': pincode,
      if (latitude != null) 'latitude': latitude,
      if (longitude != null) 'longitude': longitude,
      if (address.isNotEmpty) 'address': address,
      if (apartment.isNotEmpty) 'apartment': apartment,
      if (floor.isNotEmpty) 'floor': floor,
      if (buildingName.isNotEmpty) 'building_name': buildingName,
      'is_default': isDefault,
    });

    final endpoints = <String>[
      ApiConstants.addUserMemberAddress(memberId),
      '${ApiConstants.baseUrl}/user/members/$memberId/addresses',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .post(
            Uri.parse(endpoint),
            headers: _authHeaders(token),
            body: payload,
          )
          .timeout(const Duration(seconds: 30));

      print('[API] saveMemberAddress endpoint: $endpoint');
      print('[API] saveMemberAddress status: ${response.statusCode}');
      print('[API] saveMemberAddress body: ${response.body}');

      if (response.body.trim().isNotEmpty &&
          response.body.trimLeft().startsWith('{')) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Member address saved successfully'
            : 'Failed to save member address (${response.statusCode})',
      };
    }

    return {
      'success': false,
      'message': 'Member address API endpoint not found.',
    };
  }

  /// PUT /api/user/members/{id}/addresses/{addressId}
  ///
  /// Updates an existing address of a specific member.
  static Future<Map<String, dynamic>> updateMemberAddress({
    required String token,
    required int memberId,
    required int addressId,
    required String label,
    required String city,
    required String state,
    required String pincode,
    String area = '',
    String locality = '',
    String postalCode = '',
    String address = '',
    String apartment = '',
    String floor = '',
    String buildingName = '',
    double? latitude,
    double? longitude,
    bool isDefault = false,
  }) async {
    print(
      '[API] Calling updateMemberAddress for memberId: $memberId addressId: $addressId',
    );

    final payload = jsonEncode({
      'label': label,
      'city': city,
      'state': state,
      if (area.isNotEmpty) 'area': area,
      if (locality.isNotEmpty) 'locality': locality,
      if (postalCode.isNotEmpty)
        'postal_code': postalCode
      else if (pincode.isNotEmpty)
        'postal_code': pincode,
      if (latitude != null) 'latitude': latitude,
      if (longitude != null) 'longitude': longitude,
      if (address.isNotEmpty) 'address': address,
      if (apartment.isNotEmpty) 'apartment': apartment,
      if (floor.isNotEmpty) 'floor': floor,
      if (buildingName.isNotEmpty) 'building_name': buildingName,
      'is_default': isDefault,
    });

    final endpoints = <String>[
      ApiConstants.updateUserMemberAddress(memberId, addressId),
      '${ApiConstants.baseUrl}/user/members/$memberId/addresses/$addressId',
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final response = await http
          .put(Uri.parse(endpoint), headers: _authHeaders(token), body: payload)
          .timeout(const Duration(seconds: 30));

      print('[API] updateMemberAddress endpoint: $endpoint');
      print('[API] updateMemberAddress status: ${response.statusCode}');
      print('[API] updateMemberAddress body: ${response.body}');

      if (response.body.trim().isNotEmpty &&
          response.body.trimLeft().startsWith('{')) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {
          return {
            'success': false,
            'message':
                'Invalid server response format (${response.statusCode}).',
          };
        }
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
        'message': response.statusCode >= 200 && response.statusCode < 300
            ? 'Member address updated successfully'
            : 'Failed to update member address (${response.statusCode})',
      };
    }

    return {
      'success': false,
      'message': 'Member address API endpoint not found.',
    };
  }

  /// POST /api/user/members
  ///
  /// Creates a new member linked to the logged-in user.
  static Future<Map<String, dynamic>> createMember({
    required String token,
    required String name,
    required String phone,
    String phoneCode = '+91',
    required String relationship,
  }) async {
    print('[API] Calling createMember for name: $name');

    final response = await http
        .post(
          Uri.parse(ApiConstants.createUserMember),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
          body: jsonEncode({
            'name': name,
            'phone': phone,
            'phone_code': phoneCode,
            'relationship': relationship,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] createMember status: ${response.statusCode}');
    print('[API] createMember body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// PUT /api/user/members/{id}
  ///
  /// Updates an existing member linked to the logged-in user.
  static Future<Map<String, dynamic>> updateMember({
    required String token,
    required int memberId,
    required String name,
    required String phone,
    String phoneCode = '+91',
    required String relationship,
  }) async {
    print('[API] Calling updateMember for id: $memberId');

    final response = await http
        .put(
          Uri.parse(ApiConstants.updateUserMember(memberId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
          body: jsonEncode({
            'name': name,
            'phone': phone,
            'phone_code': phoneCode,
            'relationship': relationship,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] updateMember status: ${response.statusCode}');
    print('[API] updateMember body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// DELETE /api/user/members/{id}
  ///
  /// Deletes a member linked to the logged-in user.
  static Future<Map<String, dynamic>> deleteMember({
    required String token,
    required int memberId,
  }) async {
    print('[API] Calling deleteMember for id: $memberId');

    final response = await http
        .delete(
          Uri.parse(ApiConstants.deleteUserMember(memberId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] deleteMember status: ${response.statusCode}');
    print('[API] deleteMember body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/user/profile/photo
  ///
  /// Uploads user profile photo as multipart/form-data with field [photo].
  static Future<upload_photo_model.Welcome> uploadProfilePhoto({
    required String token,
    required File photo,
  }) async {
    print('[API] Calling uploadProfilePhoto');

    final request = http.MultipartRequest(
      'POST',
      Uri.parse('${ApiConstants.baseUrl}/api/user/profile/photo'),
    );
    request.headers['Authorization'] = 'Bearer $token';
    request.files.add(await http.MultipartFile.fromPath('photo', photo.path));

    try {
      final streamed = await request.send().timeout(
        const Duration(seconds: 30),
      );
      final response = await http.Response.fromStream(streamed);

      print('[API] uploadProfilePhoto status: ${response.statusCode}');
      print('[API] uploadProfilePhoto body: ${response.body}');

      if (response.body.trim().isNotEmpty) {
        try {
          final parsed = jsonDecode(response.body);
          if (parsed is Map<String, dynamic>) {
            return upload_photo_model.Welcome.fromJson(parsed);
          }
        } catch (_) {}
      }
      return response.statusCode >= 200 && response.statusCode < 300
          ? upload_photo_model.Welcome(
              success: true,
              message: 'Profile photo uploaded successfully.',
            )
          : upload_photo_model.Welcome(
              success: false,
              message: 'Upload failed (${response.statusCode})',
            );
    } on SocketException catch (e) {
      return upload_photo_model.Welcome(
        success: false,
        message: 'Network error: $e',
      );
    } catch (e) {
      return upload_photo_model.Welcome(
        success: false,
        message: 'Upload failed: $e',
      );
    }
  }

  /// DELETE /api/user/profile/photo
  ///
  /// Deletes the logged-in user's profile photo.
  static Future<Map<String, dynamic>> deleteUserProfilePhoto({
    required String token,
  }) async {
    print('[API] Calling deleteUserProfilePhoto');
    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing token'};
    }
    try {
      final response = await http
          .delete(
            Uri.parse('${ApiConstants.baseUrl}/api/user/profile/photo'),
            headers: _authHeaders(token),
          )
          .timeout(const Duration(seconds: 30));

      print('[API] deleteUserProfilePhoto status: ${response.statusCode}');
      print('[API] deleteUserProfilePhoto body: ${response.body}');

      if (response.body.trim().isNotEmpty) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {}
      }
      return response.statusCode >= 200 && response.statusCode < 300
          ? {'success': true, 'message': 'Profile photo deleted successfully'}
          : {
              'success': false,
              'message': 'Delete failed (${response.statusCode})',
            };
    } on SocketException catch (e) {
      return {'success': false, 'message': 'Network error: $e'};
    } catch (e) {
      return {'success': false, 'message': 'Delete failed: $e'};
    }
  }

  /// POST /api/partner/profile/photo
  ///
  /// Uploads partner profile photo as multipart/form-data with field [photo].
  static Future<Map<String, dynamic>> uploadPartnerProfilePhoto({
    required String token,
    required File photo,
  }) async {
    print('[API] Calling uploadPartnerProfilePhoto');

    final request = http.MultipartRequest(
      'POST',
      Uri.parse(ApiConstants.partnerUploadProfilePhoto),
    );
    request.headers['Authorization'] = 'Bearer $token';
    request.files.add(await http.MultipartFile.fromPath('photo', photo.path));

    try {
      final streamed = await request.send().timeout(
        const Duration(seconds: 30),
      );
      final response = await http.Response.fromStream(streamed);

      print('[API] uploadPartnerProfilePhoto status: ${response.statusCode}');
      print('[API] uploadPartnerProfilePhoto body: ${response.body}');

      if (response.body.trim().isNotEmpty) {
        try {
          return jsonDecode(response.body) as Map<String, dynamic>;
        } catch (_) {}
      }
      return response.statusCode >= 200 && response.statusCode < 300
          ? {'success': true, 'message': 'Photo uploaded successfully'}
          : {
              'success': false,
              'message': 'Upload failed (${response.statusCode})',
            };
    } on SocketException catch (e) {
      return {'success': false, 'message': 'Network error: $e'};
    } catch (e) {
      return {'success': false, 'message': 'Upload failed: $e'};
    }
  }

  /// GET /api/services?limit=10&page=1
  ///
  /// Fetches paginated services. Defaults to page 1, 10 items per page.
  static Future<GetAllServices> getServices({
    String? token,
    int page = 1,
    int limit = 10,
  }) async {
    print('[API] Calling getServices page=$page limit=$limit');

    final normalizedToken = (token ?? '').trim();

    // Always use auth headers when a token is available.
    // Do NOT fall back to public mode â€” these endpoints require authentication.
    final headers = normalizedToken.isNotEmpty
        ? _authHeaders(normalizedToken)
        : _headers;

    // Try the user-facing endpoint first, then the partner endpoint as fallback.
    // Previously the partner endpoint was tried first, causing user tokens to get
    // a 401, which then fell through to a public (no-auth) request â€” also 401.
    final endpoints = <String>[
      ApiConstants.getServices, // /api/services  â† primary
      '${ApiConstants.baseUrl}/api/services',
      ApiConstants.partnerServices, // /api/partner/services â† fallback
      '${ApiConstants.baseUrl}/api/partner/services',
    ];

    GetAllServices? lastParsed;

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      final uri = Uri.parse(
        endpoint,
      ).replace(queryParameters: {'limit': '$limit', 'page': '$page'});

      final authMode = headers.containsKey('Authorization') ? 'auth' : 'public';

      try {
        final response = await http
            .get(uri, headers: headers)
            .timeout(const Duration(seconds: 30));

        print('[API] getServices endpoint: $endpoint');
        print('[API] getServices auth mode: $authMode');
        print('[API] getServices status: ${response.statusCode}');
        print('[API] getServices body: ${response.body}');

        if (response.body.trim().isEmpty) {
          if (response.statusCode == 404 && i < endpoints.length - 1) continue;
          lastParsed = GetAllServices(
            success: response.statusCode >= 200 && response.statusCode < 300,
            data: [],
            pagination: null,
          );
          continue;
        }

        if (response.body.trimLeft().startsWith('{')) {
          try {
            final parsed = getAllServicesFromJson(response.body);
            final hasData = parsed.data?.isNotEmpty ?? false;
            final statusOk =
                response.statusCode >= 200 && response.statusCode < 300;

            if (hasData) return parsed;
            if (statusOk && parsed.success != false) return parsed;

            lastParsed = parsed;
          } catch (_) {
            // parse error â€” fall through to try next endpoint
          }
        }

        // Try next endpoint on 404; stop on other errors
        if (response.statusCode == 404 && i < endpoints.length - 1) continue;
      } on SocketException catch (e) {
        print('[API] getServices socket error on $endpoint ($authMode): $e');
      } on http.ClientException catch (e) {
        print('[API] getServices client error on $endpoint ($authMode): $e');
      }
    }

    return lastParsed ??
        GetAllServices(success: false, data: [], pagination: null);
  }

  /// GET /api/services/{service_id}
  ///
  /// Fetches details of a single service by [serviceId].
  static Future<ServiceDetails> getServiceDetails({
    required String token,
    required int serviceId,
  }) async {
    print('[API] Calling getServiceDetails for id: $serviceId');

    final response = await http
        .get(
          Uri.parse(ApiConstants.getServiceById(serviceId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getServiceDetails status: ${response.statusCode}');
    print('[API] getServiceDetails body: ${response.body}');

    return serviceDetailsFromJson(response.body);
  }

  /// GET /api/services/{service_id}/durations
  ///
  /// Fetches duration-wise pricing of a single service by [serviceId].
  static Future<service_durations_model.ServiceDurationsPricing>
  getServiceDurations({required String token, required int serviceId}) async {
    print('[API] Calling getServiceDurations for id: $serviceId');

    final response = await http
        .get(
          Uri.parse(ApiConstants.getServiceDurations(serviceId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getServiceDurations status: ${response.statusCode}');
    print('[API] getServiceDurations body: ${response.body}');

    return service_durations_model.serviceDurationsPricingFromJson(
      response.body,
    );
  }

  /// POST /api/cart/add
  ///
  /// Adds a service to cart for the logged-in user.
  static Future<Map<String, dynamic>> addToCart({
    required String token,
    required int serviceId,
    required int quantity,
    String? duration,
    double? unitPrice,
  }) async {
    print('[API] Calling addToCart for service id: $serviceId, qty: $quantity');

    final response = await http
        .post(
          Uri.parse(ApiConstants.addToCart),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
          body: jsonEncode({
            'service_id': serviceId,
            'quantity': quantity,
            if (duration != null && duration.isNotEmpty) 'duration': duration,
            if (unitPrice != null) 'unit_price': unitPrice,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] addToCart status: ${response.statusCode}');
    print('[API] addToCart body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/cart
  ///
  /// Fetches the user's cart items and summary.
  static Future<ViewCart> getCart({required String token}) async {
    print('[API] Calling getCart');

    final response = await http
        .get(
          Uri.parse(ApiConstants.getCart),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getCart status: ${response.statusCode}');
    print('[API] getCart body: ${response.body}');

    return viewCartFromJson(response.body);
  }

  /// GET /api/user/addresses
  ///
  /// Fetches all saved addresses for the logged-in user.
  static Future<ListAddresses> getAddresses({required String token}) async {
    print('[API] Calling getAddresses');

    final response = await http
        .get(
          Uri.parse(ApiConstants.saveAddress),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getAddresses status: ${response.statusCode}');
    print('[API] getAddresses body: ${response.body}');

    return listAddressesFromJson(response.body);
  }

  /// POST /api/user/addresses
  ///
  /// Saves a new address for the logged-in user.
  static Future<Map<String, dynamic>> saveAddress({
    required String token,
    required String label,
    required String addressLine1,
    String addressLine2 = '',
    required String city,
    required String state,
    required String pincode,
    String landmark = '',
    String receiverName = '',
    String receiverPhone = '',
    double? latitude,
    double? longitude,
    bool isDefault = false,
    String area = '',
    String locality = '',
    String postalCode = '',
    String address = '',
    String apartment = '',
    String floor = '',
    String buildingName = '',
  }) async {
    print('[API] Calling saveAddress');

    final payload = jsonEncode({
      'label': label,
      'city': city,
      'state': state,
      if (area.isNotEmpty) 'area': area,
      if (locality.isNotEmpty) 'locality': locality,
      if (postalCode.isNotEmpty)
        'postal_code': postalCode
      else if (pincode.isNotEmpty)
        'postal_code': pincode,
      if (latitude != null) 'latitude': latitude,
      if (longitude != null) 'longitude': longitude,
      if (address.isNotEmpty) 'address': address,
      if (apartment.isNotEmpty) 'apartment': apartment,
      if (floor.isNotEmpty) 'floor': floor,
      if (buildingName.isNotEmpty) 'building_name': buildingName,
      if (receiverName.isNotEmpty) 'receiver_name': receiverName,
      if (receiverPhone.isNotEmpty) 'receiver_phone': receiverPhone,
      'is_default': isDefault,
    });
    print('[API] saveAddress payload: $payload');

    final response = await http
        .post(
          Uri.parse(ApiConstants.saveAddress),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
          body: payload,
        )
        .timeout(const Duration(seconds: 30));

    print('[API] saveAddress status: ${response.statusCode}');
    print('[API] saveAddress body: ${response.body}');

    try {
      return jsonDecode(response.body) as Map<String, dynamic>;
    } catch (_) {
      return {
        'success': false,
        'message': 'Server error (${response.statusCode}). Please try again.',
      };
    }
    return {'success': false, 'message': 'Photo upload failed.'};
  }

  /// DELETE /api/partner/profile/photo
  ///
  /// Attempts to delete the logged-in partner's profile photo. Not all
  /// backend deployments may support this; method gracefully returns
  /// `{'success': false}` when deletion isn't possible.
  static Future<Map<String, dynamic>> deletePartnerProfilePhoto({
    required String token,
  }) async {
    print('[API] Calling deletePartnerProfilePhoto');

    if (token.trim().isEmpty) {
      return {'success': false, 'message': 'Missing token'};
    }

    final endpoints = <String>[
      ApiConstants.partnerUploadProfilePhoto,
      '${ApiConstants.baseUrl}/api/partner/profile/photo',
      'http://api.prontobe.com/partner/profile/photo',
      'http://api.prontobe.com/api/partner/profile/photo',
    ];

    for (final endpoint in endpoints) {
      try {
        final response = await http
            .delete(Uri.parse(endpoint), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));

        print('[API] deletePartnerProfilePhoto endpoint: $endpoint');
        print('[API] deletePartnerProfilePhoto status: ${response.statusCode}');
        print('[API] deletePartnerProfilePhoto body: ${response.body}');

        if (response.statusCode >= 200 && response.statusCode < 300) {
          if (response.body.trim().isEmpty) {
            return {'success': true};
          }
          try {
            return jsonDecode(response.body) as Map<String, dynamic>;
          } catch (_) {
            return {'success': true};
          }
        }

        if (response.statusCode == 404) continue;

        if (response.body.trim().isNotEmpty) {
          try {
            return jsonDecode(response.body) as Map<String, dynamic>;
          } catch (_) {
            return {'success': false, 'message': response.body};
          }
        }
      } catch (e) {
        print('[API] deletePartnerProfilePhoto error on $endpoint: $e');
        continue;
      }
    }

    return {
      'success': false,
      'message': 'Delete photo endpoint not available.',
    };
  }

  /// PUT /api/user/addresses/{id}
  ///
  /// Updates an existing address for the logged-in user.
  static Future<Map<String, dynamic>> updateAddress({
    required String token,
    required int addressId,
    required String label,
    required String addressLine1,
    String addressLine2 = '',
    required String city,
    required String state,
    required String pincode,
    String landmark = '',
    double? latitude,
    double? longitude,
    bool isDefault = false,
    String area = '',
    String locality = '',
    String postalCode = '',
    String address = '',
    String apartment = '',
    String floor = '',
    String buildingName = '',
    String receiverName = '',
    String receiverPhone = '',
  }) async {
    print('[API] Calling updateAddress for id: $addressId');

    final payload = jsonEncode({
      'label': label,
      'city': city,
      'state': state,
      if (area.isNotEmpty) 'area': area,
      if (locality.isNotEmpty) 'locality': locality,
      if (postalCode.isNotEmpty)
        'postal_code': postalCode
      else if (pincode.isNotEmpty)
        'postal_code': pincode,
      if (latitude != null) 'latitude': latitude,
      if (longitude != null) 'longitude': longitude,
      if (address.isNotEmpty) 'address': address,
      if (apartment.isNotEmpty) 'apartment': apartment,
      if (floor.isNotEmpty) 'floor': floor,
      if (buildingName.isNotEmpty) 'building_name': buildingName,
      if (receiverName.isNotEmpty) 'receiver_name': receiverName,
      if (receiverPhone.isNotEmpty) 'receiver_phone': receiverPhone,
      'is_default': isDefault,
    });
    print('[API] updateAddress payload: $payload');

    final response = await http
        .put(
          Uri.parse(ApiConstants.updateAddress(addressId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
          body: payload,
        )
        .timeout(const Duration(seconds: 30));

    print('[API] updateAddress status: ${response.statusCode}');
    print('[API] updateAddress body: ${response.body}');

    try {
      return jsonDecode(response.body) as Map<String, dynamic>;
    } catch (_) {
      return {
        'success': false,
        'message': 'Server error (${response.statusCode}). Please try again.',
      };
    }
  }

  /// DELETE /api/user/addresses/{id}
  ///
  /// Deletes an existing address for the logged-in user.
  static Future<Map<String, dynamic>> deleteAddress({
    required String token,
    required int addressId,
  }) async {
    print('[API] Calling deleteAddress for id: $addressId');

    final response = await http
        .delete(
          Uri.parse(ApiConstants.deleteAddress(addressId)),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
        )
        .timeout(const Duration(seconds: 30));

    print('[API] deleteAddress status: ${response.statusCode}');
    print('[API] deleteAddress body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// PUT /api/user/profile
  ///
  /// Updates name and email for the logged-in user.
  static Future<Map<String, dynamic>> updateProfile({
    required String token,
    required String name,
    required String email,
  }) async {
    print('[API] Calling updateProfile');

    final response = await http
        .put(
          Uri.parse(ApiConstants.userProfile),
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer $token',
          },
          body: jsonEncode({'name': name, 'email': email}),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] updateProfile status: ${response.statusCode}');
    print('[API] updateProfile body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
  // NEW API METHODS
  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

  /// Returns true when Laravel returns HTTP 200 with a "route not found" body
  /// instead of a proper 404, which prevents normal fallback detection.
  static bool _isRouteNotFound(Map<String, dynamic> decoded) {
    final message = decoded['message']?.toString() ?? '';
    return message.contains('could not be found') ||
        message.contains('No query results for model') ||
        message.contains('Route') && message.contains('not defined');
  }

  /// Helper to build authenticated headers.
  static Map<String, String> _authHeaders(String token) {
    print('[API] Bearer Token: $token');
    return {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
      //'Host': 'api.prontobe.com',
      'Authorization': 'Bearer $token',
    };
  }

  /// POST /api/auth/logout
  ///
  /// Logs out the user, invalidates token on server, and clears local storage.
  static Future<Map<String, dynamic>> logout({required String token}) async {
    print('[API] Calling logout');

    try {
      final endpoints = <String>[
        ApiConstants.logout,
        '${ApiConstants.baseUrl}/auth/logout',
      ];

      for (int i = 0; i < endpoints.length; i++) {
        final endpoint = endpoints[i];
        http.Response? response;

        try {
          response = await http
              .post(Uri.parse(endpoint), headers: _authHeaders(token))
              .timeout(const Duration(seconds: 30));
        } on SocketException catch (e) {
          print('[API] logout socket error on $endpoint: $e');
          if (i < endpoints.length - 1) {
            continue;
          }
          return {
            'success': false,
            'message': 'Network error. Please try again.',
          };
        } on http.ClientException catch (e) {
          print('[API] logout client error on $endpoint: $e');
          if (i < endpoints.length - 1) {
            continue;
          }
          return {
            'success': false,
            'message': 'Client error. Please try again.',
          };
        }

        print('[API] logout endpoint: $endpoint');
        print('[API] logout status: ${response.statusCode}');
        print('[API] logout body: ${response.body}');

        final trimmed = response.body.trim();
        if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
          try {
            final decoded = jsonDecode(trimmed);
            if (decoded is Map<String, dynamic>) {
              if (decoded['success'] is bool) {
                return decoded;
              }

              return {
                ...decoded,
                'success':
                    response.statusCode >= 200 && response.statusCode < 300,
              };
            }

            return {
              'success':
                  response.statusCode >= 200 && response.statusCode < 300,
              'message':
                  'Invalid server response format (${response.statusCode}).',
            };
          } catch (_) {
            return {
              'success':
                  response.statusCode >= 200 && response.statusCode < 300,
              'message':
                  'Invalid server response format (${response.statusCode}).',
            };
          }
        }

        if ((response.statusCode == 404 || response.statusCode == 405) &&
            i < endpoints.length - 1) {
          continue;
        }

        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
          'message': response.statusCode >= 200 && response.statusCode < 300
              ? 'Logged out successfully'
              : 'Failed to logout (${response.statusCode}).',
        };
      }

      return {'success': false, 'message': 'Logout endpoint not found.'};
    } finally {
      // Always clear local session so app does not auto-open Home after restart.
      await AuthStorage.clearToken();
    }
  }

  /// POST /api/partner/auth/logout
  ///
  /// Logs out the partner, invalidates token on server, and clears local storage.
  static Future<Map<String, dynamic>> partnerLogout({
    required String token,
  }) async {
    print('[API] Calling partner logout');

    try {
      final endpoints = <String>[
        ApiConstants.partnerLogout,
        '${ApiConstants.baseUrl}/partner/auth/logout',
      ];

      for (int i = 0; i < endpoints.length; i++) {
        final endpoint = endpoints[i];
        http.Response? response;

        try {
          response = await http
              .post(Uri.parse(endpoint), headers: _authHeaders(token))
              .timeout(const Duration(seconds: 30));
        } on SocketException catch (e) {
          print('[API] partner logout socket error on $endpoint: $e');
          if (i < endpoints.length - 1) {
            continue;
          }
          return {
            'success': false,
            'message': 'Network error. Please try again.',
          };
        } on http.ClientException catch (e) {
          print('[API] partner logout client error on $endpoint: $e');
          if (i < endpoints.length - 1) {
            continue;
          }
          return {
            'success': false,
            'message': 'Client error. Please try again.',
          };
        }

        print('[API] partner logout endpoint: $endpoint');
        print('[API] partner logout status: ${response.statusCode}');
        print('[API] partner logout body: ${response.body}');

        final trimmed = response.body.trim();
        if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
          try {
            final decoded = jsonDecode(trimmed);
            if (decoded is Map<String, dynamic>) {
              if (decoded['success'] is bool) {
                return decoded;
              }

              return {
                ...decoded,
                'success':
                    response.statusCode >= 200 && response.statusCode < 300,
              };
            }

            return {
              'success':
                  response.statusCode >= 200 && response.statusCode < 300,
              'message':
                  'Invalid server response format (${response.statusCode}).',
            };
          } catch (_) {
            return {
              'success':
                  response.statusCode >= 200 && response.statusCode < 300,
              'message':
                  'Invalid server response format (${response.statusCode}).',
            };
          }
        }

        if ((response.statusCode == 404 || response.statusCode == 405) &&
            i < endpoints.length - 1) {
          continue;
        }

        return {
          'success': response.statusCode >= 200 && response.statusCode < 300,
          'message': response.statusCode >= 200 && response.statusCode < 300
              ? 'Logged out successfully'
              : 'Failed to logout (${response.statusCode}).',
        };
      }

      return {
        'success': false,
        'message': 'Partner logout endpoint not found.',
      };
    } finally {
      // Always clear local session so app does not auto-open Home after restart.
      await AuthStorage.clearToken(role: AuthRole.partner);
    }
  }

  /// GET /api/user/addresses/{id}
  ///
  /// Fetches a single address by [addressId].
  static Future<SingleAddress> getSingleAddress({
    required String token,
    required int addressId,
  }) async {
    print('[API] Calling getSingleAddress for id: $addressId');

    final response = await http
        .get(
          Uri.parse(ApiConstants.getSingleAddress(addressId)),
          headers: _authHeaders(token),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getSingleAddress status: ${response.statusCode}');
    print('[API] getSingleAddress body: ${response.body}');

    return singleAddressFromJson(response.body);
  }

  /// PUT /api/cart/update/{id}
  ///
  /// Updates a cart item's quantity/duration.
  static Future<CartActionResponse> updateCartItem({
    required String token,
    required int cartItemId,
    int? quantity,
    String? duration,
    double? unitPrice,
  }) async {
    print('[API] Calling updateCartItem for id: $cartItemId');

    final response = await http
        .put(
          Uri.parse(ApiConstants.updateCartItem(cartItemId)),
          headers: _authHeaders(token),
          body: jsonEncode({
            if (quantity != null) 'quantity': quantity,
            if (duration != null && duration.isNotEmpty) 'duration': duration,
            if (unitPrice != null) 'unit_price': unitPrice,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] updateCartItem status: ${response.statusCode}');
    print('[API] updateCartItem body: ${response.body}');

    return cartActionResponseFromJson(response.body);
  }

  /// DELETE /api/cart/{id}
  ///
  /// Removes a single item from the cart.
  static Future<Map<String, dynamic>> removeCartItem({
    required String token,
    required int cartItemId,
  }) async {
    print('[API] Calling removeCartItem for id: $cartItemId');

    final response = await http
        .delete(
          Uri.parse(ApiConstants.removeCartItem(cartItemId)),
          headers: _authHeaders(token),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] removeCartItem status: ${response.statusCode}');
    print('[API] removeCartItem body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/cart/clear
  ///
  /// Clears all items from the cart.
  static Future<Map<String, dynamic>> clearCart({required String token}) async {
    print('[API] Calling clearCart');

    final response = await http
        .post(Uri.parse(ApiConstants.clearCart), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] clearCart status: ${response.statusCode}');
    print('[API] clearCart body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/cart/apply-coupon
  ///
  /// Applies a coupon code to the cart.
  static Future<ApplyCouponResponse> applyCoupon({
    required String token,
    required String couponCode,
  }) async {
    print('[API] Calling applyCoupon with code: $couponCode');

    final response = await http
        .post(
          Uri.parse(ApiConstants.applyCoupon),
          headers: _authHeaders(token),
          body: jsonEncode({'coupon_code': couponCode}),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] applyCoupon status: ${response.statusCode}');
    print('[API] applyCoupon body: ${response.body}');

    return applyCouponResponseFromJson(response.body);
  }

  /// POST /api/cart/remove-coupon
  ///
  /// Removes the applied coupon from the cart.
  static Future<Map<String, dynamic>> removeCoupon({
    required String token,
  }) async {
    print('[API] Calling removeCoupon');

    final response = await http
        .post(
          Uri.parse(ApiConstants.removeCoupon),
          headers: _authHeaders(token),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] removeCoupon status: ${response.statusCode}');
    print('[API] removeCoupon body: ${response.body}');

    if (response.body.trim().isEmpty) {
      return {
        'success': response.statusCode >= 200 && response.statusCode < 300,
      };
    }

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/coupons
  ///
  /// Lists all available coupons.
  static Future<ListAvailableCoupons> listCoupons({
    required String token,
  }) async {
    print('[API] Calling listCoupons');

    final response = await http
        .get(Uri.parse(ApiConstants.listCoupons), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] listCoupons status: ${response.statusCode}');
    print('[API] listCoupons body: ${response.body}');

    return listAvailableCouponsFromJson(response.body);
  }

  /// POST /api/coupons/validate
  ///
  /// Validates a coupon code before applying.
  static Future<ValidateCouponResponse> validateCoupon({
    required String token,
    required String couponCode,
    required double orderAmount,
    int? bookingId,
  }) async {
    print(
      '[API] Calling validateCoupon with code: $couponCode, orderAmount: $orderAmount, bookingId: $bookingId',
    );

    final payload = <String, dynamic>{
      'code': couponCode,
      'order_amount': orderAmount,
      if (bookingId != null) 'booking_id': bookingId,
    };

    final response = await http
        .post(
          Uri.parse(ApiConstants.validateCoupon),
          headers: _authHeaders(token),
          body: jsonEncode(payload),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] validateCoupon endpoint: ${ApiConstants.validateCoupon}');
    print('[API] validateCoupon payload: ${jsonEncode(payload)}');
    print('[API] validateCoupon status: ${response.statusCode}');
    print('[API] validateCoupon body: ${response.body}');

    final trimmed = response.body.trim();
    if (trimmed.isEmpty || !trimmed.startsWith('{')) {
      return ValidateCouponResponse(
        success: false,
        message: 'Invalid server response (${response.statusCode}).',
      );
    }

    final decoded = jsonDecode(trimmed);
    if (decoded is! Map<String, dynamic>) {
      return ValidateCouponResponse(
        success: false,
        message: 'Invalid server response (${response.statusCode}).',
      );
    }

    final success = (decoded['success'] is bool)
        ? decoded['success'] as bool
        : (decoded['status']?.toString().toLowerCase() == 'success');

    final couponRaw = decoded['coupon'] ?? decoded['data'];
    final couponMap = couponRaw is Map<String, dynamic>
        ? couponRaw
        : couponRaw is Map
        ? Map<String, dynamic>.from(couponRaw)
        : null;

    return ValidateCouponResponse(
      success: success,
      message:
          decoded['message']?.toString() ??
          (success ? 'Coupon applied successfully' : 'Invalid coupon code'),
      data: couponMap == null ? null : CouponData.fromJson(couponMap),
    );
  }

  /// POST /api/bookings
  ///
  /// Creates a new booking.
  static Future<CreateBookingResponse> createBooking({
    required String token,
    required int addressId,
    required String bookingType,
    String? scheduledDate,
    String? scheduledTime,
    String? notes,
  }) async {
    print('[API] Calling createBooking type: $bookingType');

    final response = await http
        .post(
          Uri.parse(ApiConstants.createBooking),
          headers: _authHeaders(token),
          body: jsonEncode({
            'address_id': addressId,
            'booking_type': bookingType,
            if (scheduledDate != null) 'scheduled_date': scheduledDate,
            if (scheduledTime != null) 'scheduled_time': scheduledTime,
            if (notes != null && notes.isNotEmpty) 'notes': notes,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] createBooking status: ${response.statusCode}');
    print('[API] createBooking body: ${response.body}');

    return createBookingResponseFromJson(response.body);
  }

  /// POST /api/bookings/instant
  ///
  /// Creates an instant booking with services and totals.
  static Future<CreateBookingResponse> createInstantBooking({
    required String token,
    required int addressId,
    required List<Map<String, dynamic>> services,
    required double subtotal,
    required double gst,
    required double total,
    String? couponCode,
    int? bookedForMemberId,
  }) async {
    print('[API] Calling createInstantBooking');

    final response = await http
        .post(
          Uri.parse(ApiConstants.createInstantBooking),
          headers: _authHeaders(token),
          body: jsonEncode({
            'address_id': addressId,
            'services': services,
            'subtotal': subtotal,
            'gst': gst,
            'total': total,
            'coupon_code': couponCode,
            'booked_for_member_id': bookedForMemberId,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] createInstantBooking status: ${response.statusCode}');
    print('[API] createInstantBooking body: ${response.body}');

    return createBookingResponseFromJson(response.body);
  }

  static String? _extractApiMessage(Map<String, dynamic> body) {
    for (final key in const ['message', 'error', 'detail']) {
      final raw = body[key];
      if (raw == null) continue;
      final text = raw.toString().trim();
      if (text.isNotEmpty) return text;
    }

    final errors = body['errors'];
    if (errors is Map) {
      for (final value in errors.values) {
        if (value is List && value.isNotEmpty) {
          final first = value.first.toString().trim();
          if (first.isNotEmpty) return first;
        }
        final text = value == null ? '' : value.toString().trim();
        if (text.isNotEmpty) return text;
      }
    } else if (errors is List && errors.isNotEmpty) {
      final first = errors.first.toString().trim();
      if (first.isNotEmpty) return first;
    }

    return null;
  }

  static CreateBookingResponse _safeCreateBookingResponse({
    required http.Response response,
    required String fallbackMessage,
  }) {
    final statusOk = response.statusCode >= 200 && response.statusCode < 300;
    final trimmed = response.body.trim();

    if (trimmed.isEmpty) {
      return CreateBookingResponse(
        success: statusOk,
        message: statusOk ? null : '$fallbackMessage (${response.statusCode}).',
      );
    }

    if (!trimmed.startsWith('{')) {
      return CreateBookingResponse(
        success: statusOk,
        message: statusOk ? null : '$fallbackMessage (${response.statusCode}).',
      );
    }

    try {
      final decoded = jsonDecode(trimmed);
      if (decoded is! Map<String, dynamic>) {
        return CreateBookingResponse(
          success: statusOk,
          message: statusOk
              ? null
              : 'Invalid server response (${response.statusCode}).',
        );
      }

      final parsed = CreateBookingResponse.fromJson(decoded);
      final success = parsed.success ?? statusOk;
      final hasMessage = parsed.message?.trim().isNotEmpty == true;

      return CreateBookingResponse(
        success: success,
        message: hasMessage
            ? parsed.message
            : _extractApiMessage(decoded) ??
                  (success
                      ? null
                      : '$fallbackMessage (${response.statusCode}).'),
        data: parsed.data,
      );
    } catch (_) {
      return CreateBookingResponse(
        success: statusOk,
        message: statusOk
            ? null
            : 'Invalid server response (${response.statusCode}).',
      );
    }
  }

  /// POST /api/bookings/scheduled
  ///
  /// Creates a scheduled booking with selected date/time slot, services, and totals.
  static Future<CreateBookingResponse> createScheduledBooking({
    required String token,
    required int addressId,
    required String scheduledDate,
    required String timeSlot,
    required List<Map<String, dynamic>> services,
    required double subtotal,
    required double gst,
    required double total,
    String? couponCode,
    int? bookedForMemberId,
  }) async {
    print('[API] Calling createScheduledBooking');

    final normalizedSlot = timeSlot
        .trim()
        .replaceAll(RegExp(r'\s+'), ' ')
        .split(RegExp(r'\s*[-â€“]\s*'))
        .first
        .trim();

    final payload = <String, dynamic>{
      'address_id': addressId,
      'scheduled_date': scheduledDate,
      'time_slot': normalizedSlot.isNotEmpty ? normalizedSlot : timeSlot,
      // Some backend variants still validate scheduled_time instead of time_slot.
      'scheduled_time': normalizedSlot.isNotEmpty ? normalizedSlot : timeSlot,
      'coupon_code': couponCode,
      'services': services,
      'subtotal': subtotal,
      'gst': gst,
      'total': total,
      'booked_for_member_id': bookedForMemberId,
    };

    final endpoints = <String>[
      ApiConstants.createScheduledBooking,
      ApiConstants.createScheduledBooking.replaceFirst('/api/', '/'),
    ];

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;

      try {
        response = await http
            .post(
              Uri.parse(endpoint),
              headers: _authHeaders(token),
              body: jsonEncode(payload),
            )
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] createScheduledBooking socket error on $endpoint: $e');
        if (i < endpoints.length - 1) {
          continue;
        }
        return CreateBookingResponse(
          success: false,
          message: 'Network error. Please try again.',
        );
      } on http.ClientException catch (e) {
        print('[API] createScheduledBooking client error on $endpoint: $e');
        if (i < endpoints.length - 1) {
          continue;
        }
        return CreateBookingResponse(
          success: false,
          message: 'Client error. Please try again.',
        );
      }

      print('[API] createScheduledBooking endpoint: $endpoint');
      print('[API] createScheduledBooking payload: ${jsonEncode(payload)}');
      print('[API] createScheduledBooking status: ${response.statusCode}');
      print('[API] createScheduledBooking body: ${response.body}');

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return _safeCreateBookingResponse(
        response: response,
        fallbackMessage: 'Failed to create scheduled booking',
      );
    }

    return CreateBookingResponse(
      success: false,
      message: 'Failed to create scheduled booking',
    );
  }

  /// POST /api/bookings/recurring
  ///
  /// Creates a recurring booking with selected days, slot, date range, and totals.
  static Future<CreateBookingResponse> createRecurringBooking({
    required String token,
    required int addressId,
    required List<String> selectedDays,
    required String timeSlot,
    String? scheduledDate,
    required String startDate,
    required String endDate,
    required String duration,
    required List<Map<String, dynamic>> services,
    required int totalVisits,
    required double subtotalPerVisit,
    required double gstPerVisit,
    required double totalPerVisit,
    required double grandTotal,
    String? couponCode,
    int? bookedForMemberId,
  }) async {
    print('[API] Calling createRecurringBooking');

    final canonicalBase = ApiConstants.baseUrl.replaceFirst(
      '184.168.98.37',
      'api.prontobe.com',
    );
    final secureCanonicalBase = canonicalBase.startsWith('http://')
        ? canonicalBase.replaceFirst('http://', 'https://')
        : canonicalBase;

    final payload = {
      'address_id': addressId,
      'selected_days': selectedDays,
      'time_slot': timeSlot,
      'scheduled_date': (scheduledDate == null || scheduledDate.isEmpty)
          ? startDate
          : scheduledDate,
      'start_date': startDate,
      'end_date': endDate,
      'duration': duration,
      'coupon_code': couponCode,
      'services': services,
      'total_visits': totalVisits,
      'subtotal_per_visit': subtotalPerVisit,
      'gst_per_visit': gstPerVisit,
      'total_per_visit': totalPerVisit,
      'grand_total': grandTotal,
      'booked_for_member_id': bookedForMemberId,
    };

    final endpoints = <String>{
      // Prefer canonical HTTPS domain for recurring creation.
      ApiConstants.createRecurringBooking.replaceFirst(
        ApiConstants.baseUrl,
        secureCanonicalBase,
      ),
      ApiConstants.createRecurringBooking
          .replaceFirst(ApiConstants.baseUrl, secureCanonicalBase)
          .replaceFirst('/api/', '/'),
      ApiConstants.createRecurringBooking.replaceFirst(
        ApiConstants.baseUrl,
        canonicalBase,
      ),
      ApiConstants.createRecurringBooking
          .replaceFirst(ApiConstants.baseUrl, canonicalBase)
          .replaceFirst('/api/', '/'),
      ApiConstants.createRecurringBooking,
      ApiConstants.createRecurringBooking.replaceFirst('/api/', '/'),
    }.toList();

    for (int i = 0; i < endpoints.length; i++) {
      final endpoint = endpoints[i];
      http.Response? response;
      try {
        response = await http
            .post(
              Uri.parse(endpoint),
              headers: _authHeaders(token),
              body: jsonEncode(payload),
            )
            .timeout(const Duration(seconds: 30));
      } on SocketException catch (e) {
        print('[API] createRecurringBooking socket error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return CreateBookingResponse(
          success: false,
          message: 'Network error. Please try again.',
        );
      } on http.ClientException catch (e) {
        print('[API] createRecurringBooking client error on $endpoint: $e');
        if (i < endpoints.length - 1) continue;
        return CreateBookingResponse(
          success: false,
          message: 'Client error. Please try again.',
        );
      }

      print('[API] createRecurringBooking endpoint: $endpoint');
      print('[API] createRecurringBooking payload: ${jsonEncode(payload)}');
      print('[API] createRecurringBooking status: ${response.statusCode}');
      print('[API] createRecurringBooking body: ${response.body}');

      final trimmedBody = response.body.trimLeft();
      final isHtmlResponse =
          trimmedBody.startsWith('<!DOCTYPE html') ||
          trimmedBody.startsWith('<html');
      final isRedirect =
          response.statusCode >= 300 && response.statusCode < 400;

      if ((isRedirect || isHtmlResponse) && i < endpoints.length - 1) {
        continue;
      }

      if (response.statusCode == 404 && i < endpoints.length - 1) {
        continue;
      }

      return _safeCreateBookingResponse(
        response: response,
        fallbackMessage: 'Failed to create recurring booking',
      );
    }

    return CreateBookingResponse(
      success: false,
      message: 'Failed to create recurring booking',
    );
  }

  /// GET /api/bookings
  ///
  /// Lists user bookings with optional filters.
  static Future<BookingModel> listBookings({
    required String token,
    String? status,
    String? type,
  }) async {
    print('[API] Calling listBookings status: $status, type: $type');

    final queryParams = <String, String>{};
    if (status != null && status.isNotEmpty) queryParams['status'] = status;
    if (type != null && type.isNotEmpty) queryParams['type'] = type;

    final uri = Uri.parse(
      ApiConstants.listBookings,
    ).replace(queryParameters: queryParams.isNotEmpty ? queryParams : null);

    final response = await http
        .get(uri, headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] listBookings status: ${response.statusCode}');
    print('[API] listBookings body: ${response.body}');

    return bookingModelFromJson(response.body);
  }

  /// GET /api/bookings/{id}
  ///
  /// Fetches details of a single booking.
  static Future<BookingDetailResponse> getBookingDetails({
    required String token,
    required int bookingId,
  }) async {
    print('[API] Calling getBookingDetails for id: $bookingId');

    final response = await http
        .get(
          Uri.parse(ApiConstants.getBookingDetails(bookingId)),
          headers: _authHeaders(token),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] getBookingDetails status: ${response.statusCode}');
    print('[API] getBookingDetails body: ${response.body}');

    return bookingDetailResponseFromJson(response.body);
  }

  /// POST /api/bookings/{id}/cancel
  ///
  /// Cancels a booking with an optional reason.
  static Future<CancelBookingResponse> cancelBooking({
    required String token,
    required int bookingId,
    String? reason,
  }) async {
    print('[API] Calling cancelBooking for id: $bookingId');

    final response = await http
        .post(
          Uri.parse(ApiConstants.cancelBooking(bookingId)),
          headers: _authHeaders(token),
          body: jsonEncode({
            if (reason != null && reason.isNotEmpty) 'reason': reason,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] cancelBooking status: ${response.statusCode}');
    print('[API] cancelBooking body: ${response.body}');

    return cancelBookingResponseFromJson(response.body);
  }

  /// POST /api/bookings/{id}/rate
  ///
  /// Rates a completed booking.
  static Future<RateBookingResponse> rateBooking({
    required String token,
    required int bookingId,
    required int rating,
    String? review,
  }) async {
    print('[API] Calling rateBooking for id: $bookingId, rating: $rating');

    final response = await http
        .post(
          Uri.parse(ApiConstants.rateBooking(bookingId)),
          headers: _authHeaders(token),
          body: jsonEncode({
            'rating': rating,
            if (review != null && review.isNotEmpty) 'review': review,
          }),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] rateBooking status: ${response.statusCode}');
    print('[API] rateBooking body: ${response.body}');

    return rateBookingResponseFromJson(response.body);
  }

  /// GET /api/user/profile  (used to derive profile completion status)
  ///
  /// Checks whether the user's profile is complete by fetching the profile
  /// and verifying that name and email are populated.
  static Future<ProfileCompletionResponse> getProfileCompletionStatus({
    required String token,
  }) async {
    print('[API] Calling getProfileCompletionStatus');

    final response = await http
        .get(Uri.parse(ApiConstants.userProfile), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] getProfileCompletionStatus status: ${response.statusCode}');
    print('[API] getProfileCompletionStatus body: ${response.body}');

    if (response.statusCode != 200) {
      // If profile fetch fails, treat profile as complete so the user
      // is not stuck on the edit-profile screen.
      return ProfileCompletionResponse(
        success: false,
        data: ProfileCompletionData(isComplete: true, missingFields: []),
      );
    }

    try {
      final json = jsonDecode(response.body) as Map<String, dynamic>;
      final data = json['data'] as Map<String, dynamic>?;
      final name = (data?['name'] as String? ?? '').trim();
      final isComplete = name.isNotEmpty;
      final missing = <String>[if (name.isEmpty) 'name'];
      return ProfileCompletionResponse(
        success: true,
        data: ProfileCompletionData(
          isComplete: isComplete,
          missingFields: missing,
        ),
      );
    } catch (_) {
      return ProfileCompletionResponse(
        success: false,
        data: ProfileCompletionData(isComplete: true, missingFields: []),
      );
    }
  }

  /// GET /api/bookings/available-slots?date=YYYY-MM-DD&service_id=N
  ///
  /// Returns available time slots for a given date and service.
  static Future<GetAvailableTimeSlots> getAvailableTimeSlots({
    required String token,
    required String date,
    required int serviceId,
  }) async {
    final url = ApiConstants.getAvailableTimeSlots(
      date: date,
      serviceId: serviceId,
    );
    print('[API] Calling getAvailableTimeSlots: $url');

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] getAvailableTimeSlots status: ${response.statusCode}');
    print('[API] getAvailableTimeSlots body: ${response.body}');

    return getAvailableTimeSlotsFromJson(response.body);
  }

  /// GET /api/bookings/available-dates?month=YYYY-MM&service_id=N
  ///
  /// Returns available dates for a given month and service.
  static Future<GetAvailableDates> getAvailableDates({
    required String token,
    required String month,
    required int serviceId,
  }) async {
    final url = ApiConstants.getAvailableDates(
      month: month,
      serviceId: serviceId,
    );
    print('[API] Calling getAvailableDates: $url');

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] getAvailableDates status: ${response.statusCode}');
    print('[API] getAvailableDates body: ${response.body}');

    return getAvailableDatesFromJson(response.body);
  }

  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
  // BOOKING FLOW APIs
  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

  /// POST /api/bookings/{id}/find-partner
  ///
  /// Starts searching for nearby partners. Transitions booking from pending â†’ finding.
  static Future<Map<String, dynamic>> findPartner({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.findPartner(bookingId);
    print('[API] Calling findPartner: $url');

    final response = await http
        .post(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] findPartner status: ${response.statusCode}');
    print('[API] findPartner body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/bookings/{id}/status
  ///
  /// Poll booking status. Call every 5 seconds to check progress.
  static Future<Map<String, dynamic>> pollBookingStatus({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.bookingStatus(bookingId);

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 15));

    print('[API] pollBookingStatus status: ${response.statusCode}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/bookings/{id}/track
  ///
  /// Track partner's live location. Available when status is accepted or in_progress.
  static Future<Map<String, dynamic>> trackPartner({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.trackPartner(bookingId);
    print('[API] Calling trackPartner: $url');

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 15));

    print('[API] trackPartner status: ${response.statusCode}');
    print('[API] trackPartner body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/bookings/{id}/cancel
  ///
  /// Cancel booking with a specific reason.
  static Future<Map<String, dynamic>> cancelBookingWithReason({
    required String token,
    required int bookingId,
    required String reason,
    String? description,
  }) async {
    final url = ApiConstants.cancelBookingWithReason(bookingId);
    print('[API] Calling cancelBookingWithReason: $url');

    final body = <String, dynamic>{'reason': reason};
    if (description != null && description.isNotEmpty) {
      body['description'] = description;
    }

    final response = await http
        .post(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode(body),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] cancelBookingWithReason status: ${response.statusCode}');
    print('[API] cancelBookingWithReason body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/bookings/{id}/tip
  ///
  /// Add tip to a booking.
  static Future<Map<String, dynamic>> addTip({
    required String token,
    required int bookingId,
    required double tipAmount,
  }) async {
    final url = ApiConstants.addTip(bookingId);
    print('[API] Calling addTip: $url');

    final response = await http
        .post(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode({'tip_amount': tipAmount}),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] addTip status: ${response.statusCode}');
    print('[API] addTip body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/bookings/{id}/rate-info
  ///
  /// Get booking rate info before rating.
  static Future<Map<String, dynamic>> getRateInfo({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.rateInfo(bookingId);
    print('[API] Calling getRateInfo: $url');

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] getRateInfo status: ${response.statusCode}');
    print('[API] getRateInfo body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/bookings/{id}/book-again
  ///
  /// Fetch data to re-create a past booking.
  static Future<Map<String, dynamic>> bookAgain({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.bookAgain(bookingId);
    print('[API] Calling bookAgain: $url');

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] bookAgain status: ${response.statusCode}');
    print('[API] bookAgain body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// PUT /api/bookings/recurring/{id}
  ///
  /// Update a recurring booking.
  static Future<Map<String, dynamic>> updateRecurringBooking({
    required String token,
    required int bookingId,
    List<String>? selectedDays,
    String? timeSlot,
    String? startDate,
    String? endDate,
    String? duration,
    List<Map<String, dynamic>>? services,
    int? totalVisits,
    double? subtotalPerVisit,
    double? gstPerVisit,
    double? totalPerVisit,
    double? grandTotal,
  }) async {
    final url = ApiConstants.updateRecurringBooking(bookingId);
    print('[API] Calling updateRecurringBooking: $url');

    final body = <String, dynamic>{};
    if (selectedDays != null) body['selected_days'] = selectedDays;
    if (timeSlot != null) body['time_slot'] = timeSlot;
    if (startDate != null) body['start_date'] = startDate;
    if (endDate != null) body['end_date'] = endDate;
    if (duration != null) body['duration'] = duration;
    if (services != null) body['services'] = services;
    if (totalVisits != null) body['total_visits'] = totalVisits;
    if (subtotalPerVisit != null) body['subtotal_per_visit'] = subtotalPerVisit;
    if (gstPerVisit != null) body['gst_per_visit'] = gstPerVisit;
    if (totalPerVisit != null) body['total_per_visit'] = totalPerVisit;
    if (grandTotal != null) body['grand_total'] = grandTotal;

    final response = await http
        .put(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode(body),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] updateRecurringBooking status: ${response.statusCode}');
    print('[API] updateRecurringBooking body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
  // PAYMENT APIs
  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

  /// POST /api/bookings/{id}/payment/create-order
  ///
  /// Create a Razorpay payment order.
  static Future<Map<String, dynamic>> createPaymentOrder({
    required String token,
    required int bookingId,
    double tipAmount = 0,
  }) async {
    final url = ApiConstants.createPaymentOrder(bookingId);
    print('[API] Calling createPaymentOrder: $url');

    final response = await http
        .post(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode({'tip_amount': tipAmount}),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] createPaymentOrder status: ${response.statusCode}');
    print('[API] createPaymentOrder body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/bookings/{id}/payment/verify
  ///
  /// Verify Razorpay payment after callback.
  static Future<Map<String, dynamic>> verifyPayment({
    required String token,
    required int bookingId,
    required String razorpayOrderId,
    required String razorpayPaymentId,
    required String razorpaySignature,
    String? paymentMethod,
  }) async {
    final url = ApiConstants.verifyPayment(bookingId);
    print('[API] Calling verifyPayment: $url');

    final body = <String, dynamic>{
      'razorpay_order_id': razorpayOrderId,
      'razorpay_payment_id': razorpayPaymentId,
      'razorpay_signature': razorpaySignature,
    };
    if (paymentMethod != null) body['payment_method'] = paymentMethod;

    final response = await http
        .post(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode(body),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] verifyPayment status: ${response.statusCode}');
    print('[API] verifyPayment body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/bookings/{id}/payment/cash
  ///
  /// Record a cash payment.
  static Future<Map<String, dynamic>> cashPayment({
    required String token,
    required int bookingId,
    double tipAmount = 0,
  }) async {
    final url = ApiConstants.cashPayment(bookingId);
    print('[API] Calling cashPayment: $url');

    final response = await http
        .post(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode({'tip_amount': tipAmount}),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] cashPayment status: ${response.statusCode}');
    print('[API] cashPayment body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
  // PARTNER BOOKING FLOW APIs
  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

  /// POST /partner/bookings/{id}/verify-pin
  ///
  /// Partner verifies the 4-digit start PIN. Transitions accepted â†’ in_progress.
  static Future<Map<String, dynamic>> partnerVerifyStartPin({
    required String token,
    required int bookingId,
    required String pin,
  }) async {
    final url = ApiConstants.partnerVerifyPin(bookingId);
    print('[API] Calling partnerVerifyStartPin: $url');

    final endpoints = [url, url.replaceFirst('/api/', '/')];

    for (int i = 0; i < endpoints.length; i++) {
      try {
        final response = await http
            .post(
              Uri.parse(endpoints[i]),
              headers: _authHeaders(token),
              body: jsonEncode({'pin': pin}),
            )
            .timeout(const Duration(seconds: 30));

        print('[API] partnerVerifyStartPin status: ${response.statusCode}');
        print('[API] partnerVerifyStartPin body: ${response.body}');

        if (response.statusCode == 404 && i < endpoints.length - 1) continue;

        return jsonDecode(response.body) as Map<String, dynamic>;
      } on SocketException {
        if (i == endpoints.length - 1) rethrow;
      }
    }

    return {'success': false, 'message': 'Failed to verify PIN'};
  }

  /// POST /partner/bookings/{id}/complete
  ///
  /// Partner marks the service as complete. Transitions in_progress â†’ completed.
  static Future<Map<String, dynamic>> partnerCompleteService({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.partnerCompleteService(bookingId);
    print('[API] Calling partnerCompleteService: $url');

    final endpoints = [url, url.replaceFirst('/api/', '/')];

    for (int i = 0; i < endpoints.length; i++) {
      try {
        final response = await http
            .post(Uri.parse(endpoints[i]), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));

        print('[API] partnerCompleteService status: ${response.statusCode}');
        print('[API] partnerCompleteService body: ${response.body}');

        if (response.statusCode == 404 && i < endpoints.length - 1) continue;

        return jsonDecode(response.body) as Map<String, dynamic>;
      } on SocketException {
        if (i == endpoints.length - 1) rethrow;
      }
    }

    return {'success': false, 'message': 'Failed to complete service'};
  }

  /// GET /partner/bookings/{id}/invoice
  ///
  /// Download invoice data for a completed booking.
  static Future<Map<String, dynamic>> partnerGetInvoice({
    required String token,
    required int bookingId,
  }) async {
    final url = ApiConstants.partnerInvoice(bookingId);
    print('[API] Calling partnerGetInvoice: $url');

    final endpoints = [url, url.replaceFirst('/api/', '/')];

    for (int i = 0; i < endpoints.length; i++) {
      try {
        final response = await http
            .get(Uri.parse(endpoints[i]), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));

        print('[API] partnerGetInvoice status: ${response.statusCode}');

        if (response.statusCode == 404 && i < endpoints.length - 1) continue;

        return jsonDecode(response.body) as Map<String, dynamic>;
      } on SocketException {
        if (i == endpoints.length - 1) rethrow;
      }
    }

    return {'success': false, 'message': 'Failed to get invoice'};
  }

  /// POST /partner/professional-details/other-proof
  ///
  /// Upload other proof document (utility bill, bank statement, etc.)
  static Future<Map<String, dynamic>> uploadPartnerOtherProof({
    required String token,
    required File otherProof,
    String otherProofType = 'utility_bill',
  }) async {
    final url = ApiConstants.partnerOtherProof;
    print('[API] Calling uploadPartnerOtherProof: $url');

    final endpoints = [url, url.replaceFirst('/api/', '/')];

    for (int i = 0; i < endpoints.length; i++) {
      try {
        final request = http.MultipartRequest('POST', Uri.parse(endpoints[i]));
        request.headers.addAll({'Authorization': 'Bearer $token'});
        request.fields['other_proof_type'] = otherProofType;
        request.files.add(
          await http.MultipartFile.fromPath('other_proof', otherProof.path),
        );

        final streamed = await request.send().timeout(
          const Duration(seconds: 60),
        );
        final body = await streamed.stream.bytesToString();

        print('[API] uploadPartnerOtherProof status: ${streamed.statusCode}');
        print('[API] uploadPartnerOtherProof body: $body');

        if (streamed.statusCode == 404 && i < endpoints.length - 1) continue;

        return jsonDecode(body) as Map<String, dynamic>;
      } on SocketException {
        if (i == endpoints.length - 1) rethrow;
      }
    }

    return {'success': false, 'message': 'Failed to upload other proof'};
  }

  /// POST /partner/submit-profile
  ///
  /// Submit partner profile for verification/review.
  static Future<Map<String, dynamic>> submitPartnerProfile({
    required String token,
  }) async {
    final url = ApiConstants.partnerSubmitProfile;
    print('[API] Calling submitPartnerProfile: $url');

    final endpoints = [url, url.replaceFirst('/api/', '/')];

    for (int i = 0; i < endpoints.length; i++) {
      try {
        final response = await http
            .post(Uri.parse(endpoints[i]), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));

        print('[API] submitPartnerProfile status: ${response.statusCode}');
        print('[API] submitPartnerProfile body: ${response.body}');

        if (response.statusCode == 404 && i < endpoints.length - 1) continue;

        return jsonDecode(response.body) as Map<String, dynamic>;
      } on SocketException {
        if (i == endpoints.length - 1) rethrow;
      }
    }

    return {'success': false, 'message': 'Failed to submit profile'};
  }

  /// GET /partner/earnings-today
  ///
  /// Get partner's today earnings.
  static Future<Map<String, dynamic>> getPartnerEarningsToday({
    required String token,
  }) async {
    final url = ApiConstants.partnerEarningsToday;
    print('[API] Calling getPartnerEarningsToday: $url');

    final endpoints = [url, url.replaceFirst('/api/', '/')];

    for (int i = 0; i < endpoints.length; i++) {
      try {
        final response = await http
            .get(Uri.parse(endpoints[i]), headers: _authHeaders(token))
            .timeout(const Duration(seconds: 30));

        print('[API] getPartnerEarningsToday status: ${response.statusCode}');

        if (response.statusCode == 404 && i < endpoints.length - 1) continue;

        return jsonDecode(response.body) as Map<String, dynamic>;
      } on SocketException {
        if (i == endpoints.length - 1) rethrow;
      }
    }

    return {'success': false, 'message': 'Failed to get today earnings'};
  }

  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
  // LOCATION APIs
  // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

  /// POST /api/location/check-service-area
  ///
  /// Check if a location is within service area.
  static Future<Map<String, dynamic>> checkServiceArea({
    required double latitude,
    required double longitude,
  }) async {
    final url = ApiConstants.checkServiceArea;
    print('[API] Calling checkServiceArea: $url');

    final response = await http
        .post(
          Uri.parse(url),
          headers: _headers,
          body: jsonEncode({'latitude': latitude, 'longitude': longitude}),
        )
        .timeout(const Duration(seconds: 30));

    print('[API] checkServiceArea status: ${response.statusCode}');
    print('[API] checkServiceArea body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/location/service-areas
  ///
  /// Get all service areas.
  static Future<Map<String, dynamic>> getServiceAreas() async {
    final url = ApiConstants.serviceAreas;
    print('[API] Calling getServiceAreas: $url');

    final response = await http
        .get(Uri.parse(url), headers: _headers)
        .timeout(const Duration(seconds: 30));

    print('[API] getServiceAreas status: ${response.statusCode}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// POST /api/tickets
  ///
  /// Creates a support ticket for the authenticated user.
  static Future<Map<String, dynamic>> createTicket({
    required String token,
    required String subject,
    required String description,
  }) async {
    final url = '${ApiConstants.baseUrl}/api/tickets';
    final response = await http
        .post(
          Uri.parse(url),
          headers: _authHeaders(token),
          body: jsonEncode({'subject': subject, 'description': description}),
        )
        .timeout(const Duration(seconds: 30));
    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/user/notifications
  ///
  /// Fetches user notifications list using [token] as Bearer token.
  static Future<Map<String, dynamic>> getUserNotifications({
    required String token,
    int page = 1,
    int limit = 20,
  }) async {
    final url =
        '${ApiConstants.baseUrl}/api/user/notifications?page=$page&limit=$limit';
    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));
    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/partner/notifications
  ///
  /// Fetches partner notifications list using [token] as Bearer token.
  static Future<Map<String, dynamic>> getPartnerNotifications({
    required String token,
  }) async {
    final url = '${ApiConstants.baseUrl}/api/partner/notifications';
    print('[API] Calling getPartnerNotifications: $url');

    final response = await http
        .get(Uri.parse(url), headers: _authHeaders(token))
        .timeout(const Duration(seconds: 30));

    print('[API] getPartnerNotifications status: ${response.statusCode}');
    print('[API] getPartnerNotifications body: ${response.body}');

    return jsonDecode(response.body) as Map<String, dynamic>;
  }

  /// GET /api/home
  ///
  /// Fetches home screen data including FAQs.
  /// Uses plain Accept header â€” no Host override so the request routes
  /// correctly to apipronto.lioraparis.me.
  static Future<GetHome> getHome() async {
    final url = '${ApiConstants.baseUrl}/api/home';
    final response = await http
        .get(
          Uri.parse(url),
          headers: const {
            'Accept': 'application/json',
            'Content-Type': 'application/json',
          },
        )
        .timeout(const Duration(seconds: 30));
    return getHomeFromJson(response.body);
  }

  /// POST /api/auth/set-name
  ///
  /// Sets the name for a new user after OTP verification.
  static Future<SetNameModel> setName({
    required String phone,
    required String name,
  }) async {
    print('[API] Calling setName for phone: $phone');

    final body = jsonEncode({'phone': phone, 'name': name});

    final response = await http
        .post(Uri.parse(ApiConstants.setName), headers: _headers, body: body)
        .timeout(const Duration(seconds: 30));

    print('[API] setName status: ${response.statusCode}');
    print('[API] setName body: ${response.body}');

    return setNameModelFromJson(response.body);
  }

  /// POST /api/partner/auth/set-name
  ///
  /// Sets the name for a new partner after OTP verification.
  /// Returns token + onboarding_step to determine next onboarding screen.
  static Future<SetNameModel> partnerSetName({
    required String phone,
    required String name,
  }) async {
    print('[API] Calling partnerSetName for phone: $phone');

    final body = jsonEncode({'phone': phone, 'name': name});

    try {
      final response = await http
          .post(
            Uri.parse(ApiConstants.partnerSetName),
            headers: _headers,
            body: body,
          )
          .timeout(const Duration(seconds: 30));

      print('[API] partnerSetName status: ${response.statusCode}');
      print('[API] partnerSetName body: ${response.body}');

      final trimmed = response.body.trim();
      if (trimmed.isNotEmpty && trimmed.startsWith('{')) {
        return setNameModelFromJson(response.body);
      }
      return SetNameModel(
        success: false,
        message: 'Invalid server response (${response.statusCode}).',
      );
    } on SocketException {
      return SetNameModel(
        success: false,
        message: 'Network error. Please try again.',
      );
    } on http.ClientException {
      return SetNameModel(
        success: false,
        message: 'Connection error. Please try again.',
      );
    }
  }
}
