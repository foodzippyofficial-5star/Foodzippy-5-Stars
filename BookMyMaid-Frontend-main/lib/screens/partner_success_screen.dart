import 'package:flutter/material.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:google_fonts/google_fonts.dart';
import 'dart:math' as math;
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/models/getMainDashboard_models.dart';
import 'package:maid_app/api/models/listallservices_models.dart'
    as services_model;
import 'package:maid_app/api/models/Partnergetprofile_models.dart'
    as partner_profile_model;
import 'package:maid_app/api/models/getjobrequests_models.dart'
    as job_requests_model;
import 'package:maid_app/api/models/getmyjobs_models.dart' as my_jobs_model;
import 'package:maid_app/api/models/getnearbyjobs_models.dart'
    as nearby_jobs_model;
import 'package:maid_app/screens/getupcomingjobs_models.dart'
    as upcoming_jobs_model;
import 'package:maid_app/screens/partner_verification_status_screen.dart';
import 'package:maid_app/screens/maid_jobs_screen.dart';
import 'package:maid_app/screens/maid_earnings_screen.dart';
import 'package:maid_app/screens/maid_profile_screen.dart';
import 'package:maid_app/screens/partner_job_details_screen.dart';
import 'package:maid_app/screens/partner_ongoing_job_screen.dart';
import 'package:maid_app/screens/maid_language_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER SUCCESS SCREEN - Profile Submission Confirmation
// ═══════════════════════════════════════════════════════════════════════════
//
// Shows success animation and confirmation message after document upload
// Partner clicks "Go to Dashboard" to proceed to main dashboard

class PartnerSuccessScreen extends StatefulWidget {
  final String phone;
  final String name;
  final List<String> services;
  final String experience;
  final List<String> availableDays;
  final String timeSlot;
  final String workingArea;
  final String emergencyContact;

  const PartnerSuccessScreen({
    super.key,
    required this.phone,
    required this.name,
    required this.services,
    required this.experience,
    required this.availableDays,
    required this.timeSlot,
    required this.workingArea,
    required this.emergencyContact,
  });

  @override
  State<PartnerSuccessScreen> createState() => _PartnerSuccessScreenState();
}

class _PartnerSuccessScreenState extends State<PartnerSuccessScreen>
    with SingleTickerProviderStateMixin {
  static const primaryColor = Color(0xFF7D42F1);

  late AnimationController _animationController;
  late Animation<double> _scaleAnimation;
  late Animation<double> _fadeAnimation;

  @override
  void initState() {
    super.initState();

    // Initialize animation controller
    _animationController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1200),
    );

    // Scale animation for the icon (bounce effect)
    _scaleAnimation = Tween<double>(begin: 0.0, end: 1.0).animate(
      CurvedAnimation(parent: _animationController, curve: Curves.elasticOut),
    );

    // Fade in animation for text
    _fadeAnimation = Tween<double>(begin: 0.0, end: 1.0).animate(
      CurvedAnimation(
        parent: _animationController,
        curve: const Interval(0.3, 1.0, curve: Curves.easeIn),
      ),
    );

    // Start animation
    _animationController.forward();
  }

  @override
  void dispose() {
    _animationController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: primaryColor,
      body: AppSafeArea(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
          // ═══════════════════════════════════════════════════════════════
          // ANIMATED SUCCESS ICON
          // ═══════════════════════════════════════════════════════════════
          AnimatedBuilder(
            animation: _animationController,
            builder: (context, child) {
              return Transform.scale(
                scale: _scaleAnimation.value,
                child: Container(
                  width: 180,
                  height: 180,
                  decoration: BoxDecoration(
                    color: Colors.white,
                    shape: BoxShape.circle,
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(0.1),
                        blurRadius: 20,
                        spreadRadius: 5,
                      ),
                    ],
                  ),
                  child: Center(
                    child: Container(
                      width: 140,
                      height: 140,
                      decoration: const BoxDecoration(
                        color: primaryColor,
                        shape: BoxShape.circle,
                      ),
                      child: const Icon(
                        Icons.celebration,
                        size: 70,
                        color: Colors.white,
                      ),
                    ),
                  ),
                ),
              );
            },
          ),

          const SizedBox(height: 40),

          // ═══════════════════════════════════════════════════════════════
          // SUCCESS MESSAGE
          // ═══════════════════════════════════════════════════════════════
          FadeTransition(
            opacity: _fadeAnimation,
            child: Column(
              children: [
                Text(
                  'partnerHome.success.profileSubmitted'.tr(),
                  textAlign: TextAlign.center,
                  style: GoogleFonts.inter(
                    fontSize: 26,
                    fontWeight: FontWeight.w700,
                    color: Colors.white,
                    height: 1.3,
                  ),
                ),
                const SizedBox(height: 20),
                Text(
                  'partnerHome.success.profileUnderReview'.tr(),
                  textAlign: TextAlign.center,
                  style: GoogleFonts.inter(
                    fontSize: 15,
                    fontWeight: FontWeight.w400,
                    color: Colors.white.withOpacity(0.9),
                    height: 1.5,
                  ),
                ),
              ],
            ),
          ),

          const Spacer(),

          // ═══════════════════════════════════════════════════════════════
          // GO TO DASHBOARD BUTTON
          // ═══════════════════════════════════════════════════════════════
          FadeTransition(
            opacity: _fadeAnimation,
            child: SizedBox(
              width: double.infinity,
              height: 52,
              child: ElevatedButton(
                onPressed: () {
                  // Navigate to Partner Dashboard
                  Navigator.of(context).pushAndRemoveUntil(
                    MaterialPageRoute(
                      builder: (context) => MaidHomeScreen(
                        phone: widget.phone,
                        name: widget.name,
                        services: widget.services,
                        experience: widget.experience,
                        availableDays: widget.availableDays,
                        timeSlot: widget.timeSlot,
                        workingArea: widget.workingArea,
                        emergencyContact: widget.emergencyContact,
                      ),
                    ),
                    (route) => false,
                  );
                },
                style: ElevatedButton.styleFrom(
                  backgroundColor: Colors.white,
                  foregroundColor: primaryColor,
                  elevation: 0,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(30),
                  ),
                ),
                child: Text(
                  'partnerHome.success.goToDashboard'.tr(),
                  style: GoogleFonts.inter(
                    fontSize: 16,
                    fontWeight: FontWeight.w600,
                    color: primaryColor,
                  ),
                ),
              ),
            ),
          ),

          const SizedBox(height: 40),
        ],
      ),
      )
    );
  }
}

// ═══════════════════════════════════════════════════════════════════════════
// MAID HOME SCREEN - Verification-gated Partner Dashboard
// ═══════════════════════════════════════════════════════════════════════════

// Keep alias for backward compatibility
typedef PartnerDashboardPendingScreen = MaidHomeScreen;

class MaidHomeScreen extends StatefulWidget {
  final String phone;
  final String name;
  final List<String> services;
  final String experience;
  final List<String> availableDays;
  final String timeSlot;
  final String workingArea;
  final String emergencyContact;

  const MaidHomeScreen({
    super.key,
    required this.phone,
    required this.name,
    required this.services,
    required this.experience,
    required this.availableDays,
    required this.timeSlot,
    required this.workingArea,
    required this.emergencyContact,
  });

  @override
  State<MaidHomeScreen> createState() => _MaidHomeScreenState();
}

class _MaidHomeScreenState extends State<MaidHomeScreen> {
  static const primaryColor = Color(0xFF7B61FF);
  static const _gradientEnd = Color(0xFF9F7AEA);
  static const _headerBg = Color(0xFFEEE3EF);
  static const _cardBorder = Color(0xFFE9D5FF);
  static const _greenStatus = Color(0xFF22C55E);
  static const _textPrimary = Color(0xFF1A1A1A);
  static const _textSecondary = Color(0xFF6B7280);
  static const double _defaultLatitude = 19.0760;
  static const double _defaultLongitude = 72.8777;
  static const bool _defaultOnlineStatus = true;

