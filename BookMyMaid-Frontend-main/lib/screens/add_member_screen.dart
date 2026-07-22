import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
// using app's CenturyGothic via TextStyle
import 'package:http/http.dart' as http;
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/getlistmemberaddresses_models.dart'
    as member_address_model;
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

const _kGoogleApiKey = 'AIzaSyAuEcDmVwMdCinL7kLMAUTTIK_bqjp46Sc';

class AddMemberScreen extends StatefulWidget {
  final int? memberId;
  final String? initialName;
  final String? initialPhone;
  final String? initialRelationship;
  final String? initialAddress;

  const AddMemberScreen({
    super.key,
    this.memberId,
    this.initialName,
    this.initialPhone,
    this.initialRelationship,
    this.initialAddress,
  });

  @override
  State<AddMemberScreen> createState() => _AddMemberScreenState();
}

class _AddMemberScreenState extends State<AddMemberScreen> {
  String _selectedAddressType = 'Home';

  final TextEditingController _houseNoController = TextEditingController();
  final TextEditingController _floorController = TextEditingController();
  final TextEditingController _buildingController = TextEditingController();
  final TextEditingController _landmarkController = TextEditingController();
  final TextEditingController _cityController = TextEditingController();
  final TextEditingController _stateController = TextEditingController();
  final TextEditingController _pincodeController = TextEditingController();
  final TextEditingController _localityController = TextEditingController();
  final TextEditingController _receiverNameController = TextEditingController();
  final TextEditingController _receiverPhoneController =
      TextEditingController();
  final TextEditingController _relationController = TextEditingController();

  final FocusNode _houseNoFocus = FocusNode();
  final FocusNode _floorFocus = FocusNode();
  final FocusNode _buildingFocus = FocusNode();
  final FocusNode _landmarkFocus = FocusNode();
  final FocusNode _cityFocus = FocusNode();
  final FocusNode _stateFocus = FocusNode();
  final FocusNode _pincodeFocus = FocusNode();
  final FocusNode _localityFocus = FocusNode();
  final FocusNode _receiverNameFocus = FocusNode();
  final FocusNode _receiverPhoneFocus = FocusNode();
  final FocusNode _relationFocus = FocusNode();

  bool _isSaving = false;
  bool _loadingSuggestions = false;
  bool _ignoreCityTextChanges = false;
  Timer? _debounceTimer;
  List<Map<String, dynamic>> _citySuggestions = [];
  String _lastResolvedCity = '';
  int? _existingMemberAddressId;
  double? _existingMemberLatitude;
  double? _existingMemberLongitude;
  bool _existingMemberAddressIsDefault = false;
  double? _selectedLatitude;
  double? _selectedLongitude;

  final Color _primaryPurple = const Color(0xFF7F4DFF);
  final Color _bgGrey = const Color(0xFFF3F2F7);
  final Color _cardBorder = const Color(0xFFE3E0EB);
  final Color _fieldBorder = const Color(0xFFE1DEE9);
  final Color _lightPurpleBg = const Color(0xFFE6DDF8);

  bool get _isEditMode => widget.memberId != null;

  @override
  void initState() {
    super.initState();
    _prefillIfEditing();
    _cityController.addListener(_onCityChanged);
    _loadExistingMemberAddress();

    _houseNoController.addListener(_onAnyFieldChanged);
    _floorController.addListener(_onAnyFieldChanged);
    _buildingController.addListener(_onAnyFieldChanged);
    _landmarkController.addListener(_onAnyFieldChanged);
    _cityController.addListener(_onAnyFieldChanged);
    _stateController.addListener(_onAnyFieldChanged);
    _pincodeController.addListener(_onAnyFieldChanged);
    _localityController.addListener(_onAnyFieldChanged);
    _receiverNameController.addListener(_onAnyFieldChanged);
    _receiverPhoneController.addListener(_onAnyFieldChanged);
    _relationController.addListener(_onAnyFieldChanged);

    _houseNoFocus.addListener(_onAnyFieldChanged);
    _floorFocus.addListener(_onAnyFieldChanged);
    _buildingFocus.addListener(_onAnyFieldChanged);
    _landmarkFocus.addListener(_onAnyFieldChanged);
    _cityFocus.addListener(_onAnyFieldChanged);
    _stateFocus.addListener(_onAnyFieldChanged);
    _pincodeFocus.addListener(_onAnyFieldChanged);
    _localityFocus.addListener(_onAnyFieldChanged);
    _receiverNameFocus.addListener(_onAnyFieldChanged);
    _receiverPhoneFocus.addListener(_onAnyFieldChanged);
    _relationFocus.addListener(_onAnyFieldChanged);
  }

