import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:image_picker/image_picker.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:latlong2/latlong.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// MAID PERSONAL INFO SCREEN - Edit personal information
// ═══════════════════════════════════════════════════════════════════════════

class MaidPersonalInfoScreen extends StatefulWidget {
  final String name;
  final String phone;

  const MaidPersonalInfoScreen({
    super.key,
    required this.name,
    required this.phone,
  });

  @override
  State<MaidPersonalInfoScreen> createState() => _MaidPersonalInfoScreenState();
}

class _MaidPersonalInfoScreenState extends State<MaidPersonalInfoScreen> {
  static const primaryColor = Color.fromARGB(255, 255, 213, 5);

  late TextEditingController _nameController;
  late TextEditingController _phoneController;
  final TextEditingController _languagesController = TextEditingController(
    text: 'Hindi, Marathi',
  );
  final TextEditingController _addressController = TextEditingController();

  static const List<String> _defaultGenderOptions = ['Male', 'Female'];
  String _selectedGender = 'Female';
  String _selectedAge = '27 years';
  bool _editingName = false;
  bool _editingPhone = false;
  bool _isSaving = false;
  bool _isUploadingPhoto = false;
  bool _isLoadingProfile = false;
  final ImagePicker _picker = ImagePicker();
  File? _selectedPhoto;
  String? _profilePhotoUrl;
  final LatLng _workingAreaCenter = const LatLng(27.1767, 78.0081);

  @override
  void initState() {
    super.initState();
    _nameController = TextEditingController(
      text: widget.name.isEmpty ? 'Sunita Devi' : widget.name,
    );
    _phoneController = TextEditingController(
      text: widget.phone.isEmpty ? '9829072334' : widget.phone,
    );
    _loadPartnerProfile();
  }

  @override
  void dispose() {
    _nameController.dispose();
    _phoneController.dispose();
    _languagesController.dispose();
    _addressController.dispose();
    super.dispose();
  }

