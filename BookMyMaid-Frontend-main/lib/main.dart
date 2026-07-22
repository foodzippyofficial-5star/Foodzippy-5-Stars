import 'package:flutter/material.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/services/app_language_service.dart';
import 'package:maid_app/screens/home_screen.dart';
import 'package:maid_app/screens/edit_profile_screen.dart';
import 'package:maid_app/screens/onboarding_screen.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/screens/partner_verification_status_screen.dart';
import 'package:maid_app/screens/role_selection_screen.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await EasyLocalization.ensureInitialized();

  final savedLocale = await AppLanguageService.loadSavedLocale();

  runApp(
    EasyLocalization(
      supportedLocales: AppLanguageService.supportedLocales,
      path: 'assets/translations',
      fallbackLocale: AppLanguageService.englishLocale,
      startLocale: savedLocale,
      saveLocale: true,
      child: const MyApp(),
    ),
  );
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  static const Color primaryPurple = Color(0xFF7D42F1);

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'app.title'.tr(),
      debugShowCheckedModeBanner: false,
      locale: context.locale,
      supportedLocales: context.supportedLocales,
      localizationsDelegates: context.localizationDelegates,
      theme: ThemeData(
        fontFamily: 'CenturyGothic',
        colorScheme: ColorScheme.fromSeed(
          seedColor: Color(0xFF7D42F1),
          primary: Color(0xFF7D42F1),
        ),
        textTheme: const TextTheme(
          displayLarge: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          displayMedium: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          displaySmall: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          headlineLarge: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          headlineMedium: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          headlineSmall: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          titleLarge: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          titleMedium: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
          titleSmall: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
          bodyLarge: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
          bodyMedium: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
          bodySmall: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
          labelLarge: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
          labelMedium: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
          labelSmall: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w400,
          ),
        ),
        useMaterial3: true,
      ),
      home: const SplashScreen(),
    );
  }
}

class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});

  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen> {
  late final Future<String> _sessionFuture; // 'home', 'edit_profile', 'login'
  String _partnerName = '';
  String _partnerPhone = '';

  @override
  void initState() {
    super.initState();
    _sessionFuture = _bootstrap();
  }

  Future<String> _bootstrap() async {
    final results = await Future.wait<dynamic>([
      _validateSession(),
      Future<void>.delayed(const Duration(seconds: 3)),
    ]);
    return results.first as String;
  }

  Future<String> _validateSession() async {
    final role = await AuthStorage.getCurrentRole();

    if (role == AuthRole.partner) {
      final partnerToken = await AuthStorage.getPartnerToken();
      if (partnerToken == null || partnerToken.isEmpty) return 'login';

      // Best-effort: load the partner's name/phone for the home header.
      // A failure here must NOT log the partner out.
      bool overviewOk = false;
      try {
        final overview = await AuthApi.getPartnerProfileOverview(
          token: partnerToken,
        );
        if (overview.success == true && overview.data != null) {
          overviewOk = true;
          _partnerName = (overview.data?.profile?.name ?? '').trim();
          _partnerPhone = (overview.data?.profile?.phone ?? '').trim();
        }
      } catch (_) {
        // Ignore — verification status is the primary routing signal.
      }

      // Primary routing signal: partner verification status.
      try {
        final status = await AuthApi.getPartnerVerificationStatus(
          token: partnerToken,
        );
        if (status.success == true && status.data != null) {
          final overall = (status.data?.overallStatus ?? '')
              .trim()
              .toLowerCase();
          final isVerified = status.data?.isVerified == true ||
              overall == 'verified';
          return isVerified ? 'partner_home' : 'partner_verification';
        }
      } catch (_) {
        // Ignore — fall through to the fallback below.
      }

      // Verification status unavailable. Keep the partner signed in if any
      // authenticated call succeeded; only force re-login when the session
      // looks genuinely invalid (every call failed).
      if (overviewOk) return 'partner_home';

      await AuthStorage.clearToken(role: AuthRole.partner);
      return 'login';
    }

    final userToken = await AuthStorage.getUserToken();
    if (userToken == null || userToken.isEmpty) return 'login';

    try {
      final profile = await AuthApi.getProfile(token: userToken);
      final hasValidData = profile['data'] != null;
      if (!hasValidData) {
        await AuthStorage.clearToken(role: AuthRole.user);
        return 'login';
      }

      // Check profile completion
      try {
        final completion = await AuthApi.getProfileCompletionStatus(
          token: userToken,
        );
        if (completion.data?.isComplete == false) return 'edit_profile';
      } catch (_) {
        // If completion check fails, default to home
      }

      return 'home';
    } catch (_) {
      await AuthStorage.clearToken(role: AuthRole.user);
      return 'login';
    }
  }

  @override
  Widget build(BuildContext context) {
    return FutureBuilder<String>(
      future: _sessionFuture,
      builder: (context, snapshot) {
        if (snapshot.connectionState != ConnectionState.done) {
          return const Scaffold(
            backgroundColor: Colors.white,
            body: Center(
              child: Image(
                image: AssetImage(
                  'assets/images/hand-drawn-cleaning-service-logo_52683-78852 1.png',
                ),
                width: 220,
                fit: BoxFit.contain,
              ),
            ),
          );
        }

        switch (snapshot.data) {
          case 'home':
            return const HomeScreen();
          case 'edit_profile':
            return const EditProfileScreen();
          case 'partner_home':
            return MaidHomeScreen(
              phone: _partnerPhone,
              name: _partnerName,
              services: const <String>[],
              experience: '',
              availableDays: const <String>[],
              timeSlot: '',
              workingArea: '',
              emergencyContact: '',
            );
          case 'partner_verification':
            return const PartnerVerificationStatusScreen();
          default:
            return const OnboardingScreen();
        }
      },
    );
  }
}
