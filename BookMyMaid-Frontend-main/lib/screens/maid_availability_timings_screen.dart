import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class MaidAvailabilityTimingsScreen extends StatefulWidget {
  const MaidAvailabilityTimingsScreen({super.key});

  @override
  State<MaidAvailabilityTimingsScreen> createState() =>
      _MaidAvailabilityTimingsScreenState();
}

class _MaidAvailabilityTimingsScreenState
    extends State<MaidAvailabilityTimingsScreen> {
  static const Color primaryColor = Color(0xFF7D42F1);

  static const List<String> _dayOrder = <String>[
    'Monday',
    'Tuesday',
    'Wednesday',
    'Thursday',
    'Friday',
    'Saturday',
    'Sunday',
  ];

  static const Map<String, String> _dayLabels = <String, String>{
    'Monday': 'M',
    'Tuesday': 'T',
    'Wednesday': 'W',
    'Thursday': 'T',
    'Friday': 'F',
    'Saturday': 'S',
    'Sunday': 'S',
  };

  static const Map<String, String> _dayToCode = <String, String>{
    'Monday': 'M',
    'Tuesday': 'T',
    'Wednesday': 'W',
    'Thursday': 'T',
    'Friday': 'F',
    'Saturday': 'S',
    'Sunday': 'S',
  };

  static const List<_SlotItem> _slots = <_SlotItem>[
    _SlotItem(
      label: 'Morning',
      time: '8:00 AM - 12:00 PM',
      icon: Icons.wb_sunny_outlined,
    ),
    _SlotItem(
      label: 'Afternoon',
      time: '12:00 PM - 5:00 PM',
      icon: Icons.wb_twilight_outlined,
    ),
    _SlotItem(
      label: 'Night',
      time: '5:00 AM - 9:00 PM',
      icon: Icons.nightlight_round,
    ),
  ];

  final Set<String> _selectedDays = <String>{};
  String? _selectedSlot;

  String? _token;
  bool _loading = true;
  bool _saving = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _loadData();
  }

  bool get _isEveryday => _selectedDays.length == _dayOrder.length;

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

      final details = await AuthApi.getPartnerProfessionalDetails(token: token);
      final data = (details['data'] is Map<String, dynamic>)
          ? details['data'] as Map<String, dynamic>
          : <String, dynamic>{};

      final loadedDays = _parseDays(data['available_days']);
      final loadedSlots = _parseStringList(data['preferred_time_slots']);

      if (!mounted) return;
      setState(() {
        _selectedDays
          ..clear()
          ..addAll(loadedDays);
        _selectedSlot = _normalizeSlot(
          loadedSlots.isNotEmpty ? loadedSlots.first : null,
        );
        _loading = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _loading = false;
        _error = 'Unable to load availability details right now.';
      });
    }
  }

  List<String> _parseStringList(dynamic value) {
    if (value is List) {
      return value
          .map((e) => e.toString().trim())
          .where((e) => e.isNotEmpty)
          .toList(growable: false);
    }
    if (value is String && value.trim().isNotEmpty) {
      return <String>[value.trim()];
    }
    return <String>[];
  }

  Set<String> _parseDays(dynamic value) {
    final raw = _parseStringList(value);
    final result = <String>{};
    int tUsed = 0;
    int sUsed = 0;

    for (final day in raw) {
      final norm = day.trim().toLowerCase();
      if (norm.startsWith('mon') || norm == 'm') {
        result.add('Monday');
      } else if (norm.startsWith('tue')) {
        result.add('Tuesday');
      } else if (norm.startsWith('wed') || norm == 'w') {
        result.add('Wednesday');
      } else if (norm.startsWith('thu')) {
        result.add('Thursday');
      } else if (norm.startsWith('fri') || norm == 'f') {
        result.add('Friday');
      } else if (norm.startsWith('sat')) {
        result.add('Saturday');
      } else if (norm.startsWith('sun')) {
        result.add('Sunday');
      } else if (norm == 't') {
        if (tUsed == 0) {
          result.add('Tuesday');
        } else {
          result.add('Thursday');
        }
        tUsed++;
      } else if (norm == 's') {
        if (sUsed == 0) {
          result.add('Saturday');
        } else {
          result.add('Sunday');
        }
        sUsed++;
      }
    }
    return result;
  }

  String? _normalizeSlot(String? raw) {
    final value = (raw ?? '').trim().toLowerCase();
    if (value.isEmpty) return null;
    if (value.contains('morn')) return 'Morning';
    if (value.contains('after')) return 'Afternoon';
    if (value.contains('night') || value.contains('even')) return 'Night';
    return null;
  }

  void _toggleDay(String day) {
    setState(() {
      if (_selectedDays.contains(day)) {
        _selectedDays.remove(day);
      } else {
        _selectedDays.add(day);
      }
    });
  }

  void _toggleEveryday(bool enabled) {
    setState(() {
      if (enabled) {
        _selectedDays
          ..clear()
          ..addAll(_dayOrder);
      } else {
        _selectedDays.clear();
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
    if (token == null || token.trim().isEmpty) {
      _showSnack('Missing partner token. Please login again.', isError: true);
      return;
    }
    if (_selectedDays.isEmpty) {
      _showSnack('Please select at least one available day.', isError: true);
      return;
    }
    if (_selectedSlot == null) {
      _showSnack('Please select one preferred time slot.', isError: true);
      return;
    }

    final orderedDays = _dayOrder
        .where(_selectedDays.contains)
        .toList(growable: false);
    final apiDays = orderedDays
        .map((d) => _dayToCode[d] ?? d)
        .toList(growable: false);

    setState(() => _saving = true);
    try {
      final response = await AuthApi.updatePartnerProfessionalDetails(
        token: token,
        availableDays: apiDays,
        preferredTimeSlots: <String>[_selectedSlot!],
      );

      final success = response['success'] == true;
      if (!mounted) return;
      if (success) {
        _showSnack('Availability & timings updated successfully.');
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (context) => MaidHomeScreen(
              phone: '',
              name: '',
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

      _showSnack(
        (response['message'] ?? 'Failed to update availability details.')
            .toString(),
        isError: true,
      );
    } catch (_) {
      _showSnack('Failed to update availability details.', isError: true);
    } finally {
      if (!mounted) return;
      setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        surfaceTintColor: Colors.white,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: primaryColor),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'Available Timings',
          style: GoogleFonts.inter(
            fontSize: 20,
            fontWeight: FontWeight.w700,
            color: primaryColor,
          ),
        ),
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
                    padding: const EdgeInsets.fromLTRB(14, 14, 14, 0),
                    color: Colors.white,
                    child: _loading
                        ? Center(child: SpinKitWave(color: primaryColor, size: 30.0))
                        : SingleChildScrollView(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Row(
                                  children: [
                                    Text(
                                      'Available Days',
                                      style: GoogleFonts.inter(
                                        fontSize: 14,
                                        fontWeight: FontWeight.w700,
                                        color: primaryColor,
                                      ),
                                    ),
                                    const Spacer(),
                                    GestureDetector(
                                      onTap: () =>
                                          _toggleEveryday(!_isEveryday),
                                      child: Row(
                                        children: [
                                          _circleChoice(_isEveryday),
                                          const SizedBox(width: 8),
                                          Text(
                                            'Everyday',
                                            style: GoogleFonts.inter(
                                              fontSize: 14,
                                              fontWeight: FontWeight.w600,
                                              color: primaryColor,
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 14),
                                Row(
                                  mainAxisAlignment:
                                      MainAxisAlignment.spaceBetween,
                                  children: _dayOrder
                                      .map((day) {
                                        final selected = _selectedDays.contains(
                                          day,
                                        );
                                        return _dayChip(
                                          label: _dayLabels[day] ?? day,
                                          selected: selected,
                                          onTap: () => _toggleDay(day),
                                        );
                                      })
                                      .toList(growable: false),
                                ),
                                const SizedBox(height: 22),
                                Text(
                                  'Preferred Time Slots',
                                  style: GoogleFonts.inter(
                                    fontSize: 14,
                                    fontWeight: FontWeight.w700,
                                    color: primaryColor,
                                  ),
                                ),
                                const SizedBox(height: 12),
                                for (final slot in _slots) ...[
                                  _slotCard(slot),
                                  const SizedBox(height: 12),
                                ],
                                if (_error != null)
                                  Padding(
                                    padding: const EdgeInsets.only(top: 8),
                                    child: Text(
                                      _error!,
                                      style: GoogleFonts.inter(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w500,
                                        color: Colors.red.shade600,
                                      ),
                                    ),
                                  ),
                              ],
                            ),
                          ),
                  ),
                ),
                Container(
                  margin: const EdgeInsets.fromLTRB(14, 0, 14, 14),
                  padding: const EdgeInsets.fromLTRB(18, 16, 18, 18),
                  color: Colors.white,
                  width: double.infinity,
                  child: SizedBox(
                    width: double.infinity,
                    height: 48,
                    child: ElevatedButton(
                      onPressed: _saving || _loading ? null : _saveChanges,
                      style: ElevatedButton.styleFrom(
                        elevation: 0,
                        backgroundColor: primaryColor,
                        foregroundColor: Colors.white,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(18),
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
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _circleChoice(bool selected) {
    return Container(
      width: 18,
      height: 18,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        border: Border.all(color: primaryColor, width: 1.4),
      ),
      child: selected
          ? Center(
              child: Container(
                width: 9,
                height: 9,
                decoration: const BoxDecoration(
                  shape: BoxShape.circle,
                  color: primaryColor,
                ),
              ),
            )
          : null,
    );
  }

  Widget _dayChip({
    required String label,
    required bool selected,
    required VoidCallback onTap,
  }) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        width: 38,
        height: 38,
        alignment: Alignment.center,
        decoration: BoxDecoration(
          color: selected ? primaryColor : const Color(0xFFECE8F8),
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: primaryColor.withOpacity(0.55)),
        ),
        child: Text(
          label,
          style: GoogleFonts.inter(
            fontSize: 16,
            fontWeight: FontWeight.w700,
            color: selected ? Colors.white : primaryColor,
          ),
        ),
      ),
    );
  }

  Widget _slotCard(_SlotItem slot) {
    final selected = _selectedSlot == slot.label;

    return InkWell(
      onTap: () => setState(() => _selectedSlot = slot.label),
      borderRadius: BorderRadius.circular(18),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: primaryColor.withOpacity(0.75), width: 1.3),
          gradient: selected
              ? const LinearGradient(
                  colors: <Color>[Color(0xFF7A46EE), Color(0xFF8A42E8)],
                )
              : null,
          color: selected ? null : const Color(0xFFF3EFFA),
        ),
        child: Row(
          children: [
            Icon(
              slot.icon,
              color: selected ? Colors.white : primaryColor,
              size: 22,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    slot.label,
                    style: GoogleFonts.inter(
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                      color: selected ? Colors.white : Colors.black87,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    slot.time,
                    style: GoogleFonts.inter(
                      fontSize: 16,
                      fontWeight: FontWeight.w500,
                      color: selected ? Colors.white70 : primaryColor,
                    ),
                  ),
                ],
              ),
            ),
            Container(
              width: 22,
              height: 22,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: selected ? Colors.white : Colors.transparent,
                border: Border.all(
                  color: selected ? Colors.white : primaryColor,
                  width: 1.5,
                ),
              ),
              child: selected
                  ? const Icon(Icons.check, size: 15, color: primaryColor)
                  : null,
            ),
          ],
        ),
      ),
    );
  }
}

class _SlotItem {
  final String label;
  final String time;
  final IconData icon;

  const _SlotItem({
    required this.label,
    required this.time,
    required this.icon,
  });
}
