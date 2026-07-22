import 'package:flutter/material.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:geocoding/geocoding.dart';
import 'package:geolocator/geolocator.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/Viewcart_models.dart';
import 'package:maid_app/api/models/getlistmemberaddresses_models.dart'
    as member_addresses_model;
import 'package:maid_app/api/models/list_addressmodels.dart';
import 'package:maid_app/api/models/listmember_models.dart' as members_model;
import '../widgets/cart_common_widgets.dart';
import '../widgets/app_safe_area.dart';

import 'address_book_screen.dart';
import 'add_member_screen.dart';
import 'instant_tab.dart';
import 'recurring_tab.dart';
import 'scheduled_tab.dart';
import 'schedule_recurring_screen.dart';
import 'maid_search_loading_screen.dart';
import 'home_screen.dart';

class CartScreen extends StatefulWidget {
  Map<int, int>? selectedServices;
  List<Map<String, dynamic>>? serviceList;
  Map<int, int>? selectedMinutes;
  final int initialTab;
  CartScreen({
    super.key,
    this.selectedServices,
    this.serviceList,
    this.selectedMinutes,
    this.initialTab = 0,
  });

  @override
  State<CartScreen> createState() => _CartScreenState();
}

class _CartScreenState extends State<CartScreen> {
  late int _selectedTab; // 0=Instant, 1=Scheduled, 2=Recurring
  String _selectedUser = 'Me';
  bool _preferLocalSelection = false;

  // API cart state
  ViewCart? _cartData;
  bool _isLoadingCart = false;
  bool _isUpdatingCart = false;
  Datum? _selectedAddress;
  bool _isLoadingAddress = false;
  String? _currentLocationLabel;
  String? _currentLocationDetails;
  double? _currentLocationLat;
  double? _currentLocationLng;
  String? _currentLocationCity;
  String? _currentLocationState;
  String? _currentLocationPostalCode;
  String? _currentLocationLocality;
  String? _currentLocationArea;
  String? _currentLocationAddressLine;
  String? _currentLocationBuildingName;
  int? _currentLocationAddressId;
  bool _isFetchingCurrentLocation = false;
  bool _isPlacingBooking = false;
  String? _currentUserName;
  String? _currentUserPhone;
  List<members_model.Datum> _members = [];
  bool _isLoadingMembers = false;
  int? _selectedMemberId;

  // Coupon state (lifted from CouponCard for persistence)
  String? _appliedCoupon;
  String? _appliedCouponType; // 'percentage' | 'fixed'
  double? _appliedCouponValue;
  double? _appliedCouponMaxDiscount;

  // Tip selection state (used in UI before payment)
  static const List<int> _tipOptions = [0, 20, 50, 100];
  int _selectedTipAmount = 0;

  // Minutes per service (for scheduled bookings from ScheduledBookingsScreen)
  Map<int, int> _minutesMap = {};

  // Locally stored addresses per member (memberId -> formatted address)
  Map<int, String> _memberAddresses = {};

  // Scheduled slot state
  String? _selectedTimeSlot;
  DateTime? _selectedScheduledDate;

  @override
  void initState() {
    super.initState();
    _selectedTab = widget.initialTab.clamp(0, 2);
    _preferLocalSelection =
        (widget.selectedServices?.isNotEmpty ?? false) &&
        (widget.serviceList?.isNotEmpty ?? false);
    _minutesMap = Map.from(widget.selectedMinutes ?? {});
    _loadCart();
    _loadPreferredAddress();
    _loadCurrentUserProfile();
    _loadMembers();
  }

  Future<void> _loadMembers() async {
    setState(() => _isLoadingMembers = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final result = await AuthApi.getMembers(token: token);
      if (mounted) setState(() => _members = result.data ?? []);

      if (_selectedMemberId != null) {
        await _loadMemberAddress(_selectedMemberId!);
      }
    } catch (e) {
      debugPrint('[Cart] Failed to load members: $e');
    } finally {
      if (mounted) setState(() => _isLoadingMembers = false);
    }
  }

  String? _formatMemberAddress(member_addresses_model.Datum? address) {
    if (address == null) return null;
    final parts =
        [
              address.address,
              address.apartment,
              address.floor,
              address.buildingName,
              address.locality,
              address.area,
              address.city,
              address.state,
              address.postalCode,
            ]
            .where((part) => part != null && part.toString().trim().isNotEmpty)
            .map((part) => part.toString().trim())
            .toList();
    return parts.isEmpty ? null : parts.join(', ');
  }

