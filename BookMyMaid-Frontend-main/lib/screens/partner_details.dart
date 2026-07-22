import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:geocoding/geocoding.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:http/http.dart' as http;
import 'package:latlong2/latlong.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/partner_document_upload.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER DETAILS SCREEN - Professional Information Setup
// ═══════════════════════════════════════════════════════════════════════════
//
// PARTNER FLOW:
// 1. After basic verification → Navigate to PartnerDetails
// 2. Partner selects years of experience (0-5 or More than 5)
// 3. Partner selects available days (M, T, W, T, F, S, S)
// 4. Partner selects preferred time slots (Morning, Afternoon, Night)
// 5. Partner enters preferred working area with map location
// 6. Click "Next" → Navigate to Partner Dashboard

class PartnerDetails extends StatefulWidget {
  final String phone;
  final String name;
  final List<String> services;

  const PartnerDetails({
    super.key,
    required this.phone,
    required this.name,
    required this.services,
  });

  @override
  State<PartnerDetails> createState() => _PartnerDetailsState();
}

class _PartnerDetailsState extends State<PartnerDetails> {
  static const primaryColor = Color(0xFF7D42F1);
  static const double _fallbackLatitude = 19.0760;
  static const double _fallbackLongitude = 72.8777;
  static const bool _fallbackOnlineStatus = true;

  // Form Key
  final _formKey = GlobalKey<FormState>();

  // Controllers
  final _areaController = TextEditingController();
  final _areaFocusNode = FocusNode();

  // State Variables
  String? _selectedExperience;
  List<String> _selectedDays = [];
  String? _selectedTimeSlot;
  bool _isLoading = false;
  bool _isSearchingPlaces = false;
  bool _showSuggestions = false;
  Timer? _suggestionDebounce;
  List<Map<String, String>> _placeSuggestions = [];
  double? _selectedLatitude;
  double? _selectedLongitude;

  // Experience levels
  final List<String> experienceLevels = [
    '0-1 year',
    '1-2 years',
    '2-3 years',
    '3-4 years',
    '4-5 years',
    'More than 5 years',
  ];

  // Days of the week
  final List<Map<String, String>> daysOfWeek = [
    {'label': 'M', 'full': 'Monday'},
    {'label': 'T', 'full': 'Tuesday'},
    {'label': 'W', 'full': 'Wednesday'},
    {'label': 'T', 'full': 'Thursday'},
    {'label': 'F', 'full': 'Friday'},
    {'label': 'S', 'full': 'Saturday'},
    {'label': 'S', 'full': 'Sunday'},
  ];

  // Time slots
  final List<Map<String, dynamic>> timeSlots = [
    {
      'label': 'Morning',
      'time': '8:00 AM - 12:00 PM',
      'icon': Icons.wb_sunny_outlined,
    },
    {
      'label': 'Afternoon',
      'time': '12:00 PM - 5:00 PM',
      'icon': Icons.wb_sunny,
    },
    {
      'label': 'Night',
      'time': '5:00 AM - 9:00 PM',
      'icon': Icons.nightlight_round,
    },
  ];

  @override
  void dispose() {
    _suggestionDebounce?.cancel();
    _areaFocusNode.dispose();
    _areaController.dispose();
    super.dispose();
  }

  Future<void> _searchPlaceSuggestions(String query) async {
    final trimmed = query.trim();
    if (trimmed.length < 2) {
      if (mounted) {
        setState(() {
          _placeSuggestions = [];
          _showSuggestions = false;
          _isSearchingPlaces = false;
        });
      }
      return;
    }

    if (mounted) {
      setState(() {
        _isSearchingPlaces = true;
        _showSuggestions = true;
      });
    }

    try {
      final response = await http
          .get(
            Uri.parse(ApiConstants.placesAutocomplete(trimmed)),
            headers: const {'Host': 'api.prontobe.com'},
          )
          .timeout(const Duration(seconds: 20));

      final decoded = jsonDecode(response.body) as Map<String, dynamic>;
      final predictions = (decoded['predictions'] as List<dynamic>? ?? []);

      final suggestions = predictions
          .map((p) => p as Map<String, dynamic>)
          .map(
            (p) => {
              'description': (p['description'] ?? '').toString(),
              'placeId': (p['place_id'] ?? '').toString(),
            },
          )
          .where((p) => (p['description'] ?? '').isNotEmpty)
          .toList(growable: false);

      if (!mounted) return;
      setState(() {
        _placeSuggestions = suggestions;
        _showSuggestions = suggestions.isNotEmpty;
        _isSearchingPlaces = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _placeSuggestions = [];
        _showSuggestions = false;
        _isSearchingPlaces = false;
      });
    }
  }

