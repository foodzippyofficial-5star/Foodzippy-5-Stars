import 'dart:io';

import 'package:flutter/material.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:image_picker/image_picker.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/profileoverview_models.dart'
    as profile_overview_model;
import 'package:maid_app/screens/maid_availability_timings_screen.dart';
// import 'package:maid_app/screens/maid_bank_account_details_screen.dart'; // hidden from frontend
import 'package:maid_app/screens/maid_help_support_screen.dart';
import 'package:maid_app/screens/maid_language_screen.dart';
import 'package:maid_app/screens/maid_personal_info_screen.dart';
import 'package:maid_app/screens/maid_service_preferences_screen.dart';
import 'package:maid_app/screens/role_selection_screen.dart';
import 'package:maid_app/screens/maid_jobs_screen.dart';
import 'package:maid_app/screens/maid_earnings_screen.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/screens/partner_document_upload.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// MAID PROFILE SCREEN - My Profile
// ═══════════════════════════════════════════════════════════════════════════

class MaidProfileScreen extends StatefulWidget {
  final String name;
  final String phone;

  const MaidProfileScreen({super.key, required this.name, required this.phone});

  @override
  State<MaidProfileScreen> createState() => _MaidProfileScreenState();
}

class _MaidProfileScreenState extends State<MaidProfileScreen> {
  static const primaryColor = Color(0xFF6C63FF);
  static const goldColor = Color(0xFFEFB700);

  final ImagePicker _picker = ImagePicker();
  profile_overview_model.ProfileOverview? _overview;
  bool _loadingOverview = false;
  bool _uploadingProfilePhoto = false;
  String? _overviewError;

  @override
  void initState() {
    super.initState();
    _loadProfileOverview();
  }

  Future<void> _loadProfileOverview() async {
    setState(() {
      _loadingOverview = true;
      _overviewError = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        if (!mounted) return;
        setState(() {
          _loadingOverview = false;
          _overviewError = 'maidProfile.errors.missingToken'.tr();
        });
        return;
      }

      final response = await AuthApi.getPartnerProfileOverview(token: token);

      if (!mounted) return;
      setState(() {
        _overview = response;
        _loadingOverview = false;
        if (response.success != true && response.data == null) {
          _overviewError = 'maidProfile.errors.unableToLoad'.tr();
        }
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _loadingOverview = false;
        _overviewError = 'maidProfile.errors.failedToLoad'.tr();
      });
    }
  }

