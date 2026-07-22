import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:image_picker/image_picker.dart';
import 'dart:io';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/partner_details.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER VERIFICATION DETAILS SCREEN - Partner Profile Setup
// ═══════════════════════════════════════════════════════════════════════════
//
// PARTNER FLOW:
// 1. After OTP verification → Navigate to PartnerVerificationDetails
// 2. Partner uploads photo (optional for now)
// 3. Partner enters full name
// 4. Partner selects gender (Male/Female toggle)
// 5. Partner enters age (via calendar date of birth picker)
// 6. Partner selects services they want to offer (dropdown multi-select)
// 7. Click "Next" → Navigate to Partner Dashboard

class PartnerVerificationDetails extends StatefulWidget {
  final String phone;
  final String apiToken;

  const PartnerVerificationDetails({
    super.key,
    required this.phone,
    required this.apiToken,
  });

  @override
  State<PartnerVerificationDetails> createState() =>
      _PartnerVerificationDetailsState();
}

class _PartnerVerificationDetailsState
    extends State<PartnerVerificationDetails> {
  static const primaryColor = Color(0xFF7D42F1);
  static const int _servicesPageSize = 10;
  static const List<Map<String, dynamic>> _fallbackPartnerServices =
      <Map<String, dynamic>>[
        {'id': 1, 'name': 'Pre- Party Express Clean'},
        {'id': 2, 'name': 'After- Party Express Clean'},
        {'id': 3, 'name': 'Packing or Unpacking'},
        {'id': 4, 'name': 'Sweeping & Mopping'},
        {'id': 5, 'name': 'Utensils'},
        {'id': 6, 'name': 'Bathroom & Surface cleaning'},
        {'id': 7, 'name': 'Kitchen Prep'},
        {'id': 8, 'name': 'Ironing & Folding'},
        {'id': 9, 'name': 'Staircase'},
        {'id': 10, 'name': 'Kitchen Cleaning'},
        {'id': 11, 'name': 'Window'},
        {'id': 12, 'name': 'Laundry'},
        {'id': 13, 'name': 'CompleteWardrobe Cleaning'},
        {'id': 14, 'name': 'Balcony'},
        {'id': 15, 'name': 'Fan cleaning'},
        {'id': 16, 'name': 'Kitchen Cabinet Cleaning'},
        {'id': 17, 'name': 'Fridge Surface Cleaning'},
      ];

  // Form Key
  final _formKey = GlobalKey<FormState>();

  // Controllers
  final _nameController = TextEditingController();

  // State Variables
  File? _selectedImage;
  String _selectedGender = 'Male'; // Male or Female
  String _selectedAge = '';
  DateTime? _selectedDateOfBirth;
  final Set<int> _selectedServiceIds = <int>{};
  List<Map<String, dynamic>> _availableServices = <Map<String, dynamic>>[];
  bool _isServicesLoading = false;
  String? _servicesError;
  bool _isLoading = false;

  @override
  void initState() {
    super.initState();
    _loadAvailableServices();
  }

  @override
  void dispose() {
    _nameController.dispose();
    super.dispose();
  }

  Future<void> _loadAvailableServices() async {
    setState(() {
      _isServicesLoading = true;
      _servicesError = null;
      _availableServices = <Map<String, dynamic>>[];
    });

    try {
      final tokenCandidates = <String>{
        widget.apiToken.trim(),
        (await AuthStorage.getPartnerToken() ?? '').trim(),
        (await AuthStorage.getUserToken() ?? '').trim(),
        (await AuthStorage.getToken() ?? '').trim(),
      }.where((token) => token.isNotEmpty).toList(growable: false);

      final nonPartnerTokens = tokenCandidates
          .where((token) => !_isLikelyPartnerToken(token))
          .toList(growable: false);

      final partnerTokens = tokenCandidates
          .where((token) => _isLikelyPartnerToken(token))
          .toList(growable: false);

      final uniqueServices = <Map<String, dynamic>>[];
      final seenIds = <int>{};
      const maxPageGuard = 500;

      void addService(int? id, String? rawName) {
        final name = (rawName ?? '').trim();
        if (id == null || name.isEmpty || seenIds.contains(id)) return;
        seenIds.add(id);
        uniqueServices.add({'id': id, 'name': name});
      }

      void addServices(List<Map<String, dynamic>> services) {
        for (final service in services) {
          addService(_toInt(service['id']), service['name']?.toString());
        }
      }

      Future<bool> loadFromServicesApi({String? token}) async {
        var page = 1;
        var hasMorePages = true;
        var loops = 0;
        var addedTotal = 0;

        while (hasMorePages && loops < maxPageGuard) {
          loops += 1;

          final result = await AuthApi.getServices(
            token: token,
            page: page,
            limit: _servicesPageSize,
          );

          final pageData = result.data ?? [];
          var addedInThisPage = 0;

          for (final service in pageData) {
            final id = service.id;
            final before = uniqueServices.length;
            addService(id, service.name);
            if (uniqueServices.length > before) {
              addedInThisPage += 1;
              addedTotal += 1;
            }
          }

          final currentPage = result.pagination?.currentPage ?? page;
          final lastPage = result.pagination?.lastPage;

          if (lastPage != null) {
            hasMorePages = currentPage < lastPage;
            page = currentPage + 1;
          } else {
            hasMorePages =
                pageData.isNotEmpty && pageData.length >= _servicesPageSize;
            page += 1;
          }

          if (addedInThisPage == 0) {
            hasMorePages = false;
          }
        }

        return addedTotal > 0;
      }

      Future<bool> loadFromPartnerProfile({required String token}) async {
        final profile = await AuthApi.getPartnerProfileRaw(token: token);
        final profileServices = _extractServicesFromPartnerProfile(profile);
        addServices(profileServices);
        return profileServices.isNotEmpty;
      }

      Future<bool> loadFromProfessionalDetails({required String token}) async {
        final details = await AuthApi.getPartnerProfessionalDetails(
          token: token,
        );
        final detailServices = _extractServicesFromProfessionalDetails(details);
        addServices(detailServices);
        return detailServices.isNotEmpty;
      }

      var loaded = false;

      for (final token in nonPartnerTokens) {
        loaded = await loadFromServicesApi(token: token);
        if (loaded) break;
      }

      if (!loaded) {
        loaded = await loadFromServicesApi(token: null);
      }

      if (!loaded) {
        for (final token in <String>[...partnerTokens, ...nonPartnerTokens]) {
          loaded = await loadFromPartnerProfile(token: token);
          if (loaded) {
            print(
              '[PartnerVerification] Loaded services from partner profile.',
            );
            break;
          }
        }
      }

      if (!loaded) {
        for (final token in <String>[...partnerTokens, ...nonPartnerTokens]) {
          loaded = await loadFromProfessionalDetails(token: token);
          if (loaded) {
            print(
              '[PartnerVerification] Loaded services from partner professional details.',
            );
            break;
          }
        }
      }

      if (!loaded) {
        addServices(_fallbackPartnerServices);
        if (uniqueServices.isNotEmpty) {
          loaded = true;
          print(
            '[PartnerVerification] Loaded services from local fallback catalog.',
          );
        }
      }

      if (!mounted) return;
      setState(() {
        _availableServices = uniqueServices;
        if (_availableServices.isEmpty) {
          _servicesError = 'No services available right now.';
        }
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _servicesError = 'Unable to load services. Please try again.';
      });
      print('[PartnerVerification] Failed to load services: $e');
    } finally {
      if (mounted) {
        setState(() => _isServicesLoading = false);
      }
    }
  }

  bool _isLikelyPartnerToken(String token) {
    return token.trim().startsWith('partner_');
  }

  String? _fallbackServiceNameById(int id) {
    for (final service in _fallbackPartnerServices) {
      final serviceId = _toInt(service['id']);
      final serviceName = service['name']?.toString();
      if (serviceId == id && (serviceName?.trim().isNotEmpty ?? false)) {
        return serviceName!.trim();
      }
    }
    return null;
  }

  int? _toInt(dynamic raw) {
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  List<Map<String, dynamic>> _extractServicesFromPartnerProfile(
    Map<String, dynamic> profile,
  ) {
    final dynamic rawData = profile['data'];

    final data = rawData is Map
        ? Map<String, dynamic>.from(rawData)
        : Map<String, dynamic>.from(profile);

    final services = <Map<String, dynamic>>[];
    final seenIds = <int>{};

    void addServiceFromDynamic(dynamic item) {
      if (item is Map) {
        final map = Map<String, dynamic>.from(item);
        final id = _toInt(map['id'] ?? map['service_id'] ?? map['value']);
        final name = (map['name'] ?? map['service_name'] ?? map['label'] ?? '')
            .toString()
            .trim();

        if (id == null || name.isEmpty || !seenIds.add(id)) return;
        services.add({'id': id, 'name': name});
        return;
      }

      final id = _toInt(item);
      if (id == null || !seenIds.add(id)) return;

      final fallbackName = _fallbackServiceNameById(id);
      if (fallbackName == null || fallbackName.isEmpty) return;

      services.add({'id': id, 'name': fallbackName});
    }

    final nestedProfile = data['profile'] is Map
        ? Map<String, dynamic>.from(data['profile'])
        : null;

    final candidates = <dynamic>[
      data['available_services'],
      data['service_options'],
      data['services_catalog'],
      data['all_services'],
      data['service_list'],
      data['service_details'],
      data['services'],
      nestedProfile?['available_services'],
      nestedProfile?['services'],
    ];

    for (final candidate in candidates) {
      if (candidate is! List) continue;

      for (final item in candidate) {
        addServiceFromDynamic(item);
      }

      if (services.isNotEmpty) {
        break;
      }
    }

    return services;
  }

  List<Map<String, dynamic>> _extractServicesFromProfessionalDetails(
    Map<String, dynamic> details,
  ) {
    final rawData = details['data'];
    if (rawData is! Map) return const <Map<String, dynamic>>[];

    final data = Map<String, dynamic>.from(rawData);
    final candidates = <dynamic>[
      data['available_services'],
      data['service_options'],
      data['services_catalog'],
      data['all_services'],
      data['service_list'],
      data['services'],
    ];

    final services = <Map<String, dynamic>>[];
    final seenIds = <int>{};

    for (final candidate in candidates) {
      if (candidate is! List) continue;

      for (final item in candidate) {
        if (item is! Map) continue;

        final map = Map<String, dynamic>.from(item);
        final id = _toInt(map['id'] ?? map['service_id'] ?? map['value']);
        final name = (map['name'] ?? map['service_name'] ?? map['label'] ?? '')
            .toString()
            .trim();

        if (id == null || name.isEmpty || !seenIds.add(id)) continue;
        services.add({'id': id, 'name': name});
      }

      if (services.isNotEmpty) {
        break;
      }
    }

    return services;
  }

  List<String> _selectedServiceNames() {
    final names = <String>[];
    for (final service in _availableServices) {
      final id = service['id'] as int?;
      final name = (service['name'] ?? '').toString();
      if (id != null && _selectedServiceIds.contains(id)) {
        names.add(name);
      }
    }
    return names;
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Pick Image from Gallery or Camera
  // ═══════════════════════════════════════════════════════════════════════════
  Future<void> _pickImage() async {
    final ImagePicker picker = ImagePicker();

    showModalBottomSheet(
      context: context,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) => Container(
        padding: const EdgeInsets.all(24),
        height: 150,
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceEvenly,
          children: [
            // Camera option
            GestureDetector(
              onTap: () async {
                Navigator.pop(context);
                final XFile? image = await picker.pickImage(
                  source: ImageSource.camera,
                );
                if (image != null) {
                  setState(() => _selectedImage = File(image.path));
                }
              },
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    width: 60,
                    height: 60,
                    decoration: BoxDecoration(
                      color: primaryColor.withOpacity(0.1),
                      shape: BoxShape.circle,
                    ),
                    child: const Icon(
                      Icons.camera_alt,
                      size: 30,
                      color: primaryColor,
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    'Camera',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w500,
                      color: Colors.black87,
                    ),
                  ),
                ],
              ),
            ),
            // Gallery option
            GestureDetector(
              onTap: () async {
                Navigator.pop(context);
                final XFile? image = await picker.pickImage(
                  source: ImageSource.gallery,
                );
                if (image != null) {
                  setState(() => _selectedImage = File(image.path));
                }
              },
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    width: 60,
                    height: 60,
                    decoration: BoxDecoration(
                      color: primaryColor.withOpacity(0.1),
                      shape: BoxShape.circle,
                    ),
                    child: const Icon(
                      Icons.photo_library,
                      size: 30,
                      color: primaryColor,
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    'Gallery',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w500,
                      color: Colors.black87,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Pick Date of Birth
  // ═══════════════════════════════════════════════════════════════════════════
  Future<void> _pickDateOfBirth() async {
    final DateTime? picked = await showDatePicker(
      context: context,
      initialDate: _selectedDateOfBirth ?? DateTime(2000),
      firstDate: DateTime(1950),
      lastDate: DateTime.now(),
      builder: (context, child) => Theme(
        data: Theme.of(context).copyWith(
          colorScheme: const ColorScheme.light(
            primary: primaryColor,
            onPrimary: Colors.white,
            surface: Colors.white,
            onSurface: Colors.black87,
          ),
        ),
        child: child!,
      ),
    );

    if (picked != null) {
      setState(() {
        _selectedDateOfBirth = picked;
        _selectedAge = _calculateAge(picked).toString();
      });
    }
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Calculate Age from Date of Birth
  // ═══════════════════════════════════════════════════════════════════════════
  int _calculateAge(DateTime birthDate) {
    final today = DateTime.now();
    int age = today.year - birthDate.year;
    if (today.month < birthDate.month ||
        (today.month == birthDate.month && today.day < birthDate.day)) {
      age--;
    }
    return age;
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Submit Partner Profile
  // ═══════════════════════════════════════════════════════════════════════════
  Future<void> _submitProfile() async {
    if (!_formKey.currentState!.validate()) return;

    if (_selectedServiceIds.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please select at least one service'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    setState(() => _isLoading = true);

    try {
      String token = widget.apiToken.isNotEmpty
          ? widget.apiToken
          : await AuthStorage.getPartnerToken() ?? '';

      // New partner has no token yet — call set-name to obtain one first
      if (token.isEmpty) {
        final setNameResult = await AuthApi.partnerSetName(
          phone: widget.phone,
          name: _nameController.text.trim(),
        );
        if (setNameResult.success != true ||
            (setNameResult.data?.token ?? '').isEmpty) {
          throw Exception(
            setNameResult.message?.isNotEmpty == true
                ? setNameResult.message!
                : 'Failed to initialize account. Please try again.',
          );
        }
        token = setNameResult.data!.token!;
        await AuthStorage.saveToken(token, role: AuthRole.partner);
        await AuthStorage.setCurrentRole(AuthRole.partner);
      }

      // 1. Resolve real service IDs from the API using the live token.
      //    _selectedServiceIds may contain fallback/stale IDs if the services
      //    API was unavailable when the screen loaded (new partner, no token).
      //    Re-fetch the services list now that we have a valid token and match
      //    by name so we always send IDs the backend will accept.
      List<int> resolvedServiceIds = <int>[];
      try {
        final realServices = await AuthApi.getServices(token: token);
        final nameToId = <String, int>{};
        for (final s in realServices.data ?? []) {
          if (s.id != null && (s.name ?? '').trim().isNotEmpty) {
            nameToId[s.name!.trim().toLowerCase()] = s.id!;
          }
        }
        if (nameToId.isNotEmpty) {
          final selectedNames = _selectedServiceNames();
          for (final name in selectedNames) {
            final id = nameToId[name.trim().toLowerCase()];
            if (id != null) resolvedServiceIds.add(id);
          }
        }
      } catch (_) {}

      // Fall back to the locally selected IDs if API re-fetch failed.
      if (resolvedServiceIds.isEmpty) {
        resolvedServiceIds = _selectedServiceIds.toList(growable: false);
      }

      // 2. Update partner profile (name, gender, age, services)
      final age = _selectedDateOfBirth != null
          ? _calculateAge(_selectedDateOfBirth!)
          : 0;

      final profileResult = await AuthApi.updatePartnerProfile(
        token: token,
        name: _nameController.text.trim(),
        gender: _selectedGender,
        age: age,
        services: resolvedServiceIds,
      );

      if (profileResult['success'] != true) {
        throw Exception(profileResult['message'] ?? 'Failed to update profile');
      }

      // 2. Upload photo if selected
      if (_selectedImage != null) {
        final photoResult = await AuthApi.uploadPartnerProfilePhoto(
          token: token,
          photo: _selectedImage!,
        );
        if (photoResult['success'] != true) {
          print('[PartnerVerification] Photo upload failed: $photoResult');
          // Non-fatal — continue even if photo fails
        }
      }

      if (!mounted) return;

      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Basic details saved!'),
          backgroundColor: Colors.green,
        ),
      );

      // Navigate to Partner Professional Details
      Navigator.of(context).push(
        MaterialPageRoute(
          builder: (context) => PartnerDetails(
            phone: widget.phone,
            name: _nameController.text,
            services: _selectedServiceNames(),
          ),
        ),
      );
    } catch (e) {
      print('[PartnerVerification] Error: $e');
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
      );
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      resizeToAvoidBottomInset: true,
      backgroundColor: Colors.white,
      appBar: AppBar(
        toolbarHeight: 52,
        backgroundColor: Colors.white,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: primaryColor, size: 20),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'Tell us about yourself',
          style: GoogleFonts.inter(
            fontSize: 15,
            fontWeight: FontWeight.w600,
            color: primaryColor,
          ),
        ),
        centerTitle: false,
      ),
      body: SingleChildScrollView(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 24.0, vertical: 16.0),
          child: Form(
            key: _formKey,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Please fill in your basic details to get started',
                  style: GoogleFonts.inter(
                    fontSize: 13,
                    fontWeight: FontWeight.w400,
                    color: Colors.black54,
                  ),
                ),

                const SizedBox(height: 24),

                // ═══════════════════════════════════════════════════════════════
                // 1. PHOTO UPLOAD SECTION
                // ═══════════════════════════════════════════════════════════════
                Center(
                  child: Stack(
                    children: [
                      // Photo Container with dashed border
                      GestureDetector(
                        onTap: _pickImage,
                        child: Container(
                          width: 120,
                          height: 120,
                          decoration: BoxDecoration(
                            shape: BoxShape.circle,
                            color: primaryColor.withOpacity(0.05),
                            border: Border.all(
                              color: primaryColor.withOpacity(0.3),
                              width: 2,
                              strokeAlign: BorderSide.strokeAlignInside,
                            ),
                          ),
                          child: _selectedImage != null
                              ? ClipOval(
                                  child: Image.file(
                                    _selectedImage!,
                                    fit: BoxFit.cover,
                                    width: 120,
                                    height: 120,
                                  ),
                                )
                              : Center(
                                  child: Icon(
                                    Icons.camera_alt,
                                    size: 48,
                                    color: primaryColor.withOpacity(0.6),
                                  ),
                                ),
                        ),
                      ),

                      // Plus Button to add/change photo
                      Positioned(
                        bottom: 0,
                        right: 0,
                        child: GestureDetector(
                          onTap: _pickImage,
                          child: Container(
                            width: 36,
                            height: 36,
                            decoration: const BoxDecoration(
                              shape: BoxShape.circle,
                              color: primaryColor,
                            ),
                            child: const Icon(
                              Icons.add,
                              color: Colors.white,
                              size: 20,
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),

                const SizedBox(height: 12),

                Center(
                  child: Text(
                    'Upload photo',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w500,
                      color: primaryColor,
                    ),
                  ),
                ),

                const SizedBox(height: 32),

                // ═══════════════════════════════════════════════════════════════
                // 2. FULL NAME FIELD
                // ═══════════════════════════════════════════════════════════════
                Text(
                  'FULL NAME',
                  style: GoogleFonts.inter(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: primaryColor,
                    letterSpacing: 0.5,
                  ),
                ),

                const SizedBox(height: 8),

                TextFormField(
                  controller: _nameController,
                  keyboardType: TextInputType.name,
                  validator: (value) {
                    if (value == null || value.isEmpty) {
                      return 'Please enter your name';
                    }
                    return null;
                  },
                  style: GoogleFonts.inter(fontSize: 15, color: Colors.black87),
                  decoration: InputDecoration(
                    hintText: 'Enter your name',
                    hintStyle: GoogleFonts.inter(
                      color: Colors.grey[400],
                      fontSize: 14,
                    ),
                    contentPadding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 14,
                    ),
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: BorderSide(
                        color: primaryColor.withOpacity(0.3),
                      ),
                    ),
                    enabledBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: BorderSide(
                        color: primaryColor.withOpacity(0.3),
                      ),
                    ),
                    focusedBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: const BorderSide(
                        color: primaryColor,
                        width: 2,
                      ),
                    ),
                    errorBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: const BorderSide(color: Colors.red),
                    ),
                    focusedErrorBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: const BorderSide(color: Colors.red, width: 2),
                    ),
                  ),
                ),

                const SizedBox(height: 24),

                // ═══════════════════════════════════════════════════════════════
                // 3. GENDER SELECTION (Toggle)
                // ═══════════════════════════════════════════════════════════════
                Text(
                  'GENDER',
                  style: GoogleFonts.inter(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: primaryColor,
                    letterSpacing: 0.5,
                  ),
                ),

                const SizedBox(height: 8),

                Container(
                  decoration: BoxDecoration(
                    border: Border.all(color: primaryColor.withOpacity(0.3)),
                    borderRadius: BorderRadius.circular(25),
                  ),
                  child: Row(
                    children: [
                      // Male Button
                      Expanded(
                        child: GestureDetector(
                          onTap: () => setState(() => _selectedGender = 'Male'),
                          child: Container(
                            padding: const EdgeInsets.symmetric(vertical: 14),
                            decoration: BoxDecoration(
                              color: _selectedGender == 'Male'
                                  ? primaryColor
                                  : Colors.transparent,
                              borderRadius: const BorderRadius.only(
                                topLeft: Radius.circular(25),
                                bottomLeft: Radius.circular(25),
                              ),
                            ),
                            child: Center(
                              child: Text(
                                'Male',
                                style: GoogleFonts.inter(
                                  fontSize: 15,
                                  fontWeight: FontWeight.w600,
                                  color: _selectedGender == 'Male'
                                      ? Colors.white
                                      : primaryColor,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                      // Female Button
                      Expanded(
                        child: GestureDetector(
                          onTap: () =>
                              setState(() => _selectedGender = 'Female'),
                          child: Container(
                            padding: const EdgeInsets.symmetric(vertical: 14),
                            decoration: BoxDecoration(
                              color: _selectedGender == 'Female'
                                  ? primaryColor
                                  : Colors.transparent,
                              borderRadius: const BorderRadius.only(
                                topRight: Radius.circular(25),
                                bottomRight: Radius.circular(25),
                              ),
                            ),
                            child: Center(
                              child: Text(
                                'Female',
                                style: GoogleFonts.inter(
                                  fontSize: 15,
                                  fontWeight: FontWeight.w600,
                                  color: _selectedGender == 'Female'
                                      ? Colors.white
                                      : primaryColor,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),

                const SizedBox(height: 24),

                // ═══════════════════════════════════════════════════════════════
                // 4. AGE FIELD WITH DATE OF BIRTH PICKER
                // ═══════════════════════════════════════════════════════════════
                Text(
                  'AGE',
                  style: GoogleFonts.inter(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: primaryColor,
                    letterSpacing: 0.5,
                  ),
                ),

                const SizedBox(height: 8),

                TextFormField(
                  controller: TextEditingController(text: _selectedAge),
                  readOnly: true,
                  validator: (value) {
                    if (value == null || value.isEmpty) {
                      return 'Please select date of birth';
                    }
                    return null;
                  },
                  onTap: _pickDateOfBirth,
                  style: GoogleFonts.inter(fontSize: 15, color: Colors.black87),
                  decoration: InputDecoration(
                    hintText: '28',
                    hintStyle: GoogleFonts.inter(
                      color: Colors.grey[400],
                      fontSize: 14,
                    ),
                    contentPadding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 14,
                    ),
                    suffixIcon: const Padding(
                      padding: EdgeInsets.all(12.0),
                      child: Icon(
                        Icons.calendar_today,
                        color: primaryColor,
                        size: 20,
                      ),
                    ),
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: BorderSide(
                        color: primaryColor.withOpacity(0.3),
                      ),
                    ),
                    enabledBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: BorderSide(
                        color: primaryColor.withOpacity(0.3),
                      ),
                    ),
                    focusedBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: const BorderSide(
                        color: primaryColor,
                        width: 2,
                      ),
                    ),
                    errorBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: const BorderSide(color: Colors.red),
                    ),
                    focusedErrorBorder: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(25),
                      borderSide: const BorderSide(color: Colors.red, width: 2),
                    ),
                  ),
                ),

                const SizedBox(height: 24),

                // ═══════════════════════════════════════════════════════════════
                // 5. SERVICES DROPDOWN MULTI-SELECT
                // ═══════════════════════════════════════════════════════════════
                Text(
                  'WHAT SERVICES YOU LIKE TO CHOOSE?',
                  style: GoogleFonts.inter(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: primaryColor,
                    letterSpacing: 0.5,
                  ),
                ),

                const SizedBox(height: 8),

                GestureDetector(
                  onTap: () => _showServicesBottomSheet(),
                  child: Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 14,
                    ),
                    decoration: BoxDecoration(
                      border: Border.all(color: primaryColor.withOpacity(0.3)),
                      borderRadius: BorderRadius.circular(25),
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Expanded(
                          child: Text(
                            _selectedServiceIds.isEmpty
                                ? 'Select the service'
                                : '${_selectedServiceIds.length} service${_selectedServiceIds.length > 1 ? 's' : ''} selected',
                            style: GoogleFonts.inter(
                              color: _selectedServiceIds.isEmpty
                                  ? Colors.grey[400]
                                  : Colors.black87,
                              fontSize: 14,
                            ),
                          ),
                        ),
                        const Icon(Icons.expand_more, color: primaryColor),
                      ],
                    ),
                  ),
                ),

                const SizedBox(height: 32),

                // ═══════════════════════════════════════════════════════════════
                // 6. NEXT BUTTON
                // ═══════════════════════════════════════════════════════════════
                SizedBox(
                  width: double.infinity,
                  height: 52,
                  child: ElevatedButton(
                    onPressed: _isLoading ? null : _submitProfile,
                    style: ElevatedButton.styleFrom(
                      backgroundColor: primaryColor,
                      foregroundColor: Colors.white,
                      elevation: 0,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(30),
                      ),
                    ),
                    child: _isLoading
                        ? SpinKitWave(color: Colors.white, size: 24.0)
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
    );
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Show Services Selection Bottom Sheet
  // ═══════════════════════════════════════════════════════════════════════════
  void _showServicesBottomSheet() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) {
        return StatefulBuilder(
          builder: (context, setModalState) {
            return DraggableScrollableSheet(
              initialChildSize: 0.7,
              minChildSize: 0.5,
              maxChildSize: 0.9,
              expand: false,
              builder: (context, scrollController) {
                return Column(
                  children: [
                    // Handle bar
                    Container(
                      margin: const EdgeInsets.only(top: 12, bottom: 16),
                      width: 40,
                      height: 4,
                      decoration: BoxDecoration(
                        color: Colors.grey[300],
                        borderRadius: BorderRadius.circular(2),
                      ),
                    ),
                    // Title
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 24),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            'Select Services',
                            style: GoogleFonts.inter(
                              fontSize: 18,
                              fontWeight: FontWeight.w700,
                              color: primaryColor,
                            ),
                          ),
                          TextButton(
                            onPressed: () => Navigator.pop(context),
                            child: Text(
                              'Done',
                              style: GoogleFonts.inter(
                                fontSize: 14,
                                fontWeight: FontWeight.w600,
                                color: primaryColor,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const Divider(),
                    // Services List
                    Expanded(
                      child: _isServicesLoading
                          ? Center(child: SpinKitWave(color: primaryColor, size: 30.0))
                          : _servicesError != null
                          ? Center(
                              child: Column(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Text(
                                    _servicesError!,
                                    textAlign: TextAlign.center,
                                    style: GoogleFonts.inter(
                                      fontSize: 14,
                                      color: Colors.black87,
                                    ),
                                  ),
                                  const SizedBox(height: 12),
                                  ElevatedButton(
                                    onPressed: _loadAvailableServices,
                                    style: ElevatedButton.styleFrom(
                                      backgroundColor: primaryColor,
                                      foregroundColor: Colors.white,
                                    ),
                                    child: const Text('Retry'),
                                  ),
                                ],
                              ),
                            )
                          : ListView.builder(
                              controller: scrollController,
                              padding: const EdgeInsets.symmetric(
                                horizontal: 24,
                              ),
                              itemCount: _availableServices.length,
                              itemBuilder: (context, index) {
                                final service = _availableServices[index];
                                final serviceId = service['id'] as int?;
                                final serviceName = (service['name'] ?? '')
                                    .toString();
                                if (serviceId == null) {
                                  return const SizedBox.shrink();
                                }

                                final isSelected = _selectedServiceIds.contains(
                                  serviceId,
                                );

                                return CheckboxListTile(
                                  contentPadding: EdgeInsets.zero,
                                  title: Text(
                                    serviceName,
                                    style: GoogleFonts.inter(
                                      fontSize: 14,
                                      color: Colors.black87,
                                    ),
                                  ),
                                  value: isSelected,
                                  onChanged: (bool? checked) {
                                    setModalState(() {
                                      setState(() {
                                        if (checked == true) {
                                          _selectedServiceIds.add(serviceId);
                                        } else {
                                          _selectedServiceIds.remove(serviceId);
                                        }
                                      });
                                    });
                                  },
                                  controlAffinity:
                                      ListTileControlAffinity.leading,
                                  activeColor: primaryColor,
                                  checkColor: Colors.white,
                                );
                              },
                            ),
                    ),

                    const SizedBox(height: 50),
                  ],
                );
              },
            );
          },
        );
      },
    );
  }
}
