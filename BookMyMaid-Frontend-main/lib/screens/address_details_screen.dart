import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
// using app's CenturyGothic via TextStyle
import 'package:http/http.dart' as http;
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/models/list_addressmodels.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

const _kGoogleApiKey = 'AIzaSyAuEcDmVwMdCinL7kLMAUTTIK_bqjp46Sc';

class AddressDetailsScreen extends StatefulWidget {
  final Datum? existingAddress;

  const AddressDetailsScreen({super.key, this.existingAddress});

  @override
  State<AddressDetailsScreen> createState() => _AddressDetailsScreenState();
}

class _AddressDetailsScreenState extends State<AddressDetailsScreen> {
  String selectedAddressType = "Home";

  // Controllers
  final TextEditingController _houseNoController = TextEditingController();
  final TextEditingController _floorController = TextEditingController();
  final TextEditingController _buildingController = TextEditingController();
  final TextEditingController _landmarkController = TextEditingController();
  final TextEditingController _phoneController = TextEditingController();
  final TextEditingController _nameController = TextEditingController();
  final TextEditingController _cityController = TextEditingController();
  final TextEditingController _stateController = TextEditingController();
  final TextEditingController _pincodeController = TextEditingController();
  final TextEditingController _localityController = TextEditingController();

  // Focus nodes (used for purple border on focus)
  final FocusNode _houseNoFocus = FocusNode();
  final FocusNode _floorFocus = FocusNode();
  final FocusNode _buildingFocus = FocusNode();
  final FocusNode _landmarkFocus = FocusNode();
  final FocusNode _phoneFocus = FocusNode();
  final FocusNode _nameFocus = FocusNode();
  final FocusNode _cityFocus = FocusNode();
  final FocusNode _stateFocus = FocusNode();
  final FocusNode _pincodeFocus = FocusNode();
  final FocusNode _localityFocus = FocusNode();

  // City autocomplete state
  List<Map<String, dynamic>> _citySuggestions = [];
  bool _loadingSuggestions = false;
  Timer? _debounceTimer;

  bool _isSaving = false;

  final Color primaryPurple = const Color(0xFF7F4DFF);
  final Color lightPurpleBg = const Color(0xFFEBE4FF);
  final Color bgGrey = const Color(0xFFF5F7FB);
  final Color borderGrey = const Color(0xFFE0E0E0);

  bool get _isEditMode => widget.existingAddress != null;

  @override
  void initState() {
    super.initState();
    _prefillIfEditing();
    _cityController.addListener(_onCityChanged);

    // Rebuild when any field's text or focus changes so borders update when non-empty
    // Controllers
    _houseNoController.addListener(_onAnyFieldChanged);
    _floorController.addListener(_onAnyFieldChanged);
    _buildingController.addListener(_onAnyFieldChanged);
    _landmarkController.addListener(_onAnyFieldChanged);
    _phoneController.addListener(_onAnyFieldChanged);
    _nameController.addListener(_onAnyFieldChanged);
    _cityController.addListener(_onAnyFieldChanged);
    _stateController.addListener(_onAnyFieldChanged);
    _pincodeController.addListener(_onAnyFieldChanged);
    _localityController.addListener(_onAnyFieldChanged);

    // Focus nodes
    _houseNoFocus.addListener(_onAnyFieldChanged);
    _floorFocus.addListener(_onAnyFieldChanged);
    _buildingFocus.addListener(_onAnyFieldChanged);
    _landmarkFocus.addListener(_onAnyFieldChanged);
    _phoneFocus.addListener(_onAnyFieldChanged);
    _nameFocus.addListener(_onAnyFieldChanged);
    _cityFocus.addListener(_onAnyFieldChanged);
    _stateFocus.addListener(_onAnyFieldChanged);
    _pincodeFocus.addListener(_onAnyFieldChanged);
    _localityFocus.addListener(_onAnyFieldChanged);
  }

  void _onAnyFieldChanged() {
    if (!mounted) return;
    setState(() {});
  }