  void _onAreaChanged(String value) {
    _suggestionDebounce?.cancel();
    _suggestionDebounce = Timer(const Duration(milliseconds: 350), () {
      _searchPlaceSuggestions(value);
    });
  }

  Future<void> _setLocationFromAddress(String address) async {
    try {
      final locations = await locationFromAddress(address);
      if (locations.isNotEmpty) {
        _selectedLatitude = locations.first.latitude;
        _selectedLongitude = locations.first.longitude;
      }
    } catch (_) {
      // Keep manual address even if geocoding fails.
    }
  }

  Future<void> _selectSuggestion(Map<String, String> suggestion) async {
    final description = suggestion['description'] ?? '';
    _areaController.text = description;
    await _setLocationFromAddress(description);

    if (!mounted) return;
    setState(() {
      _showSuggestions = false;
      _placeSuggestions = [];
    });
    FocusScope.of(context).unfocus();
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Submit Professional Details
  // ═══════════════════════════════════════════════════════════════════════════
  List<String> _apiAvailableDaysFromSelection() {
    const dayToCode = {
      'Monday': 'M',
      'Tuesday': 'T',
      'Wednesday': 'W',
      'Thursday': 'T',
      'Friday': 'F',
      'Saturday': 'S',
      'Sunday': 'S',
    };

    return _selectedDays
        .map((day) => dayToCode[day] ?? day)
        .toList(growable: false);
  }

  Future<void> _submitDetails() async {
    if (!_formKey.currentState!.validate()) return;

    if (_selectedExperience == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please select years of experience'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    if (_selectedDays.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please select at least one available day'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    if (_selectedTimeSlot == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please select a preferred time slot'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    setState(() => _isLoading = true);

    try {
      print('[PartnerDetails] Submitting professional details...');
      print('[PartnerDetails] Phone: ${widget.phone}');
      print('[PartnerDetails] Name: ${widget.name}');
      print('[PartnerDetails] Experience: $_selectedExperience');
      print('[PartnerDetails] Available Days: $_selectedDays');
      print('[PartnerDetails] Time Slot: $_selectedTimeSlot');
      print('[PartnerDetails] Working Area: ${_areaController.text}');
      print('[PartnerDetails] Services: ${widget.services}');

      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.isEmpty) {
        throw Exception('Partner token not found. Please login again.');
      }

      if (_selectedLatitude == null || _selectedLongitude == null) {
        await _setLocationFromAddress(_areaController.text);
      }

      final latitude = _selectedLatitude ?? _fallbackLatitude;
      final longitude = _selectedLongitude ?? _fallbackLongitude;

      await AuthApi.updatePartnerLocation(
        token: token,
        latitude: latitude,
        longitude: longitude,
        isOnline: _fallbackOnlineStatus,
      );

      final response = await AuthApi.updatePartnerProfessionalDetails(
        token: token,
        experience: _selectedExperience!,
        availableDays: _apiAvailableDaysFromSelection(),
        preferredTimeSlots: [_selectedTimeSlot!],
        preferredWorkingArea: _areaController.text,
      );

      final success = response['success'] == true;
      if (!success) {
        final message =
            (response['message']?.toString().trim().isNotEmpty ?? false)
            ? response['message'].toString()
            : 'Failed to save professional details.';
        throw Exception(message);
      }

      if (!mounted) return;

      print('[PartnerDetails] Details saved successfully');

      // Show success message
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Professional details saved!'),
          backgroundColor: Colors.green,
        ),
      );

      // Navigate to Document Upload
      Navigator.of(context).push(
        MaterialPageRoute(
          builder: (context) => PartnerDocumentUpload(
            phone: widget.phone,
            name: widget.name,
            services: widget.services,
            experience: _selectedExperience!,
            availableDays: _selectedDays,
            timeSlot: _selectedTimeSlot!,
            workingArea: _areaController.text,
          ),
        ),
      );
    } catch (e) {
      print('[PartnerDetails] Error: $e');
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
      );
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Show Map Location Picker (Placeholder)
  // ═══════════════════════════════════════════════════════════════════════════
  void _showMapPicker() {
    final lat = _selectedLatitude ?? 19.0760;
    final lng = _selectedLongitude ?? 72.8777;
    final mapController = MapController();
    LatLng picked = LatLng(lat, lng);
    final localAreaController = TextEditingController(
      text: _areaController.text,
    );

    showDialog(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setDialogState) {
          return AlertDialog(
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
            ),
            title: Text(
              'Select Location',
              style: GoogleFonts.inter(
                fontSize: 18,
                fontWeight: FontWeight.w700,
                color: primaryColor,
              ),
            ),
            content: SizedBox(
              width: 360,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  ClipRRect(
                    borderRadius: BorderRadius.circular(12),
                    child: SizedBox(
                      height: 220,
                      child: FlutterMap(
                        mapController: mapController,
                        options: MapOptions(
                          initialCenter: picked,
                          initialZoom: 13,
                          onTap: (_, point) {
                            setDialogState(() => picked = point);
                          },
                        ),
                        children: [
                          TileLayer(
                            urlTemplate:
                                'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                            userAgentPackageName: 'com.pronto.maid_app',
                          ),
                          MarkerLayer(
                            markers: [
                              Marker(
                                point: picked,
                                width: 40,
                                height: 40,
                                child: const Icon(
                                  Icons.location_pin,
                                  color: primaryColor,
                                  size: 40,
                                ),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),
                  TextFormField(
                    controller: localAreaController,
                    decoration: InputDecoration(
                      hintText: 'Enter area name',
                      hintStyle: GoogleFonts.inter(fontSize: 14),
                      border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                      focusedBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(12),
                        borderSide: const BorderSide(
                          color: primaryColor,
                          width: 2,
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    'Tip: Tap on the map to adjust exact location.',
                    style: GoogleFonts.inter(
                      fontSize: 11,
                      color: Colors.black54,
                    ),
                  ),
                ],
              ),
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(dialogContext),
                child: Text(
                  'Cancel',
                  style: GoogleFonts.inter(color: Colors.grey[600]),
                ),
              ),
              ElevatedButton(
                onPressed: () {
                  setState(() {
                    _selectedLatitude = picked.latitude;
                    _selectedLongitude = picked.longitude;
                    _areaController.text = localAreaController.text.trim();
                    _showSuggestions = false;
                  });
                  Navigator.pop(dialogContext);
                },
                style: ElevatedButton.styleFrom(
                  backgroundColor: primaryColor,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(8),
                  ),
                ),
                child: Text(
                  'Confirm',
                  style: GoogleFonts.inter(color: Colors.white),
                ),
              ),
            ],
          );
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      resizeToAvoidBottomInset: true,
      backgroundColor: primaryColor,
      body: SafeArea(
        child: Column(
          children: [
            // ═══════════════════════════════════════════════════════════════
            // HEADER SECTION (Purple Background)
            // ═══════════════════════════════════════════════════════════════
            Padding(
              padding: const EdgeInsets.all(24.0),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // Back Button
                  IconButton(
                    icon: const Icon(Icons.arrow_back, color: Colors.white),
                    onPressed: () => Navigator.pop(context),
                    padding: EdgeInsets.zero,
                    alignment: Alignment.centerLeft,
                  ),
                  const SizedBox(height: 16),
                  // Title
                  Text(
                    'Professional Details',
                    style: GoogleFonts.inter(
                      fontSize: 22,
                      fontWeight: FontWeight.w700,
                      color: Colors.white,
                    ),
                  ),
                  const SizedBox(height: 8),
                  // Subtitle
                  Text(
                    'Tell us about your work experience and when you are available to take sessions',
                    style: GoogleFonts.inter(
                      fontSize: 13,
                      fontWeight: FontWeight.w400,
                      color: Colors.white.withOpacity(0.9),
                    ),
                  ),
                  const SizedBox(height: 24),
                  // Years of Experience Dropdown
                  Text(
                    'Years of Experience',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: Colors.white,
                    ),
                  ),
                  const SizedBox(height: 12),
                  Container(
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: DropdownButtonHideUnderline(
                      child: DropdownButton<String>(
                        isExpanded: true,
                        value: _selectedExperience,
                        hint: Text(
                          'Select Experience level',
                          style: GoogleFonts.inter(
                            color: Colors.grey[500],
                            fontSize: 14,
                          ),
                        ),
                        icon: const Icon(
                          Icons.expand_more,
                          color: primaryColor,
                        ),
                        items: experienceLevels.map((experience) {
                          return DropdownMenuItem<String>(
                            value: experience,
                            child: Text(
                              experience,
                              style: GoogleFonts.inter(
                                fontSize: 14,
                                color: Colors.black87,
                              ),
                            ),
                          );
                        }).toList(),
                        onChanged: (value) {
                          setState(() => _selectedExperience = value);
                        },
                      ),
                    ),
                  ),
                ],
              ),
            ),

            // ═══════════════════════════════════════════════════════════════
            // WHITE CONTENT SECTION
            // ═══════════════════════════════════════════════════════════════
            Expanded(
              child: Container(
                decoration: const BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.only(
                    topLeft: Radius.circular(30),
                    topRight: Radius.circular(30),
                  ),
                ),
                child: SingleChildScrollView(
                  child: Padding(
                    padding: const EdgeInsets.all(24.0),
                    child: Form(
                      key: _formKey,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          // ═══════════════════════════════════════════════════
                          // AVAILABLE DAYS
                          // ═══════════════════════════════════════════════════
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(
                                'Available Days',
                                style: GoogleFonts.inter(
                                  fontSize: 14,
                                  fontWeight: FontWeight.w600,
                                  color: primaryColor,
                                ),
                              ),
                              Row(
                                children: [
                                  Text(
                                    'Everyday',
                                    style: GoogleFonts.inter(
                                      fontSize: 13,
                                      color: Colors.black54,
                                    ),
                                  ),
                                  Radio<bool>(
                                    value: true,
                                    groupValue: _selectedDays.length == 7,
                                    onChanged: (value) {
                                      setState(() {
                                        if (value == true) {
                                          _selectedDays = daysOfWeek
                                              .map((d) => d['full']!)
                                              .toList();
                                        }
                                      });
                                    },
                                    activeColor: primaryColor,
                                  ),
                                ],
                              ),
                            ],
                          ),

                          const SizedBox(height: 16),

                          // Day Selection Buttons
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: daysOfWeek.map((day) {
                              final isSelected = _selectedDays.contains(
                                day['full'],
                              );
                              return GestureDetector(
                                onTap: () {
                                  setState(() {
                                    if (isSelected) {
                                      _selectedDays.remove(day['full']);
                                    } else {
                                      _selectedDays.add(day['full']!);
                                    }
                                  });
                                },
                                child: Container(
                                  width: 40,
                                  height: 40,
                                  decoration: BoxDecoration(
                                    color: isSelected
                                        ? primaryColor
                                        : Colors.white,
                                    shape: BoxShape.circle,
                                    border: Border.all(
                                      color: isSelected
                                          ? primaryColor
                                          : primaryColor.withOpacity(0.3),
                                      width: 2,
                                    ),
                                  ),
                                  child: Center(
                                    child: Text(
                                      day['label']!,
                                      style: GoogleFonts.inter(
                                        fontSize: 14,
                                        fontWeight: FontWeight.w600,
                                        color: isSelected
                                            ? Colors.white
                                            : primaryColor,
                                      ),
                                    ),
                                  ),
                                ),
                              );
                            }).toList(),
                          ),

                          const SizedBox(height: 32),

                          // ═══════════════════════════════════════════════════
                          // PREFERRED TIME SLOTS
                          // ═══════════════════════════════════════════════════
                          Text(
                            'Preferred Time Slots',
                            style: GoogleFonts.inter(
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                              color: primaryColor,
                            ),
                          ),

                          const SizedBox(height: 16),

                          // Time Slot Options
                          ...timeSlots.map((slot) {
                            final isSelected =
                                _selectedTimeSlot == slot['label'];
                            return Padding(
                              padding: const EdgeInsets.only(bottom: 12),
                              child: GestureDetector(
                                onTap: () {
                                  setState(() {
                                    _selectedTimeSlot = slot['label'] as String;
                                  });
                                },
                                child: Container(
                                  padding: const EdgeInsets.all(16),
                                  decoration: BoxDecoration(
                                    color: isSelected
                                        ? primaryColor
                                        : primaryColor.withOpacity(0.05),
                                    borderRadius: BorderRadius.circular(16),
                                    border: Border.all(
                                      color: isSelected
                                          ? primaryColor
                                          : primaryColor.withOpacity(0.2),
                                      width: isSelected ? 2 : 1,
                                    ),
                                  ),
                                  child: Row(
                                    children: [
                                      Icon(
                                        slot['icon'] as IconData,
                                        color: isSelected
                                            ? Colors.white
                                            : primaryColor,
                                        size: 24,
                                      ),
                                      const SizedBox(width: 16),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment:
                                              CrossAxisAlignment.start,
                                          children: [
                                            Text(
                                              slot['label'] as String,
                                              style: GoogleFonts.inter(
                                                fontSize: 15,
                                                fontWeight: FontWeight.w600,
                                                color: isSelected
                                                    ? Colors.white
                                                    : Colors.black87,
                                              ),
                                            ),
                                            const SizedBox(height: 2),
                                            Text(
                                              slot['time'] as String,
                                              style: GoogleFonts.inter(
                                                fontSize: 12,
                                                color: isSelected
                                                    ? Colors.white.withOpacity(
                                                        0.9,
                                                      )
                                                    : Colors.black54,
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                      Radio<bool>(
                                        value: true,
                                        groupValue: isSelected,
                                        onChanged: (value) {
                                          setState(() {
                                            _selectedTimeSlot =
                                                slot['label'] as String;
                                          });
                                        },
                                        activeColor: isSelected
                                            ? Colors.white
                                            : primaryColor,
                                        fillColor: isSelected
                                            ? WidgetStateProperty.all(
                                                Colors.white,
                                              )
                                            : null,
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                            );
                          }),

                          const SizedBox(height: 32),

                          // ═══════════════════════════════════════════════════
                          // PREFERRED WORKING AREA
                          // ═══════════════════════════════════════════════════
                          Text(
                            'Preferred Working Area',
                            style: GoogleFonts.inter(
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                              color: primaryColor,
                            ),
                          ),

                          const SizedBox(height: 12),

                          // Area Input Field
                          TextFormField(
                            controller: _areaController,
                            focusNode: _areaFocusNode,
                            readOnly: false,
                            onTap: () {
                              setState(() => _showSuggestions = true);
                              _searchPlaceSuggestions(_areaController.text);
                            },
                            onChanged: _onAreaChanged,
                            validator: (value) {
                              if (value == null || value.isEmpty) {
                                return 'Please select your working area';
                              }
                              return null;
                            },
                            decoration: InputDecoration(
                              hintText: 'Agra, Makliya nagar',
                              hintStyle: GoogleFonts.inter(
                                color: Colors.grey[400],
                                fontSize: 14,
                              ),
                              prefixIcon: const Icon(
                                Icons.location_on_outlined,
                                color: primaryColor,
                              ),
                              contentPadding: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 14,
                              ),
                              border: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(12),
                                borderSide: BorderSide(
                                  color: primaryColor.withOpacity(0.3),
                                ),
                              ),
                              enabledBorder: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(12),
                                borderSide: BorderSide(
                                  color: primaryColor.withOpacity(0.3),
                                ),
                              ),
                              focusedBorder: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(12),
                                borderSide: const BorderSide(
                                  color: primaryColor,
                                  width: 2,
                                ),
                              ),
                              errorBorder: OutlineInputBorder(
                                borderRadius: BorderRadius.circular(12),
                                borderSide: const BorderSide(color: Colors.red),
                              ),
                            ),
                          ),

                          if (_isSearchingPlaces)
                            const Padding(
                              padding: EdgeInsets.only(top: 8),
                              child: LinearProgressIndicator(minHeight: 2),
                            ),

                          if (_showSuggestions && _placeSuggestions.isNotEmpty)
                            Container(
                              margin: const EdgeInsets.only(top: 6),
                              constraints: const BoxConstraints(maxHeight: 220),
                              decoration: BoxDecoration(
                                color: Colors.white,
                                borderRadius: BorderRadius.circular(12),
                                border: Border.all(
                                  color: primaryColor.withOpacity(0.2),
                                ),
                                boxShadow: [
                                  BoxShadow(
                                    color: Colors.black.withOpacity(0.05),
                                    blurRadius: 8,
                                    offset: const Offset(0, 2),
                                  ),
                                ],
                              ),
                              child: ListView.separated(
                                shrinkWrap: true,
                                itemCount: _placeSuggestions.length,
                                separatorBuilder: (_, __) =>
                                    Divider(height: 1, color: Colors.grey[200]),
                                itemBuilder: (context, index) {
                                  final item = _placeSuggestions[index];
                                  return ListTile(
                                    dense: true,
                                    leading: const Icon(
                                      Icons.location_on_outlined,
                                      color: primaryColor,
                                      size: 18,
                                    ),
                                    title: Text(
                                      item['description'] ?? '',
                                      maxLines: 2,
                                      overflow: TextOverflow.ellipsis,
                                      style: GoogleFonts.inter(
                                        fontSize: 13,
                                        color: Colors.black87,
                                      ),
                                    ),
                                    onTap: () => _selectSuggestion(item),
                                  );
                                },
                              ),
                            ),

                          const SizedBox(height: 16),

                          // Map Preview (Placeholder)
                          GestureDetector(
                            onTap: _showMapPicker,
                            child: Container(
                              height: 150,
                              decoration: BoxDecoration(
                                color: Colors.grey[200],
                                borderRadius: BorderRadius.circular(16),
                                image: const DecorationImage(
                                  image: NetworkImage(
                                    'https://via.placeholder.com/400x200/7D42F1/FFFFFF?text=Map+View',
                                  ),
                                  fit: BoxFit.cover,
                                ),
                              ),
                              child: Center(
                                child: Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 16,
                                    vertical: 8,
                                  ),
                                  decoration: BoxDecoration(
                                    color: Colors.white,
                                    borderRadius: BorderRadius.circular(8),
                                  ),
                                  child: Row(
                                    mainAxisSize: MainAxisSize.min,
                                    children: [
                                      const Icon(
                                        Icons.map,
                                        color: primaryColor,
                                        size: 18,
                                      ),
                                      const SizedBox(width: 8),
                                      Text(
                                        'Tap to select location',
                                        style: GoogleFonts.inter(
                                          fontSize: 13,
                                          fontWeight: FontWeight.w500,
                                          color: primaryColor,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                            ),
                          ),

                          const SizedBox(height: 32),

                          // ═══════════════════════════════════════════════════
                          // NEXT BUTTON
                          // ═══════════════════════════════════════════════════
                          SizedBox(
                            width: double.infinity,
                            height: 52,
                            child: ElevatedButton(
                              onPressed: _isLoading ? null : _submitDetails,
                              style: ElevatedButton.styleFrom(
                                backgroundColor: primaryColor,
                                foregroundColor: Colors.white,
                                elevation: 0,
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(30),
                                ),
                              ),
                              child: _isLoading
                                  ? const SizedBox(
                                      height: 24,
                                      width: 24,
                                      child: CircularProgressIndicator(
                                        valueColor:
                                            AlwaysStoppedAnimation<Color>(
                                              Colors.white,
                                            ),
                                        strokeWidth: 2,
                                      ),
                                    )
                                  : Text(
                                      'Next',
                                      style: GoogleFonts.inter(
                                        fontSize: 16,
                                        fontWeight: FontWeight.w600,
                                      ),
                                    ),
                            ),
                          ),

                          const SizedBox(height: 20),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
