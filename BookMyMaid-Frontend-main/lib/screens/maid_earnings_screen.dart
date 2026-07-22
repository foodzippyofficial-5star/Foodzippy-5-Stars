import 'package:flutter/material.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/partner_earnings_models.dart' as earnings;
import 'package:maid_app/screens/maid_jobs_screen.dart';
import 'package:maid_app/screens/maid_profile_screen.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class MaidEarningsScreen extends StatefulWidget {
  const MaidEarningsScreen({super.key});

  @override
  State<MaidEarningsScreen> createState() => _MaidEarningsScreenState();
}

class _MaidEarningsScreenState extends State<MaidEarningsScreen> {
  static const Color primaryColor = Color(0xFF295CE8);

  bool _loading = true;
  String? _error;
  earnings.PartnerEarningsData? _data;

  @override
  void initState() {
    super.initState();
    _loadEarnings();
  }

  Future<void> _loadEarnings() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        setState(() {
          _error = 'maidEarnings.errors.missingToken'.tr();
          _loading = false;
        });
        return;
      }

      // Single unified API call
      final res = await AuthApi.getPartnerEarnings(token: token);

      if (res.success && res.data != null) {
        setState(() {
          _data = res.data;
          _loading = false;
        });
        return;
      }

      setState(() {
        _error = 'maidEarnings.errors.unableToLoad'.tr();
        _loading = false;
      });
    } catch (_) {
      setState(() {
        _error = 'maidEarnings.errors.failedToLoad'.tr();
        _loading = false;
      });
    }
  }

  /// Bar heights from API's bar_ratio (already 0–1)
  List<double> _weeklyHeights() {
    final days = _data?.weeklyEarningsOverview ?? <earnings.WeeklyEarningsDay>[];
    if (days.isEmpty) return List<double>.filled(7, 0.0);
    final heights = days.map((d) => d.barRatio.clamp(0.0, 1.0)).toList();
    while (heights.length < 7) {
      heights.add(0.0);
    }
    return heights.take(7).toList();
  }

  /// Day labels — prefer labels from API, fall back to localised strings
  List<String> _weekDayLabels() {
    final days = _data?.weeklyEarningsOverview ?? <earnings.WeeklyEarningsDay>[];
    if (days.length >= 7) {
      return days.take(7).map((d) => d.day.isNotEmpty ? d.day : '').toList();
    }
    return <String>[
      'maidEarnings.weekDays.mon'.tr(),
      'maidEarnings.weekDays.tue'.tr(),
      'maidEarnings.weekDays.wed'.tr(),
      'maidEarnings.weekDays.thu'.tr(),
      'maidEarnings.weekDays.fri'.tr(),
      'maidEarnings.weekDays.sat'.tr(),
      'maidEarnings.weekDays.sun'.tr(),
    ];
  }

  AppBar _appBar(BuildContext context) {
    return AppBar(
      backgroundColor: Colors.white,
      elevation: 0.5,
      leading: IconButton(
        icon: const Icon(Icons.arrow_back, color: Colors.black87),
        onPressed: () => Navigator.pop(context),
      ),
      centerTitle: true,
      title: Text(
        'maidEarnings.title'.tr(),
        style: GoogleFonts.inter(
          fontSize: 18,
          fontWeight: FontWeight.w700,
          color: primaryColor,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_loading) {
      return Scaffold(
        backgroundColor: const Color(0xFFF5F3FF),
        appBar: _appBar(context),
        body: AppSafeArea(
          bottomPadding: false,
          child: Center(child: SpinKitWave(color: primaryColor, size: 30.0)),
        ),
        bottomNavigationBar: AppBottomInset(child: _buildBottomNav()),
      );
    }

    if (_error != null) {
      return Scaffold(
        backgroundColor: const Color(0xFFF5F3FF),
        appBar: _appBar(context),
        body: AppSafeArea(
          bottomPadding: false,
          child: Center(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 24),
                  child: Text(
                    _error!,
                    textAlign: TextAlign.center,
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: Colors.black87,
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                ElevatedButton(
                  onPressed: _loadEarnings,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: primaryColor,
                    foregroundColor: Colors.white,
                  ),
                  child: Text('common.retry'.tr()),
                ),
              ],
            ),
          ),
        ),
        bottomNavigationBar: AppBottomInset(child: _buildBottomNav()),
      );
    }

    final summary = _data?.summary;
    final currency = summary?.currency ?? '₹';
    final total = summary?.totalBalance ?? 0;
    final week = summary?.thisWeek ?? 0;
    final month = summary?.thisMonth ?? 0;
    final weeklyData = _weeklyHeights();
    final weekDays = _weekDayLabels();
    final recentItems = _data?.recentPayments?.items ?? <earnings.EarningsPaymentItem>[];

    return Scaffold(
      backgroundColor: const Color(0xFFF5F3FF),
      appBar: _appBar(context),
      body: AppSafeArea(
        bottomPadding: false,
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              // ── Summary Card ────────────────────────────────────────────
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(20),
                decoration: BoxDecoration(
                  color: primaryColor,
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'maidEarnings.totalEarnings'.tr(),
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        color: Colors.white.withValues(alpha: 0.8),
                      ),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      '$currency$total',
                      style: GoogleFonts.inter(
                        fontSize: 30,
                        fontWeight: FontWeight.w800,
                        color: Colors.white,
                      ),
                    ),
                    const SizedBox(height: 16),
                    Row(
                      children: [
                        // This Week
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'maidEarnings.thisWeek'.tr(),
                                style: GoogleFonts.inter(
                                  fontSize: 12,
                                  color: Colors.white.withValues(alpha: 0.75),
                                ),
                              ),
                              const SizedBox(height: 4),
                              Text(
                                '$currency$week',
                                style: GoogleFonts.inter(
                                  fontSize: 18,
                                  fontWeight: FontWeight.w700,
                                  color: Colors.white,
                                ),
                              ),
                            ],
                          ),
                        ),
                        Container(
                          width: 1,
                          height: 36,
                          color: Colors.white.withValues(alpha: 0.3),
                        ),
                        // This Month
                        Expanded(
                          child: Padding(
                            padding: const EdgeInsets.only(left: 20),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'maidEarnings.thisMonth'.tr(),
                                  style: GoogleFonts.inter(
                                    fontSize: 12,
                                    color: Colors.white.withValues(alpha: 0.75),
                                  ),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  '$currency$month',
                                  style: GoogleFonts.inter(
                                    fontSize: 18,
                                    fontWeight: FontWeight.w700,
                                    color: Colors.white,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 20),

              // ── Weekly Overview Chart ────────────────────────────────────
              Text(
                'maidEarnings.weeklyOverview'.tr(),
                style: GoogleFonts.inter(
                  fontSize: 15,
                  fontWeight: FontWeight.w700,
                  color: Colors.black87,
                ),
              ),
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.fromLTRB(16, 16, 16, 8),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: Colors.pink.shade100),
                ),
                child: Column(
                  children: [
                    SizedBox(
                      height: 120,
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: List.generate(weekDays.length, (i) {
                          final barHeight =
                              (i < weeklyData.length ? weeklyData[i] : 0.0)
                                  .clamp(0.0, 1.0);
                          return Expanded(
                            child: Padding(
                              padding:
                                  const EdgeInsets.symmetric(horizontal: 4),
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.end,
                                children: [
                                  AnimatedContainer(
                                    duration: const Duration(milliseconds: 300),
                                    height: 100 * barHeight,
                                    width: 14,
                                    decoration: BoxDecoration(
                                      color:
                                          primaryColor.withValues(alpha: 0.8),
                                      borderRadius: BorderRadius.circular(6),
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          );
                        }),
                      ),
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: List.generate(weekDays.length, (i) {
                        return Expanded(
                          child: Text(
                            weekDays[i],
                            textAlign: TextAlign.center,
                            style: GoogleFonts.inter(
                              fontSize: 11,
                              color: Colors.black54,
                            ),
                          ),
                        );
                      }),
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 20),

              // ── Recent Payments ──────────────────────────────────────────
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    'maidEarnings.recentPayments'.tr(),
                    style: GoogleFonts.inter(
                      fontSize: 15,
                      fontWeight: FontWeight.w700,
                      color: Colors.black87,
                    ),
                  ),
                  TextButton(
                    onPressed: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => const MaidJobsScreen(initialTab: 2),
                        ),
                      );
                    },
                    child: Text(
                      'maidEarnings.viewAll'.tr(),
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                        color: primaryColor,
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              ..._buildPaymentItems(recentItems, currency),
              const SizedBox(height: 16),
            ],
          ),
        ),
      ),
      bottomNavigationBar: AppBottomInset(child: _buildBottomNav()),
    );
  }

  List<Widget> _buildPaymentItems(
    List<earnings.EarningsPaymentItem> items,
    String currency,
  ) {
    if (items.isEmpty) {
      return [
        Container(
          width: double.infinity,
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: BorderRadius.circular(12),
          ),
          child: Text(
            'maidEarnings.noRecentPayments'.tr(),
            style: GoogleFonts.inter(fontSize: 12, color: Colors.black54),
          ),
        ),
      ];
    }

    return items.take(5).map((p) {
      return Padding(
        padding: const EdgeInsets.only(bottom: 10),
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
          decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: BorderRadius.circular(12),
            boxShadow: [
              BoxShadow(
                color: Colors.black.withValues(alpha: 0.04),
                blurRadius: 6,
                offset: const Offset(0, 2),
              ),
            ],
          ),
          child: Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: primaryColor.withValues(alpha: 0.08),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: const Icon(
                  Icons.cleaning_services,
                  color: primaryColor,
                  size: 20,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      _paymentTitle(p),
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                        color: Colors.black87,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      '${_paymentStatus(p)} • ${_formatPaymentDate(p.date)}',
                      style: GoogleFonts.inter(
                        fontSize: 11,
                        color: Colors.black54,
                      ),
                    ),
                  ],
                ),
              ),
              Text(
                '$currency${p.amount ?? 0}',
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w700,
                  color: primaryColor,
                ),
              ),
            ],
          ),
        ),
      );
    }).toList();
  }

  String _paymentTitle(earnings.EarningsPaymentItem payment) {
    final service = (payment.service ?? '').trim();
    if (service.isNotEmpty) return service;

    final method = (payment.paymentMethod ?? '').trim();
    if (method.isEmpty) {
      return 'maidEarnings.paymentLabel'.tr(
        namedArgs: {'id': '${payment.id ?? '-'}'},
      );
    }
    return method
        .split('_')
        .where((p) => p.isNotEmpty)
        .map((p) => p[0].toUpperCase() + p.substring(1).toLowerCase())
        .join(' ');
  }

  String _paymentStatus(earnings.EarningsPaymentItem payment) {
    final status = (payment.status ?? '').trim();
    if (status.isEmpty) return 'maidEarnings.unknown'.tr();
    return status[0].toUpperCase() + status.substring(1).toLowerCase();
  }

  String _formatPaymentDate(String? raw) {
    if (raw == null || raw.trim().isEmpty) return '-';
    final parsed = DateTime.tryParse(raw.trim());
    if (parsed == null) return raw.trim();
    final months = <String>[
      'maidEarnings.months.jan'.tr(),
      'maidEarnings.months.feb'.tr(),
      'maidEarnings.months.mar'.tr(),
      'maidEarnings.months.apr'.tr(),
      'maidEarnings.months.may'.tr(),
      'maidEarnings.months.jun'.tr(),
      'maidEarnings.months.jul'.tr(),
      'maidEarnings.months.aug'.tr(),
      'maidEarnings.months.sep'.tr(),
      'maidEarnings.months.oct'.tr(),
      'maidEarnings.months.nov'.tr(),
      'maidEarnings.months.dec'.tr(),
    ];
    return '${parsed.day} ${months[parsed.month - 1]} ${parsed.year}';
  }

  // ── Bottom Nav ──────────────────────────────────────────────────────────────

  void _onNavTap(int index) {
    if (index == 2) return;
    if (index == 0) {
      Navigator.pushAndRemoveUntil(
        context,
        MaterialPageRoute(
          builder: (_) => const MaidHomeScreen(
            phone: '',
            name: '',
            services: <String>[],
            experience: '',
            availableDays: <String>[],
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
        MaterialPageRoute(
          builder: (_) => const MaidJobsScreen(initialTab: 0),
        ),
      );
      return;
    }
    if (index == 3) {
      Navigator.pushReplacement(
        context,
        MaterialPageRoute(
          builder: (_) => const MaidProfileScreen(name: '', phone: ''),
        ),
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
    final isSelected = index == 2;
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
