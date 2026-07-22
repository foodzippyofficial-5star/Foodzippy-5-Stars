import 'dart:ui';

import 'package:shared_preferences/shared_preferences.dart';

class AppLanguageService {
  AppLanguageService._();

  static const String _languageCodeKey = 'selected_language_code';

  static const Locale englishLocale = Locale('en');
  static const Locale hindiLocale = Locale('hi');

  static const List<Locale> supportedLocales = <Locale>[
    englishLocale,
    hindiLocale,
  ];

  static Future<Locale> loadSavedLocale() async {
    final prefs = await SharedPreferences.getInstance();
    final code = (prefs.getString(_languageCodeKey) ?? 'en').trim();
    if (code == hindiLocale.languageCode) {
      return hindiLocale;
    }
    return englishLocale;
  }

  static Future<void> saveLocale(Locale locale) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_languageCodeKey, locale.languageCode);
  }
}
