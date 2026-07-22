import '../api/api_constants.dart';

class ReverbConfig {
  static const String reverbCluster = String.fromEnvironment(
    'REVERB_CLUSTER',
    defaultValue: 'mt1',
  );

  static String get reverbAppKey => const String.fromEnvironment(
        'REVERB_KEY',
        defaultValue: 'REVERB_APP_KEY',
      );

  static String get reverbHost {
    final override = const String.fromEnvironment('REVERB_HOST');
    if (override.trim().isNotEmpty) return override.trim();
    return Uri.parse(ApiConstants.baseUrl).host;
  }

  static int get reverbPort {
    final override = const String.fromEnvironment('REVERB_PORT');
    return int.tryParse(override.trim()) ?? 8081;
  }

  static String get reverbScheme => const String.fromEnvironment(
        'REVERB_SCHEME',
        defaultValue: 'http',
      );

  static bool get useTLS {
    final scheme = reverbScheme.trim().toLowerCase();
    return scheme == 'https' || scheme == 'wss';
  }

  static String get authEndpoint => '${ApiConstants.baseUrl}/broadcasting/auth';

  static String get apiHostHeader => const String.fromEnvironment(
        'API_HOST_HEADER',
        defaultValue: 'api.prontobe.com',
      );
}
