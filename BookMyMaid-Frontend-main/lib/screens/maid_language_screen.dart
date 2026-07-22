import 'package:flutter/material.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/services/app_language_service.dart';

class MaidLanguageScreen extends StatefulWidget {
  const MaidLanguageScreen({super.key});

  @override
  State<MaidLanguageScreen> createState() => _MaidLanguageScreenState();
}

class _MaidLanguageScreenState extends State<MaidLanguageScreen> {
  static const primaryColor = Color(0xFFEFB700);
  String _selectedCode = AppLanguageService.englishLocale.languageCode;
  bool _didInitFromContext = false;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (_didInitFromContext) return;

    _selectedCode = context.locale.languageCode;
    _didInitFromContext = true;
  }

  Future<void> _selectLanguage(String languageCode) async {
    final locale = languageCode == AppLanguageService.hindiLocale.languageCode
        ? AppLanguageService.hindiLocale
        : AppLanguageService.englishLocale;

    setState(() {
      _selectedCode = languageCode;
    });

    await context.setLocale(locale);
    await AppLanguageService.saveLocale(locale);

    if (!mounted) return;
    Navigator.pop(context, locale.languageCode == 'hi' ? 'Hindi' : 'English');
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: primaryColor),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'maidLanguage.title'.tr(),
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: primaryColor,
          ),
        ),
        centerTitle: true,
      ),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'maidLanguage.choosePreferred'.tr(),
              style: GoogleFonts.inter(
                fontSize: 14,
                fontWeight: FontWeight.w500,
                color: Colors.black87,
              ),
            ),
            const SizedBox(height: 14),
            _buildLanguageTile(
              languageCode: 'en',
              label: 'maidLanguage.english'.tr(),
            ),
            const SizedBox(height: 10),
            _buildLanguageTile(
              languageCode: 'hi',
              label: 'maidLanguage.hindi'.tr(),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildLanguageTile({
    required String languageCode,
    required String label,
  }) {
    final isSelected = _selectedCode == languageCode;

    return InkWell(
      onTap: () => _selectLanguage(languageCode),
      borderRadius: BorderRadius.circular(12),
      child: Container(
        width: double.infinity,
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
        decoration: BoxDecoration(
          color: isSelected ? primaryColor.withOpacity(0.12) : Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: isSelected ? primaryColor : Colors.grey.shade300,
            width: isSelected ? 1.4 : 1,
          ),
        ),
        child: Row(
          children: [
            Expanded(
              child: Text(
                label,
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: Colors.black87,
                ),
              ),
            ),
            if (isSelected)
              const Icon(Icons.check_circle, color: primaryColor, size: 20),
          ],
        ),
      ),
    );
  }
}