  bool _isVerificationApproved = false;
  int _selectedBottomIndex = 0;
  GetMainDashboard? _dashboard;
  List<job_requests_model.Datum> _jobRequests = <job_requests_model.Datum>[];
  List<nearby_jobs_model.Datum> _nearbyJobs = <nearby_jobs_model.Datum>[];
  List<upcoming_jobs_model.Datum> _upcomingJobs = <upcoming_jobs_model.Datum>[];
  List<my_jobs_model.Datum> _myUpcomingJobs = <my_jobs_model.Datum>[];
  final Set<String> _selectedServiceNames = <String>{};
  final Map<int, upcoming_jobs_model.Datum> _optimisticUpcomingById =
      <int, upcoming_jobs_model.Datum>{};
  bool _loadingDashboard = false;
  String? _dashboardError;
  final Set<int> _acceptingBookingIds = <int>{};
  final Set<int> _rejectingBookingIds = <int>{};

  @override
  void initState() {
    super.initState();
    _loadDashboard();
  }

  Future<void> _updateLocationStatus(String token) async {
    try {
      final res = await AuthApi.updatePartnerLocation(
        token: token,
        latitude: _defaultLatitude,
        longitude: _defaultLongitude,
        isOnline: _defaultOnlineStatus,
      );
      print('[MaidHomeScreen] updatePartnerLocation response: $res');
    } catch (e) {
      print('[MaidHomeScreen] updatePartnerLocation failed: $e');
    }
  }

  Future<void> _loadDashboard() async {
    setState(() {
      _loadingDashboard = true;
      _dashboardError = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        setState(() {
          _dashboardError = 'partnerHome.errors.missingPartnerToken'.tr();
          _loadingDashboard = false;
        });
        return;
      }

      // Best-effort location sync; do not block dashboard rendering on failure.
      await _updateLocationStatus(token);

      final partner_profile_model.GetProfile partnerProfile =
          await AuthApi.getPartnerProfile(token: token);
      final availableServices = await _loadAllServices(token);
      final response = await AuthApi.getPartnerDashboard(token: token);
      final jobRequests = await AuthApi.getPartnerJobRequests(token: token);
      final nearbyJobs = await AuthApi.getPartnerNearbyJobs(token: token);
      final upcomingJobs = await AuthApi.getPartnerUpcomingJobs(token: token);
      final myUpcomingJobs = await AuthApi.getPartnerMyJobs(
        token: token,
        tab: 'upcoming',
      );
      if (response.success == true) {
        final verification = response.data?.verificationStatus;
        final selectedServiceNames = _resolveSelectedServiceNames(
          partnerProfile.data?.services ?? <int>[],
          availableServices,
        );
        final serverUpcomingIds = <int>{};
        for (final job
            in (upcomingJobs.data ?? <upcoming_jobs_model.Datum>[])) {
          final id = job.id;
          if (id != null && id > 0) {
            serverUpcomingIds.add(id);
          }
        }
        for (final job in (myUpcomingJobs.data ?? <my_jobs_model.Datum>[])) {
          final id = job.bookingId;
          if (id != null && id > 0) {
            serverUpcomingIds.add(id);
          }
        }

        setState(() {
          _dashboard = response;
          _jobRequests = jobRequests.data ?? <job_requests_model.Datum>[];
          _nearbyJobs = nearbyJobs.data ?? <nearby_jobs_model.Datum>[];
          _upcomingJobs = upcomingJobs.data ?? <upcoming_jobs_model.Datum>[];
          _myUpcomingJobs = myUpcomingJobs.data ?? <my_jobs_model.Datum>[];
          _selectedServiceNames
            ..clear()
            ..addAll(selectedServiceNames);
          _optimisticUpcomingById.removeWhere(
            (bookingId, _) => serverUpcomingIds.contains(bookingId),
          );
          _isVerificationApproved = _canAccessHome(verification);
          _loadingDashboard = false;
        });
      } else {
        // API responded but returned success: false — partner is pending
        // verification or not yet approved. Show verification pending view
        // rather than a hard error so new partners see meaningful UI.
        setState(() {
          _isVerificationApproved = false;
          _loadingDashboard = false;
        });
      }
    } catch (e) {
      setState(() {
        _dashboardError = 'partnerHome.errors.failedToLoadDashboard'.tr();
        _loadingDashboard = false;
      });
    }
  }

  Future<List<services_model.Datum>> _loadAllServices(String token) async {
    const pageSize = 100;
    const maxPages = 20;

    final services = <services_model.Datum>[];
    final seenIds = <int>{};

    for (var page = 1; page <= maxPages; page++) {
      final result = await AuthApi.getServices(
        token: token,
        page: page,
        limit: pageSize,
      );

      final pageData = result.data ?? const <services_model.Datum>[];
      if (pageData.isEmpty) {
        break;
      }

      for (final service in pageData) {
        final id = service.id;
        if (id != null && seenIds.add(id)) {
          services.add(service);
        }
      }

      final lastPage = result.pagination?.lastPage;
      final currentPage = result.pagination?.currentPage ?? page;
      if (lastPage != null) {
        if (currentPage >= lastPage) {
          break;
        }
        continue;
      }

      if (pageData.length < pageSize) {
        break;
      }
    }

    return services;
  }

  Set<String> _resolveSelectedServiceNames(
    List<int> selectedServiceIds,
    List<services_model.Datum> availableServices,
  ) {
    if (selectedServiceIds.isEmpty || availableServices.isEmpty) {
      return <String>{};
    }

    final serviceById = <int, services_model.Datum>{};
    for (final service in availableServices) {
      final id = service.id;
      if (id != null) {
        serviceById[id] = service;
      }
    }

    final resolvedNames = <String>{};
    for (final id in selectedServiceIds) {
      final name = serviceById[id]?.name?.trim() ?? '';
      if (name.isNotEmpty) {
        resolvedNames.add(name.toLowerCase());
      }
    }

    return resolvedNames;
  }

  Future<void> _acceptBookingFromHome(int bookingId) async {
    if (bookingId <= 0 || _acceptingBookingIds.contains(bookingId)) return;

    setState(() => _acceptingBookingIds.add(bookingId));

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('partnerHome.errors.missingPartnerToken'.tr());
        return;
      }

      final response = await AuthApi.acceptPartnerBooking(
        token: token,
        bookingId: bookingId,
      );

      final responseData = response['data'];
      final acceptedStatus = (responseData is Map<String, dynamic>)
          ? (responseData['status'] ?? '').toString().toLowerCase().trim()
          : '';
      final acceptedBookingId = (responseData is Map<String, dynamic>)
          ? ((responseData['booking_id'] is num)
                ? (responseData['booking_id'] as num).toInt()
                : int.tryParse(
                        (responseData['booking_id'] ?? '').toString().trim(),
                      ) ??
                      bookingId)
          : bookingId;

      final success =
          response['success'] == true ||
          response['status'] == 'success' ||
          response['status'] == 'accepted' ||
          acceptedStatus == 'accepted';

