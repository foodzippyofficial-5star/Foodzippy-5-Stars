import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/getmyjobs_models.dart';
import 'package:maid_app/api/models/getnearbyjobs_models.dart'
    as nearby_jobs_model;
import 'package:maid_app/api/models/listallservices_models.dart'
    as services_model;
import 'package:maid_app/api/models/Partnergetprofile_models.dart'
    as partner_profile_model;
import 'package:maid_app/screens/maid_earnings_screen.dart';
import 'package:maid_app/screens/maid_profile_screen.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:maid_app/screens/partner_job_details_screen.dart';
import 'package:maid_app/screens/partner_ongoing_job_screen.dart';
import 'package:easy_localization/easy_localization.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// MAID JOBS SCREEN - Job Details with Upcoming / Ongoing / Completed tabs
// ═══════════════════════════════════════════════════════════════════════════

class MaidJobsScreen extends StatefulWidget {
  final int
  initialTab; // 0 = Upcoming, 1 = Ongoing, 2 = Completed, 3 = Accepted

  const MaidJobsScreen({super.key, this.initialTab = 0});

  @override
  State<MaidJobsScreen> createState() => _MaidJobsScreenState();
}

class _MaidJobsScreenState extends State<MaidJobsScreen> {
  static const primaryColor = Color(0xFF7D42F1);
  late int _selectedTab;
  bool _loadingUpcoming = false;
  String? _upcomingError;
  List<dynamic> _upcomingJobs = <dynamic>[];
  List<Map<String, dynamic>> _nearbyRequests = <Map<String, dynamic>>[];
  bool _loadingOngoing = false;
  String? _ongoingError;
  List<dynamic> _ongoingJobs = <dynamic>[];
  bool _loadingCompleted = false;
  String? _completedError;
  List<dynamic> _completedJobs = <dynamic>[];
  final Set<int> _acceptingBookingIds = <int>{};
  final Set<String> _selectedServiceNames = <String>{};

  @override
  void initState() {
    super.initState();
    _selectedTab = widget.initialTab;
    if (_selectedTab == 1) {
      _loadOngoingJobs();
    } else if (_selectedTab == 2) {
      _loadCompletedJobs();
    } else if (_selectedTab == 3) {
      _loadUpcomingJobs();
    } else {
      _loadUpcomingJobs();
    }
  }

  Future<void> _loadUpcomingJobs() async {
    setState(() {
      _loadingUpcoming = true;
      _upcomingError = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        setState(() {
          _upcomingError = 'maidJobs.errors.missingToken'.tr();
          _loadingUpcoming = false;
        });
        return;
      }

      final response = await AuthApi.getPartnerMyJobs(
        token: token,
        tab: 'upcoming',
      );

      // Load partner profile services for filtering (same as MaidHomeScreen)
      try {
        final profile = await AuthApi.getPartnerProfile(token: token);
        final availableServices = await _loadAllServices(token);
        final resolvedNames = _resolveSelectedServiceNames(
          profile.data?.services ?? <int>[],
          availableServices,
        );
        if (mounted) {
          _selectedServiceNames
            ..clear()
            ..addAll(resolvedNames);
        }
      } catch (_) {
        // Silently ignore; show all jobs if profile fetch fails
      }

      // Also fetch nearby/new job requests so they can appear in Upcoming tab
      try {
        final nearby = await AuthApi.getPartnerNearbyJobs(token: token);
        final rawNearby = nearby.data ?? <dynamic>[];
        _nearbyRequests = rawNearby
            .map<Map<String, dynamic>>((item) {
              if (item is nearby_jobs_model.Datum) return item.toJson();
              if (item is Map<String, dynamic>) return item;
              return <String, dynamic>{};
            })
            .where((m) => m.isNotEmpty)
            .toList();
      } catch (_) {
        _nearbyRequests = <Map<String, dynamic>>[];
      }

      setState(() {
        _upcomingJobs = response.data ?? <dynamic>[];
        _loadingUpcoming = false;
      });
    } catch (e) {
      setState(() {
        _upcomingError = 'maidJobs.errors.failedUpcoming'.tr();
        _loadingUpcoming = false;
      });
    }
  }

  Future<void> _loadOngoingJobs() async {
    setState(() {
      _loadingOngoing = true;
      _ongoingError = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        setState(() {
          _ongoingError = 'maidJobs.errors.missingToken'.tr();
          _loadingOngoing = false;
        });
        return;
      }

      final response = await AuthApi.getPartnerOngoingJobs(token: token);

      setState(() {
        _ongoingJobs = response.data ?? <dynamic>[];
        _loadingOngoing = false;
      });
    } catch (e) {
      setState(() {
        _ongoingError = 'maidJobs.errors.failedOngoing'.tr();
        _loadingOngoing = false;
      });
    }
  }

  Future<void> _loadCompletedJobs() async {
    setState(() {
      _loadingCompleted = true;
      _completedError = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        setState(() {
          _completedError = 'maidJobs.errors.missingToken'.tr();
          _loadingCompleted = false;
        });
        return;
      }

      final response = await AuthApi.getPartnerCompletedJobs(token: token);

      setState(() {
        _completedJobs = response.data ?? <dynamic>[];
        _loadingCompleted = false;
      });
    } catch (e) {
      setState(() {
        _completedError = 'maidJobs.errors.failedCompleted'.tr();
        _loadingCompleted = false;
      });
    }
  }