  void _showSnack(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  Future<void> _pickAndUploadProfilePhoto() async {
    if (_uploadingProfilePhoto) return;

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('maidProfile.errors.missingToken'.tr());
        return;
      }

      final XFile? image = await _picker.pickImage(
        source: ImageSource.gallery,
        imageQuality: 85,
        maxWidth: 1600,
        maxHeight: 1600,
      );

      if (image == null) return;

      if (!mounted) return;
      setState(() => _uploadingProfilePhoto = true);

      final response = await AuthApi.uploadPartnerProfilePhoto(
        token: token,
        photo: File(image.path),
      );

      if (!mounted) return;

      if (response['success'] == true) {
        _showSnack(response['message']?.toString() ?? 'Profile photo updated successfully');
        await _loadProfileOverview();
      } else {
        _showSnack(
          response['message']?.toString().isNotEmpty == true
              ? response['message'].toString()
              : 'Failed to upload profile photo',
        );
      }
    } catch (e) {
      _showSnack('Failed to upload profile photo: $e');
    } finally {
      if (!mounted) return;
      setState(() => _uploadingProfilePhoto = false);
    }
  }

  String _resolvedName() {
    final fromApi = (_overview?.data?.profile?.name ?? '').trim();
    final fromWidget = widget.name.trim();
    if (fromApi.isNotEmpty) return fromApi;
    if (fromWidget.isNotEmpty) return fromWidget;
    return '';
  }

  String _resolvedPhone() {
    final fromApi = (_overview?.data?.profile?.phone ?? '').trim();
    final fromWidget = widget.phone.trim();
    if (fromApi.isNotEmpty) return fromApi;
    if (fromWidget.isNotEmpty) return fromWidget;
    return '';
  }

  String? _resolvedPhotoUrl() {
    final raw = (_overview?.data?.profile?.photoUrl ?? '').trim();
    if (raw.isEmpty) return null;
    return ApiConstants.resolveStorageUrl(raw);
  }

  String _ratingLabel() {
    final rating = _overview?.data?.profile?.rating;
    final reviews = _overview?.data?.profile?.reviewsCount;
    final ratingText = rating == null ? '-' : rating.toStringAsFixed(1);
    final reviewsText = reviews == null ? '0' : reviews.toString();
    return '$ratingText ($reviewsText ${'maidProfile.reviews'.tr()})';
  }

  String _jobsDoneLabel() {
    final jobsDone = _overview?.data?.quickStats?.jobsDone;
    return jobsDone == null ? '0' : jobsDone.toString();
  }

  String _experienceLabel() {
    final exp = (_overview?.data?.quickStats?.experience ?? '').trim();
    return exp.isEmpty ? '-' : exp;
  }

  String _earningsLabel() {
    final value = _overview?.data?.quickStats?.earnings;
    final currency = (_overview?.data?.quickStats?.currency ?? '₹').trim();
    final symbol = currency.isNotEmpty ? currency : '₹';
    if (value == null) return '${symbol}0';
    final amount = value == value.truncateToDouble()
        ? value.toInt().toString()
        : value.toStringAsFixed(2);
    return '$symbol$amount';
  }

  List<profile_overview_model.AccountSetting> _settings() {
    final items = _overview?.data?.accountSettings;
    final list = (items != null && items.isNotEmpty)
        ? List<profile_overview_model.AccountSetting>.from(items)
            // Always hide Bank Account Details regardless of API response
            .where((item) {
              final k = (item.key ?? '').toLowerCase();
              final t = (item.title ?? '').toLowerCase();
              return !k.contains('bank') && !t.contains('bank');
            })
            .toList()
        : <profile_overview_model.AccountSetting>[
            profile_overview_model.AccountSetting(
              key: 'personal_information',
              title: 'maidProfile.settings.personalInformation'.tr(),
            ),
            profile_overview_model.AccountSetting(
              key: 'service_preferences',
              title: 'maidProfile.settings.servicePreferences'.tr(),
            ),
            profile_overview_model.AccountSetting(
              key: 'availability_timings',
              title: 'maidProfile.settings.availabilityTimings'.tr(),
            ),
            // profile_overview_model.AccountSetting(
            //   key: 'bank_account_details',
            //   title: 'maidProfile.settings.bankAccountDetails'.tr(),
            // ),
            profile_overview_model.AccountSetting(
              key: 'document_verification',
              title: 'maidProfile.settings.documentVerification'.tr(),
            ),
            profile_overview_model.AccountSetting(
              key: 'help_support',
              title: 'maidProfile.settings.helpSupport'.tr(),
            ),
          ];

    final hasLanguage = list.any((item) {
      final key = (item.key ?? '').toLowerCase();
      final title = (item.title ?? '').toLowerCase();
      return key.contains('language') || title.contains('language');
    });

    if (!hasLanguage) {
      list.add(
        profile_overview_model.AccountSetting(
          key: 'language',
          title: 'maidLanguage.title'.tr(),
        ),
      );
    }

    final hasLogout = list.any((item) {
      final key = (item.key ?? '').toLowerCase();
      final title = (item.title ?? '').toLowerCase();
      return key.contains('logout') || title.contains('logout');
    });

    if (!hasLogout) {
      list.add(
        profile_overview_model.AccountSetting(
          key: 'logout',
          title: 'maidProfile.settings.logout'.tr(),
        ),
      );
    }

    list.sort((a, b) {
      final aText =
          '${(a.key ?? '').toLowerCase()} ${(a.title ?? '').toLowerCase()}';
      final bText =
          '${(b.key ?? '').toLowerCase()} ${(b.title ?? '').toLowerCase()}';

      final aIsLogout = aText.contains('logout');
      final bIsLogout = bText.contains('logout');
      if (aIsLogout != bIsLogout) {
        return aIsLogout ? 1 : -1;
      }

      final aIsLanguage = aText.contains('language');
      final bIsLanguage = bText.contains('language');
      if (aIsLanguage != bIsLanguage) {
        return aIsLanguage ? 1 : -1;
      }

      return 0;
    });

    return list;
  }

  String _settingLabel(profile_overview_model.AccountSetting setting) {
    final key = (setting.key ?? '').toLowerCase();

    if (key.contains('personal')) {
      return 'maidProfile.settings.personalInformation'.tr();
    }
    if (key.contains('service')) {
      return 'maidProfile.settings.servicePreferences'.tr();
    }
    if (key.contains('availability') || key.contains('timing')) {
      return 'maidProfile.settings.availabilityTimings'.tr();
    }
    // if (key.contains('bank')) {
    //   return 'maidProfile.settings.bankAccountDetails'.tr();
    // }
    if (key.contains('document') || key.contains('verification')) {
      return 'maidProfile.settings.documentVerification'.tr();
    }
    if (key.contains('help') || key.contains('support')) {
      return 'maidProfile.settings.helpSupport'.tr();
    }
    if (key.contains('language')) {
      return 'maidLanguage.title'.tr();
    }
    if (key.contains('logout')) {
      return 'maidProfile.settings.logout'.tr();
    }

    final title = (setting.title ?? '').trim();
    return title.isEmpty ? 'maidProfile.settings.setting'.tr() : title;
  }

  IconData _iconForSetting(profile_overview_model.AccountSetting setting) {
    final key = (setting.key ?? '').toLowerCase();
    final title = (setting.title ?? '').toLowerCase();
    final text = '$key $title';

    if (text.contains('personal')) return Icons.person_outline;
    if (text.contains('service')) return Icons.cleaning_services_outlined;
    if (text.contains('availability') || text.contains('timing')) {
      return Icons.access_time_outlined;
    }
    if (text.contains('bank')) return Icons.account_balance_outlined;
    if (text.contains('document') || text.contains('verification')) {
      return Icons.verified_user_outlined;
    }
    if (text.contains('help') || text.contains('support')) {
      return Icons.help_outline;
    }
    if (text.contains('language')) return Icons.language_outlined;
    if (text.contains('logout')) return Icons.logout_outlined;
    return Icons.settings_outlined;
  }

  Future<void> _onSettingTap(
    profile_overview_model.AccountSetting setting,
  ) async {
    final key = (setting.key ?? '').toLowerCase();
    final title = (setting.title ?? '').toLowerCase();
    if (key.contains('personal') || title.contains('personal')) {
      final updated = await Navigator.push<bool>(
        context,
        MaterialPageRoute(
          builder: (_) => MaidPersonalInfoScreen(
            name: _resolvedName(),
            phone: _resolvedPhone(),
          ),
        ),
      );
      if (updated == true && mounted) {
        await _loadProfileOverview();
      }
      return;
    }

    if (key.contains('service') || title.contains('service')) {
      final updated = await Navigator.push<bool>(
        context,
        MaterialPageRoute(builder: (_) => const MaidServicePreferencesScreen()),
      );
      if (updated == true && mounted) {
        await _loadProfileOverview();
      }
      return;
    }

    if (key.contains('availability') || title.contains('timing')) {
      final updated = await Navigator.push<bool>(
        context,
        MaterialPageRoute(
          builder: (_) => const MaidAvailabilityTimingsScreen(),
        ),
      );
      if (updated == true && mounted) {
        await _loadProfileOverview();
      }
      return;
    }

    // if (key.contains('bank') || title.contains('bank')) {
    //   final updated = await Navigator.push<bool>(
    //     context,
    //     MaterialPageRoute(builder: (_) => const MaidBankAccountDetailsScreen()),
    //   );
    //   if (updated == true && mounted) {
    //     await _loadProfileOverview();
    //   }
    //   return;
    // }

    if (key.contains('document') || title.contains('verification')) {
      await Navigator.push<bool>(
        context,
        MaterialPageRoute(
          builder: (_) => const PartnerDocumentUpload(fromProfile: true),
        ),
      );
      return;
    }

    if (key.contains('help') || title.contains('support')) {
      await Navigator.push<void>(
        context,
        MaterialPageRoute(builder: (_) => const MaidHelpSupportScreen()),
      );
      return;
    }

    if (key.contains('language') || title.contains('language')) {
      final selectedLanguage = await Navigator.push<String>(
        context,
        MaterialPageRoute(builder: (_) => const MaidLanguageScreen()),
      );
      if (selectedLanguage != null && selectedLanguage.trim().isNotEmpty) {
        _showSnack(
          'maidLanguage.selectedMessage'.tr(
            namedArgs: {'language': selectedLanguage},
          ),
        );
      }
      return;
    }

    if (key.contains('logout') || title.contains('logout')) {
      await _handleLogout();
      return;
    }

    _showSnack('maidProfile.comingSoon'.tr());
  }

  Future<void> _handleLogout() async {
    final shouldLogout = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: Text(
          'maidProfile.logoutDialog.title'.tr(),
          style: GoogleFonts.inter(fontWeight: FontWeight.w700),
        ),
        content: Text(
          'maidProfile.logoutDialog.message'.tr(),
          style: GoogleFonts.inter(),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text(
              'maidProfile.logoutDialog.cancel'.tr(),
              style: GoogleFonts.inter(color: Colors.grey),
            ),
          ),
          TextButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text(
              'maidProfile.logoutDialog.confirm'.tr(),
              style: GoogleFonts.inter(
                color: primaryColor,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );

    if (shouldLogout != true) return;

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token != null && token.isNotEmpty) {
        await AuthApi.partnerLogout(token: token);
      } else {
        await AuthStorage.clearToken(role: AuthRole.partner);
      }

      if (mounted) {
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(builder: (_) => const RoleSelectionScreen()),
          (route) => false,
        );
      }
    } catch (e) {
      await AuthStorage.clearToken(role: AuthRole.partner);
      if (mounted) {
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(builder: (_) => const RoleSelectionScreen()),
          (route) => false,
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_loadingOverview) {
      return Scaffold(
        backgroundColor: Colors.white,
        body: Center(child: SpinKitWave(color: primaryColor, size: 36.0)),
      );
    }

    final imageUrl = _resolvedPhotoUrl();
    final settings = _settings();

    return Scaffold(
      backgroundColor: Colors.white,
      body: AppSafeArea(
        bottomPadding: false,
        child: SingleChildScrollView(
          child: Column(
            children: [
            if (_overviewError != null)
              Container(
                width: double.infinity,
                margin: const EdgeInsets.fromLTRB(16, 10, 16, 0),
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: Colors.red.shade50,
                  borderRadius: BorderRadius.circular(10),
                  border: Border.all(color: Colors.red.shade200),
                ),
                child: Row(
                  children: [
                    Expanded(
                      child: Text(
                        _overviewError!,
                        style: GoogleFonts.inter(
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                          color: Colors.red.shade700,
                        ),
                      ),
                    ),
                    TextButton(
                      onPressed: _loadProfileOverview,
                      child: Text('common.retry'.tr()),
                    ),
                  ],
                ),
              ),
            // ── Profile Header ────────────────────────────────────────────
            Stack(
              clipBehavior: Clip.none,
              alignment: Alignment.bottomCenter,
              children: [
                // Hero image full-width to top
                SizedBox(
                  width: double.infinity,
                  height: 280,
                  child: imageUrl != null
                      ? Image.network(
                          imageUrl,
                          fit: BoxFit.cover,
                          errorBuilder: (_, __, ___) => Container(
                            color: goldColor.withValues(alpha: 0.12),
                            child: const Icon(
                              Icons.person,
                              color: goldColor,
                              size: 80,
                            ),
                          ),
                        )
                      : Container(
                          color: goldColor.withValues(alpha: 0.12),
                          child: const Icon(
                            Icons.person,
                            color: goldColor,
                            size: 80,
                          ),
                        ),
                ),
                // Back button floating top-left over image
                Positioned(
                  top: MediaQuery.of(context).padding.top + 10,
                  left: 12,
                  child: GestureDetector(
                    onTap: () => Navigator.pop(context),
                    child: Container(
                      width: 36,
                      height: 36,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: Colors.white.withValues(alpha: 0.9),
                        border: Border.all(color: goldColor, width: 2),
                      ),
                      child: const Icon(
                        Icons.arrow_back,
                        color: goldColor,
                        size: 18,
                      ),
                    ),
                  ),
                ),
                // Upload profile photo button top-right
                Positioned(
                  top: MediaQuery.of(context).padding.top + 10,
                  right: 12,
                  child: GestureDetector(
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        // Upload button (top)
                        GestureDetector(
                          onTap: _uploadingProfilePhoto ? null : _pickAndUploadProfilePhoto,
                          child: Container(
                            width: 40,
                            height: 40,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: Colors.white.withValues(alpha: 0.92),
                              border: Border.all(color: primaryColor, width: 2),
                            ),
                            child: _uploadingProfilePhoto
                                ? SpinKitWave(color: primaryColor, size: 20.0)
                                : const Icon(
                                    Icons.file_upload_outlined,
                                    color: primaryColor,
                                    size: 20,
                                  ),
                          ),
                        ),

                        // Small spacing then delete button below upload
                        if (imageUrl != null) ...[
                          const SizedBox(height: 8),
                          GestureDetector(
                            onTap: _uploadingProfilePhoto
                                ? null
                                : () async {
                                    final confirm = await showDialog<bool>(
                                      context: context,
                                      builder: (_) => AlertDialog(
                                        title: Text(
                                          'Delete photo',
                                          style: GoogleFonts.inter(
                                              fontWeight: FontWeight.w700),
                                        ),
                                        content: Text(
                                          'Are you sure you want to delete your profile photo?',
                                        ),
                                        actions: [
                                          TextButton(
                                            onPressed: () => Navigator.pop(context, false),
                                            child: const Text('Cancel'),
                                          ),
                                          ElevatedButton(
                                            onPressed: () => Navigator.pop(context, true),
                                            style: ElevatedButton.styleFrom(backgroundColor: primaryColor),
                                            child: const Text('Delete', style: TextStyle(color: Colors.white)),
                                          ),
                                        ],
                                      ),
                                    );

                                    if (confirm != true) return;

                                    try {
                                      final token = await AuthStorage.getPartnerToken();
                                      if (token == null || token.trim().isEmpty) {
                                        _showSnack('Missing partner token.');
                                        return;
                                      }

                                      final res = await AuthApi.deletePartnerProfilePhoto(token: token);
                                      if (res['success'] == true) {
                                        _showSnack('Profile photo deleted.');
                                        await _loadProfileOverview();
                                      } else {
                                        _showSnack((res['message'] ?? 'Unable to delete photo.').toString());
                                      }
                                    } catch (e) {
                                      _showSnack('Failed to delete profile photo.');
                                    }
                                  },
                            child: Container(
                              width: 36,
                              height: 36,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                color: Colors.white.withValues(alpha: 0.92),
                                border: Border.all(color: Colors.redAccent, width: 1.2),
                              ),
                              child: const Icon(
                                Icons.delete_outline,
                                color: Colors.redAccent,
                                size: 18,
                              ),
                            ),
                          ),
                        ],
                      ],
                    ),
                  ),
                ),
                // Name + Rating pill overlapping bottom of image
                Positioned(
                  bottom: -40,
                  child: Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 40,
                      vertical: 12,
                    ),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(30),
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withValues(alpha: 0.12),
                          blurRadius: 10,
                          offset: const Offset(0, 3),
                        ),
                      ],
                    ),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          _resolvedName(),
                          style: GoogleFonts.inter(
                            fontSize: 18,
                            fontWeight: FontWeight.w700,
                            color: Colors.black87,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            const Icon(
                              Icons.star,
                              color: Colors.amber,
                              size: 14,
                            ),
                            const SizedBox(width: 4),
                            Text(
                              _ratingLabel(),
                              style: GoogleFonts.inter(
                                fontSize: 12,
                                color: Colors.black54,
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 58),
            // Stat cards row
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: Row(
                children: [
                  _buildStatCard(
                    'maidProfile.stats.jobsDone'.tr(),
                    _jobsDoneLabel(),
                  ),
                  const SizedBox(width: 10),
                  _buildStatCard(
                    'maidProfile.stats.experience'.tr(),
                    _experienceLabel(),
                  ),
                  const SizedBox(width: 10),
                  _buildStatCard(
                    'maidProfile.stats.earnings'.tr(),
                    _earningsLabel(),
                  ),
                ],
              ),
            ),

            const SizedBox(height: 16),

            // ── Account Settings ──────────────────────────────────────────
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'maidProfile.accountSettings'.tr(),
                    style: GoogleFonts.inter(
                      fontSize: 16,
                      fontWeight: FontWeight.w700,
                      color: Colors.black87,
                    ),
                  ),
                  const SizedBox(height: 10),
                  Container(
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: goldColor, width: 0.8),
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withValues(alpha: 0.04),
                          blurRadius: 6,
                          offset: const Offset(0, 2),
                        ),
                      ],
                    ),
                    child: Column(
                      children: [
                        for (int i = 0; i < settings.length; i++) ...[
                          _buildMenuTile(
                            context,
                            icon: _iconForSetting(settings[i]),
                            label: _settingLabel(settings[i]),
                            isLast: i == settings.length - 1,
                            showChevron:
                                !((settings[i].key ?? '')
                                        .toLowerCase()
                                        .contains('logout') ||
                                    (settings[i].title ?? '')
                                        .toLowerCase()
                                        .contains('logout')),
                            onTap: () => _onSettingTap(settings[i]),
                          ),
                          if (i != settings.length - 1) _buildDivider(),
                        ],
                      ],
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 24),
          ],
        ),
      ),
    ),
      bottomNavigationBar: AppBottomInset(child: _buildBottomNav()),
    );
  }

  Widget _buildStatCard(String label, String value) {
    return Expanded(
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 8),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: goldColor, width: 0.8),
        ),
        child: Column(
          children: [
            Text(
              label,
              style: GoogleFonts.inter(fontSize: 11, color: Colors.black54),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 4),
            Text(
              value,
              style: GoogleFonts.inter(
                fontSize: 15,
                fontWeight: FontWeight.w700,
                color: Colors.black87,
              ),
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildMenuTile(
    BuildContext context, {
    required IconData icon,
    required String label,
    required VoidCallback onTap,
    bool isLast = false,
    bool showChevron = true,
  }) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.vertical(
        top: Radius.zero,
        bottom: isLast ? const Radius.circular(14) : Radius.zero,
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        child: Row(
          children: [
            Container(
              width: 36,
              height: 36,
              decoration: BoxDecoration(
                color: Colors.transparent,
                shape: BoxShape.circle,
                border: Border.all(color: primaryColor, width: 1.5),
              ),
              child: Icon(icon, color: primaryColor, size: 18),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Text(
                label,
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w500,
                  color: Colors.black87,
                ),
              ),
            ),
            if (showChevron)
              const Icon(Icons.chevron_right, color: Colors.black38, size: 20),
          ],
        ),
      ),
    );
  }

  Widget _buildDivider() => const Divider(height: 1, indent: 16, endIndent: 16);

  void _onNavTap(int index) {
    if (index == 3) return;
    if (index == 0) {
      Navigator.pushAndRemoveUntil(
        context,
        MaterialPageRoute(
          builder: (_) => MaidHomeScreen(
            phone: widget.phone,
            name: widget.name,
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
      return;
    }
    if (index == 1) {
      Navigator.pushReplacement(
        context,
        MaterialPageRoute(builder: (_) => const MaidJobsScreen(initialTab: 0)),
      );
      return;
    }
    if (index == 2) {
      Navigator.pushReplacement(
        context,
        MaterialPageRoute(builder: (_) => const MaidEarningsScreen()),
      );
      return;
    }
  }

  Widget _buildNavItem(
    int index,
    IconData icon,
    IconData activeIcon,
    String labelKey,
  ) {
    final isSelected = index == 3;
    return GestureDetector(
      onTap: () => _onNavTap(index),
      behavior: HitTestBehavior.opaque,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 4),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              width: 36,
              height: 36,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: isSelected ? Colors.white : Colors.transparent,
              ),
              child: Icon(
                isSelected ? activeIcon : icon,
                color: isSelected ? const Color(0xFF7B61FF) : Colors.white,
                size: 20,
              ),
            ),
            const SizedBox(height: 3),
            Text(
              labelKey.tr(),
              style: GoogleFonts.inter(
                fontSize: 10,
                color: Colors.white,
                fontWeight: isSelected ? FontWeight.w600 : FontWeight.normal,
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildBottomNav() {
    return Container(
      color: Colors.white,
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
      child: Container(
        height: 65,
        decoration: BoxDecoration(
          color: const Color(0xFF7B61FF),
          borderRadius: BorderRadius.circular(35),
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceEvenly,
          children: [
            Expanded(
              child: _buildNavItem(
                0,
                Icons.home_outlined,
                Icons.home,
                'maidProfile.bottomNav.home',
              ),
            ),
            Expanded(
              child: _buildNavItem(
                1,
                Icons.work_outline,
                Icons.work,
                'maidProfile.bottomNav.myJobs',
              ),
            ),
            Expanded(
              child: _buildNavItem(
                2,
                Icons.currency_rupee,
                Icons.currency_rupee,
                'maidProfile.bottomNav.myEarnings',
              ),
            ),
            Expanded(
              child: _buildNavItem(
                3,
                Icons.person_outline,
                Icons.person,
                'maidProfile.bottomNav.profile',
              ),
            ),
          ],
        ),
      ),
    );
  }
}
