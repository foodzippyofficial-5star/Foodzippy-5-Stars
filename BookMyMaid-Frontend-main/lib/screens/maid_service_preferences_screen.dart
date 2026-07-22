import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/listallservices_models.dart'
    as services_model;
import 'package:flutter_spinkit/flutter_spinkit.dart';

class MaidServicePreferencesScreen extends StatefulWidget {
  const MaidServicePreferencesScreen({super.key});

  @override
  State<MaidServicePreferencesScreen> createState() =>
      _MaidServicePreferencesScreenState();
}

class _MaidServicePreferencesScreenState
    extends State<MaidServicePreferencesScreen> {
  static const Color primaryColor = Color(0xFF7D42F1);

  final List<services_model.Datum> _availableServices =
      <services_model.Datum>[];
  final Set<int> _selectedServiceIds = <int>{};

  String? _token;
  bool _loading = true;
  bool _saving = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _loadData();
  }

  Future<void> _loadData() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        if (!mounted) return;
        setState(() {
          _loading = false;
          _error = 'Missing partner token. Please login again.';
        });
        return;
      }
      _token = token;

      final results = await Future.wait([
        _loadAllServices(token),
        AuthApi.getPartnerProfile(token: token),
      ]);

      final available = results[0] as List<services_model.Datum>;
      final profileRes = results[1] as dynamic;

      final availableById = <int, services_model.Datum>{};
      for (final service in available) {
        final id = service.id;
        if (id != null) {
          availableById[id] = service;
        }
      }

      final resolvedSelected = <int>{};
      final selectedRaw = profileRes.data?.services ?? <int>[];
      for (final serviceId in selectedRaw) {
        if (availableById.containsKey(serviceId)) {
          resolvedSelected.add(serviceId);
        }
      }

      if (!mounted) return;
      setState(() {
        _availableServices
          ..clear()
          ..addAll(available);
        _selectedServiceIds
          ..clear()
          ..addAll(resolvedSelected);
        _loading = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _availableServices.clear();
        _loading = false;
        _error = 'Unable to load services right now.';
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

  void _toggleService(int serviceId, bool enabled) {
    setState(() {
      if (enabled) {
        _selectedServiceIds.add(serviceId);
      } else {
        _selectedServiceIds.remove(serviceId);
      }
    });
  }

  void _showSnack(String message, {bool isError = false}) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(message),
        backgroundColor: isError ? Colors.red : Colors.green,
      ),
    );
  }

  Future<void> _saveChanges() async {
    final token = _token;
    if (token == null || token.isEmpty) {
      _showSnack('Missing partner token. Please login again.', isError: true);
      return;
    }
    if (_selectedServiceIds.isEmpty) {
      _showSnack('Please enable at least one service.', isError: true);
      return;
    }

    setState(() => _saving = true);
    try {
      final response = await AuthApi.updatePartnerProfile(
        token: token,
        services: _selectedServiceIds.toList(growable: false),
      );

      final success = response['success'] == true;
      if (!mounted) return;
      if (success) {
        _showSnack('Service preferences updated successfully.');
        Navigator.pop(context, true);
        return;
      }

      _showSnack(
        (response['message'] ?? 'Failed to update service preferences.')
            .toString(),
        isError: true,
      );
    } catch (_) {
      _showSnack('Failed to update service preferences.', isError: true);
    } finally {
      if (!mounted) return;
      setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF2F2F2),
      appBar: AppBar(
        backgroundColor: const Color(0xFFF2F2F2),
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: primaryColor),
          onPressed: () => Navigator.pop(context),
        ),
        titleSpacing: 0,
      ),
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 430),
            child: Column(
              children: [
                Expanded(
                  child: Container(
                    margin: const EdgeInsets.fromLTRB(14, 0, 14, 0),
                    padding: const EdgeInsets.fromLTRB(18, 10, 18, 0),
                    color: Colors.white,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Service Preferences',
                          style: GoogleFonts.inter(
                            fontSize: 24,
                            fontWeight: FontWeight.w700,
                            color: primaryColor,
                          ),
                        ),
                        const SizedBox(height: 14),
                        Text(
                          'WHAT SERVICES YOU LIKE TO CHOOSE?',
                          style: GoogleFonts.inter(
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                            letterSpacing: 0.4,
                            color: primaryColor,
                          ),
                        ),
                        const SizedBox(height: 12),
                        if (_loading)
                          Padding(
                            padding: const EdgeInsets.only(top: 24),
                            child: Center(child: SpinKitWave(color: primaryColor, size: 30.0)),
                          )
                        else
                          Expanded(
                            child: RefreshIndicator(
                              onRefresh: _loadData,
                              child: ListView.separated(
                                physics: const AlwaysScrollableScrollPhysics(),
                                padding: const EdgeInsets.only(bottom: 20),
                                itemCount: _availableServices.isEmpty
                                    ? 1
                                    : _availableServices.length,
                                separatorBuilder: (_, __) =>
                                    const SizedBox(height: 10),
                                itemBuilder: (context, index) {
                                  if (_availableServices.isEmpty) {
                                    return Padding(
                                      padding: const EdgeInsets.only(top: 40),
                                      child: Center(
                                        child: Text(
                                          _error ??
                                              'No services available right now.',
                                          textAlign: TextAlign.center,
                                          style: GoogleFonts.inter(
                                            fontSize: 13,
                                            fontWeight: FontWeight.w500,
                                            color: Colors.black54,
                                          ),
                                        ),
                                      ),
                                    );
                                  }

                                  final service = _availableServices[index];
                                  final serviceId = service.id;
                                  final enabled =
                                      serviceId != null &&
                                      _selectedServiceIds.contains(serviceId);
                                  return _buildServiceTile(
                                    service: service,
                                    enabled: enabled,
                                    onChanged: (value) {
                                      if (serviceId != null) {
                                        _toggleService(serviceId, value);
                                      }
                                    },
                                  );
                                },
                              ),
                            ),
                          ),
                      ],
                    ),
                  ),
                ),
                Container(
                  margin: const EdgeInsets.fromLTRB(14, 0, 14, 14),
                  padding: const EdgeInsets.fromLTRB(18, 14, 18, 18),
                  color: Colors.white,
                  width: double.infinity,
                  child: Column(
                    children: [
                      if (_error != null)
                        Padding(
                          padding: const EdgeInsets.only(bottom: 10),
                          child: Align(
                            alignment: Alignment.centerLeft,
                            child: Text(
                              _error!,
                              style: GoogleFonts.inter(
                                fontSize: 12,
                                fontWeight: FontWeight.w500,
                                color: Colors.red.shade600,
                              ),
                            ),
                          ),
                        ),
                      SizedBox(
                        width: double.infinity,
                        height: 48,
                        child: ElevatedButton(
                          onPressed: _saving || _loading ? null : _saveChanges,
                          style: ElevatedButton.styleFrom(
                            elevation: 0,
                            backgroundColor: primaryColor,
                            foregroundColor: Colors.white,
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(24),
                            ),
                          ),
                          child: _saving
                              ? SpinKitWave(color: Colors.white, size: 20.0)
                              : Text(
                                  'Update Changes',
                                  style: GoogleFonts.inter(
                                    fontSize: 14,
                                    fontWeight: FontWeight.w700,
                                  ),
                                ),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildServiceTile({
    required services_model.Datum service,
    required bool enabled,
    required ValueChanged<bool> onChanged,
  }) {
    return Container(
      height: 42,
      padding: const EdgeInsets.only(left: 14, right: 8),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: primaryColor.withOpacity(0.55)),
      ),
      child: Row(
        children: [
          Expanded(
            child: Text(
              (service.name ?? '').trim().isNotEmpty
                  ? service.name!.trim()
                  : 'Service ${service.id ?? ''}',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: GoogleFonts.inter(
                fontSize: 12,
                fontWeight: FontWeight.w500,
                color: Colors.black87,
              ),
            ),
          ),
          Transform.scale(
            scale: 0.72,
            child: Switch(
              value: enabled,
              activeColor: Colors.white,
              activeTrackColor: primaryColor,
              inactiveThumbColor: Colors.white,
              inactiveTrackColor: const Color(0xFFE7DCF8),
              onChanged: onChanged,
            ),
          ),
        ],
      ),
    );
  }
}