  // ── Service filter helpers (mirrors MaidHomeScreen logic) ────────────────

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
      if (pageData.isEmpty) break;
      for (final service in pageData) {
        final id = service.id;
        if (id != null && seenIds.add(id)) {
          services.add(service);
        }
      }
      final lastPage = result.pagination?.lastPage;
      final currentPage = result.pagination?.currentPage ?? page;
      if (lastPage != null) {
        if (currentPage >= lastPage) break;
        continue;
      }
      if (pageData.length < pageSize) break;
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
      if (id != null) serviceById[id] = service;
    }
    final resolvedNames = <String>{};
    for (final id in selectedServiceIds) {
      final name = serviceById[id]?.name?.trim() ?? '';
      if (name.isNotEmpty) resolvedNames.add(name.toLowerCase());
    }
    return resolvedNames;
  }

  /// Returns true if [job] contains at least one service that matches the
  /// partner's own services. When no services are selected (empty set), all
  /// jobs pass through (same behaviour as MaidHomeScreen).
  bool _jobMatchesSelectedServices(Map<String, dynamic> job) {
    if (_selectedServiceNames.isEmpty) return true;

    // Check structured services array
    final services = job['services'];
    if (services is List) {
      for (final item in services) {
        if (item is Map<String, dynamic>) {
          final name = (item['name'] ?? item['service_name'] ?? '')
              .toString()
              .trim()
              .toLowerCase();
          if (name.isNotEmpty && _selectedServiceNames.contains(name)) {
            return true;
          }
        }
      }
    }

    // Fall back to flat string fields
    final label = _stringField(job, 'service_label').toLowerCase();
    if (label.isNotEmpty && _selectedServiceNames.contains(label)) return true;

    final service = _stringField(job, 'service').toLowerCase();
    if (service.isNotEmpty && _selectedServiceNames.contains(service)) {
      return true;
    }

    return false;
  }

  void _onTabChanged(int index) {
    setState(() => _selectedTab = index);
    if (index == 0 && _upcomingJobs.isEmpty && !_loadingUpcoming) {
      _loadUpcomingJobs();
    }
    if (index == 1 && _ongoingJobs.isEmpty && !_loadingOngoing) {
      _loadOngoingJobs();
    }
    if (index == 2 && _completedJobs.isEmpty && !_loadingCompleted) {
      _loadCompletedJobs();
    }
    if (index == 3 && _upcomingJobs.isEmpty && !_loadingUpcoming) {
      _loadUpcomingJobs();
    }
  }

  Future<void> _acceptUpcomingJob(Map<String, dynamic> job) async {
    final bookingId = _intField(job, 'booking_id');
    if (bookingId <= 0 || _acceptingBookingIds.contains(bookingId)) return;

    setState(() => _acceptingBookingIds.add(bookingId));

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('maidJobs.errors.missingToken'.tr());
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
          ? _intField(responseData, 'booking_id')
          : bookingId;

      final success =
          response['success'] == true ||
          response['status'] == 'success' ||
          response['status'] == 'accepted' ||
          acceptedStatus == 'accepted';

      if (success) {
        _showSnack('maidJobs.snack.accepted'.tr());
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
        (response['message'] ?? 'maidJobs.errors.unableAccept'.tr()).toString(),
      );
    } catch (_) {
      _showSnack('maidJobs.errors.failedAccept'.tr());
    } finally {
      if (!mounted) return;
      setState(() => _acceptingBookingIds.remove(bookingId));
    }
  }

  Future<void> _rejectUpcomingJob(Map<String, dynamic> job) async {
    final bookingId = _intField(job, 'booking_id');
    if (bookingId <= 0) return;

    final reason = await showDialog<String>(
      context: context,
      builder: (ctx) {
        final controller = TextEditingController();
        return AlertDialog(
          title: Text(
            'maidJobs.rejectDialog.title'.tr(),
            style: GoogleFonts.inter(fontWeight: FontWeight.w700),
          ),
          content: TextField(
            controller: controller,
            maxLines: 2,
            decoration: InputDecoration(
              hintText: 'maidJobs.rejectDialog.hint'.tr(),
              border: const OutlineInputBorder(),
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: Text('maidJobs.rejectDialog.cancel'.tr()),
            ),
            ElevatedButton(
              onPressed: () => Navigator.pop(
                ctx,
                controller.text.trim().isEmpty
                    ? 'not_interested'
                    : controller.text.trim(),
              ),
              style: ElevatedButton.styleFrom(backgroundColor: Colors.red),
              child: Text(
                'maidJobs.rejectDialog.reject'.tr(),
                style: const TextStyle(color: Colors.white),
              ),
            ),
          ],
        );
      },
    );

    if (reason == null) return;

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('maidJobs.errors.missingTokenShort'.tr());
        return;
      }

      final response = await AuthApi.rejectPartnerBooking(
        token: token,
        bookingId: bookingId,
        reason: reason,
      );

      if (response['success'] == true) {
        _showSnack('maidJobs.snack.rejected'.tr());
        _loadUpcomingJobs();
      } else {
        _showSnack(
          response['message']?.toString() ??
              'maidJobs.errors.failedReject'.tr(),
        );
      }
    } catch (_) {
      _showSnack('maidJobs.errors.failedReject'.tr());
    }
  }

  void _showSnack(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  Future<void> _openBookingDetails(Map<String, dynamic> job) async {
    final bookingId = _intField(job, 'booking_id');
    final fallbackId = _intField(job, 'id');
    final resolvedBookingId = bookingId > 0 ? bookingId : fallbackId;

    if (resolvedBookingId <= 0) {
      _showSnack('maidJobs.errors.bookingIdUnavailable'.tr());
      return;
    }

    await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => PartnerJobDetailsScreen(bookingId: resolvedBookingId),
      ),
    );

    if (!mounted) return;
    await _loadUpcomingJobs();
  }

  // Tab active color (requested): #CF0B94
  static const tabActiveColor = Color(0xFFCF0B94);

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF5F3FF),
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0.5,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'maidJobs.title'.tr(),
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: primaryColor,
          ),
        ),
        centerTitle: true,
      ),
      body: AppSafeArea(
        bottomPadding: false,
        child: Column(
          children: [
          // ── Tab Row ──────────────────────────────────────────────────────
          Container(
            color: Colors.white,
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
            child: SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  _buildTab('maidJobs.tabs.upcoming'.tr(), 0),
                  const SizedBox(width: 8),
                  _buildTab('maidJobs.tabs.ongoing'.tr(), 1),
                  const SizedBox(width: 8),
                  _buildTab('maidJobs.tabs.completed'.tr(), 2),
                  const SizedBox(width: 8),
                  _buildTab('Accepted', 3),
                ],
              ),
            ),
          ),

          // ── Body ─────────────────────────────────────────────────────────
          Expanded(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 250),
              child: _buildTabContent(),
            ),
          ),
        ],
      ),
    ),
      bottomNavigationBar: AppBottomInset(child: _buildBottomNav()),
    );
  }

  Widget _buildTab(String label, int index) {
    final bool active = _selectedTab == index;
    return GestureDetector(
      onTap: () => _onTabChanged(index),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 200),
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 8),
        decoration: BoxDecoration(
          color: active ? tabActiveColor : Colors.transparent,
          borderRadius: BorderRadius.circular(20),
          border: Border.all(
            color: active ? tabActiveColor : Colors.grey.shade300,
          ),
        ),
        child: Text(
          label,
          style: GoogleFonts.inter(
            fontSize: 13,
            fontWeight: FontWeight.w600,
            color: active ? Colors.white : Colors.black54,
          ),
        ),
      ),
    );
  }

  // ─── Tab Content ──────────────────────────────────────────────────────────
  Widget _buildTabContent() {
    switch (_selectedTab) {
      case 0:
        return _buildUpcomingTab();
      case 1:
        return _buildOngoingTab();
      case 2:
        return _buildCompletedTab();
      case 3:
        return _buildAcceptedTab();
      default:
        return _buildUpcomingTab();
    }
  }

  void _onNavTap(int index) {
    if (index == 1) return;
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
    if (index == 2) {
      Navigator.pushReplacement(
        context,
        MaterialPageRoute(builder: (_) => const MaidEarningsScreen()),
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
    final isSelected = index == 1;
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
  // UPCOMING TAB
  // ═══════════════════════════════════════════════════════════════════════
  Widget _buildUpcomingTab() {
    if (_loadingUpcoming) {
      return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
    }

    if (_upcomingError != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              _upcomingError!,
              style: GoogleFonts.inter(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 12),
            ElevatedButton(
              onPressed: _loadUpcomingJobs,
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

    final items = _buildCombinedUpcomingJobs();
    if (items.isNotEmpty) {
      return ListView.separated(
        key: const ValueKey('upcoming'),
        padding: const EdgeInsets.all(16),
        itemCount: items.length,
        separatorBuilder: (_, __) => const SizedBox(height: 12),
        itemBuilder: (context, index) {
          final job = items[index];
          return GestureDetector(
            onTap: () => _openBookingDetails(job),
            child: _buildHomeStyleRequestCard(job),
          );
        },
      );
    }

    return Center(
      child: Text(
        'maidJobs.empty.noPending'.tr(),
        style: GoogleFonts.inter(
          fontSize: 13,
          fontWeight: FontWeight.w600,
          color: Colors.black54,
        ),
      ),
    );
  }

  List<Map<String, dynamic>> _normalizeUpcomingJobs(List<dynamic> raw) {
    final items = <Map<String, dynamic>>[];
    for (final item in raw) {
      if (item is Map<String, dynamic>) {
        items.add(item);
      } else if (item is Datum) {
        items.add(item.toJson());
      }
    }
    return items;
  }

  bool _isPendingJob(Map<String, dynamic> job) {
    final status = _stringField(job, 'status').toLowerCase();
    return status == 'pending';
  }

  bool _isAcceptedJob(Map<String, dynamic> job) {
    final status = _stringField(job, 'status').toLowerCase();
    return status.contains('accepted') ||
        status.contains('confirmed') ||
        status.contains('upcoming') ||
        status.contains('assigned') ||
        status.contains('in_progress');
  }

  List<Map<String, dynamic>> _buildCombinedUpcomingJobs() {
    final upcomingPending = _normalizeUpcomingJobs(
      _upcomingJobs,
    ).where(_isPendingJob).toList();
    final nearbyPending = _nearbyRequests
        .where(_isNearbyPendingRequest)
        .toList();

    final merged = <Map<String, dynamic>>[];
    final seen = <String>{};

    for (final item in nearbyPending) {
      final copy = Map<String, dynamic>.from(item);
      if (!_jobMatchesSelectedServices(copy)) continue;
      final key = _jobUniqueKey(copy);
      if (seen.add(key)) {
        merged.add(copy);
      }
    }

    for (final item in upcomingPending) {
      final copy = Map<String, dynamic>.from(item);
      if (!_jobMatchesSelectedServices(copy)) continue;
      final key = _jobUniqueKey(copy);
      if (seen.add(key)) {
        merged.add(copy);
      }
    }

    return merged;
  }

  bool _isNearbyPendingRequest(Map<String, dynamic> job) {
    const blocked = {
      'completed',
      'cancelled',
      'cancel',
      'rejected',
      'reject',
      'done',
    };
    final status = _stringField(job, 'status').toLowerCase();
    if (blocked.contains(status)) return false;
    if (status.contains('accepted')) return false;

    final bookingType = _stringField(job, 'booking_type').toLowerCase();
    if (bookingType.contains('accepted') ||
        bookingType.contains('upcoming') ||
        bookingType.contains('confirmed')) {
      return false;
    }
    return true;
  }

  String _jobUniqueKey(Map<String, dynamic> job) {
    final bookingId = _intField(job, 'booking_id');
    if (bookingId > 0) return 'booking:$bookingId';

    final id = _intField(job, 'id');
    if (id > 0) return 'id:$id';

    return '${_stringField(job, 'customer_name')}|${_stringField(job, 'scheduled_date')}|${_stringField(job, 'start_date')}|${_stringField(job, 'address')}|${_stringField(job, 'location')}';
  }

  String _stringField(
    Map<String, dynamic> job,
    String key, {
    String fallback = '',
  }) {
    final value = job[key];
    if (value == null) return fallback;
    final text = value.toString().trim();
    return text.isEmpty ? fallback : text;
  }

  Widget _buildAcceptedTab() {
    if (_loadingUpcoming) {
      return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
    }

    if (_upcomingError != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              _upcomingError!,
              style: GoogleFonts.inter(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 12),
            ElevatedButton(
              onPressed: _loadUpcomingJobs,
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

    // Merge _upcomingJobs + _nearbyRequests that are accepted (same as home screen)
    final seen = <int>{};
    final items = <Map<String, dynamic>>[];
    for (final job in _normalizeUpcomingJobs(_upcomingJobs).where(_isAcceptedJob)) {
      final id = _intField(job, 'booking_id');
      if (id > 0 && !seen.add(id)) continue;
      items.add(job);
    }
    for (final req in _nearbyRequests) {
      final status = _stringField(req, 'status').toLowerCase();
      if (!status.contains('accepted') && !status.contains('confirmed') && !status.contains('upcoming')) continue;
      final id = _intField(req, 'booking_id');
      if (id > 0 && !seen.add(id)) continue;
      items.add(req);
    }

    if (items.isNotEmpty) {
      return ListView.separated(
        key: const ValueKey('accepted'),
        padding: const EdgeInsets.all(16),
        itemCount: items.length,
        separatorBuilder: (_, __) => const SizedBox(height: 12),
        itemBuilder: (context, index) {
          final job = items[index];
          final serviceTags = _extractServiceTags(job);
          final bookingId = _intField(job, 'booking_id');
          return GestureDetector(
            onTap: () => _openBookingDetails(job),
            child: _buildUpcomingCard(
              clientName: _stringField(
                job,
                'customer_name',
                fallback: 'Customer',
              ),
              location: _jobLocationLabel(job),
              price: _jobPriceLabel(job),
              duration: _jobDurationLabel(job),
              tags: serviceTags.isEmpty ? const <String>['Job'] : serviceTags,
              dateTime: _formatJobDateTime(job),
              badgeLabel: _stringField(job, 'status', fallback: 'Accepted'),
              badgeColor: Colors.green,
              canAccept: false,
              isAccepting: false,
              isAccepted: true,
              onAccept: () {},
              onViewDetails: () => _openBookingDetails(job),
              onReject: bookingId > 0 ? () => _rejectUpcomingJob(job) : () {},
            ),
          );
        },
      );
    }

    return Center(
      child: Text(
        'No accepted jobs found',
        style: GoogleFonts.inter(
          fontSize: 13,
          fontWeight: FontWeight.w600,
          color: Colors.black54,
        ),
      ),
    );
  }

  double _numberValue(Map<String, dynamic> job, String key) {
    final value = job[key];
    if (value is num) return value.toDouble();
    if (value is String) {
      final parsed = double.tryParse(value.trim());
      if (parsed != null) return parsed;
    }
    return 0;
  }

  String _formatAmount(double amount) {
    if (amount == amount.roundToDouble()) {
      return '₹${amount.toStringAsFixed(0)}';
    }
    return '₹${amount.toStringAsFixed(2)}';
  }

  double _jobAmount(Map<String, dynamic> job) {
    final keys = <String>['total', 'amount', 'total_amount', 'grand_total'];
    for (final key in keys) {
      final value = _numberValue(job, key);
      if (value > 0) return value;
    }
    return 0;
  }

  String _jobPriceLabel(Map<String, dynamic> job) {
    return _formatAmount(_jobAmount(job));
  }

  String _jobLocationLabel(Map<String, dynamic> job) {
    return _stringField(
      job,
      'address',
      fallback: _stringField(job, 'location', fallback: 'Location'),
    );
  }

  String _jobDurationLabel(Map<String, dynamic> job) {
    final slot = _stringField(job, 'time_slot');
    if (slot.isNotEmpty) return slot;

    final duration = _stringField(job, 'duration');
    if (duration.isNotEmpty) return duration;

    return '-';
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

  int _intField(Map<String, dynamic> job, String key) {
    final value = job[key];
    if (value is int) return value;
    if (value is num) return value.toInt();
    if (value is String) {
      return int.tryParse(value.trim()) ?? 0;
    }
    return 0;
  }

  String _titleCaseWords(String value) {
    final words = value
        .trim()
        .split(RegExp(r'\s+'))
        .where((w) => w.isNotEmpty)
        .toList();
    if (words.isEmpty) return '';

    return words
        .map(
          (w) => w.length == 1
              ? w.toUpperCase()
              : '${w[0].toUpperCase()}${w.substring(1).toLowerCase()}',
        )
        .join(' ');
  }

  String _bookingTypeTag(Map<String, dynamic> job) {
    final raw = _stringField(job, 'booking_type').toLowerCase();
    if (raw.isEmpty) return '';
    if (raw.contains('instant')) return 'Instant';
    if (raw.contains('scheduled') || raw.contains('schedule')) {
      return 'Scheduled';
    }
    if (raw.contains('recurring') || raw.contains('repeat')) {
      return 'Recurring';
    }

    return _titleCaseWords(raw.replaceAll('_', ' '));
  }

  List<String> _extractServiceTags(Map<String, dynamic> job) {
    final tags = <String>[];

    void addTag(String raw) {
      final text = raw.trim();
      if (text.isEmpty) return;
      final exists = tags.any(
        (existing) => existing.toLowerCase() == text.toLowerCase(),
      );
      if (!exists) tags.add(text);
    }

    addTag(_stringField(job, 'service_label'));
    addTag(_stringField(job, 'service'));

    final serviceTags = job['service_tags'];
    if (serviceTags is List) {
      for (final item in serviceTags) {
        addTag(item?.toString() ?? '');
      }
    }

    final services = job['services'];
    if (services is List) {
      for (final item in services) {
        if (item is Map<String, dynamic>) {
          final name = (item['name'] ?? item['service_name'] ?? '')
              .toString()
              .trim();
          addTag(name);
        }
      }
    }
    return tags;
  }

  String _formatJobDateTime(Map<String, dynamic> job) {
    final scheduled = _parseDateValue(job['scheduled_date']);
    final startDate = _parseDateValue(job['start_date']);
    final parsed =
        _mergeDateAndTimeSlot(scheduled, job['time_slot']) ??
        _mergeDateAndTimeSlot(startDate, job['time_slot']) ??
        scheduled ??
        startDate;

    if (parsed == null) {
      final slot = _stringField(job, 'time_slot');
      if (slot.isNotEmpty) return slot;
      return 'Instant booking — reach within 30 minutes';
    }

    const months = <String>[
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

    final dateLabel = '${parsed.day} ${months[parsed.month - 1]}';
    final hour24 = parsed.hour;
    final minute = parsed.minute.toString().padLeft(2, '0');
    final hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
    final amPm = hour24 >= 12 ? 'PM' : 'AM';
    return '$dateLabel, $hour12:$minute $amPm';
  }

  Widget _buildUpcomingCard({
    required String clientName,
    required String location,
    required String price,
    required String duration,
    required List<String> tags,
    required String dateTime,
    required String badgeLabel,
    required Color badgeColor,
    required bool canAccept,
    required bool isAccepting,
    required bool isAccepted,
    required VoidCallback onAccept,
    required VoidCallback onViewDetails,
    required VoidCallback onReject,
  }) {
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(14),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.04),
            blurRadius: 6,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              // Avatar
              Container(
                width: 44,
                height: 44,
                decoration: BoxDecoration(
                  color: primaryColor.withValues(alpha: 0.1),
                  shape: BoxShape.circle,
                ),
                child: const Icon(Icons.person, color: primaryColor, size: 24),
              ),
              const SizedBox(width: 10),
              // Client info
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      clientName,
                      style: GoogleFonts.inter(
                        fontSize: 14,
                        fontWeight: FontWeight.w600,
                        color: Colors.black87,
                      ),
                    ),
                    Row(
                      children: [
                        const Icon(
                          Icons.location_on,
                          size: 12,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 2),
                        Text(
                          location,
                          style: GoogleFonts.inter(
                            fontSize: 11,
                            color: Colors.grey,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              // Price + duration
              Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    price,
                    style: GoogleFonts.inter(
                      fontSize: 15,
                      fontWeight: FontWeight.w700,
                      color: primaryColor,
                    ),
                  ),
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 6,
                      vertical: 2,
                    ),
                    decoration: BoxDecoration(
                      color: primaryColor.withValues(alpha: 0.08),
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      duration,
                      style: GoogleFonts.inter(
                        fontSize: 10,
                        color: primaryColor,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
              // View Details chip (top right)
              const SizedBox(width: 8),
              GestureDetector(
                onTap: onViewDetails,
                child: Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 4,
                  ),
                  decoration: BoxDecoration(
                    color: primaryColor,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Text(
                    'maidJobs.card.viewDetails'.tr(),
                    style: GoogleFonts.inter(
                      fontSize: 10,
                      fontWeight: FontWeight.w600,
                      color: Colors.white,
                    ),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          // Tags
          Wrap(
            spacing: 6,
            children: tags
                .map(
                  (tag) => Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 3,
                    ),
                    decoration: BoxDecoration(
                      color: Colors.grey.shade100,
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      tag,
                      style: GoogleFonts.inter(
                        fontSize: 11,
                        color: Colors.black54,
                      ),
                    ),
                  ),
                )
                .toList(),
          ),
          const SizedBox(height: 8),
          // Date / Time prominent row
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 7),
            decoration: BoxDecoration(
              color: primaryColor.withValues(alpha: 0.06),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Row(
              children: [
                const Icon(Icons.calendar_today, size: 13, color: primaryColor),
                const SizedBox(width: 6),
                Expanded(
                  child: Text(
                    dateTime,
                    style: GoogleFonts.inter(
                      fontSize: 13,
                      fontWeight: FontWeight.w600,
                      color: primaryColor,
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 8),
          // Badge row
          Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              Row(
                children: [
                  Icon(Icons.circle, size: 8, color: badgeColor),
                  const SizedBox(width: 4),
                  Text(
                    badgeLabel,
                    style: GoogleFonts.inter(
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                      color: badgeColor,
                    ),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: 12),
          // Bottom action area
          if (isAccepted)
            Center(
              child: Text(
                'Accepted',
                style: GoogleFonts.inter(
                  fontSize: 14,
                  fontWeight: FontWeight.w700,
                  color: Colors.green,
                ),
              ),
            )
          else
            Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    onPressed: onReject,
                    style: OutlinedButton.styleFrom(
                      padding: const EdgeInsets.symmetric(vertical: 8),
                      side: const BorderSide(
                        color: Color(0xFFFF4D4F),
                        width: 1.1,
                      ),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(20),
                      ),
                    ),
                    child: Text(
                      'maidJobs.card.reject'.tr(),
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        color: const Color(0xFFFF4D4F),
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: ElevatedButton(
                    onPressed: canAccept ? onAccept : null,
                    style: ElevatedButton.styleFrom(
                      backgroundColor: primaryColor,
                      padding: const EdgeInsets.symmetric(vertical: 8),
                      elevation: 0,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(20),
                      ),
                    ),
                    child: isAccepting
                        ? SpinKitWave(color: Colors.white, size: 16.0)
                        : Text(
                            'maidJobs.card.accept'.tr(),
                            style: GoogleFonts.inter(
                              fontSize: 13,
                              color: Colors.white,
                              fontWeight: FontWeight.w500,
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

  Widget _buildHomeStyleRequestCard(Map<String, dynamic> job) {
    final bookingId = _intField(job, 'booking_id');
    final clientName = _stringField(job, 'customer_name', fallback: 'Customer');
    final location = _jobLocationLabel(job);
    final price = _jobPriceLabel(job);
    final duration = _jobDurationLabel(job);
    final typeTag = _bookingTypeTag(job);
    final rawTags = _extractServiceTags(job);
    final tags = <String>[
      if (typeTag.isNotEmpty) typeTag,
      ...rawTags.where((tag) => tag.toLowerCase() != typeTag.toLowerCase()),
    ];
    final displayTags = tags.isEmpty ? <String>['Job Request'] : tags;
    final time = _formatJobDateTime(job);
    final isInstantBooking =
      _stringField(job, 'booking_type').toLowerCase().contains('instant');
    final scheduleUnavailableLabel = 'maidJobs.scheduleNotAvailable'.tr();
    final shouldShowSchedule =
      !(isInstantBooking &&
        (time.trim().isEmpty || time == scheduleUnavailableLabel));
    final isAccepting = _acceptingBookingIds.contains(bookingId);

    return Container(
      padding: const EdgeInsets.fromLTRB(18, 16, 18, 16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(28),
        border: Border.all(color: const Color(0xFFB791F8), width: 1.4),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFFB791F8).withValues(alpha: 0.18),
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
                            location,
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
                ],
              ),
            ],
          ),
          const SizedBox(height: 14),
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              children: displayTags
                  .map(
                    (tag) => Padding(
                      padding: const EdgeInsets.only(right: 10),
                      child: Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 14,
                          vertical: 8,
                        ),
                        decoration: BoxDecoration(
                          color: const Color(0xFFF3B9EB),
                          borderRadius: BorderRadius.circular(30),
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
                    ),
                  )
                  .toList(),
            ),
          ),
          if (shouldShowSchedule) ...[
            const SizedBox(height: 14),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              decoration: BoxDecoration(
                color: const Color(0xFFF4ECFF),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: const Color(0xFFD2B8FF)),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    time,
                    style: GoogleFonts.nunito(
                      fontSize: 14,
                      color: const Color(0xFF7E49FF),
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const SizedBox(width: 6),
                ],
              ),
            ),
          ],
          const SizedBox(height: 14),
          SizedBox(
            height: 42,
            child: Row(
              children: [
                Expanded(
                  child: OutlinedButton(
                    onPressed: () => _rejectUpcomingJob(job),
                    style: OutlinedButton.styleFrom(
                      padding: EdgeInsets.zero,
                      minimumSize: const Size.fromHeight(42),
                      tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                      side: const BorderSide(
                        color: Color(0xFFFF4D4F),
                        width: 1.1,
                      ),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(22),
                      ),
                      backgroundColor: Colors.white,
                    ),
                    child: Text(
                      'Reject',
                      style: GoogleFonts.nunito(
                        fontSize: 14,
                        fontWeight: FontWeight.w600,
                        color: const Color(0xFFFF4D4F),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: DecoratedBox(
                    decoration: BoxDecoration(
                      gradient: const LinearGradient(
                        colors: [Color(0xFF6E3BEA), Color(0xFF8A57F8)],
                      ),
                      borderRadius: BorderRadius.circular(22),
                    ),
                    child: ElevatedButton(
                      onPressed: isAccepting
                          ? null
                          : () => _acceptUpcomingJob(job),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: Colors.transparent,
                        shadowColor: Colors.transparent,
                        padding: EdgeInsets.zero,
                        minimumSize: const Size.fromHeight(42),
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
                                fontSize: 14,
                                fontWeight: FontWeight.w600,
                                color: Colors.white,
                              ),
                            ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  // ═══════════════════════════════════════════════════════════════════════
  // ONGOING TAB
  // ═══════════════════════════════════════════════════════════════════════
  Widget _buildOngoingTab() {
    if (_loadingOngoing) {
      return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
    }

    if (_ongoingError != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              _ongoingError!,
              style: GoogleFonts.inter(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 12),
            ElevatedButton(
              onPressed: _loadOngoingJobs,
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

    final items = _normalizeUpcomingJobs(_ongoingJobs);
    if (items.isEmpty) {
      return Center(
        child: Text(
          'maidJobs.empty.noOngoing'.tr(),
          style: GoogleFonts.inter(
            fontSize: 13,
            fontWeight: FontWeight.w600,
            color: Colors.black54,
          ),
        ),
      );
    }

    return ListView.separated(
      key: const ValueKey('ongoing'),
      padding: const EdgeInsets.all(16),
      itemCount: items.length,
      separatorBuilder: (_, __) => const SizedBox(height: 12),
      itemBuilder: (context, index) {
        final job = items[index];
        final tags = _extractServiceTags(job);
        return _buildOngoingCard(
          clientName: _stringField(job, 'customer_name', fallback: 'Customer'),
          location: _jobLocationLabel(job),
          price: _jobPriceLabel(job),
          duration: _jobDurationLabel(job),
          tags: tags.isEmpty ? const <String>['Job'] : tags,
          startedAt: _formatJobDateTime(job),
          remainingLabel: _stringField(
            job,
            'booking_type',
            fallback: 'Ongoing',
          ),
          bookingId: _intField(job, 'booking_id'),
          clientPhone: _stringField(job, 'customer_phone', fallback: ''),
        );
      },
    );
  }

  Widget _buildOngoingCard({
    required String clientName,
    required String location,
    required String price,
    required String duration,
    required List<String> tags,
    required String startedAt,
    required String remainingLabel,
    required int bookingId,
    required String clientPhone,
  }) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.05),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Client row
          Row(
            children: [
              Container(
                width: 44,
                height: 44,
                decoration: BoxDecoration(
                  color: primaryColor.withValues(alpha: 0.1),
                  shape: BoxShape.circle,
                ),
                child: const Icon(Icons.person, color: primaryColor, size: 24),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      clientName,
                      style: GoogleFonts.inter(
                        fontSize: 14,
                        fontWeight: FontWeight.w600,
                        color: Colors.black87,
                      ),
                    ),
                    Row(
                      children: [
                        const Icon(
                          Icons.location_on,
                          size: 12,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 2),
                        Text(
                          location,
                          style: GoogleFonts.inter(
                            fontSize: 11,
                            color: Colors.grey,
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
                    style: GoogleFonts.inter(
                      fontSize: 15,
                      fontWeight: FontWeight.w700,
                      color: primaryColor,
                    ),
                  ),
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 6,
                      vertical: 2,
                    ),
                    decoration: BoxDecoration(
                      color: primaryColor.withValues(alpha: 0.08),
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      duration,
                      style: GoogleFonts.inter(
                        fontSize: 10,
                        color: primaryColor,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: 10),
          // Tags
          Wrap(
            spacing: 6,
            children: tags
                .map(
                  (tag) => Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 3,
                    ),
                    decoration: BoxDecoration(
                      color: Colors.grey.shade100,
                      borderRadius: BorderRadius.circular(8),
                    ),
                    child: Text(
                      tag,
                      style: GoogleFonts.inter(
                        fontSize: 11,
                        color: Colors.black54,
                      ),
                    ),
                  ),
                )
                .toList(),
          ),
          const SizedBox(height: 12),
          // Status row
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'maidJobs.card.status'.tr(),
                style: GoogleFonts.inter(
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  color: Colors.black54,
                ),
              ),
              Text(
                startedAt,
                style: GoogleFonts.inter(fontSize: 11, color: Colors.black54),
              ),
            ],
          ),
          const SizedBox(height: 10),
          // Ongoing badge
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
            decoration: BoxDecoration(
              color: Colors.green.withValues(alpha: 0.1),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.circle, size: 8, color: Colors.green),
                const SizedBox(width: 6),
                Text(
                  remainingLabel,
                  style: GoogleFonts.inter(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: Colors.green,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          // Call Client + View Details
          Row(
            children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: clientPhone.isEmpty
                      ? null
                      : () {
                          final uri = Uri.parse('tel:$clientPhone');
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(
                              content: Text(
                                'maidJobs.snack.calling'.tr(
                                  namedArgs: {'phone': clientPhone},
                                ),
                              ),
                            ),
                          );
                        },
                  icon: const Icon(Icons.phone, size: 16, color: primaryColor),
                  label: Text(
                    'maidJobs.card.callClient'.tr(),
                    style: GoogleFonts.inter(
                      fontSize: 13,
                      fontWeight: FontWeight.w500,
                      color: primaryColor,
                    ),
                  ),
                  style: OutlinedButton.styleFrom(
                    padding: const EdgeInsets.symmetric(vertical: 10),
                    side: const BorderSide(color: primaryColor),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(20),
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: ElevatedButton(
                  onPressed: bookingId > 0
                      ? () {
                          Navigator.push(
                            context,
                            MaterialPageRoute(
                              builder: (_) =>
                                  PartnerOngoingJobScreen(bookingId: bookingId),
                            ),
                          );
                        }
                      : null,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: primaryColor,
                    padding: const EdgeInsets.symmetric(vertical: 10),
                    elevation: 0,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(20),
                    ),
                  ),
                  child: Text(
                    'maidJobs.card.viewDetails'.tr(),
                    style: GoogleFonts.inter(
                      fontSize: 13,
                      color: Colors.white,
                      fontWeight: FontWeight.w500,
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

  // ═══════════════════════════════════════════════════════════════════════
  // COMPLETED TAB
  // ═══════════════════════════════════════════════════════════════════════
  Widget _buildCompletedTab() {
    if (_loadingCompleted) {
      return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
    }

    if (_completedError != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              _completedError!,
              style: GoogleFonts.inter(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 12),
            ElevatedButton(
              onPressed: _loadCompletedJobs,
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

    final items = _normalizeUpcomingJobs(_completedJobs);
    if (items.isEmpty) {
      return Center(
        child: Text(
          'maidJobs.empty.noCompleted'.tr(),
          style: GoogleFonts.inter(
            fontSize: 13,
            fontWeight: FontWeight.w600,
            color: Colors.black54,
          ),
        ),
      );
    }

    return ListView.separated(
      key: const ValueKey('completed'),
      padding: const EdgeInsets.all(16),
      itemCount: items.length,
      separatorBuilder: (_, __) => const SizedBox(height: 12),
      itemBuilder: (context, index) {
        final job = items[index];
        final tags = _extractServiceTags(job);
        return _buildCompletedCard(
          clientName: _stringField(job, 'customer_name', fallback: 'Customer'),
          location: _jobLocationLabel(job),
          price: _jobPriceLabel(job),
          duration: _jobDurationLabel(job),
          tags: tags.isEmpty ? const <String>['Job'] : tags,
          dateTime: _formatJobDateTime(job),
          bookingId: _intField(job, 'booking_id'),
        );
      },
    );
  }

  Widget _buildCompletedCard({
    required String clientName,
    required String location,
    required String price,
    required String duration,
    required List<String> tags,
    required String dateTime,
    required int bookingId,
  }) {
    final safeTags = tags.isEmpty ? const <String>['Job'] : tags;

    return Container(
      padding: const EdgeInsets.fromLTRB(18, 16, 18, 16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(28),
        border: Border.all(color: const Color(0xFFB791F8), width: 1.4),
        boxShadow: [
          BoxShadow(
            color: const Color(0xFFB791F8).withValues(alpha: 0.18),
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
                            location,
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
                  GestureDetector(
                    onTap: bookingId > 0
                        ? () => Navigator.push(
                            context,
                            MaterialPageRoute(
                              builder: (_) =>
                                  PartnerJobDetailsScreen(bookingId: bookingId),
                            ),
                          )
                        : null,
                    child: Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 4,
                      ),
                      decoration: BoxDecoration(
                        color: primaryColor,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Text(
                        'maidJobs.card.viewDetails'.tr(),
                        style: GoogleFonts.nunito(
                          fontSize: 10,
                          fontWeight: FontWeight.w700,
                          color: Colors.white,
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 6),
                  Text(
                    price,
                    style: GoogleFonts.nunito(
                      fontSize: 22,
                      fontWeight: FontWeight.w800,
                      color: const Color.fromARGB(255, 73, 18, 212),
                    ),
                  ),
                  const SizedBox(height: 4),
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
              ),
            ],
          ),
          const SizedBox(height: 14),
          Wrap(
            spacing: 6,
            runSpacing: 8,
            children: safeTags
                .take(2)
                .map(
                  (tag) => Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 14,
                      vertical: 8,
                    ),
                    decoration: BoxDecoration(
                      color: const Color(0xFFF3B9EB),
                      borderRadius: BorderRadius.circular(30),
                    ),
                    child: Text(
                      tag,
                      style: GoogleFonts.nunito(
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                        color: Colors.black87,
                      ),
                    ),
                  ),
                )
                .toList(),
          ),
          const SizedBox(height: 14),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            decoration: BoxDecoration(
              color: const Color(0xFFF4ECFF),
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: const Color(0xFFD2B8FF)),
            ),
            child: Text(
              dateTime,
              style: GoogleFonts.nunito(
                fontSize: 14,
                fontWeight: FontWeight.w700,
                color: const Color(0xFF7E49FF),
              ),
            ),
          ),
          const SizedBox(height: 14),
          SizedBox(
            width: double.infinity,
            height: 42,
            child: ElevatedButton(
              onPressed: null,
              style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFF22C55E),
                disabledBackgroundColor: const Color(0xFF22C55E),
                padding: EdgeInsets.zero,
                elevation: 0,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(22),
                ),
              ),
              child: Text(
                'maidJobs.card.completedBtn'.tr(),
                style: GoogleFonts.nunito(
                  fontSize: 14,
                  color: Colors.white,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