  Future<void> _loadMemberAddress(int memberId) async {
    final cached = _memberAddressById(memberId);
    if (cached != null) return;

    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      final response = await AuthApi.getMemberAddresses(
        token: token,
        memberId: memberId,
      );
      final addresses = response.data ?? [];
      if (addresses.isEmpty) return;

      final preferred = addresses.firstWhere(
        (address) => address.isDefault == true,
        orElse: () => addresses.first,
      );
      final formatted = _formatMemberAddress(preferred);
      if (!mounted || formatted == null || formatted.trim().isEmpty) return;

      setState(() {
        _memberAddresses[memberId] = formatted.trim();
      });
    } catch (e) {
      debugPrint('[Cart] Failed to load member address ($memberId): $e');
    }
  }

  void _primeMemberAddresses() {
    for (final member in _members) {
      final dynamic idValue = member.id;
      final int? memberId = idValue is int
          ? idValue
          : int.tryParse(idValue.toString());
      if (memberId == null) continue;
      if (_memberAddressById(memberId) != null) continue;
      _loadMemberAddress(memberId);
    }
  }

  void _changeMinutes(int index, int delta) {
    setState(() {
      final cur = _minutesMap[index] ?? 30;
      final next = (cur + delta * 30).clamp(30, 90);
      _minutesMap[index] = next;
    });
  }

  int? _parseDurationMinutes(dynamic raw) {
    if (raw == null) return null;
    if (raw is int) return raw;
    if (raw is double) return raw.round();

    final text = raw.toString();
    final match = RegExp(r'(\d+)').firstMatch(text);
    if (match == null) return null;
    return int.tryParse(match.group(1)!);
  }

  int _normalizeMinutes(int? rawMinutes, {int fallback = 30}) {
    final value = rawMinutes ?? fallback;
    final clamped = value.clamp(30, 90);
    final snapped = ((clamped + 15) ~/ 30) * 30;
    return snapped.clamp(30, 90);
  }

  int _basePriceFromCartItem(Item item) {
    final unitPrice = item.unitPrice ?? 0;
    if (unitPrice <= 0) return 0;

    final minutes = _normalizeMinutes(_parseDurationMinutes(item.duration));
    return ((unitPrice * 30) / minutes).round();
  }

  Map<int, int> _buildEffectiveMinutesMap(
    Map<int, int> selectedItems,
    List<Map<String, dynamic>> services,
  ) {
    final map = <int, int>{};
    selectedItems.forEach((index, _) {
      final local = _minutesMap[index];
      if (local != null) {
        map[index] = _normalizeMinutes(local);
        return;
      }

      if (index < services.length) {
        final fromService = _parseDurationMinutes(services[index]['duration']);
        map[index] = _normalizeMinutes(fromService);
      } else {
        map[index] = 30;
      }
    });
    return map;
  }

  int _asIntPrice(dynamic raw) {
    if (raw is int) return raw;
    if (raw is double) return raw.round();
    if (raw is String) return int.tryParse(raw) ?? 0;
    return 0;
  }

  int _minuteAdjustedUnitPrice({required int basePrice, required int minutes}) {
    // Price scales in 30-minute steps: 30 -> 1x, 60 -> 2x, 90 -> 3x.
    return ((basePrice * minutes) / 30).round();
  }

  double _calculateSubtotal(
    Map<int, int> selectedServices,
    List<Map<String, dynamic>> serviceList,
    Map<int, int> minutesMap,
  ) {
    double subtotal = 0;
    selectedServices.forEach((index, qty) {
      if (index >= serviceList.length) return;
      final basePrice = _asIntPrice(serviceList[index]['price']);
      final minutes = minutesMap[index] ?? 30;
      final adjustedUnit = _minuteAdjustedUnitPrice(
        basePrice: basePrice,
        minutes: minutes,
      );
      subtotal += adjustedUnit * qty;
    });
    return subtotal;
  }

  Future<void> _loadCart() async {
    setState(() => _isLoadingCart = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final cart = await AuthApi.getCart(token: token);
      if (mounted) setState(() => _cartData = cart);
    } catch (e) {
      debugPrint('[Cart] Failed to load cart: $e');
    } finally {
      if (mounted) setState(() => _isLoadingCart = false);
    }
  }

  Future<void> _loadPreferredAddress() async {
    setState(() => _isLoadingAddress = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final result = await AuthApi.getAddresses(token: token);
      final addresses = result.data ?? [];
      Datum? preferred;
      if (addresses.isNotEmpty) {
        // Prefer the address the user explicitly selected on the home screen.
        final prefs = await SharedPreferences.getInstance();
        final storedId = prefs.getInt('confirmed_address_id');
        if (storedId != null) {
          preferred = addresses.cast<Datum?>().firstWhere(
            (addr) => addr?.id == storedId,
            orElse: () => null,
          );
        }
        // Fall back to the default address, then the first one.
        preferred ??= addresses.firstWhere(
          (addr) => addr.isDefault == true,
          orElse: () => addresses.first,
        );
      }
      if (mounted) setState(() => _selectedAddress = preferred);

      if (preferred == null) {
        _fetchCurrentLocationFallback();
      }
    } catch (e) {
      debugPrint('[Cart] Failed to load addresses: $e');
      _fetchCurrentLocationFallback();
    } finally {
      if (mounted) setState(() => _isLoadingAddress = false);
    }
  }

  Future<void> _fetchCurrentLocationFallback() async {
    if (_isFetchingCurrentLocation) return;
    if (_currentLocationDetails != null &&
        _currentLocationDetails!.trim().isNotEmpty) {
      return;
    }
    setState(() => _isFetchingCurrentLocation = true);
    try {
      final serviceEnabled = await Geolocator.isLocationServiceEnabled();
      if (!serviceEnabled) return;

      LocationPermission permission = await Geolocator.checkPermission();
      if (permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
        if (permission == LocationPermission.denied) return;
      }
      if (permission == LocationPermission.deniedForever) return;

      final position = await Geolocator.getCurrentPosition(
        locationSettings: const LocationSettings(
          accuracy: LocationAccuracy.high,
          timeLimit: Duration(seconds: 15),
        ),
      );

      final placemarks = await placemarkFromCoordinates(
        position.latitude,
        position.longitude,
      );
      if (!mounted || placemarks.isEmpty) return;

      final p = placemarks.first;
      final parts = [
        p.name,
        p.subLocality,
        p.locality,
        p.subAdministrativeArea,
        p.administrativeArea,
        p.postalCode,
      ]
          .where((s) => s != null && s.trim().isNotEmpty)
          .map((s) => s!.trim())
          .toList();

      final city =
          (p.locality ?? p.subAdministrativeArea ?? p.administrativeArea ?? '')
              .trim();
      final state =
          (p.administrativeArea ?? p.subAdministrativeArea ?? p.locality ?? '')
              .trim();
      final postalCode = (p.postalCode ?? '').trim();
      final locality = (p.subLocality ?? p.locality ?? '').trim();
      final area =
          (p.subAdministrativeArea ?? p.locality ?? p.subLocality ?? '').trim();
      final buildingName = (p.name ?? p.street ?? '').trim();
      final addressLine =
          parts.isEmpty ? 'Near your current location' : parts.join(', ');

      setState(() {
        _currentLocationLabel = 'Current location';
        _currentLocationDetails = addressLine;
        _currentLocationLat = position.latitude;
        _currentLocationLng = position.longitude;
        _currentLocationCity = city;
        _currentLocationState = state;
        _currentLocationPostalCode = postalCode;
        _currentLocationLocality = locality;
        _currentLocationArea = area;
        _currentLocationAddressLine = addressLine;
        _currentLocationBuildingName = buildingName;
        _currentLocationAddressId = null;
      });
    } catch (e) {
      debugPrint('[Cart] Failed to fetch current location: $e');
    } finally {
      if (mounted) {
        setState(() => _isFetchingCurrentLocation = false);
      }
    }
  }

  String? _formatAddress(Datum? address) {
    if (address == null) return null;
    final parts =
        [
              address.address,
              address.apartment,
              address.floor,
              address.buildingName,
              address.locality,
              address.area,
              address.city,
              address.state,
              address.postalCode,
            ]
            .where((part) => part != null && part.toString().trim().isNotEmpty)
            .map((part) => part.toString().trim())
            .toList();
    return parts.isEmpty ? null : parts.join(', ');
  }

  int? _extractAddressIdFromSave(Map<String, dynamic> result) {
    final data = result['data'];
    if (data is Map) {
      final raw = data['id'] ?? data['address_id'];
      if (raw is int) return raw;
      if (raw is num) return raw.toInt();
      if (raw is String) return int.tryParse(raw.trim());
    }
    final raw = result['id'] ?? result['address_id'];
    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  Future<int?> _ensureCurrentLocationAddressId(String token) async {
    if (_currentLocationAddressId != null) return _currentLocationAddressId;

    final city = (_currentLocationCity ?? '').trim();
    final state = (_currentLocationState ?? '').trim();
    if (city.isEmpty || state.isEmpty) return null;

    final label = (_currentLocationLabel ?? 'Current location').trim();
    final postalCode = (_currentLocationPostalCode ?? '').trim();
    final locality = (_currentLocationLocality ?? '').trim();
    final area = (_currentLocationArea ?? '').trim();
    final addressLine = (_currentLocationAddressLine ?? '').trim();
    final buildingName = (_currentLocationBuildingName ?? '').trim();

    final result = await AuthApi.saveAddress(
      token: token,
      label: label.isNotEmpty ? label : 'Current location',
      addressLine1: addressLine.isNotEmpty ? addressLine : label,
      city: city,
      state: state,
      pincode: postalCode,
      latitude: _currentLocationLat,
      longitude: _currentLocationLng,
      area: area,
      locality: locality,
      postalCode: postalCode,
      address: addressLine,
      buildingName: buildingName,
      apartment: buildingName,
      isDefault: false,
    );

    if (result['success'] != true) return null;

    final addressId = _extractAddressIdFromSave(result);
    if (addressId != null) _currentLocationAddressId = addressId;
    return addressId;
  }

  String? _memberAddressById(int? memberId) {
    if (memberId == null) return null;
    final value = _memberAddresses[memberId]?.trim();
    if (value == null || value.isEmpty) return null;
    return value;
  }

  Future<void> _loadCurrentUserProfile() async {
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      final profile = await AuthApi.getProfile(token: token);
      final data = (profile['data'] is Map<String, dynamic>)
          ? profile['data'] as Map<String, dynamic>
          : profile;

      final fullPhone = [
        data['phone_code']?.toString(),
        data['phone']?.toString(),
      ].where((e) => e != null && e.isNotEmpty).join(' ').trim();

      if (mounted) {
        setState(() {
          _currentUserName = (data['name'] ?? data['full_name'])?.toString();
          _currentUserPhone = fullPhone.isEmpty ? null : fullPhone;
        });
      }
    } catch (e) {
      debugPrint('[Cart] Failed to load profile: $e');
    }
  }

  Future<void> _updateCartItemQty(int cartItemId, int newQty) async {
    if (_isUpdatingCart) return;
    setState(() => _isUpdatingCart = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;

      if (newQty <= 0) {
        await AuthApi.removeCartItem(token: token, cartItemId: cartItemId);
      } else {
        await AuthApi.updateCartItem(
          token: token,
          cartItemId: cartItemId,
          quantity: newQty,
        );
      }
      await _loadCart();
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Failed to update cart: $e'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _isUpdatingCart = false);
    }
  }

  void _updateQuantity(int index, int delta) {
    // Also update via API if we have cart data
    final items = _cartData?.data?.items;
    if (!_preferLocalSelection && items != null && index < items.length) {
      final item = items[index];
      final cartItemId = item.id;
      final currentQty = item.quantity ?? 1;
      if (cartItemId != null) {
        _updateCartItemQty(cartItemId, currentQty + delta);
        return;
      }
    }

    // Fallback to local update
    setState(() {
      if (widget.selectedServices != null) {
        if (widget.selectedServices!.containsKey(index)) {
          int newQty = widget.selectedServices![index]! + delta;
          if (newQty > 0) {
            widget.selectedServices![index] = newQty;
          } else {
            widget.selectedServices!.remove(index);
          }
        } else if (delta > 0) {
          widget.selectedServices![index] = 1;
        }
      }
    });
  }

  void _removeService(int index) {
    // Remove via API when cart is loaded from backend.
    final items = _cartData?.data?.items;
    if (!_preferLocalSelection && items != null && index < items.length) {
      final cartItemId = items[index].id;
      if (cartItemId != null) {
        _updateCartItemQty(cartItemId, 0);
        return;
      }
    }

    // Local fallback remove.
    setState(() {
      widget.selectedServices?.remove(index);
      _minutesMap.remove(index);
    });
  }

  Future<void> _clearCart() async {
    if (_isUpdatingCart) return;
    final confirm = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: Text(
          'Clear Cart',
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w700,
          ),
        ),
        content: Text(
          'Remove all items from your cart?',
          style: TextStyle(fontFamily: 'CenturyGothic'),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text(
              'Cancel',
              style: TextStyle(fontFamily: 'CenturyGothic', color: Colors.grey),
            ),
          ),
          TextButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text(
              'Clear',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                color: Colors.red,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
    if (confirm != true) return;

    setState(() => _isUpdatingCart = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      await AuthApi.clearCart(token: token);
      if (mounted) {
        setState(() {
          _cartData = null;
          widget.selectedServices?.clear();
        });
        _popWithResult(); // close cart screen after clearing
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Failed to clear cart: $e'),
            backgroundColor: Colors.red,
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _isUpdatingCart = false);
    }
  }

  void _onCouponApplied(Map<String, dynamic> couponData) {
    final couponCode = (couponData['code'] ?? '').toString();
    final type = couponData['discountType']?.toString();
    final value = (couponData['discountValue'] is num)
        ? (couponData['discountValue'] as num).toDouble()
        : null;
    final maxDiscount = (couponData['maxDiscount'] is num)
        ? (couponData['maxDiscount'] as num).toDouble()
        : null;

    setState(() {
      _appliedCoupon = couponCode;
      _appliedCouponType = type;
      _appliedCouponValue = value;
      _appliedCouponMaxDiscount = maxDiscount;
    });
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Row(
          children: [
            const Icon(Icons.check_circle, color: Colors.white, size: 18),
            const SizedBox(width: 8),
            Text(
              'Coupon "$couponCode" applied!',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                color: Colors.white,
                fontWeight: FontWeight.w500,
              ),
            ),
          ],
        ),
        backgroundColor: Colors.green.shade600,
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
        margin: const EdgeInsets.fromLTRB(16, 0, 16, 12),
      ),
    );
  }

  void _onCouponRemoved() {
    setState(() {
      _appliedCoupon = null;
      _appliedCouponType = null;
      _appliedCouponValue = null;
      _appliedCouponMaxDiscount = null;
    });
  }

  void _selectTip(int amount) {
    setState(() => _selectedTipAmount = amount);
  }

  double _computeCouponDiscount(double subtotal, double gst) {
    if (_appliedCoupon == null ||
        _appliedCouponValue == null ||
        _appliedCouponValue! <= 0) {
      return 0;
    }
    final baseTotal = subtotal + gst;
    double discount;
    final type = (_appliedCouponType ?? '').toLowerCase();
    if (type == 'percentage' || type == 'percent') {
      discount = baseTotal * (_appliedCouponValue! / 100.0);
      if (_appliedCouponMaxDiscount != null &&
          _appliedCouponMaxDiscount! > 0 &&
          discount > _appliedCouponMaxDiscount!) {
        discount = _appliedCouponMaxDiscount!;
      }
    } else {
      discount = _appliedCouponValue!;
    }
    if (discount < 0) discount = 0;
    if (discount > baseTotal) discount = baseTotal;
    return discount;
  }

  /// Pop this screen and pass back the latest selectedServices so HomeScreen
  /// can sync its selection state.
  void _popWithResult() {
    if (!mounted) return;
    final updated = widget.selectedServices != null
        ? Map<int, int>.from(widget.selectedServices!)
        : <int, int>{};
    Navigator.pop(context, updated);
  }

  void _goToHomeForMoreServices() {
    final bookingContext = _computeBookingContext();
    final items = bookingContext?['items'] as Map<int, int>?;
    final services = bookingContext?['services'] as List<Map<String, dynamic>>?;
    final minutes = bookingContext?['minutesMap'] as Map<int, int>?;

    Navigator.pushAndRemoveUntil(
      context,
      MaterialPageRoute(
        builder: (_) => HomeScreen(
          initialSelectedServices: items != null
              ? Map<int, int>.from(items)
              : null,
          initialSelectedMinutes: minutes != null
              ? Map<int, int>.from(minutes)
              : null,
          initialServiceList: services != null
              ? services.map((e) => Map<String, dynamic>.from(e)).toList()
              : null,
        ),
      ),
      (route) => false,
    );
  }

  Future<void> _openAddressBook() async {
    if (_isPlacingBooking) return;
    final selected = await Navigator.push<Datum>(
      context,
      MaterialPageRoute(
        builder: (_) =>
            AddressBookScreen(selectedAddressId: _selectedAddress?.id),
      ),
    );
    if (!mounted) return;
    if (selected != null) {
      setState(() => _selectedAddress = selected);
    } else {
      await _loadPreferredAddress();
    }
  }

  int? _parseServiceId(dynamic raw) {
    if (raw is int) return raw;
    if (raw is String) return int.tryParse(raw);
    if (raw is double) return raw.toInt();
    return null;
  }

  int? _extractBookingId(Map<String, dynamic>? data) {
    if (data == null) return null;

    final bookingContainer = data['booking'];
    final bookingMap = bookingContainer is Map<String, dynamic>
        ? bookingContainer
        : bookingContainer is Map
        ? Map<String, dynamic>.from(bookingContainer)
        : null;

    final raw =
        data['booking_id'] ??
        data['id'] ??
        data['bookingId'] ??
        bookingMap?['booking_id'] ??
        bookingMap?['id'];

    if (raw is int) return raw;
    if (raw is num) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  List<Map<String, dynamic>> _buildInstantServicesPayload(
    Map<int, int> items,
    List<Map<String, dynamic>> services,
  ) {
    final payload = <Map<String, dynamic>>[];
    items.forEach((index, qty) {
      if (qty <= 0 || index >= services.length) return;
      final service = services[index];
      final serviceId = _parseServiceId(service['service_id'] ?? service['id']);
      if (serviceId != null) {
        payload.add({'service_id': serviceId, 'quantity': qty});
      }
    });
    return payload;
  }

  int? _resolveTimeSlotServiceId() {
    if (!_preferLocalSelection) {
      final cartItems = _cartData?.data?.items ?? [];
      final fromCart = cartItems.isNotEmpty ? cartItems.first.serviceId : null;
      if (fromCart != null) return fromCart;
    }

    final bookingContext = _computeBookingContext();
    if (bookingContext == null) return null;

    final items = bookingContext['items'] as Map<int, int>;
    final services = bookingContext['services'] as List<Map<String, dynamic>>;
    final prepared = _buildInstantServicesPayload(items, services);
    if (prepared.isEmpty) return null;

    return _parseServiceId(prepared.first['service_id']);
  }

  String _normalizeTimeSlotForApi(String rawSlot) {
    final compact = rawSlot.trim().replaceAll(RegExp(r'\s+'), ' ');
    final firstSegment = compact.split(RegExp(r'\s*[-–]\s*')).first.trim();
    final match = RegExp(
      r'^(\d{1,2}:\d{2})\s*([AaPp][Mm])$',
    ).firstMatch(firstSegment);
    if (match != null) {
      return '${match.group(1)} ${match.group(2)!.toUpperCase()}';
    }
    return firstSegment;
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

  Future<void> _handleInstantBooking({
    required Map<int, int> items,
    required List<Map<String, dynamic>> services,
    required double subtotal,
    required double gst,
    required double total,
  }) async {
    if (_isPlacingBooking) return;

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      _showSnack('Please log in to continue', isError: true);
      return;
    }

    final preparedServices = _buildInstantServicesPayload(items, services);
    if (preparedServices.isEmpty) {
      _showSnack('Unable to prepare services for booking', isError: true);
      return;
    }

    var addressId = _selectedAddress?.id;
    if (addressId == null) {
      await _loadPreferredAddress();
      addressId = _selectedAddress?.id;
    }
    if (addressId == null) {
      addressId = await _ensureCurrentLocationAddressId(token);
    }

    if (addressId == null) {
      _showSnack('Please add an address before booking', isError: true);
      return;
    }

    setState(() => _isPlacingBooking = true);

    try {
      final response = await AuthApi.createInstantBooking(
        token: token,
        addressId: addressId,
        services: preparedServices,
        subtotal: subtotal,
        gst: gst,
        total: total,
        couponCode: _appliedCoupon,
        bookedForMemberId: _selectedMemberId,
      );

      if (!mounted) return;

      if (response.success == true) {
        final bookingId = _extractBookingId(response.data);
        if (bookingId != null && _selectedTipAmount > 0) {
          try {
            await AuthApi.addTip(
              token: token,
              bookingId: bookingId,
              tipAmount: _selectedTipAmount.toDouble(),
            );
          } catch (_) {}
        }
        if (!mounted) return;
        _showSnack(response.message ?? 'Instant booking created');
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (context) => MaidSearchLoadingScreen(
              totalAmount: total,
              bookingId: bookingId,
            ),
          ),
        );
      } else {
        _showSnack(
          response.message ?? 'Failed to create instant booking',
          isError: true,
        );
      }
    } catch (e) {
      if (!mounted) return;
      _showSnack('Failed to create instant booking: $e', isError: true);
    } finally {
      if (mounted) setState(() => _isPlacingBooking = false);
    }
  }

  String _formatYmd(DateTime date) {
    final y = date.year.toString().padLeft(4, '0');
    final m = date.month.toString().padLeft(2, '0');
    final d = date.day.toString().padLeft(2, '0');
    return '$y-$m-$d';
  }

  Map<String, dynamic>? _computeBookingContext() {
    final cartItems = _cartData?.data?.items ?? [];
    final hasApiCart = !_preferLocalSelection && cartItems.isNotEmpty;

    if (!hasApiCart &&
        (widget.selectedServices == null ||
            widget.serviceList == null ||
            widget.selectedServices!.isEmpty)) {
      return null;
    }

    List<Map<String, dynamic>> effectiveServiceList;
    Map<int, int> effectiveSelectedServices;
    if (hasApiCart) {
      effectiveServiceList = cartItems
          .map(
            (item) => <String, dynamic>{
              'id': item.serviceId,
              'name': item.serviceName ?? '',
              'price': _basePriceFromCartItem(item),
              'duration': _normalizeMinutes(
                _parseDurationMinutes(item.duration),
              ),
            },
          )
          .toList();

      effectiveSelectedServices = {};
      for (int i = 0; i < cartItems.length; i++) {
        effectiveSelectedServices[i] = cartItems[i].quantity ?? 1;
      }
    } else {
      effectiveServiceList = widget.serviceList!;
      effectiveSelectedServices = widget.selectedServices!;
    }

    final effectiveMinutesMap = _buildEffectiveMinutesMap(
      effectiveSelectedServices,
      effectiveServiceList,
    );
    final subtotal = _calculateSubtotal(
      effectiveSelectedServices,
      effectiveServiceList,
      effectiveMinutesMap,
    );
    final gst = subtotal * 0.18;
    final total = subtotal + gst;

    return {
      'items': effectiveSelectedServices,
      'services': effectiveServiceList,
      'minutesMap': effectiveMinutesMap,
      'subtotal': subtotal,
      'gst': gst,
      'total': total,
    };
  }

  Future<void> _handleScheduledBooking() async {
    if (_isPlacingBooking) return;

    if (_selectedTimeSlot == null || _selectedScheduledDate == null) {
      _showSnack('Please select date and time slot', isError: true);
      return;
    }

    final today = DateTime.now();
    final todayDate = DateTime(today.year, today.month, today.day);
    final scheduledDateOnly = DateTime(
      _selectedScheduledDate!.year,
      _selectedScheduledDate!.month,
      _selectedScheduledDate!.day,
    );
    if (!scheduledDateOnly.isAfter(todayDate)) {
      _showSnack(
        'Please select a future date for scheduled booking',
        isError: true,
      );
      return;
    }

    final normalizedTimeSlot = _normalizeTimeSlotForApi(_selectedTimeSlot!);
    if (normalizedTimeSlot.isEmpty) {
      _showSnack('Selected time slot is invalid', isError: true);
      return;
    }

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      _showSnack('Please log in to continue', isError: true);
      return;
    }

    final bookingContext = _computeBookingContext();
    if (bookingContext == null) {
      _showSnack('Cart is empty', isError: true);
      return;
    }

    final items = bookingContext['items'] as Map<int, int>;
    final services = bookingContext['services'] as List<Map<String, dynamic>>;
    final subtotal = bookingContext['subtotal'] as double;
    final gst = bookingContext['gst'] as double;
    final rawTotal = bookingContext['total'] as double;
    final discount = _computeCouponDiscount(subtotal, gst);
    final total =
        (rawTotal - discount).clamp(0, double.infinity).toDouble();

    final preparedServices = _buildInstantServicesPayload(items, services);
    if (preparedServices.isEmpty) {
      _showSnack('Unable to prepare services for booking', isError: true);
      return;
    }

    var addressId = _selectedAddress?.id;
    if (addressId == null) {
      await _loadPreferredAddress();
      addressId = _selectedAddress?.id;
    }
    if (addressId == null) {
      addressId = await _ensureCurrentLocationAddressId(token);
    }

    if (addressId == null) {
      _showSnack('Please add an address before booking', isError: true);
      return;
    }

    setState(() => _isPlacingBooking = true);

    try {
      final response = await AuthApi.createScheduledBooking(
        token: token,
        addressId: addressId,
        scheduledDate: _formatYmd(_selectedScheduledDate!),
        timeSlot: normalizedTimeSlot,
        couponCode: _appliedCoupon,
        services: preparedServices,
        subtotal: subtotal,
        gst: gst,
        total: total,
        bookedForMemberId: _selectedMemberId,
      );

      if (!mounted) return;

      if (response.success == true) {
        final bookingId = _extractBookingId(response.data);
        if (bookingId != null && _selectedTipAmount > 0) {
          try {
            await AuthApi.addTip(
              token: token,
              bookingId: bookingId,
              tipAmount: _selectedTipAmount.toDouble(),
            );
          } catch (_) {}
        }
        if (!mounted) return;
        _showSnack(response.message ?? 'Scheduled booking created');
        Navigator.push(
          context,
          MaterialPageRoute(
            builder: (context) => MaidSearchLoadingScreen(
              totalAmount: total,
              bookingId: bookingId,
            ),
          ),
        );
      } else {
        _showSnack(
          response.message ?? 'Failed to create scheduled booking',
          isError: true,
        );
      }
    } catch (e) {
      if (!mounted) return;
      _showSnack('Failed to create scheduled booking: $e', isError: true);
    } finally {
      if (mounted) setState(() => _isPlacingBooking = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    // Use API cart data if available
    final cartItems = _cartData?.data?.items ?? [];
    final hasApiCart = !_preferLocalSelection && cartItems.isNotEmpty;

    // Determine if cart is empty
    final bool isEmpty;
    if (hasApiCart) {
      isEmpty = false;
    } else {
      isEmpty =
          widget.selectedServices == null ||
          widget.serviceList == null ||
          widget.selectedServices!.isEmpty;
    }

    if (_isLoadingCart) {
      return Scaffold(
        backgroundColor: kPrimaryColor,
        body: AppSafeArea(
          child: Column(
            children: [
              _buildHeader(),
              Expanded(
                child: Container(
                  width: double.infinity,
                  decoration: const BoxDecoration(
                    color: kBackgroundColor,
                    borderRadius: BorderRadius.only(
                      topLeft: Radius.circular(24),
                      topRight: Radius.circular(24),
                    ),
                  ),
                  child: Center(child: SpinKitWave(color: const Color(0xFF7D42F1), size: 30.0)),
                ),
              ),
            ],
          ),
        ),
      );
    }

    if (isEmpty) {
      return Scaffold(
        backgroundColor: kPrimaryColor,
        body: AppSafeArea(
          child: Column(
            children: [
              _buildHeader(),
              Expanded(
                child: Container(
                  width: double.infinity,
                  decoration: const BoxDecoration(
                    color: kBackgroundColor,
                    borderRadius: BorderRadius.only(
                      topLeft: Radius.circular(24),
                      topRight: Radius.circular(24),
                    ),
                  ),
                  child: Center(
                    child: Text(
                      'Your cart is empty',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 16,
                        color: kTextGrey,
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

    // Build service list and selectedServices from API cart if available
    List<Map<String, dynamic>> effectiveServiceList;
    Map<int, int> effectiveSelectedServices;
    if (hasApiCart) {
      effectiveServiceList = cartItems
          .map(
            (item) => <String, dynamic>{
              'id': item.serviceId,
              'name': item.serviceName ?? '',
              'price': _basePriceFromCartItem(item),
              'duration': _normalizeMinutes(
                _parseDurationMinutes(item.duration),
              ),
            },
          )
          .toList();

      effectiveSelectedServices = {};
      for (int i = 0; i < cartItems.length; i++) {
        effectiveSelectedServices[i] = cartItems[i].quantity ?? 1;
      }
    } else {
      effectiveServiceList = widget.serviceList!;
      effectiveSelectedServices = widget.selectedServices!;
    }

    final effectiveMinutesMap = _buildEffectiveMinutesMap(
      effectiveSelectedServices,
      effectiveServiceList,
    );
    final subtotal = _calculateSubtotal(
      effectiveSelectedServices,
      effectiveServiceList,
      effectiveMinutesMap,
    );
    final gst = subtotal * 0.18;
    final total = subtotal + gst;
    final couponDiscount = _computeCouponDiscount(subtotal, gst);

    final selectedAddressLabel = _selectedAddress?.label;
    final selectedAddressDetails = _formatAddress(_selectedAddress);
    final selectedMemberAddress = _memberAddressById(_selectedMemberId);
    final hasSelectedAddress =
        _selectedAddress != null &&
        ((selectedAddressLabel != null && selectedAddressLabel.trim().isNotEmpty) ||
            (selectedAddressDetails != null &&
                selectedAddressDetails.trim().isNotEmpty));
    final String? addressLabelForPanel;
    final String? addressDetailsForPanel;
    if (_selectedMemberId != null) {
      addressLabelForPanel = 'Address';
      addressDetailsForPanel = selectedMemberAddress;
    } else if (hasSelectedAddress) {
      addressLabelForPanel = selectedAddressLabel;
      addressDetailsForPanel = selectedAddressDetails;
    } else {
      addressLabelForPanel = _currentLocationLabel;
      addressDetailsForPanel = _currentLocationDetails;
    }

    // If a member is selected, show that member's name & phone; otherwise show current user's
    String? contactName;
    String? contactPhone;
    if (_selectedMemberId != null) {
      final selectedMember = _members.where((m) {
        final dynamic id = m.id;
        final int? mid = id is int ? id : int.tryParse(id.toString());
        return mid == _selectedMemberId;
      }).firstOrNull;
      contactName = selectedMember?.name ?? _selectedUser;
      contactPhone = selectedMember?.phone;
    } else {
      final addrReceiverName = (_selectedAddress?.receiverName ?? '').trim();
      final addrReceiverPhone = (_selectedAddress?.receiverPhone ?? '').trim();
      contactName = addrReceiverName.isNotEmpty ? addrReceiverName : _currentUserName;
      contactPhone = addrReceiverPhone.isNotEmpty ? addrReceiverPhone : _currentUserPhone;
    }

    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _popWithResult();
      },
      child: Scaffold(
      backgroundColor: kPrimaryColor,
      body: AppSafeArea(
        bottomPadding: false,
        child: Column(
          children: [
            // --- HEADER ---
            _buildHeaderWithUser(),

            // --- WHITE CONTENT AREA ---
            Expanded(
              child: Container(
                width: double.infinity,
                decoration: const BoxDecoration(
                  color: kBackgroundColor,
                  borderRadius: BorderRadius.only(
                    topLeft: Radius.circular(24),
                    topRight: Radius.circular(24),
                  ),
                ),
                child: Column(
                  children: [
                    const SizedBox(height: 20),
                    // --- TAB SELECTOR ---
                    Container(
                      margin: const EdgeInsets.symmetric(horizontal: 16),
                      padding: const EdgeInsets.all(4),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(30),
                        boxShadow: [
                          BoxShadow(
                            color: Colors.black.withOpacity(0.05),
                            blurRadius: 10,
                          ),
                        ],
                      ),
                      child: Row(
                        children: [
                          _buildTab(0, 'Instant'),
                          _buildTab(1, 'Scheduled'),
                          _buildTab(2, 'Recurring'),
                        ],
                      ),
                    ),
                    const SizedBox(height: 10),

                    // --- CONTENT ---
                    Expanded(
                      child: IndexedStack(
                        index: _selectedTab,
                        children: [
                          InstantTab(
                            items: effectiveSelectedServices,
                            services: effectiveServiceList,
                            onChangeQty: _updateQuantity,
                            onRemoveService: _removeService,
                            onAddMoreServices: _goToHomeForMoreServices,
                            onClearCart: _clearCart,
                            appliedCoupon: _appliedCoupon,
                            onCouponApplied: _onCouponApplied,
                            couponDiscount: couponDiscount,
                            onCouponRemoved: _onCouponRemoved,
                            addressLabel: addressLabelForPanel,
                            addressDetails: addressDetailsForPanel,
                            contactName: contactName,
                            contactPhone: contactPhone,
                            onChangeAddress: _openAddressBook,
                            isAddressLoading: _isLoadingAddress,
                            minutesMap: effectiveMinutesMap,
                            onChangeMinutes: _changeMinutes,
                            tipOptions: _tipOptions,
                            selectedTipAmount: _selectedTipAmount,
                            onSelectTip: _selectTip,
                          ),
                          ScheduledTab(
                            items: effectiveSelectedServices,
                            services: effectiveServiceList,
                            onChangeQty: _updateQuantity,
                            onRemoveService: _removeService,
                            onAddMoreServices: _goToHomeForMoreServices,
                            onClearCart: _clearCart,
                            subtotal: subtotal,
                            gst: gst,
                            total: total,
                            selectedTimeSlot: _selectedTimeSlot,
                            selectedDate: _selectedScheduledDate,
                            onChangeSlot: () =>
                                _showTimeSlotBottomSheet(context),
                            addressLabel: addressLabelForPanel,
                            addressDetails: addressDetailsForPanel,
                            contactName: contactName,
                            contactPhone: contactPhone,
                            onChangeAddress: _openAddressBook,
                            minutesMap: effectiveMinutesMap,
                            onChangeMinutes: _changeMinutes,
                            appliedCoupon: _appliedCoupon,
                            onCouponApplied: _onCouponApplied,
                            couponDiscount: couponDiscount,
                            onCouponRemoved: _onCouponRemoved,
                            tipOptions: _tipOptions,
                            selectedTipAmount: _selectedTipAmount,
                            onSelectTip: _selectTip,
                          ),
                          RecurringTab(
                            items: effectiveSelectedServices,
                            services: effectiveServiceList,
                            onChangeQty: _updateQuantity,
                            onRemoveService: _removeService,
                            onAddMoreServices: _goToHomeForMoreServices,
                            onClearCart: _clearCart,
                            addressLabel: addressLabelForPanel,
                            addressDetails: addressDetailsForPanel,
                            contactName: contactName,
                            contactPhone: contactPhone,
                            onChangeAddress: _openAddressBook,
                            selectedMemberId: _selectedMemberId,
                            minutesMap: effectiveMinutesMap,
                            onChangeMinutes: _changeMinutes,
                            appliedCoupon: _appliedCoupon,
                            onCouponApplied: _onCouponApplied,
                            couponDiscount: couponDiscount,
                            onCouponRemoved: _onCouponRemoved,
                            tipOptions: _tipOptions,
                            selectedTipAmount: _selectedTipAmount,
                            onSelectTip: _selectTip,
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),

      // --- BOTTOM ACTION BAR ---
      bottomNavigationBar: AppBottomInset(
        child: Container(
          color: Colors.white,
          padding: const EdgeInsets.all(16),
          child: ElevatedButton(
            onPressed: (_isUpdatingCart || _isPlacingBooking)
                ? null
                : () async {
                    // Tab 1 (Scheduled): open time slot picker first if not selected
                    if (_selectedTab == 1 && _selectedTimeSlot == null) {
                      _showTimeSlotBottomSheet(context);
                      return;
                    }

                    final payableTotal = (total - couponDiscount)
                        .clamp(0, double.infinity)
                        .toDouble();

                    // Tab 2 (Recurring): go to frequency/slot screen first
                    if (_selectedTab == 2) {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => ScheduleRecurringScreen(
                            items: effectiveSelectedServices,
                            services: effectiveServiceList,
                            bookedForMemberId: _selectedMemberId,
                            minutesMap: _minutesMap,
                          ),
                        ),
                      );
                      return;
                    }

                    // Tab 0 & 1: book directly via API → maid fetching screen
                    if (_selectedTab == 0) {
                      await _handleInstantBooking(
                        items: effectiveSelectedServices,
                        services: effectiveServiceList,
                        subtotal: subtotal,
                        gst: gst,
                        total: payableTotal,
                      );
                    } else if (_selectedTab == 1) {
                      await _handleScheduledBooking();
                    }
                  },
            style: ElevatedButton.styleFrom(
              backgroundColor: kPrimaryColor,
              disabledBackgroundColor: kPrimaryColor.withOpacity(0.5),
              disabledForegroundColor: Colors.white70,
              padding: const EdgeInsets.symmetric(vertical: 16),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(12),
              ),
              elevation: 0,
            ),
            child: _isPlacingBooking
                ? Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      SpinKitWave(color: Colors.white, size: 20.0),
                      const SizedBox(width: 12),
                      Text(
                        'Processing...',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontWeight: FontWeight.bold,
                          fontSize: 16,
                        ),
                      ),
                    ],
                  )
                : _selectedTab == 2
                ? Text(
                    'Select frequency & time slot',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: Colors.white,
                      fontWeight: FontWeight.bold,
                      fontSize: 16,
                    ),
                  )
                : Text(
                    'Place order ₹${(total - couponDiscount).clamp(0, double.infinity).toStringAsFixed(0)}',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: Colors.white,
                      fontWeight: FontWeight.bold,
                      fontSize: 16,
                    ),
                  ),
          ),
        ),
      ),
      ), // end Scaffold
    ); // end PopScope
  }

  Widget _buildHeader() {
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 12),
      child: Row(
        children: [
          GestureDetector(
            onTap: _popWithResult,
            child: const Icon(Icons.arrow_back, color: Colors.white, size: 24),
          ),
          const SizedBox(width: 16),
          Text(
            'My Cart',
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              color: Colors.white,
              fontSize: 18,
              fontWeight: FontWeight.w700,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildHeaderWithUser() {
    final userLabel = _selectedUser == 'Me' ? 'For me' : _selectedUser;

    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 12),
      child: Row(
        children: [
          GestureDetector(
            onTap: _popWithResult,
            child: const Icon(Icons.arrow_back, color: Colors.white, size: 24),
          ),
          const SizedBox(width: 16),
          Text(
            'My Cart',
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              color: Colors.white,
              fontSize: 18,
              fontWeight: FontWeight.w700,
            ),
          ),
          const Spacer(),
          GestureDetector(
            onTap: _showUserSelectionBottomSheet,
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              decoration: BoxDecoration(
                color: const Color(0xFFE7E1EF),
                borderRadius: BorderRadius.circular(20),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const Icon(
                    Icons.person_outline,
                    color: Color(0xFF212121),
                    size: 15,
                  ),
                  const SizedBox(width: 4),
                  Text(
                    userLabel,
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: const Color(0xFF212121),
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const SizedBox(width: 4),
                  const Icon(
                    Icons.keyboard_arrow_down,
                    color: Color(0xFF212121),
                    size: 16,
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _showTimeSlotBottomSheet(BuildContext context) async {
    final serviceId = _resolveTimeSlotServiceId();
    if (serviceId == null) {
      _showSnack('Unable to load slots for selected service', isError: true);
      return;
    }

    final result = await showModalBottomSheet<Map<String, dynamic>>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      barrierColor: Colors.black.withOpacity(0.5),
      builder: (context) => TimeSlotBottomSheet(serviceId: serviceId),
    );

    if (result != null && mounted) {
      setState(() {
        _selectedTimeSlot = result['time'] as String?;
        _selectedScheduledDate = result['date'] as DateTime?;
      });
    }
  }

  void _showUserSelectionBottomSheet() {
    final selectedAddressDetails = _formatAddress(_selectedAddress);
    _primeMemberAddresses();

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (context) {
        return ClipRRect(
          borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
          child: Container(
            constraints: BoxConstraints(
              maxHeight: MediaQuery.of(context).size.height * 0.58,
            ),
            color: const Color(0xFFEDE8F4),
            padding: const EdgeInsets.fromLTRB(12, 14, 12, 12),
            child: SafeArea(
              top: false,
              child: Column(
                children: [
                  Container(
                    height: 4,
                    width: 48,
                    margin: const EdgeInsets.only(bottom: 12),
                    decoration: BoxDecoration(
                      color: const Color(0xFFD1CADF),
                      borderRadius: BorderRadius.circular(999),
                    ),
                  ),
                  Text(
                    'Booking for someone else?',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                      color: const Color(0xFF1E1E1E),
                    ),
                  ),
                  const SizedBox(height: 12),
                  Expanded(
                    child: SingleChildScrollView(
                      child: Column(
                        children: [
                          _buildAddUserTile(),
                          const SizedBox(height: 10),
                          _buildUserOption(
                            name: 'Me',
                            subtitle: selectedAddressDetails,
                            phone: _currentUserPhone,
                            isSelected: _selectedMemberId == null,
                            onMoreTap: () => _showMemberActionsPopup(
                              memberName: 'Me',
                              memberId: null,
                              memberPhone: _currentUserPhone,
                              memberRelationship: null,
                            ),
                            onEditTap: () {
                              _showSnack('Cannot edit self', isError: true);
                            },
                            onTap: () {
                              setState(() {
                                _selectedUser = 'Me';
                                _selectedMemberId = null;
                              });
                              Navigator.pop(context);
                            },
                          ),
                          if (_isLoadingMembers)
                            Padding(
                              padding: const EdgeInsets.symmetric(vertical: 16),
                              child: Center(child: SpinKitWave(color: const Color(0xFF7D42F1), size: 24.0)),
                            )
                          else
                            ..._members.where((m) => m.id != null).map((
                              member,
                            ) {
                              final memberId = member.id is int
                                  ? member.id as int
                                  : int.tryParse(member.id.toString());
                              if (memberId == null)
                                return const SizedBox.shrink();

                              final memberAddress = _memberAddressById(
                                memberId,
                              );

                              return _buildUserOption(
                                name: member.name ?? 'Member',
                                subtitle:
                                    memberAddress ??
                                    member.relationship ??
                                    'Family member',
                                phone: member.phone,
                                photoUrl: member.photo?.toString(),
                                isSelected: _selectedMemberId == memberId,
                                onMoreTap: () => _showMemberActionsPopup(
                                  memberName: member.name ?? 'Member',
                                  memberId: memberId,
                                  memberPhone: member.phone,
                                  memberRelationship: member.relationship,
                                  memberAddress: memberAddress,
                                ),
                                onEditTap: () async {
                                  Navigator.pop(context);
                                  await _openEditMember(
                                    memberId: memberId,
                                    memberName: member.name ?? 'Member',
                                    memberPhone: member.phone,
                                    memberRelationship: member.relationship,
                                    memberAddress: memberAddress,
                                  );
                                },
                                onTap: () {
                                  setState(() {
                                    _selectedUser = member.name ?? 'Member';
                                    _selectedMemberId = memberId;
                                  });
                                  Navigator.pop(context);
                                  _loadMemberAddress(memberId);
                                },
                              );
                            }),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  Widget _buildAddUserTile() {
    return GestureDetector(
      onTap: () async {
        Navigator.pop(context);

        await Future<void>.delayed(const Duration(milliseconds: 120));
        if (!mounted) return;

        final addResult = await Navigator.push(
          context,
          MaterialPageRoute(builder: (_) => const AddMemberScreen()),
        );

        if (!mounted) return;
        await _loadPreferredAddress();
        await _loadMembers();

        if (!mounted || _members.isEmpty) return;

        int? createdMemberId;
        String? createdMemberName;

        if (addResult is Map) {
          final dynamic rawId = addResult['memberId'];
          if (rawId is int) {
            createdMemberId = rawId;
          } else if (rawId != null) {
            createdMemberId = int.tryParse(rawId.toString());
          }

          final dynamic rawName = addResult['memberName'];
          if (rawName != null && rawName.toString().trim().isNotEmpty) {
            createdMemberName = rawName.toString().trim();
          }

          final dynamic rawAddress = addResult['memberAddress'];
          if (rawAddress != null && rawAddress.toString().trim().isNotEmpty) {
            final formatted = rawAddress.toString().trim();
            if (createdMemberId != null) {
              _memberAddresses[createdMemberId] = formatted;
            }
          }
        }

        members_model.Datum? selectedMember;

        if (createdMemberId != null) {
          for (final member in _members) {
            final dynamic idValue = member.id;
            final int? memberId = idValue is int
                ? idValue
                : int.tryParse(idValue.toString());
            if (memberId == createdMemberId) {
              selectedMember = member;
              break;
            }
          }
        }

        if (selectedMember == null && createdMemberName != null) {
          for (int i = _members.length - 1; i >= 0; i--) {
            final member = _members[i];
            if ((member.name ?? '').trim().toLowerCase() ==
                createdMemberName.toLowerCase()) {
              selectedMember = member;
              break;
            }
          }
        }

        selectedMember ??= _members.last;

        final dynamic selectedIdRaw = selectedMember.id;
        final int? selectedId = selectedIdRaw is int
            ? selectedIdRaw
            : int.tryParse(selectedIdRaw.toString());

        if (selectedId != null) {
          setState(() {
            final dynamic rawAddress = addResult is Map
                ? addResult['memberAddress']
                : null;
            if (rawAddress != null && rawAddress.toString().trim().isNotEmpty) {
              _memberAddresses[selectedId] = rawAddress.toString().trim();
            }
            _selectedMemberId = selectedId;
            _selectedUser =
                (selectedMember?.name ?? 'Me').toString().trim().isEmpty
                ? 'Me'
                : (selectedMember?.name ?? 'Me').toString().trim();
          });

          await _loadMemberAddress(selectedId);
        }
      },
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        decoration: BoxDecoration(
          color: const Color(0xFFF2ECFB),
          borderRadius: BorderRadius.circular(14),
        ),
        child: Row(
          children: [
            Container(
              height: 28,
              width: 28,
              decoration: const BoxDecoration(
                color: kPrimaryColor,
                shape: BoxShape.circle,
              ),
              child: const Icon(
                Icons.person_outline,
                color: Colors.white,
                size: 16,
              ),
            ),
            const SizedBox(width: 10),
            Text(
              'Add new user',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 17,
                fontWeight: FontWeight.w600,
                color: const Color(0xFF1E1E1E),
              ),
            ),
            const Spacer(),
            const Icon(Icons.add, color: kPrimaryColor, size: 24),
          ],
        ),
      ),
    );
  }

  Widget _buildUserOption({
    required String name,
    String? subtitle,
    String? phone,
    String? photoUrl,
    required bool isSelected,
    VoidCallback? onMoreTap,
    VoidCallback? onEditTap,
    required VoidCallback onTap,
  }) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        margin: const EdgeInsets.only(bottom: 10),
        padding: const EdgeInsets.fromLTRB(12, 10, 10, 10),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(14),
          border: Border.all(
            color: isSelected ? kPrimaryColor : const Color(0xFFE8E4EF),
            width: isSelected ? 2 : 1.2,
          ),
        ),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            CircleAvatar(
              radius: 18,
              backgroundColor: const Color(0xFFF0ECF7),
              foregroundImage: (photoUrl != null && photoUrl.trim().isNotEmpty)
                  ? NetworkImage(photoUrl)
                  : null,
              child: (photoUrl == null || photoUrl.trim().isEmpty)
                  ? Text(
                      name[0].toUpperCase(),
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 15,
                        fontWeight: FontWeight.w700,
                        color: kPrimaryColor,
                      ),
                    )
                  : null,
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          name,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 20,
                            fontWeight: FontWeight.w600,
                            color: const Color(0xFF1D1D1D),
                          ),
                        ),
                      ),
                      Container(
                        width: 22,
                        height: 22,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          border: Border.all(
                            color: isSelected
                                ? kPrimaryColor
                                : const Color(0xFFBFB6CF),
                            width: 2,
                          ),
                        ),
                        child: isSelected
                            ? const Center(
                                child: Icon(
                                  Icons.circle,
                                  size: 10,
                                  color: kPrimaryColor,
                                ),
                              )
                            : null,
                      ),
                    ],
                  ),
                  if (subtitle != null && subtitle.trim().isNotEmpty)
                    Padding(
                      padding: const EdgeInsets.only(top: 2),
                      child: Text(
                        subtitle,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 11.5,
                          color: const Color(0xFF6E6B75),
                        ),
                      ),
                    ),
                  if (phone != null && phone.trim().isNotEmpty)
                    Padding(
                      padding: const EdgeInsets.only(top: 6),
                      child: Text(
                        'Phone number: $phone',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 11.5,
                          color: const Color(0xFF6E6B75),
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ),
                  const SizedBox(height: 4),
                  Row(
                    children: [
                      GestureDetector(
                        onTap: onMoreTap,
                        child: Container(
                          width: 28,
                          height: 28,
                          decoration: const BoxDecoration(
                            color: kPrimaryColor,
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(
                            Icons.more_horiz,
                            size: 14,
                            color: Colors.white,
                          ),
                        ),
                      ),
                      const SizedBox(width: 8),
                      GestureDetector(
                        onTap: onEditTap ?? onMoreTap,
                        child: Container(
                          width: 28,
                          height: 28,
                          decoration: const BoxDecoration(
                            color: kPrimaryColor,
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(
                            Icons.edit_outlined,
                            size: 14,
                            color: Colors.white,
                          ),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Future<void> _showMemberActionsPopup({
    required String memberName,
    required int? memberId,
    String? memberPhone,
    String? memberRelationship,
    String? memberAddress,
  }) async {
    await showDialog<void>(
      context: context,
      barrierDismissible: true,
      barrierColor: Colors.black.withOpacity(0.35),
      builder: (dialogContext) {
        Widget actionButton({
          required String label,
          required Color textColor,
          required VoidCallback onTap,
          required bool isLast,
        }) {
          return GestureDetector(
            onTap: onTap,
            child: Container(
              width: double.infinity,
              height: 44,
              margin: EdgeInsets.only(bottom: isLast ? 0 : 8),
              decoration: BoxDecoration(
                color: const Color(0xFFE5E5E5),
                borderRadius: BorderRadius.circular(20),
              ),
              alignment: Alignment.center,
              child: Text(
                label,
                style: TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 16,
                  fontWeight: FontWeight.w500,
                  color: textColor,
                  letterSpacing: 0.2,
                ),
              ),
            ),
          );
        }

        return Dialog(
          insetPadding: const EdgeInsets.symmetric(horizontal: 50),
          backgroundColor: Colors.white,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(24),
          ),
          child: Padding(
            padding: const EdgeInsets.all(18),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                actionButton(
                  label: 'Delete',
                  textColor: const Color(0xFFFF3B30),
                  onTap: () async {
                    Navigator.pop(dialogContext);
                    if (memberId == null) {
                      _showSnack('Cannot delete self', isError: true);
                      return;
                    }
                    await _deleteMemberConfirm(memberId, memberName);
                  },
                  isLast: false,
                ),
                actionButton(
                  label: 'Edit',
                  textColor: const Color(0xFF1F2937),
                  onTap: () async {
                    Navigator.pop(dialogContext);
                    if (memberId == null) {
                      _showSnack('Cannot edit self', isError: true);
                      return;
                    }
                    await _openEditMember(
                      memberId: memberId,
                      memberName: memberName,
                      memberPhone: memberPhone,
                      memberRelationship: memberRelationship,
                      memberAddress: memberAddress,
                    );
                  },
                  isLast: false,
                ),
                actionButton(
                  label: 'Cancel',
                  textColor: const Color(0xFF1F2937),
                  onTap: () {
                    Navigator.pop(dialogContext);
                  },
                  isLast: true,
                ),
              ],
            ),
          ),
        );
      },
    );
  }

  Future<void> _openEditMember({
    required int memberId,
    required String memberName,
    String? memberPhone,
    String? memberRelationship,
    String? memberAddress,
  }) async {
    final editResult = await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => AddMemberScreen(
          memberId: memberId,
          initialName: memberName,
          initialPhone: memberPhone,
          initialRelationship: memberRelationship,
          initialAddress: memberAddress,
        ),
      ),
    );

    if (!mounted) return;
    if (editResult is! Map || editResult['success'] != true) return;

    final dynamic updatedAddressRaw = editResult['memberAddress'];
    final String? updatedAddress =
        (updatedAddressRaw != null &&
            updatedAddressRaw.toString().trim().isNotEmpty)
        ? updatedAddressRaw.toString().trim()
        : null;

    if (updatedAddress != null) {
      _memberAddresses[memberId] = updatedAddress;
    }

    await _loadMembers();

    members_model.Datum? editedMember;
    for (final member in _members) {
      final dynamic idValue = member.id;
      final int? id = idValue is int
          ? idValue
          : int.tryParse(idValue.toString());
      if (id == memberId) {
        editedMember = member;
        break;
      }
    }

    if (editedMember == null) return;

    setState(() {
      _selectedMemberId = memberId;
      _selectedUser =
          (editedMember?.name ?? memberName).toString().trim().isEmpty
          ? 'Member'
          : (editedMember?.name ?? memberName).toString().trim();
    });

    await _loadMemberAddress(memberId);
  }

  Future<void> _deleteMemberConfirm(int memberId, String memberName) async {
    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      _showSnack('Not logged in', isError: true);
      return;
    }

    try {
      final result = await AuthApi.deleteMember(
        token: token,
        memberId: memberId,
      );

      if (!mounted) return;

      if (result['success'] == true) {
        _showSnack('$memberName deleted successfully');
        _memberAddresses.remove(memberId);
        await _loadMembers();
        if (_selectedMemberId == memberId) {
          setState(() {
            _selectedUser = 'Me';
            _selectedMemberId = null;
          });
        }
      } else {
        _showSnack(
          result['message'] ?? 'Failed to delete member',
          isError: true,
        );
      }
    } catch (e) {
      if (!mounted) return;
      _showSnack('Error: $e', isError: true);
    }
  }

  Widget _buildTab(int index, String text) {
    final isSelected = _selectedTab == index;
    return Expanded(
      child: GestureDetector(
        onTap: () => setState(() => _selectedTab = index),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 300),
          curve: Curves.easeInOut,
          padding: const EdgeInsets.symmetric(vertical: 10),
          decoration: BoxDecoration(
            color: isSelected ? kPrimaryColor : Colors.transparent,
            borderRadius: BorderRadius.circular(24),
          ),
          alignment: Alignment.center,
          child: AnimatedDefaultTextStyle(
            duration: const Duration(milliseconds: 300),
            curve: Curves.easeInOut,
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              color: isSelected ? Colors.white : Colors.black87,
              fontWeight: FontWeight.w600,
              fontSize: 13,
            ),
            child: Text(text),
          ),
        ),
      ),
    );
  }
}