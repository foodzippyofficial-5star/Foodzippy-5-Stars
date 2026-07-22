import 'package:shared_preferences/shared_preferences.dart';

/// Handles local persistence of the auth token received after OTP verification.
enum AuthRole { user, partner }

class AuthStorage {
  static const _keyTokenLegacy = 'auth_token';
  static const _keyUserToken = 'auth_token_user';
  static const _keyPartnerToken = 'auth_token_partner';
  static const _keyCurrentRole = 'auth_role';

  static String _normalizeToken(String token) {
    final trimmed = token.trim();
    if (trimmed.toLowerCase().startsWith('bearer ')) {
      return trimmed.substring(7).trim();
    }
    return trimmed;
  }

  static String _roleToKey(AuthRole role) {
    return role == AuthRole.partner ? _keyPartnerToken : _keyUserToken;
  }

  static String _roleToString(AuthRole role) {
    return role == AuthRole.partner ? 'partner' : 'user';
  }

  static AuthRole? _stringToRole(String? role) {
    if (role == 'partner') return AuthRole.partner;
    if (role == 'user') return AuthRole.user;
    return null;
  }

  /// Persist currently active role to decide which token to use by default.
  static Future<void> setCurrentRole(AuthRole role) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_keyCurrentRole, _roleToString(role));
  }

  /// Read currently active role. Returns null if not set yet.
  static Future<AuthRole?> getCurrentRole() async {
    final prefs = await SharedPreferences.getInstance();
    return _stringToRole(prefs.getString(_keyCurrentRole));
  }

  /// Save the Bearer token locally.
  static Future<void> saveToken(String token, {AuthRole? role}) async {
    final prefs = await SharedPreferences.getInstance();
    final normalized = _normalizeToken(token);
    final resolvedRole = role ?? await getCurrentRole() ?? AuthRole.user;
    await prefs.setString(_roleToKey(resolvedRole), normalized);
    await prefs.setString(_keyTokenLegacy, normalized);
    await prefs.setString(_keyCurrentRole, _roleToString(resolvedRole));
  }

  /// Read token for [role]. If omitted, uses current role then legacy fallback.
  static Future<String?> getToken({AuthRole? role}) async {
    final prefs = await SharedPreferences.getInstance();
    final resolvedRole = role ?? await getCurrentRole();
    String? token;

    if (resolvedRole != null) {
      token = prefs.getString(_roleToKey(resolvedRole));
    } else {
      token = prefs.getString(_keyTokenLegacy);
    }

    if (token == null || token.trim().isEmpty) return null;
    final normalized = _normalizeToken(token);
    if (normalized != token) {
      if (resolvedRole != null) {
        await prefs.setString(_roleToKey(resolvedRole), normalized);
      }
      await prefs.setString(_keyTokenLegacy, normalized);
    }
    return normalized;
  }

  static Future<String?> getUserToken() => getToken(role: AuthRole.user);

  static Future<String?> getPartnerToken() => getToken(role: AuthRole.partner);

  /// Delete token for [role]. If omitted, clears token for current role.
  static Future<void> clearToken({AuthRole? role}) async {
    final prefs = await SharedPreferences.getInstance();
    final resolvedRole = role ?? await getCurrentRole();
    if (resolvedRole != null) {
      await prefs.remove(_roleToKey(resolvedRole));
    }
    await prefs.remove(_keyTokenLegacy);
  }

  /// Clears user + partner tokens and current role.
  static Future<void> clearAllTokens() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_keyUserToken);
    await prefs.remove(_keyPartnerToken);
    await prefs.remove(_keyTokenLegacy);
    await prefs.remove(_keyCurrentRole);
  }
}
