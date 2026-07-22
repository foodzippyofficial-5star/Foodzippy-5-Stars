import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:geocoding/geocoding.dart';
import 'package:geolocator/geolocator.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:http/http.dart' as http;
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/list_addressmodels.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'address_details_screen.dart';
import 'confirm_location_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class SearchLocationScreen extends StatefulWidget {
  const SearchLocationScreen({super.key});

  @override
  State<SearchLocationScreen> createState() => _SearchLocationScreenState();
}

class _SearchLocationScreenState extends State<SearchLocationScreen> {
  // Controller for the search field to handle state
  final TextEditingController _searchController = TextEditingController();
  bool _isLocating = false;

  // Places Autocomplete state
  List<Map<String, String>> _suggestions = [];
  bool _isSearching = false;
  Timer? _debounce;

  // Saved addresses state
  List<Datum> _addresses = [];
  bool _isLoadingAddresses = false;
  int? _selectedAddressIndex; // Track which address is selected
  int? _deletingAddressId;
  String _confirmedAddress = '';
  bool _isConfirmedAddressSelected = false;

  @override
  void initState() {
    super.initState();
    _searchController.addListener(_onSearchChanged);
    _loadConfirmedAddress();
    _loadAddresses();
  }

  Future<void> _loadConfirmedAddress() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final saved = (prefs.getString('confirmed_address') ?? '').trim();
      if (!mounted) return;
      setState(() {
        _confirmedAddress = saved;
      });
    } catch (e) {
      debugPrint('[SearchLocation] Failed to load confirmed address: $e');
    }
  }

  Future<void> _saveConfirmedAddress(String address) async {
    final normalized = address.trim();
    if (normalized.isEmpty) return;
    try {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setString('confirmed_address', normalized);
      if (!mounted) return;
      setState(() => _confirmedAddress = normalized);
    } catch (e) {
      debugPrint('[SearchLocation] Failed to save confirmed address: $e');
    }
  }

  Future<void> _loadAddresses() async {
    setState(() => _isLoadingAddresses = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final result = await AuthApi.getAddresses(token: token);
      if (mounted) setState(() => _addresses = result.data ?? []);
    } catch (e) {
      debugPrint('[SearchLocation] Failed to load addresses: $e');
    } finally {
      if (mounted) setState(() => _isLoadingAddresses = false);
    }
  }

  String _formatAddress(Datum addr) {
    final parts =
        [
              addr.address,
              addr.apartment,
              addr.floor,
              addr.buildingName,
              addr.locality,
              addr.area,
              addr.city,
              addr.state,
              addr.postalCode,
            ]
            .where((s) => s != null && s.toString().trim().isNotEmpty)
            .map((s) => s.toString().trim())
            .toList();
    return parts.join(', ');
  }

  String _normalizeAddressForCompare(String raw) {
    return raw
        .replaceAll('\n', ' ')
        .replaceAll(RegExp(r'\s+'), ' ')
        .trim()
        .toLowerCase();
  }

  bool get _shouldShowConfirmedAddressFallback {
    if (_addresses.isEmpty) return false;
    final saved = _confirmedAddress.trim();
    if (saved.isEmpty) return false;
    final normalizedSaved = _normalizeAddressForCompare(saved);
    for (final addr in _addresses) {
      final formatted = _formatAddress(addr);
      if (_normalizeAddressForCompare(formatted) == normalizedSaved) {
        return false;
      }
    }
    return true;
  }

  Future<bool> _clearConfirmedAddressIfMatches(String address) async {
    final normalizedAddress = _normalizeAddressForCompare(address);
    if (normalizedAddress.isEmpty) return false;

    var didMatch = false;
    final saved = (_confirmedAddress).trim();
    if (saved.isNotEmpty &&
        _normalizeAddressForCompare(saved) == normalizedAddress) {
      didMatch = true;
      if (mounted) {
        setState(() {
          _confirmedAddress = '';
          _isConfirmedAddressSelected = false;
        });
      }
    }

    final prefs = await SharedPreferences.getInstance();
    final stored = (prefs.getString('confirmed_address') ?? '').trim();
    if (stored.isNotEmpty &&
        _normalizeAddressForCompare(stored) == normalizedAddress) {
      didMatch = true;
      await prefs.remove('confirmed_address');
    }

    return didMatch;
  }

  Future<void> _promoteFallbackConfirmedAddress() async {
    if (_addresses.isEmpty) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.remove('confirmed_address');
      if (mounted) {
        setState(() {
          _confirmedAddress = '';
          _isConfirmedAddressSelected = false;
        });
      }
      return;
    }

    final fallbackAddress = _formatAddress(_addresses.first).trim();
    if (fallbackAddress.isEmpty) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.remove('confirmed_address');
      if (mounted) {
        setState(() {
          _confirmedAddress = '';
          _isConfirmedAddressSelected = false;
        });
      }
      return;
    }

    await _saveConfirmedAddress(fallbackAddress);
  }

  Future<void> _selectSavedAddress(Datum addr, int index) async {
    final selectedAddress = _formatAddress(addr);
    if (selectedAddress.isEmpty) return;
    setState(() {
      _selectedAddressIndex = index;
      _isConfirmedAddressSelected = false;
    });
    await _saveConfirmedAddress(selectedAddress);
    // Persist the address ID so the cart screen can pre-select the same address.
    if (addr.id != null) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setInt('confirmed_address_id', addr.id!);
    }
    Future.delayed(const Duration(milliseconds: 300), () {
      Navigator.pop(context, selectedAddress);
    });
  }

  Future<void> _confirmAndDeleteAddress(Datum addr) async {
    final addressId = addr.id;
    if (addressId == null) return;

    final shouldDelete = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('Delete address?'),
        content: const Text('Do you want to delete this location?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Delete'),
          ),
        ],
      ),
    );

    if (shouldDelete != true) return;

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Not logged in'),
            backgroundColor: Colors.red,
          ),
        );
      }
      return;
    }

    setState(() => _deletingAddressId = addressId);
    try {
      final result = await AuthApi.deleteAddress(
        token: token,
        addressId: addressId,
      );
      if (!mounted) return;

      final success = result['success'] == true;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            success
                ? 'Address deleted successfully'
                : (result['message'] ?? 'Failed to delete address'),
          ),
          backgroundColor: success ? Colors.green : Colors.red,
        ),
      );

      if (success) {
        final deletedAddress = _formatAddress(addr);
        final wasConfirmedAddress = await _clearConfirmedAddressIfMatches(
          deletedAddress,
        );
        setState(() {
          _addresses.removeWhere((a) => a.id == addressId);
          _selectedAddressIndex = null;
        });
        if (wasConfirmedAddress) {
          await _promoteFallbackConfirmedAddress();
        }
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Delete failed: $e'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _deletingAddressId = null);
    }
  }

  void _onSearchChanged() {
    _debounce?.cancel();
    final query = _searchController.text.trim();
    if (query.length < 3) {
      if (_suggestions.isNotEmpty) setState(() => _suggestions = []);
      return;
    }
    _debounce = Timer(const Duration(milliseconds: 400), () {
      _fetchSuggestions(query);
    });
  }

  Future<void> _fetchSuggestions(String input) async {
    setState(() => _isSearching = true);
    try {
      final url = ApiConstants.placesAutocomplete(input);
      final response = await http
          .get(Uri.parse(url))
          .timeout(const Duration(seconds: 10));
      if (!mounted) return;
      final data = jsonDecode(response.body) as Map<String, dynamic>;
      if (data['status'] == 'OK') {
        final predictions = data['predictions'] as List<dynamic>;
        setState(() {
          _suggestions = predictions
              .map(
                (p) => {
                  'description': p['description'] as String,
                  'place_id': p['place_id'] as String,
                  'main_text':
                      (p['structured_formatting']?['main_text'] ?? '')
                          as String,
                  'secondary_text':
                      (p['structured_formatting']?['secondary_text'] ?? '')
                          as String,
                },
              )
              .toList();
        });
      } else {
        setState(() => _suggestions = []);
      }
    } catch (_) {
      if (mounted) setState(() => _suggestions = []);
    } finally {
      if (mounted) setState(() => _isSearching = false);
    }
  }

  void _selectSuggestion(String description) {
    _searchController.removeListener(_onSearchChanged);
    _searchController.text = description;
    _searchController.selection = TextSelection.fromPosition(
      TextPosition(offset: description.length),
    );
    setState(() => _suggestions = []);
    _searchController.addListener(_onSearchChanged);
  }

  Future<void> _getCurrentLocation() async {
    setState(() => _isLocating = true);
    try {
      // 1. Check if location services are enabled
      final serviceEnabled = await Geolocator.isLocationServiceEnabled();
      if (!serviceEnabled) {
        if (mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text(
                'Location services are disabled. Please enable them.',
              ),
              backgroundColor: Colors.red,
            ),
          );
        }
        return;
      }

      // 2. Check / request permission
      LocationPermission permission = await Geolocator.checkPermission();
      if (permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
        if (permission == LocationPermission.denied) {
          if (mounted) {
            ScaffoldMessenger.of(context).showSnackBar(
              const SnackBar(
                content: Text('Location permission denied.'),
                backgroundColor: Colors.red,
              ),
            );
          }
          return;
        }
      }

      if (permission == LocationPermission.deniedForever) {
        if (mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text(
                'Location permission permanently denied. Please enable it from app settings.',
              ),
              backgroundColor: Colors.red,
              duration: Duration(seconds: 4),
            ),
          );
          await Geolocator.openAppSettings();
        }
        return;
      }

      // 3. Get current position
      final position = await Geolocator.getCurrentPosition(
        locationSettings: const LocationSettings(
          accuracy: LocationAccuracy.high,
          timeLimit: Duration(seconds: 15),
        ),
      );

      // 4. Reverse-geocode to a human-readable address
      final placemarks = await placemarkFromCoordinates(
        position.latitude,
        position.longitude,
      );

      if (!mounted) return;

      if (placemarks.isNotEmpty) {
        final p = placemarks.first;
        final address = [
          p.name,
          p.subLocality,
          p.locality,
          p.administrativeArea,
          p.postalCode,
        ].where((s) => s != null && s.isNotEmpty).join(', ');

        _searchController.text = address;

        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Location detected: $address'),
            backgroundColor: Colors.green,
          ),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Could not fetch location: $e'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _isLocating = false);
    }
  }

  @override
  void dispose() {
    _debounce?.cancel();
    _searchController.removeListener(_onSearchChanged);
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    // Colors extracted from the image
    const Color primaryPurple = Color(0xFF7F4DFF);
    const Color bgGrey = Color(0xFFF3F4F6);
    const Color textDark = Color(0xFF1F2937);
    const Color textGrey = Color(0xFF9CA3AF);

    return Scaffold(
      backgroundColor: bgGrey,
      body: Stack(
        children: [
          // --- BACKGROUND LAYER ---
          // This purple container creates the top background header
          Container(
            height: 240, // Height of the purple section
            width: double.infinity,
            color: primaryPurple,
          ),

          // --- CONTENT LAYER ---
          SafeArea(
            child: Column(
              children: [
                // 1. Header Row (Back Button + Title)
                Padding(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 20,
                  ),
                  child: Row(
                    children: [
                      GestureDetector(
                        onTap: () => Navigator.pop(context),
                        child: const Icon(
                          Icons.arrow_back,
                          color: Colors.white,
                          size: 24,
                        ),
                      ),
                      const SizedBox(width: 16),
                      Text(
                        "Search your Location",
                        style: GoogleFonts.inter(
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ],
                  ),
                ),

                // 2. Scrollable Content
                Expanded(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        // --- Search Bar ---
                        Container(
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(
                              30,
                            ), // High radius for pill shape
                            boxShadow: [
                              BoxShadow(
                                color: Colors.black.withOpacity(0.05),
                                blurRadius: 10,
                                offset: const Offset(0, 4),
                              ),
                            ],
                          ),
                          child: TextField(
                            controller: _searchController,
                            decoration: InputDecoration(
                              hintText: "Search locality, sector, area",
                              hintStyle: GoogleFonts.inter(
                                color: textGrey,
                                fontSize: 14,
                              ),
                              prefixIcon: const Icon(
                                Icons.search,
                                color: Colors.black87,
                                size: 22,
                              ),
                              suffixIcon: _isSearching
                                  ? const Padding(
                                      padding: const EdgeInsets.all(12),
                                      child: SpinKitWave(color: const Color(0xFFE31E9D), size: 18.0),
                                    )
                                  : (_searchController.text.isNotEmpty
                                        ? IconButton(
                                            icon: const Icon(
                                              Icons.clear,
                                              size: 18,
                                              color: Colors.grey,
                                            ),
                                            onPressed: () {
                                              _searchController.clear();
                                              setState(() => _suggestions = []);
                                            },
                                          )
                                        : null),
                              border: InputBorder.none,
                              contentPadding: const EdgeInsets.symmetric(
                                horizontal: 20,
                                vertical: 14,
                              ),
                            ),
                          ),
                        ),

                        // --- Autocomplete Suggestions Dropdown ---
                        if (_suggestions.isNotEmpty)
                          Container(
                            margin: const EdgeInsets.only(top: 6),
                            decoration: BoxDecoration(
                              color: Colors.white,
                              borderRadius: BorderRadius.circular(16),
                              boxShadow: [
                                BoxShadow(
                                  color: Colors.black.withOpacity(0.08),
                                  blurRadius: 12,
                                  offset: const Offset(0, 4),
                                ),
                              ],
                            ),
                            child: ListView.separated(
                              shrinkWrap: true,
                              physics: const NeverScrollableScrollPhysics(),
                              padding: EdgeInsets.zero,
                              itemCount: _suggestions.length,
                              separatorBuilder: (_, __) => Divider(
                                height: 1,
                                thickness: 1,
                                color: Colors.grey[100],
                                indent: 56,
                              ),
                              itemBuilder: (context, index) {
                                final s = _suggestions[index];
                                return InkWell(
                                  onTap: () =>
                                      _selectSuggestion(s['description']!),
                                  borderRadius: index == 0
                                      ? const BorderRadius.vertical(
                                          top: Radius.circular(16),
                                        )
                                      : index == _suggestions.length - 1
                                      ? const BorderRadius.vertical(
                                          bottom: Radius.circular(16),
                                        )
                                      : BorderRadius.zero,
                                  child: Padding(
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 16,
                                      vertical: 12,
                                    ),
                                    child: Row(
                                      children: [
                                        const Icon(
                                          Icons.location_on_outlined,
                                          color: Color(0xFF7F4DFF),
                                          size: 20,
                                        ),
                                        const SizedBox(width: 12),
                                        Expanded(
                                          child: Column(
                                            crossAxisAlignment:
                                                CrossAxisAlignment.start,
                                            children: [
                                              Text(
                                                s['main_text']!,
                                                style: GoogleFonts.inter(
                                                  fontSize: 14,
                                                  fontWeight: FontWeight.w600,
                                                  color: const Color(
                                                    0xFF1F2937,
                                                  ),
                                                ),
                                              ),
                                              if (s['secondary_text']!
                                                  .isNotEmpty)
                                                Text(
                                                  s['secondary_text']!,
                                                  style: GoogleFonts.inter(
                                                    fontSize: 12,
                                                    color: Colors.grey[500],
                                                  ),
                                                ),
                                            ],
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                );
                              },
                            ),
                          ),

                        const SizedBox(height: 24),

                        // --- Add Address / Current Location Card ---
                        Container(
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
                          child: Column(
                            children: [
                              _buildActionTile(
                                icon: Icons.add,
                                text: "Add Address",
                                color: primaryPurple,
                                onTap: () async {
                                  await Navigator.push(
                                    context,
                                    MaterialPageRoute(
                                      builder: (context) =>
                                          const AddressDetailsScreen(),
                                    ),
                                  );
                                  _loadAddresses(); // refresh after adding
                                },
                              ),
                              Padding(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 16,
                                ),
                                child: Divider(
                                  height: 1,
                                  thickness: 1,
                                  color: Colors.grey[100],
                                ),
                              ),
                              _buildActionTile(
                                icon: Icons.my_location, // Target icon
                                text: "Use current location",
                                color: primaryPurple,
                                isLoading: _isLocating,
                                onTap: () async {
                                  final result = await Navigator.push<String>(
                                    context,
                                    MaterialPageRoute(
                                      builder: (_) =>
                                          const ConfirmLocationScreen(),
                                    ),
                                  );
                                  if (result != null &&
                                      result.isNotEmpty &&
                                      mounted) {
                                    await _saveConfirmedAddress(result);
                                    Navigator.pop(context, result);
                                  }
                                },
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 30),

                        // --- Saved Addresses Header ---
                        Text(
                          "SAVED ADDRESSES",
                          style: GoogleFonts.inter(
                            color: Colors.grey[500],
                            fontSize: 13,
                            fontWeight: FontWeight.w600,
                            letterSpacing: 0.5,
                          ),
                        ),

                        const SizedBox(height: 16),

                        // --- Saved Addresses List ---
                        if (_isLoadingAddresses)
                          Center(
                            child: Padding(
                              padding: const EdgeInsets.symmetric(vertical: 24),
                              child: SpinKitWave(color: const Color(0xFFE31E9D), size: 30.0),
                            ),
                          )
                        else if (_addresses.isEmpty &&
                            !_shouldShowConfirmedAddressFallback)
                          Padding(
                            padding: const EdgeInsets.symmetric(vertical: 16),
                            child: Text(
                              'No saved addresses yet.',
                              style: GoogleFonts.inter(
                                color: Colors.grey[500],
                                fontSize: 13,
                              ),
                            ),
                          )
                        else ...[
                          if (_shouldShowConfirmedAddressFallback)
                            Padding(
                              padding: EdgeInsets.only(
                                bottom: _addresses.isNotEmpty ? 12 : 0,
                              ),
                              child: InkWell(
                                onTap: () async {
                                  final selectedAddress = _confirmedAddress
                                      .trim();
                                  if (selectedAddress.isEmpty) return;
                                  setState(() {
                                    _isConfirmedAddressSelected = true;
                                    _selectedAddressIndex = null;
                                  });
                                  await _saveConfirmedAddress(selectedAddress);
                                  Future.delayed(
                                    const Duration(milliseconds: 300),
                                    () {
                                      Navigator.pop(context, selectedAddress);
                                    },
                                  );
                                },
                                borderRadius: BorderRadius.circular(16),
                                child: Container(
                                  width: double.infinity,
                                  padding: const EdgeInsets.fromLTRB(
                                    16,
                                    16,
                                    48,
                                    16,
                                  ),
                                  decoration: BoxDecoration(
                                    color: Colors.white,
                                    borderRadius: BorderRadius.circular(16),
                                    border: _isConfirmedAddressSelected
                                        ? Border.all(
                                            color: primaryPurple,
                                            width: 2,
                                          )
                                        : null,
                                    boxShadow: [
                                      BoxShadow(
                                        color: Colors.black.withOpacity(0.05),
                                        blurRadius: 10,
                                        offset: const Offset(0, 4),
                                      ),
                                    ],
                                  ),
                                  child: Row(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Container(
                                        padding: const EdgeInsets.all(8),
                                        decoration: BoxDecoration(
                                          color: Colors.grey[100],
                                          borderRadius: BorderRadius.circular(
                                            8,
                                          ),
                                        ),
                                        child: const Icon(
                                          Icons.location_on,
                                          color: Colors.black54,
                                          size: 20,
                                        ),
                                      ),
                                      const SizedBox(width: 16),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment:
                                              CrossAxisAlignment.start,
                                          children: [
                                            Text(
                                              'Current selected address',
                                              style: GoogleFonts.inter(
                                                color: textDark,
                                                fontSize: 16,
                                                fontWeight: FontWeight.w700,
                                              ),
                                            ),
                                            const SizedBox(height: 4),
                                            Text(
                                              _confirmedAddress,
                                              style: GoogleFonts.inter(
                                                color: Colors.grey[600],
                                                fontSize: 12,
                                                height: 1.5,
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

                          ...List.generate(_addresses.length, (i) {
                            final addr = _addresses[i];
                            final parts = _formatAddress(addr);
                            final isSelected = _selectedAddressIndex == i;
                            return Padding(
                              padding: EdgeInsets.only(
                                bottom: i < _addresses.length - 1 ? 12 : 0,
                              ),
                              child: Stack(
                                children: [
                                  // Main tappable card
                                  InkWell(
                                    onTap: () => _selectSavedAddress(addr, i),
                                    borderRadius: BorderRadius.circular(16),
                                    child: Container(
                                      width: double.infinity,
                                      padding: const EdgeInsets.fromLTRB(
                                        16,
                                        16,
                                        48,
                                        16,
                                      ),
                                      decoration: BoxDecoration(
                                        color: Colors.white,
                                        borderRadius: BorderRadius.circular(16),
                                        border: isSelected
                                            ? Border.all(
                                                color: primaryPurple,
                                                width: 2,
                                              )
                                            : null,
                                        boxShadow: [
                                          BoxShadow(
                                            color: Colors.black.withOpacity(
                                              0.05,
                                            ),
                                            blurRadius: 10,
                                            offset: const Offset(0, 4),
                                          ),
                                        ],
                                      ),
                                      child: Row(
                                        crossAxisAlignment:
                                            CrossAxisAlignment.start,
                                        children: [
                                          Container(
                                            padding: const EdgeInsets.all(8),
                                            decoration: BoxDecoration(
                                              color: Colors.grey[100],
                                              borderRadius:
                                                  BorderRadius.circular(8),
                                            ),
                                            child: const Icon(
                                              Icons.location_on,
                                              color: Colors.black54,
                                              size: 20,
                                            ),
                                          ),
                                          const SizedBox(width: 16),
                                          Expanded(
                                            child: Column(
                                              crossAxisAlignment:
                                                  CrossAxisAlignment.start,
                                              children: [
                                                Text(
                                                  addr.label ?? 'Address',
                                                  style: GoogleFonts.inter(
                                                    color: textDark,
                                                    fontSize: 16,
                                                    fontWeight: FontWeight.w700,
                                                  ),
                                                ),
                                                const SizedBox(height: 4),
                                                Text(
                                                  parts.isNotEmpty
                                                      ? parts
                                                      : 'No details available',
                                                  style: GoogleFonts.inter(
                                                    color: Colors.grey[600],
                                                    fontSize: 12,
                                                    height: 1.5,
                                                  ),
                                                ),
                                              ],
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                  ),

                                  // 3-dots menu anchored to top-right
                                  Positioned(
                                    top: 4,
                                    right: 4,
                                    child: _deletingAddressId == addr.id
                                        ? const Padding(
                                            padding: const EdgeInsets.all(10),
                                            child: SpinKitWave(color: const Color(0xFF7F4DFF), size: 18.0),
                                          )
                                        : PopupMenuButton<String>(
                                            icon: const Icon(
                                              Icons.more_vert,
                                              color: Colors.black54,
                                              size: 22,
                                            ),
                                            padding: EdgeInsets.zero,
                                            splashRadius: 24,
                                            shape: RoundedRectangleBorder(
                                              borderRadius:
                                                  BorderRadius.circular(14),
                                            ),
                                            elevation: 6,
                                            color: Colors.white,
                                            offset: const Offset(0, 36),
                                            onSelected: (value) async {
                                              if (value == 'edit') {
                                                await Navigator.push(
                                                  context,
                                                  MaterialPageRoute(
                                                    builder: (_) =>
                                                        AddressDetailsScreen(
                                                          existingAddress: addr,
                                                        ),
                                                  ),
                                                );
                                                _loadAddresses();
                                              } else if (value == 'delete') {
                                                _confirmAndDeleteAddress(addr);
                                              }
                                            },
                                            itemBuilder: (_) => [
                                              PopupMenuItem<String>(
                                                value: 'edit',
                                                height: 52,
                                                child: Row(
                                                  children: [
                                                    Container(
                                                      padding:
                                                          const EdgeInsets.all(
                                                            7,
                                                          ),
                                                      decoration: BoxDecoration(
                                                        color: const Color(
                                                          0xFFEBE4FF,
                                                        ),
                                                        borderRadius:
                                                            BorderRadius.circular(
                                                              8,
                                                            ),
                                                      ),
                                                      child: const Icon(
                                                        Icons.edit_outlined,
                                                        size: 18,
                                                        color: Color(
                                                          0xFF7F4DFF,
                                                        ),
                                                      ),
                                                    ),
                                                    const SizedBox(width: 12),
                                                    Text(
                                                      'Edit',
                                                      style: GoogleFonts.inter(
                                                        fontSize: 14,
                                                        fontWeight:
                                                            FontWeight.w600,
                                                        color: const Color(
                                                          0xFF1F2937,
                                                        ),
                                                      ),
                                                    ),
                                                  ],
                                                ),
                                              ),
                                              PopupMenuDivider(height: 1),
                                              PopupMenuItem<String>(
                                                value: 'delete',
                                                height: 52,
                                                child: Row(
                                                  children: [
                                                    Container(
                                                      padding:
                                                          const EdgeInsets.all(
                                                            7,
                                                          ),
                                                      decoration: BoxDecoration(
                                                        color: const Color(
                                                          0xFFFFECEC,
                                                        ),
                                                        borderRadius:
                                                            BorderRadius.circular(
                                                              8,
                                                            ),
                                                      ),
                                                      child: const Icon(
                                                        Icons.delete_outline,
                                                        size: 18,
                                                        color: Colors.red,
                                                      ),
                                                    ),
                                                    const SizedBox(width: 12),
                                                    Text(
                                                      'Delete',
                                                      style: GoogleFonts.inter(
                                                        fontSize: 14,
                                                        fontWeight:
                                                            FontWeight.w600,
                                                        color: Colors.red,
                                                      ),
                                                    ),
                                                  ],
                                                ),
                                              ),
                                            ],
                                          ),
                                  ),
                                ],
                              ),
                            );
                          }),
                        ],

                        // Extra spacing at bottom
                        const SizedBox(height: 40),
                      ],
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

  // Helper widget for "Add Address" and "Use current location" items
  Widget _buildActionTile({
    required IconData icon,
    required String text,
    required Color color,
    required VoidCallback onTap,
    bool isLoading = false,
  }) {
    return InkWell(
      onTap: isLoading ? null : onTap,
      borderRadius: BorderRadius.circular(16),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
        child: Row(
          children: [
            Icon(icon, color: color, size: 22),
            const SizedBox(width: 16),
            Expanded(
              child: Text(
                text,
                style: GoogleFonts.inter(
                  color: color,
                  fontSize: 15,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ),
            if (isLoading)
              SpinKitWave(color: color, size: 20.0)
            else
              Icon(Icons.chevron_right, color: Colors.grey[400], size: 24),
          ],
        ),
      ),
    );
  }
}