      if (success) {
        nearby_jobs_model.Datum? matchedNearby;
        for (final req in _nearbyJobs) {
          if ((req.bookingId ?? 0) == bookingId) {
            matchedNearby = req;
            break;
          }
        }

        final optimisticId = acceptedBookingId > 0
            ? acceptedBookingId
            : bookingId;
        if (matchedNearby != null && optimisticId > 0 && mounted) {
          final mapped = _mapNearbyToUpcomingJob(matchedNearby);
          setState(() {
            _optimisticUpcomingById[optimisticId] = upcoming_jobs_model.Datum(
              id: optimisticId,
              customerName: mapped.customerName,
              service: mapped.service,
              location: mapped.location,
              scheduledDate: mapped.scheduledDate,
              duration: mapped.duration,
              amount: mapped.amount,
              customerContact: mapped.customerContact,
              timeSlot: mapped.timeSlot,
            );
          });
        }

        _showSnack('partnerHome.messages.jobAccepted'.tr());
        await _loadDashboard();
        if (!mounted) return;
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (_) => PartnerOngoingJobScreen(
              bookingId: acceptedBookingId > 0 ? acceptedBookingId : bookingId,
            ),
          ),
        );
        return;
      }

      _showSnack(
        (response['message'] ?? 'partnerHome.messages.unableToAcceptJob'.tr())
            .toString(),
      );
    } catch (e) {
      _showSnack('partnerHome.messages.failedToAcceptJob'.tr());
    } finally {
      if (!mounted) return;
      setState(() => _acceptingBookingIds.remove(bookingId));
    }
  }

  Future<void> _openRejectReasonDialog(int bookingId) async {
    if (bookingId <= 0 || _rejectingBookingIds.contains(bookingId)) return;

    final controller = TextEditingController();
    final submittedReason = await showDialog<String>(
      context: context,
      barrierDismissible: true,
      builder: (context) {
        return AlertDialog(
          title: Text(
            'partnerHome.dialogs.rejectJob.title'.tr(),
            style: GoogleFonts.inter(fontWeight: FontWeight.w700),
          ),
          content: TextField(
            controller: controller,
            maxLines: 4,
            minLines: 3,
            textInputAction: TextInputAction.done,
            decoration: InputDecoration(
              hintText: 'partnerHome.dialogs.rejectJob.reasonHint'.tr(),
              border: OutlineInputBorder(),
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context),
              child: Text(
                'partnerHome.common.cancel'.tr(),
                style: GoogleFonts.inter(color: Colors.black54),
              ),
            ),
            ElevatedButton(
              onPressed: () {
                final reason = controller.text.trim();
                if (reason.isEmpty) {
                  ScaffoldMessenger.of(this.context).showSnackBar(
                    SnackBar(
                      content: Text(
                        'partnerHome.dialogs.rejectJob.reasonRequired'.tr(),
                      ),
                    ),
                  );
                  return;
                }
                Navigator.pop(context, reason);
              },
              style: ElevatedButton.styleFrom(backgroundColor: primaryColor),
              child: Text(
                'partnerHome.actions.reject'.tr(),
                style: GoogleFonts.inter(color: Colors.white),
              ),
            ),
          ],
        );
      },
    );

    controller.dispose();

    final reason = (submittedReason ?? '').trim();
    if (reason.isEmpty) return;

    await _rejectBookingFromHome(bookingId: bookingId, reason: reason);
  }

  Future<void> _rejectBookingFromHome({
    required int bookingId,
    required String reason,
  }) async {
    if (bookingId <= 0 || _rejectingBookingIds.contains(bookingId)) return;

    setState(() => _rejectingBookingIds.add(bookingId));

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('partnerHome.errors.missingPartnerToken'.tr());
        return;
      }

      final response = await AuthApi.rejectPartnerBooking(
        token: token,
        bookingId: bookingId,
        reason: reason,
      );

      final responseData = response['data'];
      final rejectedStatus = (responseData is Map<String, dynamic>)
          ? (responseData['status'] ?? '').toString().toLowerCase().trim()
          : '';

      final success =
          response['success'] == true ||
          response['status'] == 'success' ||
          response['status'] == 'rejected' ||
          rejectedStatus == 'rejected';

      if (success) {
        _showSnack('partnerHome.messages.jobRejectedSuccessfully'.tr());
        await _loadDashboard();
        return;
      }

      _showSnack(
        (response['message'] ?? 'partnerHome.messages.unableToRejectJob'.tr())
            .toString(),
      );
    } catch (_) {
      _showSnack('partnerHome.messages.failedToRejectJob'.tr());
    } finally {
      if (!mounted) return;
      setState(() => _rejectingBookingIds.remove(bookingId));
    }
  }

  void _showSnack(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  String _resolvedProfileName() {
    final fromDashboard = (_dashboard?.data?.profile?.name ?? '').trim();
    final fromWidget = widget.name.trim();
    if (fromDashboard.isNotEmpty) return fromDashboard;
    if (fromWidget.isNotEmpty) return fromWidget;
    return 'partnerHome.partner'.tr();
  }

  bool _canAccessHome(VerificationStatus? verification) {
    if (_dashboard?.data?.profile?.isVerified == true) return true;

    if (verification == null) return false;

    if (verification.isVerified == true) return true;

    const approvedStatuses = {'approved', 'verified', 'completed', 'active'};
    final status = (verification.status ?? '').trim().toLowerCase();
    if (approvedStatuses.contains(status)) return true;

    final bannerType = (verification.banner?.type ?? '')
        .toString()
        .trim()
        .toLowerCase();
    if (approvedStatuses.contains(bannerType)) return true;

    final bannerTitle = (verification.banner?.title ?? '')
        .toString()
        .trim()
        .toLowerCase();
    if (approvedStatuses.contains(bannerTitle)) return true;

    return false;
  }

  @override
  Widget build(BuildContext context) {
    final profileName = _dashboard?.data?.profile?.name ?? widget.name;

    return Scaffold(
      backgroundColor: const Color(0xFFF6F2FF),
      body: AppSafeArea(
        bottomPadding: !_isVerificationApproved,
        child: Column(
          children: [
            // ═════════════════════════════════════════════════════════════
            // HEADER
            // ═════════════════════════════════════════════════════════════
            Container(
              padding: const EdgeInsets.fromLTRB(20, 20, 20, 22),
              decoration: const BoxDecoration(
                color: _headerBg,
                borderRadius: BorderRadius.only(
                  bottomLeft: Radius.circular(28),
                  bottomRight: Radius.circular(28),
                ),
              ),
              child: Column(
                children: [
                  // Top Row: Avatar + Text
                  Row(
                      children: [
                      Container(
                        width: 56,
                        height: 56,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: primaryColor.withOpacity(0.15),
                          border: Border.all(color: primaryColor, width: 2),
                        ),
                        child: ClipOval(
                          child: Builder(builder: (context) {
                            final raw = (_dashboard?.data?.profile?.photoUrl ?? '').trim();
                            if (raw.isEmpty) {
                              return const Icon(
                                Icons.person,
                                color: primaryColor,
                                size: 30,
                              );
                            }
                            final url = ApiConstants.resolveStorageUrl(raw);
                            return Image.network(
                              url,
                              fit: BoxFit.cover,
                              width: 56,
                              height: 56,
                              errorBuilder: (c, e, s) => const Icon(
                                Icons.person,
                                color: primaryColor,
                                size: 30,
                              ),
                            );
                          }),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'partnerHome.helloName'.tr(
                                namedArgs: {'name': profileName},
                              ),
                              style: GoogleFonts.nunito(
                                fontSize: 22,
                                fontWeight: FontWeight.w800,
                                color: Colors.black,
                              ),
                            ),
                          ],
                        ),
                      ),
                      Tooltip(
                        message: 'Change language',
                        child: InkWell(
                          onTap: () {
                            Navigator.push(
                              context,
                              MaterialPageRoute(
                                builder: (_) => const MaidLanguageScreen(),
                              ),
                            );
                          },
                          borderRadius: BorderRadius.circular(999),
                          child: Container(
                            width: 42,
                            height: 42,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: primaryColor.withOpacity(0.12),
                              border: Border.all(
                                color: primaryColor.withOpacity(0.4),
                              ),
                            ),
                            child: const Icon(
                              Icons.language_outlined,
                              color: primaryColor,
                              size: 22,
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),

            // ═════════════════════════════════════════════════════════════
            // BODY CONTENT (verification gated)
            // ═════════════════════════════════════════════════════════════
            Expanded(
              child: AnimatedSwitcher(
                duration: const Duration(milliseconds: 300),
                child: _loadingDashboard
                    ? Center(child: SpinKitWave(color: primaryColor, size: 30.0))
                    : _dashboardError != null
                    ? _buildErrorState()
                    : (_isVerificationApproved
                          ? _buildHomeView()
                          : _buildVerificationView()),
              ),
            ),
          ],
        ),
      ),
      // ═══════ BOTTOM NAV (verified partners only) ═══════
      bottomNavigationBar: _isVerificationApproved
          ? AppBottomInset(child: _buildBottomNav())
          : null,
    );
  }

  void _onNavTap(int index) {
    if (index == 0) {
      setState(() => _selectedBottomIndex = 0);
      return;
    }
    if (index == 1) {
      Navigator.push(
        context,
        MaterialPageRoute(
          builder: (context) => const MaidJobsScreen(initialTab: 0),
        ),
      );
      return;
    }
    if (index == 2) {
      Navigator.push(
        context,
        MaterialPageRoute(builder: (context) => const MaidEarningsScreen()),
      );
      return;
    }
    if (index == 3) {
      Navigator.push(
        context,
        MaterialPageRoute(
          builder: (context) => MaidProfileScreen(
            name: _resolvedProfileName(),
            phone: widget.phone,
          ),
        ),
      ).then((_) {
        if (!mounted) return;
        _loadDashboard();
      });
      return;
    }
  }

  Widget _buildNavItem(
    int index,
    IconData icon,
    IconData activeIcon,
    String labelKey,
  ) {
    final isSelected = index == _selectedBottomIndex;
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

  // ═══════════════════════════════════════════════════════════════════════
  // HOME VIEW - Dashboard UI matching screenshot
  // ═══════════════════════════════════════════════════════════════════════
  Widget _buildHomeView() {
    final stats = _dashboard?.data?.stats;
    final filteredNearbyJobs = _filteredNearbyJobs();
    final effectiveUpcomingJobs = _effectiveUpcomingJobs();
    final newJobCount = filteredNearbyJobs.length;
    final textScale = MediaQuery.of(context).textScaleFactor.clamp(1.0, 2.0);
    final jobRequestViewportHeight = 300.0 + ((textScale - 1.0) * 120.0);

    return SingleChildScrollView(
      key: const ValueKey('home'),
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Icon(
                Icons.notifications_outlined,
                color: primaryColor,
                size: 20,
              ),
              const SizedBox(width: 6),
              Text(
                'partnerHome.newJobRequestsCount'.tr(
                  namedArgs: {'count': '$newJobCount'},
                ),
                style: GoogleFonts.nunito(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: _textPrimary,
                ),
              ),
            ],
          ),
          if (_selectedServiceNames.isNotEmpty) ...[
            const SizedBox(height: 10),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: _selectedServiceNames
                  .map(
                    (name) => Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 7,
                      ),
                      decoration: BoxDecoration(
                        color: const Color(0xFFF2E9FF),
                        borderRadius: BorderRadius.circular(999),
                        border: Border.all(color: const Color(0xFFD7BBFF)),
                      ),
                      child: Text(
                        name,
                        style: GoogleFonts.inter(
                          fontSize: 11,
                          fontWeight: FontWeight.w600,
                          color: const Color(0xFF7B61FF),
                        ),
                      ),
                    ),
                  )
                  .toList(),
            ),
          ] else ...[
            const SizedBox(height: 10),
            Text(
              'All services',
              style: GoogleFonts.inter(
                fontSize: 12,
                fontWeight: FontWeight.w600,
                color: _textSecondary,
              ),
            ),
          ],
          const SizedBox(height: 12),

          // Job Request Cards (horizontal scroll)
          SizedBox(
            height: jobRequestViewportHeight,
            child: ListView(
              scrollDirection: Axis.horizontal,
              children: _buildJobRequestCards(),
            ),
          ),

          const SizedBox(height: 20),

          // Upcoming Jobs
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'partnerHome.acceptedJobs'.tr(),
                style: GoogleFonts.nunito(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: _textPrimary,
                ),
              ),
              TextButton(
                onPressed: () {
                  Navigator.push(
                    context,
                    MaterialPageRoute(
                      builder: (_) => const MaidJobsScreen(initialTab: 3),
                    ),
                  );
                },
                child: Text(
                  'partnerHome.seeAll'.tr(),
                  style: GoogleFonts.nunito(
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                    color: primaryColor,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),

          ..._buildUpcomingJobCards(effectiveUpcomingJobs),
          const SizedBox(height: 16),
        ],
      ),
    );
  }

  Widget _buildErrorState() {
    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(
            _dashboardError ?? 'partnerHome.somethingWentWrong'.tr(),
            style: GoogleFonts.inter(
              fontSize: 14,
              fontWeight: FontWeight.w600,
              color: Colors.black87,
            ),
            textAlign: TextAlign.center,
          ),
          const SizedBox(height: 12),
          ElevatedButton(
            onPressed: _loadDashboard,
            style: ElevatedButton.styleFrom(
              backgroundColor: primaryColor,
              foregroundColor: Colors.white,
            ),
            child: Text('common.retry'.tr()),
          ),
        ],
      ),
    );
  }

  List<Widget> _buildJobRequestCards() {
    final filteredItems = _filteredNearbyJobs();
    if (filteredItems.isEmpty) {
      return [
        Container(
          width: 260,
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            color: Colors.white,
            borderRadius: BorderRadius.circular(16),
            boxShadow: [
              BoxShadow(
                color: Colors.black.withOpacity(0.05),
                blurRadius: 8,
                offset: const Offset(0, 2),
              ),
            ],
          ),
          child: Center(
            child: Text(
              'partnerHome.noNewJobRequests'.tr(),
              style: GoogleFonts.inter(
                fontSize: 13,
                color: Colors.black54,
                fontWeight: FontWeight.w500,
              ),
            ),
          ),
        ),
      ];
    }

    final cards = <Widget>[];
    final items = filteredItems.toList();
    for (int i = 0; i < items.length; i++) {
      final req = items[i];
      final alreadyAccepted = _isAlreadyAcceptedOrUpcoming(req);
      final isInstantBooking = _isInstantBooking(req);
      cards.add(
        GestureDetector(
          onTap: () => Navigator.push(
            context,
            MaterialPageRoute(
              builder: (_) => PartnerJobDetailsScreen(
                bookingId: req.bookingId ?? 0,
                job: req,
              ),
            ),
          ),
          child: _buildJobRequestCard(
            bookingId: req.bookingId ?? 0,
            clientName: req.customerName ?? 'partnerHome.customer'.tr(),
            location: _threeWordAddressPreview(_resolvedRequestAddress(req)),
            price: _requestPriceLabel(req.total),
            duration: _requestDurationLabel(req),
            tags: _buildNearbyRequestTags(req),
            time: _requestTimeLabel(req),
            startsIn: _startsInLabelDate(req.scheduledDate ?? req.startDate),
            showScheduleInfo: !isInstantBooking,
            showTopDurationBadge: false,
            isAccepting:
                alreadyAccepted ||
                _acceptingBookingIds.contains(req.bookingId ?? -1),
            isRejecting: _rejectingBookingIds.contains(req.bookingId ?? -1),
            onReject: () => _openRejectReasonDialog(req.bookingId ?? 0),
            onAccept: () => _acceptBookingFromHome(req.bookingId ?? 0),
          ),
        ),
      );
      if (i < items.length - 1) {
        cards.add(const SizedBox(width: 12));
      }
    }

    return cards;
  }

  String? _resolvedRequestAddress(nearby_jobs_model.Datum req) {
    final nearbyAddress = (req.address ?? '').trim();
    final fallbackAddress = _jobRequestAddressByBookingId(req.bookingId);

    if (nearbyAddress.isEmpty) return fallbackAddress;
    if (fallbackAddress == null || fallbackAddress.isEmpty)
      return nearbyAddress;

    final nearbyLooksShort = _isLikelyCityOnly(nearbyAddress);
    final fallbackLooksShort = _isLikelyCityOnly(fallbackAddress);

    if (nearbyLooksShort && !fallbackLooksShort) {
      return fallbackAddress;
    }

    return nearbyAddress.length >= fallbackAddress.length
        ? nearbyAddress
        : fallbackAddress;
  }

  String? _jobRequestAddressByBookingId(int? bookingId) {
    if (bookingId == null || bookingId <= 0) return null;
    for (final req in _jobRequests) {
      if ((req.id ?? 0) == bookingId) {
        final location = (req.location ?? '').trim();
        if (location.isNotEmpty) return location;
      }
    }
    return null;
  }

  bool _isLikelyCityOnly(String raw) {
    final cleaned = raw
        .replaceAll(RegExp(r'[,:;|]'), ' ')
        .replaceAll(RegExp(r'\s+'), ' ')
        .trim();
    if (cleaned.isEmpty) return true;
    return cleaned.split(' ').length <= 2;
  }

  String _threeWordAddressPreview(String? rawAddress) {
    final cleaned = (rawAddress ?? '')
        .replaceAll(RegExp(r'[,\n]+'), ' ')
        .replaceAll(RegExp(r'\s+'), ' ')
        .trim();

    if (cleaned.isEmpty) {
      return 'partnerHome.locationUnavailable'.tr();
    }

    final words = cleaned.split(' ');
    if (words.length <= 3) return cleaned;
    return words.take(3).join(' ');
  }

  List<nearby_jobs_model.Datum> _filteredNearbyJobs() {
    const excludedStatuses = {
      'completed',
      'cancelled',
      'cancel',
      'rejected',
      'reject',
      'done',
    };
    final items = <nearby_jobs_model.Datum>[];
    for (final req in _nearbyJobs) {
      final status = (req.status ?? '').toLowerCase().trim();
      if (excludedStatuses.contains(status)) continue;
      if (_isAlreadyAcceptedOrUpcoming(req)) continue;
      if (_isStaleNearbyRequest(req)) continue;

      if (_selectedServiceNames.isNotEmpty && !_matchesSelectedServices(req)) {
        continue;
      }

      items.add(req);
    }
    return items;
  }

  bool _matchesSelectedServices(nearby_jobs_model.Datum req) {
    final services = req.services ?? <nearby_jobs_model.Service>[];
    if (services.isEmpty) return false;

    for (final service in services) {
      final name = (service.name ?? '').trim().toLowerCase();
      if (name.isNotEmpty && _selectedServiceNames.contains(name)) {
        return true;
      }
    }

    return false;
  }

  bool _isAlreadyAcceptedOrUpcoming(nearby_jobs_model.Datum req) {
    final bookingId = req.bookingId;
    if (bookingId != null && bookingId > 0) {
      final existsInUpcoming = _upcomingJobs.any((job) => job.id == bookingId);
      final existsInMyUpcoming = _myUpcomingJobs.any(
        (job) => job.bookingId == bookingId,
      );
      final existsOptimistic = _optimisticUpcomingById.containsKey(bookingId);
      if (existsInUpcoming || existsInMyUpcoming || existsOptimistic) {
        return true;
      }
    }

    final status = (req.status ?? '').toLowerCase();
    if (status.contains('accepted')) {
      return true;
    }

    final type = (req.bookingType ?? '').toLowerCase();
    if (type.contains('accepted') ||
        type.contains('upcoming') ||
        type.contains('confirmed')) {
      return true;
    }

    return false;
  }

  bool _isStaleNearbyRequest(nearby_jobs_model.Datum req) {
    final createdAt = req.createdAt;
    if (createdAt == null) return false;

    final age = DateTime.now().difference(createdAt);
    return age.inHours >= 24;
  }

  bool _isAcceptedForUpcoming(nearby_jobs_model.Datum req) {
    final status = (req.status ?? '').toLowerCase().trim();
    if (status.contains('accepted') ||
        status.contains('confirmed') ||
        status.contains('upcoming')) {
      return true;
    }

    final type = (req.bookingType ?? '').toLowerCase().trim();
    return type.contains('accepted') ||
        type.contains('confirmed') ||
        type.contains('upcoming');
  }

  upcoming_jobs_model.Datum _mapNearbyToUpcomingJob(
    nearby_jobs_model.Datum req,
  ) {
    final serviceNames = (req.services ?? <nearby_jobs_model.Service>[])
        .map((s) => (s.name ?? '').trim())
        .where((name) => name.isNotEmpty)
        .toList();

    final resolvedService = serviceNames.isNotEmpty
        ? serviceNames.join(', ')
        : 'partnerHome.service'.tr();

    final resolvedSchedule = req.scheduledDate ?? req.startDate;

    return upcoming_jobs_model.Datum(
      id: req.bookingId,
      customerName: req.customerName,
      service: resolvedService,
      location: req.address,
      scheduledDate: resolvedSchedule?.toIso8601String(),
      duration: _requestDurationLabel(req),
      amount: req.total?.round(),
      customerContact: null,
      timeSlot: req.timeSlot,
    );
  }

  bool _isMyJobForUpcoming(my_jobs_model.Datum job) {
    final status = (job.status ?? '').toLowerCase().trim();
    if (status.isEmpty) return true;

    return status.contains('accepted') ||
        status.contains('confirmed') ||
        status.contains('upcoming') ||
        status.contains('assigned') ||
        status.contains('in_progress');
  }

  DateTime? _parseDateValue(dynamic raw) {
    if (raw == null) return null;
    if (raw is DateTime) return raw;
    final text = raw.toString().trim();
    if (text.isEmpty) return null;
    return DateTime.tryParse(text);
  }

  TimeOfDay? _parseTimeSlot(dynamic raw) {
    final text = raw?.toString().trim().toUpperCase() ?? '';
    if (text.isEmpty) return null;

    final primary = text.split('-').first.trim();
    final match = RegExp(
      r'^(\d{1,2})(?::(\d{2}))?(?::\d{2})?\s*(AM|PM)?$',
    ).firstMatch(primary);
    if (match == null) return null;

    var hour = int.tryParse(match.group(1) ?? '');
    final minute = int.tryParse(match.group(2) ?? '0') ?? 0;
    final meridiem = match.group(3);
    if (hour == null || minute < 0 || minute > 59) return null;

    if (meridiem != null) {
      if (hour < 1 || hour > 12) return null;
      if (hour == 12) {
        hour = meridiem == 'AM' ? 0 : 12;
      } else if (meridiem == 'PM') {
        hour += 12;
      }
    }

    if (hour < 0 || hour > 23) return null;
    return TimeOfDay(hour: hour, minute: minute);
  }

  DateTime? _mergeDateAndTimeSlot(DateTime? date, dynamic timeSlotRaw) {
    if (date == null) return null;
    final parsedSlot = _parseTimeSlot(timeSlotRaw);
    if (parsedSlot == null) return date;

    return DateTime(
      date.year,
      date.month,
      date.day,
      parsedSlot.hour,
      parsedSlot.minute,
    );
  }

  String _serviceLabelFromMyJob(my_jobs_model.Datum job) {
    final directLabel = (job.serviceLabel ?? '').trim();
    if (directLabel.isNotEmpty) return directLabel;

    final fromServices = (job.services ?? <Map<String, dynamic>>[])
        .map(
          (item) =>
              (item['name'] ?? item['service_name'] ?? '').toString().trim(),
        )
        .where((name) => name.isNotEmpty)
        .toList();
    if (fromServices.isNotEmpty) return fromServices.join(', ');

    final fromTags = (job.serviceTags ?? <String>[])
        .map((tag) => tag.trim())
        .where((tag) => tag.isNotEmpty)
        .toList();
    if (fromTags.isNotEmpty) return fromTags.join(', ');

    return 'partnerHome.service'.tr();
  }

  upcoming_jobs_model.Datum _mapMyJobToUpcomingJob(my_jobs_model.Datum job) {
    final parsedDate = _parseDateValue(job.scheduledDate);
    final mergedDate = _mergeDateAndTimeSlot(parsedDate, job.timeSlot);

    return upcoming_jobs_model.Datum(
      id: job.bookingId,
      customerName: job.customerName,
      service: _serviceLabelFromMyJob(job),
      location: (job.address ?? job.location ?? '').toString().trim(),
      scheduledDate: (mergedDate ?? parsedDate)?.toIso8601String(),
      duration: job.duration,
      amount: job.total?.round(),
      customerContact: job.customerPhone,
      timeSlot: job.timeSlot?.toString(),
    );
  }

  List<upcoming_jobs_model.Datum> _effectiveUpcomingJobs() {
    final merged = <upcoming_jobs_model.Datum>[];
    final seenBookingIds = <int>{};

    // Add optimistic updates first (client-side optimism)
    for (final optimistic in _optimisticUpcomingById.values) {
      final id = optimistic.id;
      if (id != null && id > 0 && !seenBookingIds.add(id)) {
        continue;
      }
      merged.add(optimistic);
    }

    // Only show accepted jobs from partner's confirmed bookings
    for (final job in _myUpcomingJobs) {
      if (!_isMyJobForUpcoming(job)) continue;

      final mapped = _mapMyJobToUpcomingJob(job);
      final mappedId = mapped.id;
      if (mappedId != null &&
          mappedId > 0 &&
          seenBookingIds.contains(mappedId)) {
        continue;
      }

      if (mappedId != null && mappedId > 0) {
        seenBookingIds.add(mappedId);
      }
      merged.add(mapped);
    }

    for (final req in _nearbyJobs) {
      if (!_isAcceptedForUpcoming(req)) continue;

      final reqId = req.bookingId;
      if (reqId != null && reqId > 0 && seenBookingIds.contains(reqId)) {
        continue;
      }

      final mapped = _mapNearbyToUpcomingJob(req);
      final mappedId = mapped.id;
      if (mappedId != null && mappedId > 0) {
        seenBookingIds.add(mappedId);
      }
      merged.add(mapped);
    }

    merged.sort((a, b) {
      final aDate = DateTime.tryParse((a.scheduledDate ?? '').trim());
      final bDate = DateTime.tryParse((b.scheduledDate ?? '').trim());

      if (aDate == null && bDate == null) return 0;
      if (aDate == null) return 1;
      if (bDate == null) return -1;
      return aDate.compareTo(bDate);
    });

    return merged;
  }

  List<String> _buildRequestTags(job_requests_model.Datum req) {
    final tags = <String>[];
    if ((req.service ?? '').trim().isNotEmpty) {
      tags.add(req.service!.trim());
    }
    if ((req.distanceKm ?? 0) > 0) {
      tags.add('${req.distanceKm!.toStringAsFixed(1)} km');
    }
    if ((req.customerRating ?? 0) > 0) {
      tags.add('${req.customerRating!.toStringAsFixed(1)}★');
    }
    return tags.isEmpty ? <String>['partnerHome.jobRequest'.tr()] : tags;
  }

  List<String> _buildNearbyRequestTags(nearby_jobs_model.Datum req) {
    final tags = <String>[];
    final bookingType = (req.bookingType ?? '').trim();
    if (bookingType.isNotEmpty) {
      tags.add(_prettyBookingType(bookingType));
    }
    final services = req.services ?? <nearby_jobs_model.Service>[];
    for (final service in services) {
      final name = (service.name ?? '').trim();
      if (name.isNotEmpty) {
        tags.add(name);
      }
    }
    final distance = req.distanceKm;
    if (distance is num && distance > 0) {
      tags.add('${distance.toDouble().toStringAsFixed(1)} km');
    } else if (distance is String) {
      final parsed = double.tryParse(distance);
      if (parsed != null && parsed > 0) {
        tags.add('${parsed.toStringAsFixed(1)} km');
      }
    }
    return tags.isEmpty ? <String>['partnerHome.jobRequest'.tr()] : tags;
  }

  String _requestPriceLabel(double? total) {
    final amount = total ?? 0;
    if (amount == amount.roundToDouble()) {
      return '₹${amount.toStringAsFixed(0)}';
    }
    return '₹${amount.toStringAsFixed(2)}';
  }

  String _requestDurationLabel(nearby_jobs_model.Datum req) {
    final slot = (req.timeSlot ?? '').trim();
    if (slot.isNotEmpty) return slot;

    final selectedDays = req.selectedDays ?? <String>[];
    if (selectedDays.isNotEmpty) {
      return selectedDays.length == 7 ? 'Everyday' : selectedDays.join(', ');
    }

    final type = (req.bookingType ?? '').trim();
    if (type.isNotEmpty) {
      return _prettyBookingType(type);
    }

    return '-';
  }

  String _requestTimeLabel(nearby_jobs_model.Datum req) {
    final scheduledWithSlot = _mergeDateAndTimeSlot(
      req.scheduledDate,
      req.timeSlot,
    );
    if (scheduledWithSlot != null) {
      return _formatTimeOnly(scheduledWithSlot);
    }

    final startWithSlot = _mergeDateAndTimeSlot(req.startDate, req.timeSlot);
    if (startWithSlot != null) {
      return _formatTimeOnly(startWithSlot);
    }

    final slotOnly = (req.timeSlot ?? '').trim();
    if (slotOnly.isNotEmpty) {
      final normalized = slotOnly.replaceAll(RegExp(r'\s+'), ' ');
      final slotMatch = RegExp(
        r'^(.*)\s(AM|PM)$',
        caseSensitive: false,
      ).firstMatch(normalized);
      if (slotMatch != null) {
        return '${slotMatch.group(1)} ${slotMatch.group(2)!.toUpperCase()}';
      }
      return normalized;
    }

    final start = req.startDate;
    final end = req.endDate;
    if (start != null && end != null) {
      return _formatTimeOnly(start);
    }
    if (start != null) {
      return _formatTimeOnly(start);
    }

    return 'partnerHome.scheduleNotAvailable'.tr();
  }

  String _formatTimeOnly(DateTime date) {
    final local = date.isUtc ? date.toLocal() : date;
    final hour24 = local.hour;
    final minute = local.minute.toString().padLeft(2, '0');
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    final amPm = hour24 >= 12 ? 'PM' : 'AM';
    return '$hour12:$minute $amPm';
  }

  bool _isInstantBooking(nearby_jobs_model.Datum req) {
    final bookingType = (req.bookingType ?? '').toLowerCase().trim();
    return bookingType.contains('instant');
  }

  String _prettyBookingType(String raw) {
    final normalized = raw.replaceAll('_', ' ').trim();
    if (normalized.isEmpty) return raw;
    return normalized
        .split(' ')
        .where((w) => w.isNotEmpty)
        .map((w) => '${w[0].toUpperCase()}${w.substring(1).toLowerCase()}')
        .join(' ');
  }

  String _formatDateShort(DateTime date) {
    final local = date.isUtc ? date.toLocal() : date;
    final months = <String>[
      'Jan',
      'Feb',
      'Mar',
      'Apr',
      'May',
      'Jun',
      'Jul',
      'Aug',
      'Sep',
      'Oct',
      'Nov',
      'Dec',
    ];
    return '${local.day} ${months[local.month - 1]} ${local.year}';
  }

  String _formatSchedule(String? raw) {
    if (raw == null || raw.trim().isEmpty) {
      return 'partnerHome.scheduleNotAvailable'.tr();
    }
    final parsed = DateTime.tryParse(raw);
    if (parsed == null) return raw;
    final local = parsed.isUtc ? parsed.toLocal() : parsed;

    final months = <String>[
      'partnerHome.months.jan'.tr(),
      'partnerHome.months.feb'.tr(),
      'partnerHome.months.mar'.tr(),
      'partnerHome.months.apr'.tr(),
      'partnerHome.months.may'.tr(),
      'partnerHome.months.jun'.tr(),
      'partnerHome.months.jul'.tr(),
      'partnerHome.months.aug'.tr(),
      'partnerHome.months.sep'.tr(),
      'partnerHome.months.oct'.tr(),
      'partnerHome.months.nov'.tr(),
      'partnerHome.months.dec'.tr(),
    ];

    final now = DateTime.now();
    final isToday =
        local.year == now.year &&
        local.month == now.month &&
        local.day == now.day;
    final dateLabel = isToday
        ? 'partnerHome.today'.tr()
        : '${local.day} ${months[local.month - 1]}';

    final hour24 = local.hour;
    final minute = local.minute.toString().padLeft(2, '0');
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    final amPm = hour24 >= 12 ? 'PM' : 'AM';
    return '$dateLabel, $hour12:$minute $amPm';
  }

  String _startsInLabel(String? raw) {
    if (raw == null || raw.trim().isEmpty) return 'partnerHome.scheduled'.tr();
    final parsed = DateTime.tryParse(raw);
    if (parsed == null) return 'partnerHome.scheduled'.tr();

    final diff = parsed.difference(DateTime.now());
    if (diff.inMinutes <= 0) return 'partnerHome.started'.tr();
    if (diff.inHours >= 1) {
      return 'partnerHome.startsInHr'.tr(
        namedArgs: {'value': '${diff.inHours}'},
      );
    }
    return 'partnerHome.startsInMin'.tr(
      namedArgs: {'value': '${diff.inMinutes}'},
    );
  }

  String _formatScheduleDate(DateTime? raw) {
    if (raw == null) return 'partnerHome.scheduleNotAvailable'.tr();
    return _formatSchedule(raw.toIso8601String());
  }

  String _startsInLabelDate(DateTime? raw) {
    if (raw == null) return 'partnerHome.scheduled'.tr();
    return _startsInLabel(raw.toIso8601String());
  }

  List<Widget> _buildUpcomingJobCards(
    List<upcoming_jobs_model.Datum> upcomingItems,
  ) {
    if (upcomingItems.isEmpty) {
      return [
        Container(
          width: double.infinity,
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
          decoration: BoxDecoration(
            color: const Color(0xFFF7F7FA),
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: const Color(0xFFE7E7EF)),
            boxShadow: [
              BoxShadow(
                color: Colors.black.withOpacity(0.04),
                blurRadius: 6,
                offset: const Offset(0, 2),
              ),
            ],
          ),
          child: Text(
            'partnerHome.noUpcomingJobs'.tr(),
            style: GoogleFonts.nunito(
              fontSize: 14,
              fontWeight: FontWeight.w500,
              color: const Color(0xFF9CA3AF),
            ),
          ),
        ),
      ];
    }

    final cards = <Widget>[];
    final items = upcomingItems.take(3).toList();

    for (int i = 0; i < items.length; i++) {
      final job = items[i];
      cards.add(
        GestureDetector(
          onTap: () => Navigator.push(
            context,
            MaterialPageRoute(
              builder: (_) => const MaidJobsScreen(initialTab: 3),
            ),
          ),
          child: _buildUpcomingJobCard(
            date: _upcomingDateLabel(job.scheduledDate),
            time: _upcomingTimeLabel(job.scheduledDate, fallback: job.timeSlot),
            service: job.service ?? 'partnerHome.service'.tr(),
            location: job.location ?? 'partnerHome.locationUnavailable'.tr(),
            client: job.customerName ?? 'partnerHome.customer'.tr(),
          ),
        ),
      );

      if (i < items.length - 1) {
        cards.add(const SizedBox(height: 10));
      }
    }

    return cards;
  }

  String _upcomingDateLabel(String? raw) {
    if (raw == null || raw.trim().isEmpty) return 'partnerHome.soonUpper'.tr();
    final parsed = DateTime.tryParse(raw);
    if (parsed == null) return 'partnerHome.soonUpper'.tr();

    final now = DateTime.now();
    if (parsed.year == now.year &&
        parsed.month == now.month &&
        parsed.day == now.day) {
      return 'partnerHome.todayUpper'.tr();
    }

    final months = <String>[
      'partnerHome.monthsUpper.jan'.tr(),
      'partnerHome.monthsUpper.feb'.tr(),
      'partnerHome.monthsUpper.mar'.tr(),
      'partnerHome.monthsUpper.apr'.tr(),
      'partnerHome.monthsUpper.may'.tr(),
      'partnerHome.monthsUpper.jun'.tr(),
      'partnerHome.monthsUpper.jul'.tr(),
      'partnerHome.monthsUpper.aug'.tr(),
      'partnerHome.monthsUpper.sep'.tr(),
      'partnerHome.monthsUpper.oct'.tr(),
      'partnerHome.monthsUpper.nov'.tr(),
      'partnerHome.monthsUpper.dec'.tr(),
    ];

    return '${parsed.day} ${months[parsed.month - 1]}';
  }

  String _upcomingTimeLabel(String? raw, {String? fallback}) {
    final fallbackSlot = (fallback ?? '').trim();
    if (raw == null || raw.trim().isEmpty) {
      if (fallbackSlot.isNotEmpty) {
        final primarySlot = fallbackSlot.split('-').first.trim();
        if (primarySlot.isNotEmpty) {
          final normalized = primarySlot.replaceAll(RegExp(r'\s+'), ' ');
          final slotMatch = RegExp(
            r'^(.*)\s(AM|PM)$',
            caseSensitive: false,
          ).firstMatch(normalized);
          if (slotMatch != null) {
            return '${slotMatch.group(1)} ${slotMatch.group(2)!.toUpperCase()}';
          }
          return normalized;
        }
      }
      return '--:--';
    }

    final parsed = DateTime.tryParse(raw);
    if (parsed == null) {
      if (fallbackSlot.isNotEmpty) {
        final primarySlot = fallbackSlot.split('-').first.trim();
        if (primarySlot.isNotEmpty) {
          final normalized = primarySlot.replaceAll(RegExp(r'\s+'), ' ');
          final slotMatch = RegExp(
            r'^(.*)\s(AM|PM)$',
            caseSensitive: false,
          ).firstMatch(normalized);
          if (slotMatch != null) {
            return '${slotMatch.group(1)} ${slotMatch.group(2)!.toUpperCase()}';
          }
          return normalized;
        }
      }
      return '--:--';
    }

    final hour24 = parsed.hour;
    final minute = parsed.minute.toString().padLeft(2, '0');
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    final amPm = hour24 >= 12 ? 'PM' : 'AM';
    return '$hour12:$minute $amPm';
  }

  Widget _buildJobRequestCard({
    required int bookingId,
    required String clientName,
    required String location,
    required String price,
    required String duration,
    required List<String> tags,
    required String time,
    required String startsIn,
    required bool showScheduleInfo,
    required bool showTopDurationBadge,
    required bool isAccepting,
    required bool isRejecting,
    required VoidCallback onReject,
    required VoidCallback onAccept,
  }) {
    final canAccept = bookingId > 0 && !isAccepting;
    final canReject = bookingId > 0 && !isRejecting && !isAccepting;

    final displayLocation = location.trim().isEmpty
        ? 'Location'
        : location.trim();

    final visibleTags = tags.where((t) => t.trim().isNotEmpty).take(2).toList();

    return Container(
      width: 312,
      padding: const EdgeInsets.fromLTRB(18, 16, 18, 16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(28),
        border: Border.all(color: const Color(0xFFB791F8), width: 1.4),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFFB791F8).withOpacity(0.18),
            blurRadius: 14,
            offset: const Offset(0, 3),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: 58,
                height: 58,
                decoration: BoxDecoration(
                  color: const Color(0xFFF2F2F2),
                  shape: BoxShape.circle,
                ),
                child: const Icon(
                  Icons.person,
                  color: Color(0xFFB0B0B0),
                  size: 32,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      clientName,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: GoogleFonts.nunito(
                        fontSize: 18,
                        fontWeight: FontWeight.w800,
                        color: const Color(0xFF7E49FF),
                      ),
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        const Icon(
                          Icons.location_on,
                          size: 20,
                          color: Colors.black,
                        ),
                        const SizedBox(width: 4),
                        Flexible(
                          child: Text(
                            displayLocation,
                            style: GoogleFonts.nunito(
                              fontSize: 14,
                              color: const Color.fromARGB(255, 0, 0, 0),
                            ),
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    price,
                    style: GoogleFonts.nunito(
                      fontSize: 22,
                      fontWeight: FontWeight.w800,
                      color: const Color.fromARGB(255, 73, 18, 212),
                    ),
                  ),
                  if (showTopDurationBadge) ...[
                    const SizedBox(height: 6),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 6,
                      ),
                      decoration: BoxDecoration(
                        color: const Color(0xFFEDE2FF),
                        borderRadius: BorderRadius.circular(18),
                      ),
                      child: Text(
                        duration,
                        style: GoogleFonts.nunito(
                          color: const Color(0xFF7E49FF),
                          fontSize: 12,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ],
                ],
              ),
            ],
          ),
          const SizedBox(height: 14),
          if (showScheduleInfo) ...[
            Row(
              children: [
                const Icon(
                  Icons.access_time_rounded,
                  size: 18,
                  color: Color(0xFF7E49FF),
                ),
                const SizedBox(width: 6),
                Text(
                  time,
                  style: GoogleFonts.nunito(
                    fontSize: 14,
                    color: const Color(0xFF7E49FF),
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),
          ],
          LayoutBuilder(
            builder: (context, constraints) {
              final maxTagWidth = constraints.maxWidth * 0.62;
              return Wrap(
                spacing: 10,
                runSpacing: 8,
                children: visibleTags
                    .map(
                      (tag) => Container(
                        constraints: BoxConstraints(maxWidth: maxTagWidth),
                        padding: const EdgeInsets.symmetric(
                          horizontal: 14,
                          vertical: 8,
                        ),
                        decoration: BoxDecoration(
                          color: const Color(0xFFF3B9EB),
                          borderRadius: BorderRadius.circular(30),
                          border: Border.all(
                            color: const Color(0xFFB791F8),
                            width: 0.5,
                          ),
                        ),
                        child: Text(
                          tag,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: GoogleFonts.nunito(
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                            color: Colors.black87,
                          ),
                        ),
                      ),
                    )
                    .toList(),
              );
            },
          ),
          const SizedBox(height: 14),
          const SizedBox(height: 28),
          Row(
            children: [
              Expanded(
                flex: 9,
                child: OutlinedButton(
                  onPressed: canReject ? onReject : null,
                  style: OutlinedButton.styleFrom(
                    padding: EdgeInsets.zero,
                    minimumSize: const Size.fromHeight(38),
                    tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                    side: const BorderSide(
                      color: Color(0xFFFF4D4F),
                      width: 1.1,
                    ),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(20),
                    ),
                    backgroundColor: Colors.white,
                  ),
                  child: isRejecting
                      ? SpinKitWave(color: const Color(0xFFFF4D4F), size: 16.0)
                      : Text(
                          'Reject',
                          style: GoogleFonts.nunito(
                            fontSize: 13,
                            fontWeight: FontWeight.w600,
                            color: const Color(0xFFFF4D4F),
                          ),
                        ),
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                flex: 11,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    gradient: canAccept
                        ? const LinearGradient(
                            colors: [Color(0xFF6E3BEA), Color(0xFF8A57F8)],
                          )
                        : null,
                    color: canAccept ? null : Colors.grey.shade300,
                    borderRadius: BorderRadius.circular(22),
                  ),
                  child: ElevatedButton(
                    onPressed: canAccept ? onAccept : null,
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.transparent,
                      shadowColor: Colors.transparent,
                      padding: EdgeInsets.zero,
                      minimumSize: const Size.fromHeight(46),
                      tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                      elevation: 0,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(22),
                      ),
                    ),
                    child: isAccepting
                        ? SpinKitWave(color: Colors.white, size: 16.0)
                        : Text(
                            'Accept',
                            style: GoogleFonts.nunito(
                              fontSize: 15,
                              fontWeight: FontWeight.w600,
                              color: Colors.white,
                            ),
                          ),
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildUpcomingJobCard({
    required String date,
    required String time,
    required String service,
    required String location,
    required String client,
  }) {
    final safeService = service.trim().isEmpty
        ? 'partnerHome.service'.tr()
        : service.trim();
    final safeLocation = location.trim().isEmpty
        ? 'partnerHome.locationUnavailable'.tr()
        : location.trim().replaceFirst(RegExp(r'^\s*,\s*'), '');
    final safeClient = client.trim().isEmpty
        ? 'partnerHome.customer'.tr()
        : client.trim();
    return Container(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 12),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: const Color(0xFFE3E4EA), width: 1),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.05),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          // Date/Time column
          SizedBox(
            width: 76,
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  date,
                  style: GoogleFonts.nunito(
                    fontSize: 13,
                    fontWeight: FontWeight.w500,
                    color: _textPrimary,
                  ),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
                const SizedBox(height: 2),
                Text(
                  time,
                  style: GoogleFonts.nunito(
                    fontSize: 17,
                    height: 1.1,
                    fontWeight: FontWeight.w700,
                    color: _textPrimary,
                  ),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ],
            ),
          ),
          const SizedBox(width: 14),
          // Job details
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(
                  safeService,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: GoogleFonts.nunito(
                    fontSize: 18,
                    fontWeight: FontWeight.w700,
                    color: _textPrimary,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  safeLocation,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: GoogleFonts.nunito(
                    fontSize: 14,
                    color: _textSecondary,
                  ),
                ),
                const SizedBox(height: 5),
                Row(
                  children: [
                    Container(
                      width: 18,
                      height: 18,
                      decoration: BoxDecoration(
                        color: const Color(0xFFFFECEB),
                        shape: BoxShape.circle,
                      ),
                      child: Icon(
                        Icons.person,
                        color: Colors.red.shade300,
                        size: 11,
                      ),
                    ),
                    const SizedBox(width: 5),
                    Text(
                      safeClient,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: GoogleFonts.nunito(
                        fontSize: 14,
                        color: _textSecondary,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
          // Confirmed badge + call button
          Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 11,
                  vertical: 4,
                ),
                decoration: BoxDecoration(
                  color: _greenStatus,
                  borderRadius: BorderRadius.circular(999),
                ),
                child: Text(
                  'partnerHome.confirmed'.tr(),
                  style: GoogleFonts.nunito(
                    fontSize: 10,
                    fontWeight: FontWeight.w700,
                    color: Colors.white,
                  ),
                ),
              ),
              const SizedBox(height: 10),
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: const Color(0xFFECE6FF),
                  shape: BoxShape.circle,
                ),
                child: const Icon(
                  Icons.call_rounded,
                  color: primaryColor,
                  size: 18,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  // ═══════════════════════════════════════════════════════════════════════
  // VERIFICATION VIEW - Pending verification UI
  // ═══════════════════════════════════════════════════════════════════════
  Widget _buildVerificationView() {
    return SingleChildScrollView(
      key: const ValueKey('verification'),
      padding: const EdgeInsets.all(20),
      child: Column(
        children: [
          // Verification Pending Card
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(24),
            decoration: BoxDecoration(
              color: Colors.red,
              borderRadius: BorderRadius.circular(20),
              boxShadow: [
                BoxShadow(
                  color: Colors.red.withOpacity(0.3),
                  blurRadius: 15,
                  offset: const Offset(0, 5),
                ),
              ],
            ),
            child: Column(
              children: [
                Row(
                  children: [
                    Container(
                      width: 32,
                      height: 32,
                      decoration: const BoxDecoration(
                        color: Colors.white,
                        shape: BoxShape.circle,
                      ),
                      child: const Icon(
                        Icons.info_outline,
                        color: Colors.red,
                        size: 20,
                      ),
                    ),
                    const SizedBox(width: 12),
                    Text(
                      'partnerHome.verificationPending'.tr(),
                      style: GoogleFonts.inter(
                        fontSize: 18,
                        fontWeight: FontWeight.w700,
                        color: Colors.white,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                Text(
                  'partnerHome.verificationPendingDesc'.tr(),
                  style: GoogleFonts.inter(
                    fontSize: 14,
                    fontWeight: FontWeight.w400,
                    color: Colors.white.withOpacity(0.95),
                    height: 1.4,
                  ),
                ),
                const SizedBox(height: 20),
                SizedBox(
                  width: double.infinity,
                  height: 48,
                  child: ElevatedButton(
                    onPressed: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) =>
                              const PartnerVerificationStatusScreen(),
                        ),
                      );
                    },
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.white,
                      foregroundColor: Colors.red,
                      elevation: 0,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(30),
                      ),
                    ),
                    child: Text(
                      'partnerHome.checkStatus'.tr(),
                      style: GoogleFonts.inter(
                        fontSize: 15,
                        fontWeight: FontWeight.w600,
                        color: Colors.red,
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 20),

          // What happens next card
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'partnerHome.whatHappensNext'.tr(),
                  style: GoogleFonts.inter(
                    fontSize: 16,
                    fontWeight: FontWeight.w700,
                    color: Colors.black87,
                  ),
                ),
                const SizedBox(height: 16),
                _buildInfoItem(
                  Icons.check_circle_outline,
                  'partnerHome.info.documentReviewTitle'.tr(),
                  'partnerHome.info.documentReviewSubtitle'.tr(),
                ),
                const SizedBox(height: 12),
                _buildInfoItem(
                  Icons.notifications_active_outlined,
                  'partnerHome.info.notificationTitle'.tr(),
                  'partnerHome.info.notificationSubtitle'.tr(),
                ),
                const SizedBox(height: 12),
                _buildInfoItem(
                  Icons.rocket_launch_outlined,
                  'partnerHome.info.startWorkingTitle'.tr(),
                  'partnerHome.info.startWorkingSubtitle'.tr(),
                ),
              ],
            ),
          ),

          const SizedBox(height: 16),

          // Help & Support Button
          SizedBox(
            width: double.infinity,
            height: 48,
            child: OutlinedButton(
              onPressed: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (context) =>
                        const PartnerVerificationStatusScreen(),
                  ),
                );
              },
              style: OutlinedButton.styleFrom(
                side: const BorderSide(color: primaryColor, width: 2),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(30),
                ),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Icon(Icons.help_outline, color: primaryColor, size: 20),
                  const SizedBox(width: 8),
                  Text(
                    'maidProfile.settings.helpSupport'.tr(),
                    style: GoogleFonts.inter(
                      fontSize: 15,
                      fontWeight: FontWeight.w600,
                      color: primaryColor,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildInfoItem(IconData icon, String title, String subtitle) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, color: primaryColor, size: 24),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: Colors.black87,
                ),
              ),
              const SizedBox(height: 2),
              Text(
                subtitle,
                style: GoogleFonts.inter(fontSize: 12, color: Colors.black54),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