  void _onAnyFieldChanged() {
    if (!mounted) return;
    setState(() {});
  }

  void _prefillIfEditing() {
    if (!_isEditMode) return;

    _receiverNameController.text = (widget.initialName ?? '').trim();
    _receiverPhoneController.text = (widget.initialPhone ?? '').trim();
    _relationController.text = (widget.initialRelationship ?? '').trim();
    _prefillAddressFromInitialAddress();
  }

  void _setIfEmpty(TextEditingController controller, String value) {
    if (value.isEmpty) return;
    if (controller.text.trim().isEmpty) {
      controller.text = value;
    }
  }

  bool _isSuccessResponse(Map<String, dynamic> result) {
    return result['success'] == true || result.containsKey('data');
  }

  void _prefillAddressFromInitialAddress() {
    final raw = (widget.initialAddress ?? '').trim();
    if (raw.isEmpty) return;

    final parts = raw
        .split(',')
        .map((part) => part.trim())
        .where((part) => part.isNotEmpty)
        .toList();
    if (parts.isEmpty) return;

    final pincodeIndex = parts.indexWhere(
      (part) => _extractPincode(part).isNotEmpty,
    );

    int cityIndex = -1;
    int stateIndex = -1;
    int localityStartIndex = -1;
    String parsedPincode = '';

    if (pincodeIndex >= 0) {
      parsedPincode = _extractPincode(parts[pincodeIndex]);
      stateIndex = pincodeIndex - 1;
      cityIndex = stateIndex - 1;
      localityStartIndex = pincodeIndex + 1;
    }

    int prefixEndExclusive;
    if (cityIndex > 0) {
      prefixEndExclusive = cityIndex;
    } else if (pincodeIndex > 0) {
      prefixEndExclusive = pincodeIndex;
    } else {
      prefixEndExclusive = parts.length;
    }

    final prefix = parts.take(prefixEndExclusive).toList();
    final houseNo = prefix.isNotEmpty ? prefix[0] : '';
    final floor = prefix.length > 1 ? prefix[1] : '';
    final building = prefix.length > 2 ? prefix[2] : '';
    final landmark = prefix.length > 3 ? prefix.sublist(3).join(', ') : '';

    final city = cityIndex >= 0 && cityIndex < parts.length
        ? parts[cityIndex]
        : '';
    final state = stateIndex >= 0 && stateIndex < parts.length
        ? parts[stateIndex]
        : '';
    final locality =
        localityStartIndex >= 0 && localityStartIndex < parts.length
        ? parts.sublist(localityStartIndex).join(', ')
        : '';

    _setIfEmpty(_houseNoController, houseNo);
    _setIfEmpty(_floorController, floor);
    _setIfEmpty(_buildingController, building);
    _setIfEmpty(_landmarkController, landmark);
    if (city.isNotEmpty && _cityController.text.trim().isEmpty) {
      _setCityTextSilently(city);
      _lastResolvedCity = city.toLowerCase();
    }
    _setIfEmpty(_stateController, state);
    _setIfEmpty(_pincodeController, parsedPincode);
    _setIfEmpty(_localityController, locality);
  }

  String _asText(dynamic value) {
    if (value == null) return '';
    final text = value.toString().trim();
    if (text.toLowerCase() == 'null') return '';
    return text;
  }

  String _extractPincode(String input) {
    final match = RegExp(r'\b\d{6}\b').firstMatch(input);
    return match?.group(0) ?? '';
  }

  void _setCityTextSilently(String value) {
    _ignoreCityTextChanges = true;
    _cityController.text = value;
    _ignoreCityTextChanges = false;
  }