  Future<void> _saveChanges() async {
    final name = _nameController.text.trim();
    final age = _selectedAgeValue();
    final gender = _selectedGender.trim();

    if (name.isEmpty) {
      _showSnack('Please enter your name.', isError: true);
      return;
    }
    if (age <= 0) {
      _showSnack('Please select valid age.', isError: true);
      return;
    }

    setState(() => _isSaving = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('Missing partner token. Please login again.', isError: true);
        return;
      }

      final response = await AuthApi.updatePartnerProfile(
        token: token,
        name: name,
        gender: gender,
        age: age,
      );

      final success = response['success'] == true;
      if (!mounted) return;

      if (success) {
        _showSnack('Changes saved successfully!');
        Navigator.pop(context, true);
        return;
      }

      _showSnack(
        (response['message'] ?? 'Failed to save changes.').toString(),
        isError: true,
      );
    } catch (_) {
      _showSnack('Failed to save changes.', isError: true);
    } finally {
      if (!mounted) return;
      setState(() => _isSaving = false);
    }
  }

  Future<void> _loadPartnerProfile() async {
    if (_isLoadingProfile) return;

    setState(() => _isLoadingProfile = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) return;

      final partnerProfile =
          await AuthApi.getPartnerProfile(token: token.trim());
      final data = partnerProfile.data;
      if (data == null || !mounted) return;

      final name = (data.name ?? '').toString().trim();
      final phone = (data.phone ?? '').toString().trim();
      final gender = _normalizeGender(data.gender?.toString());
      final ageValue = _parseAgeValue(data.age);
      final rawPhotoUrl = (data.photoUrl ?? '').toString().trim();
      final resolvedPhotoUrl = rawPhotoUrl.isEmpty
          ? null
          : ApiConstants.resolveStorageUrl(rawPhotoUrl);

      setState(() {
        if (name.isNotEmpty) {
          _nameController.text = name;
        }
        if (phone.isNotEmpty) {
          _phoneController.text = phone;
        }
        if (gender.isNotEmpty) {
          _selectedGender = gender;
        }
        if (ageValue != null && ageValue > 0) {
          _selectedAge = '$ageValue years';
        }
        if (resolvedPhotoUrl != null && resolvedPhotoUrl.isNotEmpty) {
          _profilePhotoUrl = resolvedPhotoUrl;
        }
      });
    } catch (_) {
      // Ignore profile load errors for this screen.
    } finally {
      if (!mounted) return;
      setState(() => _isLoadingProfile = false);
    }
  }

  int _selectedAgeValue() {
    final digits = RegExp(r'\d+').firstMatch(_selectedAge)?.group(0);
    return int.tryParse(digits ?? '') ?? 0;
  }

  int? _parseAgeValue(dynamic raw) {
    if (raw == null) return null;
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) {
      final digits = RegExp(r'\d+').firstMatch(raw)?.group(0);
      return int.tryParse(digits ?? '');
    }
    return null;
  }

  String _normalizeGender(String? raw) {
    final value = (raw ?? '').trim();
    if (value.isEmpty) return '';
    for (final option in _defaultGenderOptions) {
      if (option.toLowerCase() == value.toLowerCase()) {
        return option;
      }
    }
    return '';
  }

  List<String> _genderItems() {
    return List<String>.from(_defaultGenderOptions);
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

  Future<void> _pickAndUploadProfilePhoto() async {
    final source = await showModalBottomSheet<ImageSource>(
      context: context,
      builder: (ctx) {
        return SafeArea(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              ListTile(
                leading: const Icon(Icons.photo_library_outlined),
                title: const Text('Choose from Gallery'),
                onTap: () => Navigator.pop(ctx, ImageSource.gallery),
              ),
              ListTile(
                leading: const Icon(Icons.camera_alt_outlined),
                title: const Text('Take Photo'),
                onTap: () => Navigator.pop(ctx, ImageSource.camera),
              ),
            ],
          ),
        );
      },
    );

    if (source == null) return;

    try {
      final XFile? image = await _picker.pickImage(
        source: source,
        imageQuality: 85,
      );
      if (image == null) return;

      setState(() => _isUploadingPhoto = true);

      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        _showSnack('Missing partner token. Please login again.', isError: true);
        return;
      }

      final file = File(image.path);
      final response = await AuthApi.uploadPartnerProfilePhoto(
        token: token,
        photo: file,
      );

      final success = response['success'] == true;
      if (success) {
        setState(() => _selectedPhoto = file);
        _showSnack('Profile photo updated successfully!');
        await _loadPartnerProfile();
      } else {
        _showSnack(
          (response['message'] ?? 'Failed to upload profile photo.').toString(),
          isError: true,
        );
      }
    } catch (e) {
      _showSnack('Failed to upload profile photo.', isError: true);
    } finally {
      if (!mounted) return;
      setState(() => _isUploadingPhoto = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0.5,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.black87),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'Personal Information',
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: primaryColor,
          ),
        ),
        centerTitle: true,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            // ── Profile Photo ─────────────────────────────────────────────
            Center(
              child: Stack(
                children: [
                  Container(
                    width: 88,
                    height: 88,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      color: primaryColor.withOpacity(0.1),
                      border: Border.all(color: primaryColor, width: 2),
                    ),
                    child: ClipOval(
                      child: _selectedPhoto != null
                          ? Image.file(
                              _selectedPhoto!,
                              fit: BoxFit.cover,
                              width: 88,
                              height: 88,
                            )
                          : (_profilePhotoUrl != null
                              ? Image.network(
                                  _profilePhotoUrl!,
                                  fit: BoxFit.cover,
                                  width: 88,
                                  height: 88,
                                  loadingBuilder: (context, child, progress) {
                                    if (progress == null) return child;
                                    return const Center(
                                      child: SpinKitWave(
                                        color: primaryColor,
                                        size: 18.0,
                                      ),
                                    );
                                  },
                                  errorBuilder: (context, error, stackTrace) {
                                    return const Icon(
                                      Icons.person,
                                      color: primaryColor,
                                      size: 46,
                                    );
                                  },
                                )
                              : const Icon(
                                  Icons.person,
                                  color: primaryColor,
                                  size: 46,
                                )),
                    ),
                  ),
                  Positioned(
                    bottom: 0,
                    right: 0,
                    child: GestureDetector(
                      onTap: _isUploadingPhoto
                          ? null
                          : _pickAndUploadProfilePhoto,
                      child: Container(
                        width: 28,
                        height: 28,
                        decoration: const BoxDecoration(
                          color: primaryColor,
                          shape: BoxShape.circle,
                        ),
                        child: _isUploadingPhoto
                            ? Center(child: SpinKitWave(color: Colors.white, size: 14.0))
                            : const Icon(
                                Icons.camera_alt,
                                color: Colors.white,
                                size: 15,
                              ),
                      ),
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 8),
            Center(
              child: Text(
                widget.name.isEmpty ? 'Sunita Devi' : widget.name,
                style: GoogleFonts.inter(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: Colors.black87,
                ),
              ),
            ),

            const SizedBox(height: 28),

            // ── Full Name ─────────────────────────────────────────────────
            _buildSectionLabel('Full Name'),
            const SizedBox(height: 6),
            _buildEditableField(
              controller: _nameController,
              editing: _editingName,
              onEditTap: () => setState(() {
                _editingName = true;
                _editingPhone = false;
              }),
            ),

            const SizedBox(height: 16),

            // ── Mobile Number ─────────────────────────────────────────────
            _buildSectionLabel('Mobile Number'),
            const SizedBox(height: 6),
            _buildEditableField(
              controller: _phoneController,
              editing: _editingPhone,
              keyboardType: TextInputType.phone,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onEditTap: () => setState(() {
                _editingPhone = true;
                _editingName = false;
              }),
            ),

            const SizedBox(height: 16),

            // ── Gender + Age row ──────────────────────────────────────────
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                // Gender
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      _buildSectionLabel('Gender'),
                      const SizedBox(height: 6),
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 14,
                          vertical: 4,
                        ),
                        decoration: BoxDecoration(
                          border: Border.all(
                            color: primaryColor.withOpacity(0.3),
                          ),
                          borderRadius: BorderRadius.circular(10),
                        ),
                        child: DropdownButtonHideUnderline(
                          child: DropdownButton<String>(
                            value: _selectedGender,
                            isExpanded: true,
                            style: GoogleFonts.inter(
                              fontSize: 14,
                              color: Colors.black87,
                            ),
                            items: _genderItems()
                                .map(
                                  (g) => DropdownMenuItem(
                                    value: g,
                                    child: Text(
                                      g,
                                      style: GoogleFonts.inter(fontSize: 14),
                                    ),
                                  ),
                                )
                                .toList(),
                            onChanged: (v) =>
                                setState(() => _selectedGender = v!),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 14),
                // Age
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      _buildSectionLabel('Age'),
                      const SizedBox(height: 6),
                      GestureDetector(
                        onTap: () async {
                          final picked = await showDatePicker(
                            context: context,
                            initialDate: DateTime(1998),
                            firstDate: DateTime(1950),
                            lastDate: DateTime.now(),
                            builder: (ctx, child) => Theme(
                              data: Theme.of(ctx).copyWith(
                                colorScheme: const ColorScheme.light(
                                  primary: primaryColor,
                                  onPrimary: Colors.white,
                                ),
                              ),
                              child: child!,
                            ),
                          );
                          if (picked != null) {
                            final age = DateTime.now().year - picked.year;
                            setState(() => _selectedAge = '$age years');
                          }
                        },
                        child: Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 14,
                            vertical: 14,
                          ),
                          decoration: BoxDecoration(
                            border: Border.all(
                              color: primaryColor.withOpacity(0.3),
                            ),
                            borderRadius: BorderRadius.circular(10),
                          ),
                          child: Row(
                            children: [
                              Expanded(
                                child: Text(
                                  _selectedAge,
                                  style: GoogleFonts.inter(
                                    fontSize: 14,
                                    color: Colors.black87,
                                  ),
                                ),
                              ),
                              const Icon(
                                Icons.calendar_today,
                                size: 14,
                                color: primaryColor,
                              ),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),

            const SizedBox(height: 16),

            // ── Preferred Working Area ───────────────────────────────────
            _buildSectionLabel('Preferred Working Area'),
            const SizedBox(height: 6),
            _buildOutlinedField(controller: _addressController, maxLines: 2),
            const SizedBox(height: 10),
            ClipRRect(
              borderRadius: BorderRadius.circular(12),
              child: SizedBox(
                height: 150,
                child: FlutterMap(
                  options: MapOptions(
                    initialCenter: _workingAreaCenter,
                    initialZoom: 14.5,
                    interactionOptions: const InteractionOptions(
                      flags: InteractiveFlag.none,
                    ),
                  ),
                  children: [
                    TileLayer(
                      urlTemplate:
                          'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                      userAgentPackageName: 'com.example.maid_app',
                    ),
                    MarkerLayer(
                      markers: [
                        Marker(
                          point: _workingAreaCenter,
                          width: 36,
                          height: 36,
                          child: const Icon(
                            Icons.location_pin,
                            color: primaryColor,
                            size: 32,
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),

            const SizedBox(height: 32),

            // ── Save Changes Button ───────────────────────────────────────
            SizedBox(
              width: double.infinity,
              height: 50,
              child: ElevatedButton(
                onPressed: _isSaving ? null : _saveChanges,
                style: ElevatedButton.styleFrom(
                  backgroundColor: primaryColor,
                  elevation: 0,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(30),
                  ),
                ),
                child: _isSaving
                    ? SpinKitWave(color: Colors.white, size: 22.0)
                    : Text(
                        'Save Changes',
                        style: GoogleFonts.inter(
                          fontSize: 16,
                          fontWeight: FontWeight.w600,
                          color: Colors.white,
                        ),
                      ),
              ),
            ),
            const SizedBox(height: 50),
          ],
        ),
      ),
    );
  }

  Widget _buildSectionLabel(String text) {
    return Text(
      text,
      style: GoogleFonts.inter(
        fontSize: 13,
        fontWeight: FontWeight.w500,
        color: Colors.black54,
      ),
    );
  }

  Widget _buildEditableField({
    required TextEditingController controller,
    required bool editing,
    required VoidCallback onEditTap,
    TextInputType keyboardType = TextInputType.text,
    List<TextInputFormatter>? inputFormatters,
  }) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
      decoration: BoxDecoration(
        border: Border.all(color: primaryColor.withOpacity(0.3)),
        borderRadius: BorderRadius.circular(10),
      ),
      child: Row(
        children: [
          Expanded(
            child: TextField(
              controller: controller,
              enabled: editing,
              keyboardType: keyboardType,
              inputFormatters: inputFormatters,
              style: GoogleFonts.inter(fontSize: 14, color: Colors.black87),
              decoration: const InputDecoration(
                border: InputBorder.none,
                isDense: true,
                contentPadding: EdgeInsets.symmetric(vertical: 10),
              ),
            ),
          ),
          GestureDetector(
            onTap: onEditTap,
            child: const Padding(
              padding: EdgeInsets.only(left: 8),
              child: Icon(Icons.edit, color: primaryColor, size: 18),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildOutlinedField({
    required TextEditingController controller,
    int maxLines = 1,
  }) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 4),
      decoration: BoxDecoration(
        border: Border.all(color: primaryColor.withOpacity(0.3)),
        borderRadius: BorderRadius.circular(10),
      ),
      child: TextField(
        controller: controller,
        maxLines: maxLines,
        style: GoogleFonts.inter(fontSize: 14, color: Colors.black87),
        decoration: const InputDecoration(
          border: InputBorder.none,
          isDense: true,
          contentPadding: EdgeInsets.symmetric(vertical: 10),
        ),
      ),
    );
  }
}