  void _onCityChanged() {
    final input = _cityController.text.trim();
    _debounceTimer?.cancel();
    if (input.length < 2) {
      if (_citySuggestions.isNotEmpty) setState(() => _citySuggestions = []);
      return;
    }
    _debounceTimer = Timer(const Duration(milliseconds: 400), () {
      _fetchCitySuggestions(input);
    });
  }

  Future<void> _fetchCitySuggestions(String input) async {
    if (!mounted) return;
    setState(() => _loadingSuggestions = true);
    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/place/autocomplete/json'
        '?input=${Uri.encodeComponent(input)}'
        '&types=(cities)'
        '&components=country:in'
        '&key=$_kGoogleApiKey',
      );
      final response = await http.get(uri);
      if (!mounted) return;
      final data = jsonDecode(response.body) as Map<String, dynamic>;
      if (data['status'] == 'OK') {
        final predictions = (data['predictions'] as List)
            .cast<Map<String, dynamic>>();
        setState(() {
          _citySuggestions = predictions
              .map(
                (p) => {
                  'place_id': p['place_id'],
                  'description': p['description'],
                  'main_text':
                      (p['structured_formatting'] as Map?)?['main_text'] ??
                      p['description'],
                },
              )
              .toList();
        });
      } else {
        setState(() => _citySuggestions = []);
      }
    } catch (_) {
      if (mounted) setState(() => _citySuggestions = []);
    } finally {
      if (mounted) setState(() => _loadingSuggestions = false);
    }
  }

  Future<void> _selectCity(Map<String, dynamic> suggestion) async {
    final cityName = suggestion['main_text'] as String;
    final placeId = suggestion['place_id'] as String;
    _cityController.removeListener(_onCityChanged);
    _cityController.text = cityName;
    _cityController.addListener(_onCityChanged);
    setState(() => _citySuggestions = []);
    _cityFocus.unfocus();

    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/place/details/json'
        '?place_id=$placeId'
        '&fields=address_component'
        '&key=$_kGoogleApiKey',
      );
      final response = await http.get(uri);
      if (!mounted) return;
      final data = jsonDecode(response.body) as Map<String, dynamic>;
      if (data['status'] == 'OK') {
        final components = (data['result']['address_components'] as List)
            .cast<Map<String, dynamic>>();
        String state = '';
        String postalCode = '';
        String locality = '';
        for (final component in components) {
          final types = (component['types'] as List).cast<String>();
          if (types.contains('administrative_area_level_1')) {
            state = component['long_name'] as String;
          } else if (types.contains('postal_code')) {
            postalCode = component['long_name'] as String;
          } else if (types.contains('sublocality_level_1') ||
              types.contains('sublocality')) {
            locality = component['long_name'] as String;
          }
        }
        setState(() {
          if (state.isNotEmpty) _stateController.text = state;
          if (postalCode.isNotEmpty) _pincodeController.text = postalCode;
          if (locality.isNotEmpty) _localityController.text = locality;
        });
      }
    } catch (_) {
      // Silently ignore – user can fill manually
    }
  }

  void _prefillIfEditing() {
    final addr = widget.existingAddress;
    if (addr == null) return;

    final rawLabel = (addr.label ?? '').trim();
    selectedAddressType = rawLabel.isEmpty ? 'Home' : rawLabel;
    _houseNoController.text = (addr.address ?? '').toString();
    _floorController.text = (addr.floor ?? '').toString();
    _buildingController.text = (addr.buildingName ?? addr.apartment ?? '')
        .toString();
    _cityController.text = (addr.city ?? '').toString();
    _stateController.text = (addr.state ?? '').toString();
    _pincodeController.text = (addr.postalCode ?? '').toString();
    _localityController.text = (addr.locality ?? '').toString();
    _nameController.text = (addr.receiverName ?? '').toString();
    _phoneController.text = (addr.receiverPhone ?? '').toString();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: bgGrey,
      body: Stack(
        children: [
          // --- Purple Background Header ---
          Container(height: 220, width: double.infinity, color: primaryPurple),

          // --- Content ---
          AppSafeArea(
            bottomPadding: false,
            child: Column(
              children: [
                // Custom Header
                Padding(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 16,
                    vertical: 12,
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
                        _isEditMode
                            ? "Edit Address Details"
                            : "Add Address Details",
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ],
                  ),
                ),

                // Scrollable Form Content
                Expanded(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Column(
                      children: [
                        const SizedBox(height: 20),

                        // --- CARD 1: Address Details ---
                        _buildCard(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text(
                                "Address details",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 16,
                                  fontWeight: FontWeight.w700,
                                  color: Colors.black87,
                                ),
                              ),
                              const SizedBox(height: 8),
                              Text(
                                "Save address as",
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 13,
                                  color: Colors.grey,
                                ),
                              ),
                              const SizedBox(height: 12),
                              Row(
                                children: [
                                  _buildTypeButton("Home"),
                                  if (_isEditMode) ...[
                                    const SizedBox(width: 12),
                                    _buildTypeButton("Other"),
                                  ],
                                ],
                              ),
                              const SizedBox(height: 20),
                              Row(
                                children: [
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: "Flat/House No.",
                                      controller: _houseNoController,
                                      focusNode: _houseNoFocus,
                                    ),
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: "Floor (Optional)",
                                      controller: _floorController,
                                      focusNode: _floorFocus,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 16),
                              _buildPillTextField(
                                hint: "Apartment/Building Name*",
                                controller: _buildingController,
                                focusNode: _buildingFocus,
                              ),
                              const SizedBox(height: 16),
                              _buildPillTextField(
                                hint: "Nearby Landmark (Optional)",
                                controller: _landmarkController,
                                focusNode: _landmarkFocus,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 20),

                        // --- CARD 2: City / State / Pincode / Locality ---
                        _buildCard(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              // City with Google Places autocomplete
                              _buildCityField(),
                              const SizedBox(height: 12),
                              Row(
                                children: [
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: 'State*',
                                      controller: _stateController,
                                      focusNode: _stateFocus,
                                    ),
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: 'Pincode*',
                                      controller: _pincodeController,
                                      focusNode: _pincodeFocus,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 12),
                              _buildPillTextField(
                                hint: 'Locality (Optional)',
                                controller: _localityController,
                                focusNode: _localityFocus,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 20),

                        // --- CARD 3: Receiver's Details ---
                        _buildCard(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text(
                                "Receiver's Details",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 15,
                                  fontWeight: FontWeight.w600,
                                  color: Colors.black87,
                                ),
                              ),
                              const SizedBox(height: 4),
                              const Text(
                                "Our professional will reach out to you on this number.",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 12,
                                  color: Colors.grey,
                                ),
                              ),
                              const SizedBox(height: 20),
                              _buildPillTextField(
                                hint: "Receiver's phone number",
                                controller: _phoneController,
                                focusNode: _phoneFocus,
                                prefixText: "+91  ",
                              ),
                              const SizedBox(height: 16),
                              _buildPillTextField(
                                hint: "Receiver's name",
                                controller: _nameController,
                                focusNode: _nameFocus,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 100),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),

      // --- Sticky Bottom Button ---
      bottomNavigationBar: AppBottomInset(
        child: Container(
          padding: const EdgeInsets.all(16),
          decoration: const BoxDecoration(
            color: Colors.white,
            border: Border(top: BorderSide(color: Color(0xFFF3F4F6))),
          ),
          child: SizedBox(
            width: double.infinity,
            height: 50,
            child: ElevatedButton(
              onPressed: _isSaving ? null : _saveAddress,
              style: ElevatedButton.styleFrom(
                backgroundColor: primaryPurple,
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(30),
                ),
                elevation: 0,
              ),
              child: _isSaving
                  ? SpinKitWave(color: Colors.white, size: 22.0)
                  : Text(
                      _isEditMode ? "Update address" : "Save address",
                      style: const TextStyle(
                        fontFamily: 'CenturyGothic',
                        color: Colors.white,
                        fontSize: 16,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
            ),
          ),
        ),
      ),
    );
  }

  // --- Helpers ---

  Widget _buildCard({required Widget child}) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.05),
            blurRadius: 10,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: child,
    );
  }

  /// City field with Google Places suggestions dropdown
  Widget _buildCityField() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        _buildPillTextField(
          hint: 'City*',
          controller: _cityController,
          focusNode: _cityFocus,
        ),
        if (_loadingSuggestions)
          const Padding(
            padding: EdgeInsets.only(top: 8),
            child: Center(
              child: SpinKitWave(color: const Color(0xFFE31E9D), size: 18.0),
            ),
          ),
        if (_citySuggestions.isNotEmpty)
          Container(
            margin: const EdgeInsets.only(top: 4),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: borderGrey),
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.08),
                  blurRadius: 8,
                  offset: const Offset(0, 4),
                ),
              ],
            ),
            child: Column(
              children: _citySuggestions.map((suggestion) {
                return InkWell(
                  borderRadius: BorderRadius.circular(12),
                  onTap: () => _selectCity(suggestion),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 12,
                    ),
                    child: Row(
                      children: [
                        Icon(
                          Icons.location_on_outlined,
                          size: 16,
                          color: Colors.grey[500],
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            suggestion['description'] as String,
                            style: const TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 13,
                              color: Colors.black87,
                            ),
                            maxLines: 2,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ),
                  ),
                );
              }).toList(),
            ),
          ),
      ],
    );
  }

  Future<void> _saveAddress() async {
    final houseNo = _houseNoController.text.trim();
    final building = _buildingController.text.trim();
    final city = _cityController.text.trim();
    final state = _stateController.text.trim();
    final pincode = _pincodeController.text.trim();

    if (building.isEmpty || city.isEmpty || state.isEmpty || pincode.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please fill all required fields'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Not logged in'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    setState(() => _isSaving = true);
    try {
      final floor = _floorController.text.trim();
      final locality = _localityController.text.trim();
      final composedAddress = [
        if (houseNo.isNotEmpty) houseNo,
        if (building.isNotEmpty) building,
      ].join(', ');

      final addressLine1 = houseNo.isNotEmpty
          ? '$houseNo, $building'
          : building;
      final addressId = widget.existingAddress?.id;

      final result = (_isEditMode && addressId != null)
          ? await AuthApi.updateAddress(
              token: token,
              addressId: addressId,
              label: selectedAddressType,
              addressLine1: addressLine1,
              addressLine2: floor,
              city: city,
              state: state,
              pincode: pincode,
              landmark: _landmarkController.text.trim(),
              isDefault: widget.existingAddress?.isDefault ?? false,
              locality: locality,
              postalCode: pincode,
              address: composedAddress,
              apartment: building,
              floor: floor,
              buildingName: building,
              latitude: widget.existingAddress?.latitude,
              longitude: widget.existingAddress?.longitude,
              receiverName: _nameController.text.trim(),
              receiverPhone: _phoneController.text.trim(),
            )
          : await AuthApi.saveAddress(
              token: token,
              label: selectedAddressType,
              addressLine1: addressLine1,
              addressLine2: floor,
              city: city,
              state: state,
              pincode: pincode,
              landmark: _landmarkController.text.trim(),
              isDefault: false,
              locality: locality,
              postalCode: pincode,
              address: composedAddress,
              apartment: building,
              floor: floor,
              buildingName: building,
            );

      if (!mounted) return;
      final success = result['success'] == true;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            success
                ? 'Address saved successfully!'
                : (result['message'] ?? 'Failed to save address'),
          ),
          backgroundColor: success ? Colors.green : Colors.red,
        ),
      );
      if (success) Navigator.pop(context);
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
        );
      }
    } finally {
      if (mounted) setState(() => _isSaving = false);
    }
  }

  @override
  void dispose() {
    _debounceTimer?.cancel();
    _cityController.removeListener(_onCityChanged);
    // remove our generic listeners
    _houseNoController.removeListener(_onAnyFieldChanged);
    _floorController.removeListener(_onAnyFieldChanged);
    _buildingController.removeListener(_onAnyFieldChanged);
    _landmarkController.removeListener(_onAnyFieldChanged);
    _phoneController.removeListener(_onAnyFieldChanged);
    _nameController.removeListener(_onAnyFieldChanged);
    _cityController.removeListener(_onAnyFieldChanged);
    _stateController.removeListener(_onAnyFieldChanged);
    _pincodeController.removeListener(_onAnyFieldChanged);
    _localityController.removeListener(_onAnyFieldChanged);

    _houseNoFocus.removeListener(_onAnyFieldChanged);
    _floorFocus.removeListener(_onAnyFieldChanged);
    _buildingFocus.removeListener(_onAnyFieldChanged);
    _landmarkFocus.removeListener(_onAnyFieldChanged);
    _phoneFocus.removeListener(_onAnyFieldChanged);
    _nameFocus.removeListener(_onAnyFieldChanged);
    _cityFocus.removeListener(_onAnyFieldChanged);
    _stateFocus.removeListener(_onAnyFieldChanged);
    _pincodeFocus.removeListener(_onAnyFieldChanged);
    _localityFocus.removeListener(_onAnyFieldChanged);
    _houseNoController.dispose();
    _floorController.dispose();
    _buildingController.dispose();
    _landmarkController.dispose();
    _phoneController.dispose();
    _nameController.dispose();
    _cityController.dispose();
    _stateController.dispose();
    _pincodeController.dispose();
    _localityController.dispose();
    _houseNoFocus.dispose();
    _floorFocus.dispose();
    _buildingFocus.dispose();
    _landmarkFocus.dispose();
    _phoneFocus.dispose();
    _nameFocus.dispose();
    _cityFocus.dispose();
    _stateFocus.dispose();
    _pincodeFocus.dispose();
    _localityFocus.dispose();
    super.dispose();
  }

  // 1. Pill-shaped Text Field with purple focus border
  Widget _buildPillTextField({
    required String hint,
    required TextEditingController controller,
    FocusNode? focusNode,
    String? prefixText,
  }) {
    final bool hasText = controller.text.trim().isNotEmpty;
    final bool hasFocus = focusNode?.hasFocus ?? false;
    return _pillContainer(
      hint: hint,
      controller: controller,
      focusNode: focusNode,
      prefixText: prefixText,
      isFocused: hasFocus || hasText,
    );
  }

  Widget _pillContainer({
    required String hint,
    required TextEditingController controller,
    required FocusNode? focusNode,
    required String? prefixText,
    required bool isFocused,
  }) {
    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(
          color: isFocused ? primaryPurple : borderGrey,
          width: isFocused ? 1.8 : 1.0,
        ),
      ),
      child: TextField(
        controller: controller,
        focusNode: focusNode,
        style: const TextStyle(
          fontFamily: 'CenturyGothic',
          fontSize: 14,
          fontWeight: FontWeight.w500,
          color: Colors.black87,
        ),
        decoration: InputDecoration(
          hintText: hint,
          hintStyle: const TextStyle(
            fontFamily: 'CenturyGothic',
            color: Colors.grey,
            fontSize: 13,
          ),
          prefixText: prefixText,
          prefixStyle: const TextStyle(
            fontFamily: 'CenturyGothic',
            color: Colors.black87,
            fontWeight: FontWeight.w600,
            fontSize: 14,
          ),
          border: InputBorder.none,
          contentPadding: const EdgeInsets.symmetric(
            horizontal: 16,
            vertical: 14,
          ),
          isDense: true,
        ),
      ),
    );
  }

  // 2. Toggle Button (Home/Other)
  Widget _buildTypeButton(String type) {
    final bool isSelected = selectedAddressType == type;
    return Expanded(
      child: GestureDetector(
        onTap: () => setState(() => selectedAddressType = type),
        child: Container(
          height: 35,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: isSelected ? lightPurpleBg : Colors.white,
            borderRadius: BorderRadius.circular(20),
            border: Border.all(
              color: isSelected ? Colors.transparent : borderGrey,
            ),
          ),
          child: Text(
            type,
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 13,
              fontWeight: FontWeight.w500,
              color: isSelected ? primaryPurple : Colors.black87,
            ),
          ),
        ),
      ),
    );
  }
}