  void _onCityChanged() {
    if (_ignoreCityTextChanges) return;

    final input = _cityController.text.trim();
    _debounceTimer?.cancel();

    if (input.length < 2) {
      if (_citySuggestions.isNotEmpty) {
        setState(() => _citySuggestions = []);
      }
      return;
    }

    _debounceTimer = Timer(const Duration(milliseconds: 400), () {
      _fetchCitySuggestions(input);
      _autofillFromCityIfNeeded(input);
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
      final response = await http.get(uri).timeout(const Duration(seconds: 15));
      if (!mounted) return;

      final data = jsonDecode(response.body) as Map<String, dynamic>;
      if (data['status'] == 'OK') {
        final predictionsRaw = data['predictions'];
        final predictions = predictionsRaw is List
            ? predictionsRaw.whereType<Map<String, dynamic>>().toList()
            : <Map<String, dynamic>>[];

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
              .take(6)
              .toList();
        });
      } else {
        setState(() => _citySuggestions = []);
      }
    } catch (_) {
      if (mounted) {
        setState(() => _citySuggestions = []);
      }
    } finally {
      if (mounted) setState(() => _loadingSuggestions = false);
    }
  }

  Future<Map<String, String>> _fetchPincodeStateFromCity(String city) async {
    try {
      final uri = Uri.parse(
        'https://api.postalpincode.in/postoffice/${Uri.encodeComponent(city)}',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 15));
      if (response.statusCode != 200) return {};

      final data = jsonDecode(response.body);
      if (data is! List || data.isEmpty) return {};

      final first = data.first;
      if (first is! Map<String, dynamic>) return {};
      if (_asText(first['Status']).toLowerCase() != 'success') return {};

      final postOffices = first['PostOffice'];
      if (postOffices is! List || postOffices.isEmpty) return {};

      final postOffice = postOffices.first;
      if (postOffice is! Map<String, dynamic>) return {};

      return {
        'pincode': _asText(postOffice['Pincode']),
        'state': _asText(postOffice['State']),
      };
    } catch (_) {
      return {};
    }
  }

  Future<String> _fetchPincodeFromLatLng(double lat, double lng) async {
    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/geocode/json'
        '?latlng=$lat,$lng'
        '&result_type=postal_code'
        '&key=$_kGoogleApiKey',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 15));
      final data = jsonDecode(response.body) as Map<String, dynamic>;
      final results = data['results'];
      if (results is! List || results.isEmpty) return '';

      for (final item in results.whereType<Map<String, dynamic>>()) {
        final components = item['address_components'];
        if (components is! List) continue;
        for (final comp in components.whereType<Map<String, dynamic>>()) {
          final types = comp['types'];
          if (types is List && types.contains('postal_code')) {
            return _asText(comp['long_name']);
          }
        }
      }
      return '';
    } catch (_) {
      return '';
    }
  }

  Future<void> _fillLocationFromPlaceId({
    required String placeId,
    String? cityOverride,
  }) async {
    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/place/details/json'
        '?place_id=$placeId'
        '&fields=address_component,geometry'
        '&key=$_kGoogleApiKey',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 15));
      if (!mounted) return;

      final data = jsonDecode(response.body) as Map<String, dynamic>;
      if (data['status'] != 'OK') return;

      final result = (data['result'] as Map<String, dynamic>?) ?? {};
      final componentsRaw = result['address_components'];
      final components = componentsRaw is List
          ? componentsRaw.whereType<Map<String, dynamic>>().toList()
          : <Map<String, dynamic>>[];

      String state = '';
      String postalCode = '';
      String locality = '';
      String city = '';

      for (final component in components) {
        final typesRaw = component['types'];
        final types = typesRaw is List
            ? typesRaw.whereType<String>().toList()
            : <String>[];

        if (types.contains('administrative_area_level_1')) {
          state = _asText(component['long_name']);
        } else if (types.contains('postal_code')) {
          postalCode = _asText(component['long_name']);
        } else if (types.contains('sublocality_level_1') ||
            types.contains('sublocality') ||
            types.contains('locality')) {
          if (locality.isEmpty) {
            locality = _asText(component['long_name']);
          }
        }

        if (types.contains('locality') && city.isEmpty) {
          city = _asText(component['long_name']);
        } else if (types.contains('administrative_area_level_2') &&
            city.isEmpty) {
          city = _asText(component['long_name']);
        }
      }

      final geometry = result['geometry'] as Map<String, dynamic>?;
      final location = geometry?['location'] as Map<String, dynamic>?;
      final lat = (location?['lat'] as num?)?.toDouble();
      final lng = (location?['lng'] as num?)?.toDouble();

      if (postalCode.isEmpty && lat != null && lng != null) {
        postalCode = await _fetchPincodeFromLatLng(lat, lng);
      }

      final cityToResolve = cityOverride?.trim().isNotEmpty == true
          ? cityOverride!.trim()
          : city;
      if (cityToResolve.isNotEmpty && (postalCode.isEmpty || state.isEmpty)) {
        final fallback = await _fetchPincodeStateFromCity(cityToResolve);
        if (postalCode.isEmpty) {
          postalCode = _asText(fallback['pincode']);
        }
        if (state.isEmpty) {
          state = _asText(fallback['state']);
        }
      }

      if (!mounted) return;

      if (cityOverride != null &&
          cityOverride.trim().isNotEmpty &&
          _cityController.text.trim().isNotEmpty &&
          _cityController.text.trim().toLowerCase() !=
              cityOverride.trim().toLowerCase()) {
        return;
      }

      setState(() {
        final resolvedCity = cityToResolve.isNotEmpty ? cityToResolve : city;
        if (resolvedCity.isNotEmpty) {
          _setCityTextSilently(resolvedCity);
          _lastResolvedCity = resolvedCity.toLowerCase();
        }
        if (lat != null) {
          _selectedLatitude = lat;
        }
        if (lng != null) {
          _selectedLongitude = lng;
        }
        if (state.isNotEmpty) {
          _stateController.text = state;
        }
        if (postalCode.isNotEmpty) {
          _pincodeController.text = postalCode;
        }
        if (locality.isNotEmpty) {
          _localityController.text = locality;
        }
      });
    } catch (_) {
      // User can continue entering fields manually.
    }
  }

  Future<void> _selectCity(Map<String, dynamic> suggestion) async {
    final cityName = _asText(suggestion['main_text']);
    final placeId = _asText(suggestion['place_id']);

    if (cityName.isNotEmpty) {
      _setCityTextSilently(cityName);
      _lastResolvedCity = cityName.toLowerCase();
    }

    if (mounted) {
      setState(() => _citySuggestions = []);
    }

    if (placeId.isNotEmpty) {
      await _fillLocationFromPlaceId(placeId: placeId, cityOverride: cityName);
      return;
    }

    if (cityName.isNotEmpty) {
      final fallback = await _fetchPincodeStateFromCity(cityName);
      if (!mounted) return;
      setState(() {
        if (_stateController.text.trim().isEmpty &&
            _asText(fallback['state']).isNotEmpty) {
          _stateController.text = _asText(fallback['state']);
        }
        if (_pincodeController.text.trim().isEmpty &&
            _asText(fallback['pincode']).isNotEmpty) {
          _pincodeController.text = _asText(fallback['pincode']);
        }
      });
    }
  }

  Future<void> _autofillFromCityIfNeeded(String cityName) async {
    final city = cityName.trim();
    if (city.isEmpty) return;
    final cityLower = city.toLowerCase();

    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/place/autocomplete/json'
        '?input=${Uri.encodeComponent(city)}'
        '&types=(cities)'
        '&components=country:in'
        '&key=$_kGoogleApiKey',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 15));
      final data = jsonDecode(response.body) as Map<String, dynamic>;

      if (data['status'] == 'OK') {
        final predictionsRaw = data['predictions'];
        final predictions = predictionsRaw is List
            ? predictionsRaw.whereType<Map<String, dynamic>>().toList()
            : <Map<String, dynamic>>[];
        if (predictions.isNotEmpty) {
          final first = predictions.first;
          final placeId = _asText(first['place_id']);
          if (placeId.isNotEmpty) {
            if (_cityController.text.trim().toLowerCase() != cityLower) return;
            await _fillLocationFromPlaceId(
              placeId: placeId,
              cityOverride: city,
            );
            return;
          }
        }
      }
    } catch (_) {
      // Continue with fallback below.
    }

    final fallback = await _fetchPincodeStateFromCity(city);
    if (!mounted) return;
    if (_cityController.text.trim().toLowerCase() != cityLower) return;

    setState(() {
      if (_stateController.text.trim().isEmpty &&
          _asText(fallback['state']).isNotEmpty) {
        _stateController.text = _asText(fallback['state']);
      }
      if (_pincodeController.text.trim().isEmpty &&
          _asText(fallback['pincode']).isNotEmpty) {
        _pincodeController.text = _asText(fallback['pincode']);
      }
    });
  }

  Future<void> _loadExistingMemberAddress() async {
    if (!_isEditMode || widget.memberId == null) return;

    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      final result = await AuthApi.getMemberAddresses(
        token: token,
        memberId: widget.memberId!,
      );
      final addresses = result.data ?? [];
      if (addresses.isEmpty || !mounted) return;

      final member_address_model.Datum preferred = addresses.firstWhere(
        (address) => address.isDefault == true,
        orElse: () => addresses.first,
      );

      _existingMemberAddressId = preferred.id;
      _existingMemberLatitude = preferred.latitude;
      _existingMemberLongitude = preferred.longitude;
      _existingMemberAddressIsDefault = preferred.isDefault == true;
      _selectedLatitude = preferred.latitude;
      _selectedLongitude = preferred.longitude;

      final label = _asText(preferred.label);
      final rawAddress = _asText(preferred.address);
      final floor = _asText(preferred.floor);
      final building = _asText(preferred.buildingName).isNotEmpty
          ? _asText(preferred.buildingName)
          : _asText(preferred.apartment);
      final landmark = _asText(preferred.area).isNotEmpty
          ? _asText(preferred.area)
          : _asText(preferred.locality);
      final city = _asText(preferred.city);
      final state = _asText(preferred.state);
      final pincode = _asText(preferred.postalCode).isNotEmpty
          ? _asText(preferred.postalCode)
          : _extractPincode(
              [
                _asText(preferred.address),
                _asText(preferred.apartment),
                _asText(preferred.buildingName),
                _asText(preferred.locality),
                _asText(preferred.area),
                _asText(preferred.city),
                _asText(preferred.state),
              ].join(', '),
            );
      final locality = _asText(preferred.locality);
      final composedAddress = [
        _asText(preferred.address),
        _asText(preferred.apartment),
        _asText(preferred.buildingName),
        _asText(preferred.locality),
        _asText(preferred.area),
        _asText(preferred.city),
        _asText(preferred.state),
        _asText(preferred.postalCode),
      ].where((part) => part.isNotEmpty).join(', ');
      final houseNo = rawAddress.isNotEmpty ? rawAddress : composedAddress;

      setState(() {
        if (label.isNotEmpty) {
          _selectedAddressType = label.toLowerCase() == 'home'
              ? 'Home'
              : 'Other';
        }
        _setIfEmpty(_houseNoController, houseNo);
        _setIfEmpty(_floorController, floor);
        _setIfEmpty(_buildingController, building);
        _setIfEmpty(_landmarkController, landmark);
        if (city.isNotEmpty && _cityController.text.trim().isEmpty) {
          _setCityTextSilently(city);
          _lastResolvedCity = city.toLowerCase();
        }
        _setIfEmpty(_stateController, state);
        _setIfEmpty(_pincodeController, pincode);
        _setIfEmpty(_localityController, locality);
      });

      if ((state.isEmpty || pincode.isEmpty) && city.isNotEmpty) {
        await _autofillFromCityIfNeeded(city);
      }
    } catch (e) {
      debugPrint('[AddMember] Failed to load existing member address: $e');
    }
  }

  Future<void> _saveMember() async {
    final name = _receiverNameController.text.trim();
    final phone = _receiverPhoneController.text.trim();
    final relationship = _relationController.text.trim();
    final addressLabel = _selectedAddressType.trim().isEmpty
        ? 'Home'
        : _selectedAddressType.trim();

    final houseNo = _houseNoController.text.trim();
    final floor = _floorController.text.trim();
    final building = _buildingController.text.trim();
    final landmark = _landmarkController.text.trim();
    final city = _cityController.text.trim();
    final state = _stateController.text.trim();
    final pincode = _pincodeController.text.trim();
    final locality = _localityController.text.trim();

    final addressParts = [
      houseNo,
      floor,
      building,
      landmark,
      city,
      state,
      pincode,
      locality,
    ].where((s) => s.isNotEmpty).toList();
    final formattedAddress = addressParts.isNotEmpty
        ? addressParts.join(', ')
        : null;

    if (name.isEmpty) {
      _showSnack('Please enter receiver name', isError: true);
      return;
    }
    if (phone.isEmpty || phone.length < 10) {
      _showSnack('Please enter valid receiver phone number', isError: true);
      return;
    }
    if (relationship.isEmpty) {
      _showSnack('Please enter relation with receiver', isError: true);
      return;
    }
    if (building.isEmpty) {
      _showSnack('Please enter apartment/building name', isError: true);
      return;
    }
    if (city.isEmpty || state.isEmpty || pincode.isEmpty) {
      _showSnack('Please enter city, state and pincode', isError: true);
      return;
    }

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      _showSnack('Not logged in', isError: true);
      return;
    }

    setState(() => _isSaving = true);
    try {
      final result = _isEditMode
          ? await AuthApi.updateMember(
              token: token,
              memberId: widget.memberId!,
              name: name,
              phone: phone,
              phoneCode: '+91',
              relationship: relationship,
            )
          : await AuthApi.createMember(
              token: token,
              name: name,
              phone: phone,
              phoneCode: '+91',
              relationship: relationship,
            );

      if (!mounted) return;

      if (_isSuccessResponse(result)) {
        int? createdMemberId;
        String createdMemberName = name;
        final dynamic data = result['data'];

        if (data is Map<String, dynamic>) {
          final dynamic rawId = data['id'] ?? data['member_id'];
          if (rawId is int) {
            createdMemberId = rawId;
          } else if (rawId != null) {
            createdMemberId = int.tryParse(rawId.toString());
          }
          final dynamic rawName = data['name'];
          if (rawName != null && rawName.toString().trim().isNotEmpty) {
            createdMemberName = rawName.toString().trim();
          }
        }

        final int? targetMemberId = _isEditMode
            ? widget.memberId
            : createdMemberId;

        if (targetMemberId != null) {
          final area = landmark;
          final addressText = houseNo.isNotEmpty
              ? houseNo
              : [
                  houseNo,
                  building,
                  floor,
                ].where((s) => s.isNotEmpty).join(', ');

          final addressResult =
              (_isEditMode && _existingMemberAddressId != null)
              ? await AuthApi.updateMemberAddress(
                  token: token,
                  memberId: targetMemberId,
                  addressId: _existingMemberAddressId!,
                  label: addressLabel,
                  city: city,
                  state: state,
                  pincode: pincode,
                  postalCode: pincode,
                  locality: locality,
                  area: area,
                  address: addressText,
                  apartment: building,
                  floor: floor,
                  buildingName: building,
                  latitude: _selectedLatitude ?? _existingMemberLatitude,
                  longitude: _selectedLongitude ?? _existingMemberLongitude,
                  isDefault: _existingMemberAddressIsDefault,
                )
              : await AuthApi.saveMemberAddress(
                  token: token,
                  memberId: targetMemberId,
                  label: addressLabel,
                  city: city,
                  state: state,
                  pincode: pincode,
                  postalCode: pincode,
                  locality: locality,
                  area: area,
                  address: addressText,
                  apartment: building,
                  floor: floor,
                  buildingName: building,
                  latitude: _selectedLatitude,
                  longitude: _selectedLongitude,
                  isDefault: _existingMemberAddressIsDefault,
                );

          if (!_isSuccessResponse(addressResult)) {
            _showSnack(
              (addressResult['message'] ??
                      'Member saved but address failed to save')
                  .toString(),
              isError: true,
            );
          }

          final dynamic addrData = addressResult['data'];
          if (addrData is Map<String, dynamic>) {
            final dynamic rawAddressId = addrData['id'];
            if (rawAddressId is int) {
              _existingMemberAddressId = rawAddressId;
            } else if (rawAddressId != null) {
              _existingMemberAddressId = int.tryParse(rawAddressId.toString());
            }
          }
        }

        _showSnack(
          _isEditMode
              ? 'Member updated successfully'
              : 'Member added successfully',
        );

        Future.delayed(const Duration(milliseconds: 800), () {
          if (!mounted) return;
          Navigator.pop(context, {
            'success': true,
            'memberId': _isEditMode ? widget.memberId : createdMemberId,
            'memberName': createdMemberName,
            'memberAddress': formattedAddress,
          });
        });
      } else {
        _showSnack(result['message'] ?? 'Failed to add member', isError: true);
      }
    } catch (e) {
      if (!mounted) return;
      _showSnack('Error: $e', isError: true);
    } finally {
      if (mounted) setState(() => _isSaving = false);
    }
  }

  void _showSnack(String message, {bool isError = false}) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(message),
        backgroundColor: isError ? Colors.red : Colors.green,
        duration: const Duration(seconds: 2),
      ),
    );
  }

  Widget _buildSegmentButton(String text) {
    final bool isSelected = _selectedAddressType == text;
    return Expanded(
      child: GestureDetector(
        onTap: () => setState(() => _selectedAddressType = text),
        child: Container(
          height: 34,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: isSelected ? _lightPurpleBg : Colors.white,
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: _fieldBorder),
          ),
          child: Text(
            text,
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 13,
              fontWeight: FontWeight.w500,
              color: isSelected ? _primaryPurple : const Color(0xFF8F8F95),
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildPillTextField({
    required String hint,
    required TextEditingController controller,
    FocusNode? focusNode,
    TextInputType keyboardType = TextInputType.text,
    Widget? suffixIcon,
  }) {
    final bool hasFocus = focusNode?.hasFocus ?? false;
    final bool hasText = controller.text.trim().isNotEmpty;
    return Container(
      height: 42,
      padding: const EdgeInsets.symmetric(horizontal: 14),
      decoration: BoxDecoration(
        color: Colors.white,
        border: Border.all(
          color: (hasFocus || hasText) ? _primaryPurple : _fieldBorder,
          width: (hasFocus || hasText) ? 1.8 : 1,
        ),
        borderRadius: BorderRadius.circular(22),
      ),
      child: TextField(
        controller: controller,
        focusNode: focusNode,
        keyboardType: keyboardType,
        style: const TextStyle(
          fontFamily: 'CenturyGothic',
          fontSize: 14,
          color: Color(0xFF383840),
        ),
        decoration: InputDecoration(
          hintText: hint,
          hintStyle: const TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 14,
            color: Color(0xFFB2AFBA),
          ),
          border: InputBorder.none,
          suffixIcon: suffixIcon,
          suffixIconConstraints: const BoxConstraints(
            minWidth: 24,
            minHeight: 24,
          ),
          contentPadding: const EdgeInsets.symmetric(vertical: 10),
        ),
      ),
    );
  }

  Widget _buildCityField() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        _buildPillTextField(
          hint: 'City*',
          controller: _cityController,
          focusNode: _cityFocus,
          suffixIcon: _isEditMode
              ? const Icon(Icons.edit, size: 18, color: Color(0xFF8F8F95))
              : null,
        ),
        if (_loadingSuggestions)
          const Padding(
            padding: EdgeInsets.only(top: 8),
            child: Center(child: SpinKitWave(color: const Color(0xFFE31E9D), size: 18.0)),
          ),
        if (_citySuggestions.isNotEmpty)
          Container(
            margin: const EdgeInsets.only(top: 6),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(12),
              border: Border.all(color: _fieldBorder),
              boxShadow: [
                BoxShadow(
                  color: Colors.black.withOpacity(0.06),
                  blurRadius: 8,
                  offset: const Offset(0, 3),
                ),
              ],
            ),
            child: Column(
              children: _citySuggestions.map((suggestion) {
                return InkWell(
                  onTap: () => _selectCity(suggestion),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 10,
                    ),
                    child: Row(
                      children: [
                        const Icon(
                          Icons.location_on_outlined,
                          size: 16,
                          color: Color(0xFF8F8F95),
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            _asText(suggestion['description']),
                            maxLines: 2,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 13,
                              color: Color(0xFF383840),
                            ),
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

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: _bgGrey,
      body: Stack(
        children: [
          // Purple header area from reference design
          Container(height: 255, width: double.infinity, color: _primaryPurple),

          AppSafeArea(
            bottomPadding: false,
            child: Column(
              children: [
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
                            ? 'Edit Address Details'
                            : 'Add Address Details',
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

                Expanded(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.fromLTRB(16, 12, 16, 20),
                    child: Column(
                      children: [
                        Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(20),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(20),
                            border: Border.all(color: _cardBorder),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'Address details',
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 16,
                                  fontWeight: FontWeight.w600,
                                  color: Color(0xFF232329),
                                ),
                              ),
                              const SizedBox(height: 8),
                              Text(
                                'Save address as',
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 12,
                                  color: Color(0xFF85828E),
                                ),
                              ),
                              const SizedBox(height: 8),
                              Row(
                                children: [
                                  _buildSegmentButton('Home'),
                                ],
                              ),
                              const SizedBox(height: 16),
                              Row(
                                children: [
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: 'Flat/House No.',
                                      controller: _houseNoController,
                                      focusNode: _houseNoFocus,
                                      suffixIcon: _isEditMode
                                          ? const Icon(
                                              Icons.edit,
                                              size: 18,
                                              color: Color(0xFF8F8F95),
                                            )
                                          : null,
                                    ),
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: 'Floor (Optional)',
                                      controller: _floorController,
                                      focusNode: _floorFocus,
                                      suffixIcon: _isEditMode
                                          ? const Icon(
                                              Icons.edit,
                                              size: 18,
                                              color: Color(0xFF8F8F95),
                                            )
                                          : null,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 16),
                              _buildPillTextField(
                                hint: 'Apartment/Building Name*',
                                controller: _buildingController,
                                focusNode: _buildingFocus,
                                suffixIcon: _isEditMode
                                    ? const Icon(
                                        Icons.edit,
                                        size: 18,
                                        color: Color(0xFF8F8F95),
                                      )
                                    : null,
                              ),
                              const SizedBox(height: 16),
                              _buildPillTextField(
                                hint: 'Nearby Landmark (Optional)',
                                controller: _landmarkController,
                                focusNode: _landmarkFocus,
                                suffixIcon: _isEditMode
                                    ? const Icon(
                                        Icons.edit,
                                        size: 18,
                                        color: Color(0xFF8F8F95),
                                      )
                                    : null,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 20),

                        Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(20),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(20),
                            border: Border.all(color: _cardBorder),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              _buildCityField(),
                              const SizedBox(height: 12),
                              Row(
                                children: [
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: 'State*',
                                      controller: _stateController,
                                      focusNode: _stateFocus,
                                      suffixIcon: _isEditMode
                                          ? const Icon(
                                              Icons.edit,
                                              size: 18,
                                              color: Color(0xFF8F8F95),
                                            )
                                          : null,
                                    ),
                                  ),
                                  const SizedBox(width: 12),
                                  Expanded(
                                    child: _buildPillTextField(
                                      hint: 'Pincode*',
                                      controller: _pincodeController,
                                      focusNode: _pincodeFocus,
                                      keyboardType: TextInputType.number,
                                      suffixIcon: _isEditMode
                                          ? const Icon(
                                              Icons.edit,
                                              size: 18,
                                              color: Color(0xFF8F8F95),
                                            )
                                          : null,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 12),
                              _buildPillTextField(
                                hint: 'Locality (Optional)',
                                controller: _localityController,
                                focusNode: _localityFocus,
                                suffixIcon: _isEditMode
                                    ? const Icon(
                                        Icons.edit,
                                        size: 18,
                                        color: Color(0xFF8F8F95),
                                      )
                                    : null,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 20),

                        Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(20),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(20),
                            border: Border.all(color: _cardBorder),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text(
                                "Receiver's Details",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 16,
                                  fontWeight: FontWeight.w600,
                                  color: Color(0xFF232329),
                                ),
                              ),
                              const SizedBox(height: 6),
                              Text(
                                'Our professional will reach out to you on this\nnumber.',
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 12,
                                  color: Color(0xFF8D8A96),
                                  height: 1.3,
                                ),
                              ),
                              const SizedBox(height: 16),
                              _buildPillTextField(
                                hint: "Receiver's Name",
                                controller: _receiverNameController,
                                focusNode: _receiverNameFocus,
                              ),
                              const SizedBox(height: 12),
                              _buildPillTextField(
                                hint: "Receiver's Phone number",
                                controller: _receiverPhoneController,
                                focusNode: _receiverPhoneFocus,
                                keyboardType: TextInputType.phone,
                                suffixIcon: Icon(
                                  Icons.contact_phone_outlined,
                                  size: 18,
                                  color: const Color(0xFFABA8B4),
                                ),
                              ),
                              const SizedBox(height: 12),
                              _buildPillTextField(
                                hint: 'Relation with receiver',
                                controller: _relationController,
                                focusNode: _relationFocus,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 92),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),

      bottomNavigationBar: AppBottomInset(
        child: Container(
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(
            color: Colors.white,
            border: Border(top: BorderSide(color: _cardBorder)),
          ),
          child: SizedBox(
            width: double.infinity,
            height: 48,
            child: ElevatedButton(
              onPressed: _isSaving ? null : _saveMember,
              style: ElevatedButton.styleFrom(
                backgroundColor: _primaryPurple,
                disabledBackgroundColor: _primaryPurple.withOpacity(0.5),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(30),
                ),
                elevation: 0,
              ),
              child: _isSaving
                  ? SpinKitWave(color: Colors.white, size: 22.0)
                  : const Text(
                      'Save address',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        color: Colors.white,
                        fontSize: 20,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
            ),
          ),
        ),
      ),
    );
  }

  @override
  void dispose() {
    _debounceTimer?.cancel();
    _cityController.removeListener(_onCityChanged);
    _houseNoController.removeListener(_onAnyFieldChanged);
    _floorController.removeListener(_onAnyFieldChanged);
    _buildingController.removeListener(_onAnyFieldChanged);
    _landmarkController.removeListener(_onAnyFieldChanged);
    _cityController.removeListener(_onAnyFieldChanged);
    _stateController.removeListener(_onAnyFieldChanged);
    _pincodeController.removeListener(_onAnyFieldChanged);
    _localityController.removeListener(_onAnyFieldChanged);
    _receiverNameController.removeListener(_onAnyFieldChanged);
    _receiverPhoneController.removeListener(_onAnyFieldChanged);
    _relationController.removeListener(_onAnyFieldChanged);
    _houseNoController.dispose();
    _floorController.dispose();
    _buildingController.dispose();
    _landmarkController.dispose();
    _cityController.dispose();
    _stateController.dispose();
    _pincodeController.dispose();
    _localityController.dispose();
    _receiverNameController.dispose();
    _receiverPhoneController.dispose();
    _relationController.dispose();
    _houseNoFocus.dispose();
    _floorFocus.dispose();
    _buildingFocus.dispose();
    _landmarkFocus.dispose();
    _cityFocus.dispose();
    _stateFocus.dispose();
    _pincodeFocus.dispose();
    _localityFocus.dispose();
    _receiverNameFocus.dispose();
    _receiverPhoneFocus.dispose();
    _relationFocus.dispose();
    super.dispose();
  }
}
