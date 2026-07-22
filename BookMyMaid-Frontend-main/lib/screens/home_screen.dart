import 'dart:async';
import 'dart:typed_data';
import 'package:flutter/material.dart';
import 'package:geocoding/geocoding.dart';
import 'package:geolocator/geolocator.dart';
import 'package:http/http.dart' as http;
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'profile_screen.dart';
import 'search_location_screen.dart';
import 'service_detail_screen.dart';
import 'bookings_screen.dart';
import 'cart_screen.dart';
import 'scheduled_bookings_screen.dart';
import 'recurring_bookings_screen.dart';
import 'notifications_screen.dart';
import '../widgets/app_safe_area.dart';

class HomeScreen extends StatefulWidget {
  final Map<int, int>? initialSelectedServices;
  final Map<int, int>? initialSelectedMinutes;
  final List<Map<String, dynamic>>? initialServiceList;

  const HomeScreen({
    super.key,
    this.initialSelectedServices,
    this.initialSelectedMinutes,
    this.initialServiceList,
  });

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _currentTopBannerIndex = 0;
  int _currentReliableBannerIndex = 0;
  int _currentPromoBannerIndex = 0;
  int _currentFaqBannerIndex = 0;
  int _currentTab = 0; // 0 = Home, 1 = Bookings
  final GlobalKey<ScaffoldState> _scaffoldKey = GlobalKey<ScaffoldState>();
  late PageController _topBannerController;
  late PageController _reliableBannerController;
  late PageController _promoBannerController;
  late PageController _faqBannerController;
  late Timer _topBannerTimer;
  late Timer _reliableBannerTimer;
  late Timer _promoBannerTimer;
  late Timer _faqBannerTimer;

  // --- Colors ---
  final Color primaryColor = const Color(0xFF6E40C9); // Deep Purple
  final Color primaryLight = const Color(0xFFF3EAFF); // Light Purple
  final Color greenBannerColor = const Color(0xFF0F9D58);
  final Color serviceBoxColor = const Color(0xFFF5F5F5);
  final Color textDark = const Color(0xFF2D2D2D);

  // --- State for Selection ---
  final Map<int, int> _selectedServices = {};
  final Map<int, int> _selectedMinutes = {};
  int? _expandedFAQIndex; // Track which FAQ is expanded (null = none)

  // --- FAQs from API ---
  List<Map<String, String>> _apiFaqs = [];
  bool _faqsLoaded = false;

  // --- Services from API ---
  List<Map<String, dynamic>> _services = [];
  List<Map<String, dynamic>> _prefilledCartServiceList = [];
  bool _hasPrefilledCartSeed = false;
  bool _isLoadingServices = false;
  bool _isLoadingMore = false;
  int _currentPage = 1;
  int _totalPages = 1;
  String? _imageAuthToken;
  final Map<String, Uint8List> _serviceImageBytesCache = {};
  final Map<String, Future<Uint8List?>> _serviceImageFutureCache = {};

  // --- Confirmed address ---
  String _confirmedAddress = '';
  final List<String> _topBannerImages = [
    'assets/images/banner 1.jpg',
    'assets/images/banner.jpg',
  ];
  final List<String> _reliableBannerImages = [
    'assets/images/Blue and Yellow Cleaning Services Instagram Post.jpg',
    'assets/images/Blue and Yellow Cleaning Services Instagram Post (1).jpg',
    'assets/images/Blue and Yellow Cleaning Services Instagram Post (2).jpg',
  ];
  final List<String> _promoBannerImages = [
    'assets/images/ChatGPT Image May 5, 2026, 03_24_25 PM.png',
    'assets/images/ChatGPT Image May 5, 2026, 03_35_24 PM.png',
  ];
  final List<String> _faqBannerImages = [
    'assets/images/ChatGPT Image May 5, 2026, 04_20_54 PM.png',
    'assets/images/ChatGPT Image May 5, 2026, 04_27_49 PM.png',
    'assets/images/ChatGPT Image May 5, 2026, 04_35_41 PM.png',
  ];

  // --- Interaction Methods ---
  void _handleAddressClick() async {
    final result = await Navigator.push<String>(
      context,
      MaterialPageRoute(builder: (context) => const SearchLocationScreen()),
    );
    if (!mounted) return;
    await _loadConfirmedAddress();
    if (result != null && result.isNotEmpty && mounted) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setString('confirmed_address', result);
      setState(() => _confirmedAddress = result);
    }
  }

  void _incrementService(int index) {
    setState(() {
      _selectedServices[index] = (_selectedServices[index] ?? 0) + 1;
      _selectedMinutes.putIfAbsent(index, () => 30);
    });
  }

  List<String> imageList = [
    "assets/images/Stairs Cartoon Clipart Hd PNG, Green Cartoon Stair Illustration, Simple Stairs, Green Stairs, Passage Stairs PNG Image For Free Download 1.png",
    "assets/images/Stylish 3D Window Icon with Transparent Background 1.png",
    "assets/images/Download Colorful Wheeled Suitcase A 3D Render of Travel Luggage for free 1.png",
    "assets/images/Utensil brommer icon color 3.png",
    "assets/images/пнг полотенца 1.png",
    "assets/images/Minimalist White Toilet Design for Bathroom Graphics 1.png",
    "assets/images/Ai Generiert Reinigung Lieferungen - Kostenloses Bild auf Pixabay 1.png",
    "assets/images/Download Colorful Wheeled Suitcase A 3D Render of Travel Luggage for free 1.png",
    "assets/images/Download Colorful Wheeled Suitcase A 3D Render of Travel Luggage for free 1.png",
    "assets/images/Download Colorful Wheeled Suitcase A 3D Render of Travel Luggage for free 1.png",
  ];

  void _decrementService(int index) {
    setState(() {
      if (_selectedServices.containsKey(index)) {
        if (_selectedServices[index]! > 1) {
          _selectedServices[index] = _selectedServices[index]! - 1;
        } else {
          _selectedServices.remove(index);
          _selectedMinutes.remove(index);
        }
      }
    });
  }

  int get _totalItemCount =>
      _selectedServices.values.fold(0, (sum, qty) => sum + qty);

  List<Map<String, dynamic>> get _effectiveCartServiceList {
    if (_hasPrefilledCartSeed && _prefilledCartServiceList.isNotEmpty) {
      return _prefilledCartServiceList;
    }
    if (_services.isNotEmpty) return _services;
    return serviceList;
  }

  int _asIntPrice(dynamic raw) {
    if (raw is int) return raw;
    if (raw is double) return raw.round();
    if (raw is String) return int.tryParse(raw) ?? 0;
    return 0;
  }

  int _minuteAdjustedUnitPrice({required int basePrice, required int minutes}) {
    return ((basePrice * minutes) / 30).round();
  }

  int get _cartTotalPrice {
    final list = _effectiveCartServiceList;
    int total = 0;
    _selectedServices.forEach((index, qty) {
      if (index >= list.length) return;
      final basePrice = _asIntPrice(list[index]['price']);
      final minutes = _selectedMinutes[index] ?? 30;
      final unitPrice = _minuteAdjustedUnitPrice(
        basePrice: basePrice,
        minutes: minutes,
      );
      total += unitPrice * qty;
    });
    return total;
  }

  String get _cartSummaryText {
    if (_selectedServices.isEmpty) return '';
    final list = _effectiveCartServiceList;
    final firstIndex = _selectedServices.keys.first;
    final minutes = _selectedMinutes[firstIndex] ?? 30;
    final name = firstIndex < list.length
        ? (list[firstIndex]['name']?.toString() ?? 'Service')
        : 'Service';
    return '$minutes min ${name.replaceAll('\n', ' ')}';
  }

  @override
  void initState() {
    super.initState();

    if (widget.initialSelectedServices != null &&
        widget.initialSelectedServices!.isNotEmpty) {
      _selectedServices.addAll(widget.initialSelectedServices!);
    }
    if (widget.initialSelectedMinutes != null &&
        widget.initialSelectedMinutes!.isNotEmpty) {
      _selectedMinutes.addAll(widget.initialSelectedMinutes!);
    }
    if (widget.initialServiceList != null &&
        widget.initialServiceList!.isNotEmpty) {
      _prefilledCartServiceList = widget.initialServiceList!
          .map((e) => Map<String, dynamic>.from(e))
          .toList();
      _hasPrefilledCartSeed = true;
    }

    _topBannerController = PageController();
    _reliableBannerController = PageController();
    _promoBannerController = PageController();
    _faqBannerController = PageController();
    _startTopBannerAutoSlide();
    _startReliableBannerAutoSlide();
    _startPromoBannerAutoSlide();
    _startFaqBannerAutoSlide();
    _loadServices();
    _loadConfirmedAddress();
    _loadFaqs();
  }

  Future<void> _loadFaqs() async {
    try {
      final result = await AuthApi.getHome();
      if (!mounted) return;
      final faqs = result.data?.faqs ?? [];
      if (faqs.isNotEmpty) {
        setState(() {
          _apiFaqs = faqs
              .map((f) => {'question': f.question, 'answer': f.answer})
              .toList();
          _faqsLoaded = true;
        });
      }
    } catch (_) {}
  }

  Future<void> _loadConfirmedAddress() async {
    final prefs = await SharedPreferences.getInstance();
    final saved = prefs.getString('confirmed_address');
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) {
        if ((saved ?? '').trim().isNotEmpty) {
          if (mounted) setState(() => _confirmedAddress = saved!.trim());
          return;
        }
        await _trySetCurrentLocationAddress();
        return;
      }
      final result = await AuthApi.getAddresses(token: token);
      if (result.success == true &&
          result.data != null &&
          result.data!.isNotEmpty) {
        final addresses = result.data!;
        final validSavedAddress = (saved ?? '').trim();
        if (validSavedAddress.isNotEmpty) {
          for (final addr in addresses) {
            final fullAddress = [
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
                .join(', ');
            if (fullAddress == validSavedAddress) {
              if (mounted) {
                setState(() => _confirmedAddress = validSavedAddress);
              }
              return;
            }
          }
        }

        if (validSavedAddress.isNotEmpty) {
          await prefs.remove('confirmed_address');
        }
        if (mounted) setState(() => _confirmedAddress = '');
        await _trySetCurrentLocationAddress();
      } else {
        if (saved != null && saved.trim().isNotEmpty) {
          await prefs.remove('confirmed_address');
        }
        if (mounted) setState(() => _confirmedAddress = '');
        await _trySetCurrentLocationAddress();
      }
    } catch (_) {}
  }

  Future<void> _trySetCurrentLocationAddress() async {
    if (_confirmedAddress.trim().isNotEmpty) return;
    try {
      final serviceEnabled = await Geolocator.isLocationServiceEnabled();
      if (!serviceEnabled) return;

      var permission = await Geolocator.checkPermission();
      if (permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
      }
      if (permission == LocationPermission.denied ||
          permission == LocationPermission.deniedForever) {
        return;
      }

      final position = await Geolocator.getCurrentPosition(
        locationSettings: const LocationSettings(
          accuracy: LocationAccuracy.medium,
          timeLimit: Duration(seconds: 12),
        ),
      );

      final placemarks = await placemarkFromCoordinates(
        position.latitude,
        position.longitude,
      );
      if (placemarks.isEmpty) return;

      final p = placemarks.first;
      final address = [
        p.name,
        p.subLocality,
        p.locality,
        p.administrativeArea,
        p.postalCode,
      ].where((s) => s != null && s.isNotEmpty).join(', ');
      if (address.isEmpty) return;

      final prefs = await SharedPreferences.getInstance();
      await prefs.setString('confirmed_address', address);
      if (mounted) setState(() => _confirmedAddress = address);
    } catch (_) {}
  }

  List<Map<String, dynamic>> _mapServices(List<dynamic> data) {
    return data
        .map(
          (d) => {
            'id': d.id,
            'name': d.name ?? '',
            'price': d.price ?? 0,
            'imageUrl': d.imageUrl,
            'image_url': d.imageUrl,
            'category': d.category ?? '',
            'description': d.description ?? '',
            'rating': d.rating,
            'reviewsCount': d.reviewsCount,
            'duration': d.duration,
            'durationUnit': d.durationUnit ?? '',
          },
        )
        .toList();
  }

  int? _parseServiceId(dynamic raw) {
    if (raw is int) return raw;
    if (raw is double) return raw.toInt();
    if (raw is String) return int.tryParse(raw.trim());
    return null;
  }

  String _normalizeServiceName(dynamic raw) {
    final value = (raw ?? '').toString().toLowerCase();
    return value.replaceAll(RegExp(r'\s+'), ' ').trim();
  }

  int _findServiceIndexBySeedItem(
    Map<String, dynamic> seedItem,
    List<Map<String, dynamic>> currentServices,
  ) {
    final seedId = _parseServiceId(seedItem['id'] ?? seedItem['service_id']);
    if (seedId != null) {
      for (int i = 0; i < currentServices.length; i++) {
        final id = _parseServiceId(
          currentServices[i]['id'] ?? currentServices[i]['service_id'],
        );
        if (id == seedId) return i;
      }
    }

    final seedName = _normalizeServiceName(seedItem['name']);
    if (seedName.isNotEmpty) {
      for (int i = 0; i < currentServices.length; i++) {
        final name = _normalizeServiceName(currentServices[i]['name']);
        if (name == seedName) return i;
      }
    }

    return -1;
  }

  void _realignPrefilledSelectionToCurrentServices() {
    if (!_hasPrefilledCartSeed ||
        _prefilledCartServiceList.isEmpty ||
        _services.isEmpty ||
        _selectedServices.isEmpty) {
      return;
    }

    final remappedSelected = <int, int>{};
    final remappedMinutes = <int, int>{};

    _selectedServices.forEach((oldIndex, qty) {
      if (qty <= 0) return;

      Map<String, dynamic>? seedItem;
      if (oldIndex >= 0 && oldIndex < _prefilledCartServiceList.length) {
        seedItem = _prefilledCartServiceList[oldIndex];
      }

      int newIndex = -1;
      if (seedItem != null) {
        newIndex = _findServiceIndexBySeedItem(seedItem, _services);
      }
      if (newIndex < 0 && oldIndex >= 0 && oldIndex < _services.length) {
        newIndex = oldIndex;
      }
      if (newIndex < 0) return;

      remappedSelected[newIndex] = (remappedSelected[newIndex] ?? 0) + qty;

      final minutes = _selectedMinutes[oldIndex];
      if (minutes != null && !remappedMinutes.containsKey(newIndex)) {
        remappedMinutes[newIndex] = minutes;
      }
    });

    if (remappedSelected.isNotEmpty) {
      _selectedServices
        ..clear()
        ..addAll(remappedSelected);
      _selectedMinutes
        ..clear()
        ..addAll(remappedMinutes);
    }

    _hasPrefilledCartSeed = false;
    _prefilledCartServiceList.clear();
  }

  bool _isProntoImageHost(String host) {
    final normalizedHost = host.toLowerCase();
    return normalizedHost == 'api.prontobe.com' ||
        normalizedHost == 'www.api.prontobe.com' ||
        normalizedHost == '184.168.98.37';
  }

  String? _resolveServiceImageUrl(dynamic rawUrl) {
    if (rawUrl == null) return null;

    var value = rawUrl.toString().trim().replaceAll(r'\/', '/');
    if (value.isEmpty) return null;

    if (value.startsWith('//')) {
      value = 'http:$value';
    } else if (value.startsWith('api.prontobe.com/')) {
      value = 'http://$value';
    }

    final parsed = Uri.tryParse(value);
    if (parsed != null && parsed.hasScheme) {
      // Route prontobe image URLs through the configured API base host.
      if (_isProntoImageHost(parsed.host)) {
        final baseUri = Uri.parse(ApiConstants.baseUrl);
        final normalized = parsed.replace(
          scheme: baseUri.scheme,
          host: baseUri.host,
          port: baseUri.hasPort ? baseUri.port : null,
        );
        return normalized.toString();
      }
      return parsed.toString();
    }

    // Relative storage path from API (e.g. storage/services/xyz.png)
    return ApiConstants.resolveStorageUrl(value);
  }

  List<String> _resolveServiceImageCandidates(dynamic rawUrl) {
    final normalized = rawUrl?.toString().trim().replaceAll(r'\/', '/');
    if (normalized == null || normalized.isEmpty) return const [];

    final candidates = <String>{};

    final direct = _resolveServiceImageUrl(normalized);
    if (direct != null && direct.isNotEmpty) {
      candidates.add(direct);
    }

    var value = normalized;
    if (value.startsWith('//')) {
      value = 'http:$value';
    } else if (value.startsWith('api.prontobe.com/')) {
      value = 'http://$value';
    }

    final parsed = Uri.tryParse(value);
    if (parsed != null && parsed.hasScheme) {
      candidates.add(parsed.toString());

      if (_isProntoImageHost(parsed.host)) {
        final path = parsed.path.startsWith('/')
            ? parsed.path
            : '/${parsed.path}';

        if (!path.startsWith('/public/')) {
          candidates.add(parsed.replace(path: '/public$path').toString());
        }

        final baseUri = Uri.parse(ApiConstants.baseUrl);
        final viaIp = parsed.replace(
          scheme: baseUri.scheme,
          host: baseUri.host,
          port: baseUri.hasPort ? baseUri.port : null,
        );
        candidates.add(viaIp.toString());

        if (!path.startsWith('/public/')) {
          candidates.add(viaIp.replace(path: '/public$path').toString());
        }
      }
    } else {
      final relative = value.startsWith('/') ? value.substring(1) : value;
      candidates.add('http://api.prontobe.com/$relative');
      candidates.add('https://api.prontobe.com/$relative');
      candidates.add(ApiConstants.resolveStorageUrl(relative));

      if (!relative.startsWith('public/')) {
        candidates.add('http://api.prontobe.com/public/$relative');
        candidates.add('https://api.prontobe.com/public/$relative');
        candidates.add(ApiConstants.resolveStorageUrl('public/$relative'));
      }
    }

    return candidates.where((u) {
      final uri = Uri.tryParse(u);
      return uri != null && uri.hasScheme && uri.host.isNotEmpty;
    }).toList();
  }

  Map<String, String>? _imageHeadersForUrl(String url) {
    final imageUri = Uri.tryParse(url);
    if (imageUri == null) return null;

    // Backend is routed by virtual host; keep Host consistent for API image URLs.
    if (_isProntoImageHost(imageUri.host)) {
      final headers = <String, String>{
        'Host': 'api.prontobe.com',
        'Accept': 'image/*',
      };
      final token = _imageAuthToken;
      if (token != null && token.isNotEmpty) {
        headers['Authorization'] = 'Bearer $token';
      }
      return headers;
    }
    return null;
  }

  Future<Uint8List?> _fetchServiceImageBytes(dynamic rawUrl) async {
    final candidates = _resolveServiceImageCandidates(rawUrl);
    if (candidates.isEmpty) return null;

    for (final url in candidates) {
      try {
        final headers = _imageHeadersForUrl(url);
        final response = await http
            .get(Uri.parse(url), headers: headers)
            .timeout(const Duration(seconds: 15));

        if (response.statusCode >= 200 && response.statusCode < 300) {
          final contentType = (response.headers['content-type'] ?? '')
              .toLowerCase();
          if (response.bodyBytes.isNotEmpty &&
              (contentType.contains('image/') || contentType.isEmpty)) {
            return response.bodyBytes;
          }
        }

        debugPrint('[Home] Image fetch failed ($url): ${response.statusCode}');
      } catch (e) {
        debugPrint('[Home] Image fetch error ($url): $e');
      }
    }

    return null;
  }

  Future<Uint8List?> _loadServiceImageBytes(dynamic rawUrl) {
    final key = rawUrl?.toString().trim().replaceAll(r'\/', '/') ?? '';
    if (key.isEmpty) return Future.value(null);

    final cached = _serviceImageBytesCache[key];
    if (cached != null) return Future.value(cached);

    return _serviceImageFutureCache.putIfAbsent(key, () async {
      final bytes = await _fetchServiceImageBytes(rawUrl);
      if (bytes != null && bytes.isNotEmpty) {
        _serviceImageBytesCache[key] = bytes;
      }
      return bytes;
    });
  }

  Future<void> _loadServices() async {
    setState(() {
      _isLoadingServices = true;
      _currentPage = 1;
      _serviceImageBytesCache.clear();
      _serviceImageFutureCache.clear();
    });
    try {
      final token = await AuthStorage.getToken();
      _imageAuthToken = token;
      if (token == null || token.isEmpty) {
        if (mounted) setState(() => _services = List.from(serviceList));
        return;
      }
      final result = await AuthApi.getServices(
        token: token,
        page: 1,
        limit: 10,
      );
      if (mounted) {
        setState(() {
          _services = _mapServices(result.data ?? []);
          _realignPrefilledSelectionToCurrentServices();
          _currentPage = result.pagination?.currentPage ?? 1;
          _totalPages = result.pagination?.lastPage ?? 1;
        });
      }
    } catch (e) {
      debugPrint('[Home] Failed to load services: $e');
      if (mounted) setState(() => _services = List.from(serviceList));
    } finally {
      if (mounted) setState(() => _isLoadingServices = false);
    }
  }

  Future<void> _loadMoreServices() async {
    if (_isLoadingMore || _currentPage >= _totalPages) return;
    setState(() => _isLoadingMore = true);
    try {
      final token = await AuthStorage.getToken();
      _imageAuthToken = token;
      if (token == null || token.isEmpty) return;
      final nextPage = _currentPage + 1;
      final result = await AuthApi.getServices(
        token: token,
        page: nextPage,
        limit: 10,
      );
      if (mounted) {
        setState(() {
          _services.addAll(_mapServices(result.data ?? []));
          _currentPage = result.pagination?.currentPage ?? nextPage;
          _totalPages = result.pagination?.lastPage ?? _totalPages;
        });
      }
    } catch (e) {
      debugPrint('[Home] Failed to load more services: $e');
    } finally {
      if (mounted) setState(() => _isLoadingMore = false);
    }
  }

  void _startReliableBannerAutoSlide() {
    _reliableBannerTimer = Timer.periodic(const Duration(seconds: 3), (timer) {
      if (!_reliableBannerController.hasClients ||
          _reliableBannerImages.length < 2) {
        return;
      }

      final currentPage =
          _reliableBannerController.page?.round() ??
          _currentReliableBannerIndex;
      final nextIndex = (currentPage + 1) % _reliableBannerImages.length;

      _reliableBannerController.animateToPage(
        nextIndex,
        duration: const Duration(milliseconds: 400),
        curve: Curves.easeInOut,
      );
    });
  }

  void _startTopBannerAutoSlide() {
    _topBannerTimer = Timer.periodic(const Duration(seconds: 3), (timer) {
      if (!_topBannerController.hasClients || _topBannerImages.length < 2) {
        return;
      }

      final currentPage =
          _topBannerController.page?.round() ?? _currentTopBannerIndex;
      final nextIndex = (currentPage + 1) % _topBannerImages.length;

      _topBannerController.animateToPage(
        nextIndex,
        duration: const Duration(milliseconds: 400),
        curve: Curves.easeInOut,
      );
    });
  }

  void _startPromoBannerAutoSlide() {
    _promoBannerTimer = Timer.periodic(const Duration(seconds: 3), (timer) {
      if (!_promoBannerController.hasClients || _promoBannerImages.length < 2) {
        return;
      }

      final currentPage =
          _promoBannerController.page?.round() ?? _currentPromoBannerIndex;
      final nextIndex = (currentPage + 1) % _promoBannerImages.length;

      _promoBannerController.animateToPage(
        nextIndex,
        duration: const Duration(milliseconds: 400),
        curve: Curves.easeInOut,
      );
    });
  }

  void _startFaqBannerAutoSlide() {
    _faqBannerTimer = Timer.periodic(const Duration(seconds: 3), (timer) {
      if (!_faqBannerController.hasClients || _faqBannerImages.length < 2) {
        return;
      }

      final currentPage =
          _faqBannerController.page?.round() ?? _currentFaqBannerIndex;
      final nextIndex = (currentPage + 1) % _faqBannerImages.length;

      _faqBannerController.animateToPage(
        nextIndex,
        duration: const Duration(milliseconds: 400),
        curve: Curves.easeInOut,
      );
    });
  }

  @override
  void dispose() {
    _topBannerTimer.cancel();
    _topBannerController.dispose();
    _reliableBannerTimer.cancel();
    _reliableBannerController.dispose();
    _promoBannerTimer.cancel();
    _promoBannerController.dispose();
    _faqBannerTimer.cancel();
    _faqBannerController.dispose();
    super.dispose();
  }

  // --- BOTTOM SHEET (Review Services) ---
  void _showCartDetails() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (context) {
        return StatefulBuilder(
          builder: (BuildContext context, StateSetter setModalState) {
            // Helper to update both Modal state and Parent state
            void updateQty(int index, bool increment) {
              setState(() {
                if (increment) {
                  _incrementService(index);
                } else {
                  _decrementService(index);
                }
              });
              setModalState(() {}); // Refresh modal
              if (_selectedServices.isEmpty) Navigator.pop(context);
            }

            return Container(
              height: MediaQuery.of(context).size.height * 0.6,
              decoration: const BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.only(
                  topLeft: Radius.circular(25),
                  topRight: Radius.circular(25),
                ),
              ),
              child: Column(
                children: [
                  // Header
                  Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 20,
                      vertical: 15,
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          "Review Services",
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 16,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        IconButton(
                          icon: Container(
                            padding: const EdgeInsets.all(4),
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: Colors.grey[200],
                            ),
                            child: const Icon(
                              Icons.close,
                              size: 18,
                              color: Colors.purple,
                            ),
                          ),
                          onPressed: () => Navigator.pop(context),
                        ),
                      ],
                    ),
                  ),
                  const Divider(height: 1),

                  // List
                  Expanded(
                    child: ListView.builder(
                      padding: const EdgeInsets.all(20),
                      itemCount: _selectedServices.length,
                      itemBuilder: (ctx, i) {
                        int key = _selectedServices.keys.elementAt(i);
                        int qty = _selectedServices[key]!;
                        final fallbackList = _services.isNotEmpty
                            ? _services
                            : serviceList;
                        final item =
                            (_hasPrefilledCartSeed &&
                                _prefilledCartServiceList.length > key)
                            ? _prefilledCartServiceList[key]
                            : (fallbackList.length > key
                                  ? fallbackList[key]
                                  : <String, dynamic>{
                                      'name': 'Service',
                                      'price': 0,
                                    });
                        final basePrice = _asIntPrice(item['price']);
                        final selectedMinutes = _selectedMinutes[key] ?? 30;
                        final adjustedUnitPrice = _minuteAdjustedUnitPrice(
                          basePrice: basePrice,
                          minutes: selectedMinutes,
                        );
                        final linePrice = adjustedUnitPrice * qty;
                        return Padding(
                          padding: const EdgeInsets.only(bottom: 25),
                          child: InkWell(
                            borderRadius: BorderRadius.circular(12),
                            onTap: () {
                              final dynamic rawId = item['id'];
                              final int serviceId = rawId is int
                                  ? rawId
                                  : int.tryParse(rawId?.toString() ?? '') ?? 0;

                              Navigator.pop(context);
                              Navigator.push(
                                this.context,
                                MaterialPageRoute(
                                  builder: (_) => ServiceDetailScreen(
                                    selectedServices: _selectedServices,
                                    selectedMinutes: _selectedMinutes,
                                    serviceList: _effectiveCartServiceList,
                                    serviceId: serviceId,
                                    serviceIndex: key,
                                    initialQty: _selectedServices[key] ?? 0,
                                    onAdd: () => _incrementService(key),
                                    onRemove: () => _decrementService(key),
                                  ),
                                ),
                              );
                            },
                            child: Row(
                              children: [
                                // Icon
                                Container(
                                  height: 40,
                                  width: 40,
                                  padding: const EdgeInsets.all(8),
                                  decoration: BoxDecoration(
                                    color: const Color(0xFFFAF9F6),
                                    borderRadius: BorderRadius.circular(8),
                                    border: Border.all(
                                      color: Colors.grey.shade200,
                                    ),
                                  ),
                                  child: Image.network(
                                    "https://cdn-icons-png.flaticon.com/512/3014/3014275.png", // Generic clean icon
                                    color: Colors.brown[300],
                                  ),
                                ),
                                const SizedBox(width: 15),
                                // Name & Price
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        item['name'].replaceAll('\n', ' '),
                                        style: TextStyle(
                                          fontFamily: 'CenturyGothic',
                                          fontWeight: FontWeight.w600,
                                          fontSize: 14,
                                        ),
                                      ),
                                      Text(
                                        "₹$linePrice",
                                        style: TextStyle(
                                          fontFamily: 'CenturyGothic',
                                          fontWeight: FontWeight.w700,
                                          fontSize: 14,
                                        ),
                                      ),
                                    ],
                                  ),
                                ),
                                // Duration minutes counter (if available)
                                if ((item['duration'] ?? 0) > 0) ...[
                                  const SizedBox(width: 8),
                                  StatefulBuilder(
                                    builder: (ctx, setCounterState) {
                                      final minutes =
                                          _selectedMinutes[key] ?? 30;
                                      final canDec = minutes > 30;
                                      final canInc = minutes < 90;
                                      final unit =
                                          (item['durationUnit'] as String?)
                                                  ?.isNotEmpty ==
                                              true
                                          ? item['durationUnit'] as String
                                          : 'Minutes';
                                      return Column(
                                        mainAxisSize: MainAxisSize.min,
                                        children: [
                                          Container(
                                            height: 36,
                                            decoration: BoxDecoration(
                                              color: primaryLight,
                                              borderRadius:
                                                  BorderRadius.circular(20),
                                              border: Border.all(
                                                color: primaryColor.withOpacity(
                                                  0.35,
                                                ),
                                                width: 1.2,
                                              ),
                                            ),
                                            child: Row(
                                              mainAxisSize: MainAxisSize.min,
                                              children: [
                                                GestureDetector(
                                                  onTap: canDec
                                                      ? () {
                                                          setState(
                                                            () =>
                                                                _selectedMinutes[key] =
                                                                    minutes -
                                                                    30,
                                                          );
                                                          setModalState(() {});
                                                          setCounterState(
                                                            () {},
                                                          );
                                                        }
                                                      : null,
                                                  child: Container(
                                                    width: 32,
                                                    height: 36,
                                                    alignment: Alignment.center,
                                                    child: Icon(
                                                      Icons.remove,
                                                      size: 16,
                                                      color: canDec
                                                          ? primaryColor
                                                          : primaryColor
                                                                .withOpacity(
                                                                  0.25,
                                                                ),
                                                    ),
                                                  ),
                                                ),
                                                Container(
                                                  constraints:
                                                      const BoxConstraints(
                                                        minWidth: 28,
                                                      ),
                                                  alignment: Alignment.center,
                                                  child: Text(
                                                    '$minutes',
                                                    style: TextStyle(
                                                      fontFamily:
                                                          'CenturyGothic',
                                                      fontSize: 14,
                                                      fontWeight:
                                                          FontWeight.w700,
                                                      color: primaryColor,
                                                    ),
                                                  ),
                                                ),
                                                GestureDetector(
                                                  onTap: canInc
                                                      ? () {
                                                          setState(
                                                            () =>
                                                                _selectedMinutes[key] =
                                                                    minutes +
                                                                    30,
                                                          );
                                                          setModalState(() {});
                                                          setCounterState(
                                                            () {},
                                                          );
                                                        }
                                                      : null,
                                                  child: Container(
                                                    width: 32,
                                                    height: 36,
                                                    alignment: Alignment.center,
                                                    child: Icon(
                                                      Icons.add,
                                                      size: 16,
                                                      color: canInc
                                                          ? primaryColor
                                                          : primaryColor
                                                                .withOpacity(
                                                                  0.25,
                                                                ),
                                                    ),
                                                  ),
                                                ),
                                              ],
                                            ),
                                          ),
                                          const SizedBox(height: 3),
                                          Text(
                                            unit,
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 10,
                                              color: Colors.grey,
                                            ),
                                          ),
                                        ],
                                      );
                                    },
                                  ),
                                  const SizedBox(width: 8),
                                ],
                                // Purple Pill Counter
                                // Container(
                                //   height: 32,
                                //   decoration: BoxDecoration(
                                //     color: primaryColor,
                                //     borderRadius: BorderRadius.circular(20),
                                //   ),
                                //   child: Row(
                                //     mainAxisSize: MainAxisSize.min,
                                //     children: [
                                //       IconButton(
                                //         visualDensity: VisualDensity.compact,
                                //         padding: EdgeInsets.zero,
                                //         icon: const Icon(
                                //           Icons.remove,
                                //           color: Colors.white,
                                //           size: 16,
                                //         ),
                                //         onPressed: () => updateQty(key, false),
                                //       ),
                                //       Text(
                                //         "$qty",
                                //         style: TextStyle(fontFamily: 'CenturyGothic',
                                //           color: Colors.white,
                                //           fontWeight: FontWeight.bold,
                                //         ),
                                //       ),
                                //       IconButton(
                                //         visualDensity: VisualDensity.compact,
                                //         padding: EdgeInsets.zero,
                                //         icon: const Icon(
                                //           Icons.add,
                                //           color: Colors.white,
                                //           size: 16,
                                //         ),
                                //         onPressed: () => updateQty(key, true),
                                //       ),
                                //     ],
                                //   ),
                                // ),
                              ],
                            ),
                          ),
                        );
                      },
                    ),
                  ),

                  // ── Go to Cart CTA ──────────────────────────────────────
                  Container(
                    padding: const EdgeInsets.fromLTRB(20, 12, 20, 20),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withOpacity(0.06),
                          blurRadius: 10,
                          offset: const Offset(0, -4),
                        ),
                      ],
                    ),
                    child: SizedBox(
                      width: double.infinity,
                      height: 40,
                      child: ElevatedButton(
                        onPressed: () async {
                          Navigator.pop(context); // close bottom sheet
                          final result =
                              await Navigator.push<Map<int, int>>(
                            context,
                            MaterialPageRoute(
                              builder: (_) => CartScreen(
                                selectedServices: Map<int, int>.from(
                                  _selectedServices,
                                ),
                                serviceList:
                                    _hasPrefilledCartSeed &&
                                        _prefilledCartServiceList.isNotEmpty
                                    ? _prefilledCartServiceList
                                    : (_services.isNotEmpty
                                          ? _services
                                          : serviceList),
                                selectedMinutes: Map<int, int>.from(
                                  _selectedMinutes,
                                ),
                              ),
                            ),
                          );
                          // Sync selection back — cart may have removed items
                          if (mounted && result != null) {
                            setState(() {
                              _selectedServices
                                ..clear()
                                ..addAll(result);
                              // Remove minutes for services no longer selected
                              _selectedMinutes.removeWhere(
                                (k, _) => !_selectedServices.containsKey(k),
                              );
                            });
                          }
                        },
                        style: ElevatedButton.styleFrom(
                          backgroundColor: primaryColor,
                          elevation: 0,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(14),
                          ),
                        ),
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            const Icon(
                              Icons.shopping_cart_outlined,
                              color: Colors.white,
                              size: 20,
                            ),
                            const SizedBox(width: 10),
                            Text(
                              'Go to Cart',
                              style: TextStyle(
                                fontFamily: 'CenturyGothic',
                                color: Colors.white,
                                fontSize: 16,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                  // ─────────────────────────────────────────────────────────
                ],
              ),
            );
          },
        );
      },
    );
  }

  void _openSelectedServiceDetailFromLavenderBar() {
    if (_selectedServices.isEmpty) return;

    final int serviceIndex = _selectedServices.keys.first;
    final list = _effectiveCartServiceList;
    if (serviceIndex < 0 || serviceIndex >= list.length) return;

    final item = list[serviceIndex];
    final dynamic rawId = item['id'];
    final int serviceId = rawId is int
        ? rawId
        : int.tryParse(rawId?.toString() ?? '') ?? 0;

    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => ServiceDetailScreen(
          selectedServices: _selectedServices,
          selectedMinutes: _selectedMinutes,
          serviceList: list,
          serviceId: serviceId,
          serviceIndex: serviceIndex,
          initialQty: _selectedServices[serviceIndex] ?? 0,
          onAdd: () => _incrementService(serviceIndex),
          onRemove: () => _decrementService(serviceIndex),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final size = MediaQuery.of(context).size;

    return Scaffold(
      key: _scaffoldKey,
      backgroundColor: Colors.white,

      // =========================================
      // Bottom Navigation Bar (Standard)
      // =========================================
      bottomNavigationBar: AppBottomInset(
        child: BottomNavigationBar(
          currentIndex: _currentTab,
          onTap: (index) {
            if (index == 1) {
              // Navigate to Bookings Screen
              Navigator.push(
                context,
                MaterialPageRoute(builder: (context) => const BookingsScreen()),
              );
            } else {
              setState(() => _currentTab = index);
            }
          },
          selectedItemColor: primaryColor,
          unselectedItemColor: Colors.grey,
          selectedLabelStyle: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w600,
            fontSize: 12,
          ),
          unselectedLabelStyle: TextStyle(
            fontFamily: 'CenturyGothic',
            fontWeight: FontWeight.w500,
            fontSize: 12,
          ),
          type: BottomNavigationBarType.fixed,
          items: const [
            BottomNavigationBarItem(icon: Icon(Icons.home_filled), label: "Home"),
            BottomNavigationBarItem(
              icon: Icon(Icons.calendar_month_outlined),
              label: "Bookings",
            ),
          ],
        ),
      ),

      body: Stack(
        children: [
          // Scrollable Content with Purple Background
          Column(
            children: [
              // Scrollable Content
              Expanded(
                child: SingleChildScrollView(
                  // Padding at bottom to avoid hiding content behind the cart bar
                  padding: EdgeInsets.only(
                    bottom: (_selectedServices.isNotEmpty ? 120 : 20) +
                        MediaQuery.of(context).padding.bottom,
                  ),
                  child: Column(
                    children: [
                      _buildTopHeroBanner(),
      
                      // Main content section
                      Container(
                        width: double.infinity,
                        decoration: BoxDecoration(
                          color: Colors.white,
                          borderRadius: const BorderRadius.only(
                            topLeft: Radius.circular(34),
                            topRight: Radius.circular(34),
                          ),
                          boxShadow: [
                            BoxShadow(
                              color: Colors.black.withOpacity(0.1),
                              blurRadius: 15,
                              offset: const Offset(0, -5),
                            ),
                          ],
                        ),
                        padding: const EdgeInsets.fromLTRB(20, 25, 20, 0),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            _buildSectionHeader(
                              title: "Book for Later",
                              subtitle: "Select your slot & stay worry - free",
                            ),
                            const SizedBox(height: 16),
                          Row(
                            children: [
                              Expanded(
                                child: GestureDetector(
                                  behavior: HitTestBehavior.opaque,
                                  onTap: () {
                                    Navigator.push(
                                      context,
                                      MaterialPageRoute(
                                        builder: (_) =>
                                            const ScheduledBookingsScreen(),
                                      ),
                                    );
                                  },
                                  child: _buildActionCard(
                                    title: "Schedule\nBooking",
                                    imagePath: "assets/images/call.png",
                                  ),
                                ),
                              ),
                              const SizedBox(width: 15),
                              Expanded(
                                child: GestureDetector(
                                  behavior: HitTestBehavior.opaque,
                                  onTap: () {
                                    Navigator.push(
                                      context,
                                      MaterialPageRoute(
                                        builder: (_) =>
                                            const RecurringBookingsScreen(),
                                      ),
                                    );
                                  },
                                  child: _buildActionCard(
                                    title: "Recurring\nBooking",
                                    imagePath: "assets/images/recuriing.png",
                                  ),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 20),
                          ClipRRect(
                            borderRadius: BorderRadius.circular(18),
                            child: AspectRatio(
                              aspectRatio: 16 / 9,
                              child: PageView.builder(
                                controller: _promoBannerController,
                                onPageChanged: (index) {
                                  setState(
                                    () => _currentPromoBannerIndex = index,
                                  );
                                },
                                itemCount: _promoBannerImages.length,
                                itemBuilder: (context, index) {
                                  return Image.asset(
                                    _promoBannerImages[index],
                                    fit: BoxFit.contain,
                                    alignment: Alignment.center,
                                  );
                                },
                              ),
                            ),
                          ),
                          const SizedBox(height: 6),
                          Row(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: List.generate(
                              _promoBannerImages.length,
                              (index) => AnimatedContainer(
                                duration: const Duration(milliseconds: 250),
                                margin: const EdgeInsets.symmetric(
                                  horizontal: 3,
                                ),
                                width: _currentPromoBannerIndex == index
                                    ? 18
                                    : 6,
                                height: 6,
                                decoration: BoxDecoration(
                                  color: _currentPromoBannerIndex == index
                                      ? primaryColor
                                      : const Color(0xFFD1C4E9),
                                  borderRadius: BorderRadius.circular(10),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 18),
                          _buildSectionHeader(
                            title: "All house help services",
                            subtitle: "At your door steps",
                          ),
                          const SizedBox(height: 16),
                          // Grid
                          if (_isLoadingServices)
                            const Padding(
                              padding: EdgeInsets.symmetric(vertical: 32),
                              child: Center(
                                child: CircularProgressIndicator(),
                              ),
                            )
                          else
                            GridView.builder(
                              shrinkWrap: true,
                              physics: const NeverScrollableScrollPhysics(),
                              gridDelegate:
                                  const SliverGridDelegateWithFixedCrossAxisCount(
                                    crossAxisCount: 3,
                                    childAspectRatio: 0.75,
                                    crossAxisSpacing: 12,
                                    mainAxisSpacing: 20,
                                  ),
                              itemCount: _services.length,
                              itemBuilder: (context, index) =>
                                  _buildServiceItem(index),
                            ),
                          // Load More button
                          if (_currentPage < _totalPages)
                            Padding(
                              padding: const EdgeInsets.only(top: 16),
                              child: _isLoadingMore
                                  ? const Center(
                                      child: Padding(
                                        padding: EdgeInsets.symmetric(
                                          vertical: 8,
                                        ),
                                        child: CircularProgressIndicator(
                                          strokeWidth: 2,
                                        ),
                                      ),
                                    )
                                  : OutlinedButton(
                                      onPressed: _loadMoreServices,
                                      style: OutlinedButton.styleFrom(
                                        foregroundColor: const Color(
                                          0xFF6E40C9,
                                        ),
                                        side: const BorderSide(
                                          color: Color(0xFF6E40C9),
                                          width: 1.5,
                                        ),
                                        shape: RoundedRectangleBorder(
                                          borderRadius: BorderRadius.circular(
                                            25,
                                          ),
                                        ),
                                        padding: const EdgeInsets.symmetric(
                                          horizontal: 32,
                                          vertical: 12,
                                        ),
                                      ),
                                      child: Text(
                                        'Load More',
                                        style: TextStyle(
                                          fontFamily: 'CenturyGothic',
                                          fontSize: 14,
                                          fontWeight: FontWeight.w600,
                                        ),
                                      ),
                                    ),
                            ),
                          const SizedBox(height: 30),
                          _buildReliableSection(),
                          const SizedBox(height: 25),
                          ClipRRect(
                            borderRadius: BorderRadius.circular(18),
                            child: AspectRatio(
                              aspectRatio: 16 / 9,
                              child: PageView.builder(
                                controller: _faqBannerController,
                                onPageChanged: (index) {
                                  setState(
                                    () => _currentFaqBannerIndex = index,
                                  );
                                },
                                itemCount: _faqBannerImages.length,
                                itemBuilder: (context, index) {
                                  return Image.asset(
                                    _faqBannerImages[index],
                                    fit: BoxFit.contain,
                                    alignment: Alignment.center,
                                  );
                                },
                              ),
                            ),
                          ),
                          const SizedBox(height: 4),
                          Row(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: List.generate(
                              _faqBannerImages.length,
                              (index) => AnimatedContainer(
                                duration: const Duration(milliseconds: 250),
                                margin: const EdgeInsets.symmetric(
                                  horizontal: 3,
                                ),
                                width: _currentFaqBannerIndex == index
                                    ? 18
                                    : 6,
                                height: 6,
                                decoration: BoxDecoration(
                                  color: _currentFaqBannerIndex == index
                                      ? primaryColor
                                      : const Color(0xFFD1C4E9),
                                  borderRadius: BorderRadius.circular(10),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 25),
                          _buildFAQSection(),
                          const SizedBox(height: 32),
                          Center(
                            child: Column(
                              children: [
                                const Text(
                                  'Clean Homes.',
                                  textAlign: TextAlign.center,
                                  style: TextStyle(
                                    fontFamily: 'centureGothic_bold',
                                    fontSize: 28,
                                    fontWeight: FontWeight.w800,
                                    color: Color(0xFFE91E63),
                                    height: 1.1,
                                  ),
                                ),
                                const SizedBox(height: 10),
                                const Text(
                                  'Easy Lives.',
                                  textAlign: TextAlign.center,
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 28,
                                    fontWeight: FontWeight.w800,
                                    color: Color(0xFFE91E63),
                                    height: 1.1,
                                  ),
                                ),
                                const SizedBox(height: 30),
                                const Text(
                                  'Book my maid',
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 24,
                                    fontWeight: FontWeight.w800,
                                    color: Color(0xFF4B2E83),
                                  ),
                                ),
                                const SizedBox(height: 40),
                                Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 16,
                                    vertical: 10,
                                  ),
                                  decoration: BoxDecoration(
                                    color: const Color(0xFFF2F2F2),
                                    borderRadius: BorderRadius.circular(16),
                                  ),
                                  child: Row(
                                    mainAxisSize: MainAxisSize.min,
                                    children: [
                                      Column(
                                        children: const [
                                          Icon(
                                            Icons.verified_user,
                                            size: 18,
                                            color: Color(0xFF12B981),
                                          ),
                                          SizedBox(height: 4),
                                          Text(
                                            'Verified',
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 11,
                                              fontWeight: FontWeight.w600,
                                              color: Color(0xFF4B5563),
                                            ),
                                          ),
                                        ],
                                      ),
                                      const SizedBox(width: 14),
                                      Container(
                                        width: 1,
                                        height: 24,
                                        color: const Color(0xFFDDDDDD),
                                      ),
                                      const SizedBox(width: 14),
                                      Column(
                                        children: const [
                                          Icon(
                                            Icons.back_hand,
                                            size: 18,
                                            color: Color(0xFF12B981),
                                          ),
                                          SizedBox(height: 4),
                                          Text(
                                            'Trained',
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 11,
                                              fontWeight: FontWeight.w600,
                                              color: Color(0xFF4B5563),
                                            ),
                                          ),
                                        ],
                                      ),
                                      const SizedBox(width: 14),
                                      Container(
                                        width: 1,
                                        height: 24,
                                        color: const Color(0xFFDDDDDD),
                                      ),
                                      const SizedBox(width: 14),
                                      Column(
                                        children: const [
                                          Icon(
                                            Icons.timer,
                                            size: 18,
                                            color: Color(0xFF12B981),
                                          ),
                                          SizedBox(height: 4),
                                          Text(
                                            'Reliable',
                                            style: TextStyle(
                                              fontFamily: 'CenturyGothic',
                                              fontSize: 11,
                                              fontWeight: FontWeight.w600,
                                              color: Color(0xFF4B5563),
                                            ),
                                          ),
                                        ],
                                      ),
                                    ],
                                  ),
                                ),
                                const SizedBox(height: 10),
                                Text(
                                  'Trusted by 450k+ families',
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 12,
                                    fontWeight: FontWeight.w500,
                                    color: Colors.grey[600],
                                  ),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(height: 40),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      
        // =========================================
        // Layer 3: Floating "Go to Cart" Bar
        // =========================================
        if (_selectedServices.isNotEmpty)
          Positioned(
            bottom: 0,
            left: 0,
            right: 0,
            child: GestureDetector(
              onTap: _openSelectedServiceDetailFromLavenderBar,
              child: Container(
                height: 92,
                padding: const EdgeInsets.fromLTRB(18, 12, 14, 12),
                decoration: BoxDecoration(
                  color: const Color(0xFFE9E3F6),
                  borderRadius: BorderRadius.circular(26),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withOpacity(0.05),
                      blurRadius: 12,
                      offset: const Offset(0, 2),
                    ),
                  ],
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    // LEFT: Total price + summary
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Row(
                            children: [
                              Text(
                                '₹ $_cartTotalPrice',
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 24,
                                  fontWeight: FontWeight.w700,
                                  color: Colors.black,
                                ),
                              ),
                              const SizedBox(width: 6),
                              GestureDetector(
                                onTap: _showCartDetails,
                                child: Icon(
                                  Icons.keyboard_arrow_down_rounded,
                                  color: primaryColor,
                                  size: 32,
                                ),
                              ),
                            ],
                          ),
                          Text(
                            _cartSummaryText,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 15,
                              color: primaryColor,
                              fontWeight: FontWeight.w500,
                            ),
                          ),
                        ],
                      ),
                    ),
      
                    // RIGHT: "Go to cart" Button
                    const SizedBox(width: 10),
                    SizedBox(
                      height: 45,
                      child: ElevatedButton(
                        onPressed: _openSelectedServiceDetailFromLavenderBar,
                        style: ElevatedButton.styleFrom(
                          backgroundColor: primaryColor,
                          padding: const EdgeInsets.symmetric(
                            horizontal: 24,
                            vertical: 0,
                          ),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(28),
                          ),
                          elevation: 0,
                        ),
                        child: Text(
                          "Go to cart",
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 16,
                            fontWeight: FontWeight.w500,
                            color: Colors.white,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
      ],
            )
    );
  }

  // =========================================
  // HELPER WIDGETS (Same as before, minimal changes)
  // =========================================

  Widget _buildTopHeroBanner() {
    final width = MediaQuery.of(context).size.width;
    final topInset = MediaQuery.of(context).padding.top;
    final heroHeight = (width * 0.82).clamp(300.0, 430.0) + topInset;

    return ClipRRect(
      borderRadius: const BorderRadius.only(
        bottomLeft: Radius.circular(20),
        bottomRight: Radius.circular(20),
      ),
      child: SizedBox(
        width: double.infinity,
        height: heroHeight,
        child: Stack(
          fit: StackFit.expand,
          children: [
            PageView.builder(
              controller: _topBannerController,
              onPageChanged: (index) {
                setState(() => _currentTopBannerIndex = index);
              },
              itemCount: _topBannerImages.length,
              itemBuilder: (context, index) {
                return Image.asset(
                  _topBannerImages[index],
                  fit: BoxFit.cover,
                  alignment: Alignment.topLeft,
                  errorBuilder: (context, error, stackTrace) {
                    return Container(color: Colors.grey[300]);
                  },
                );
              },
            ),
            Container(
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [
                    Colors.black.withOpacity(0.22),
                    Colors.transparent,
                    Colors.black.withOpacity(0.08),
                  ],
                ),
              ),
            ),
            Align(
              alignment: Alignment.bottomCenter,
              child: Padding(
                padding: const EdgeInsets.only(bottom: 14),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: List.generate(_topBannerImages.length, (index) {
                    return AnimatedContainer(
                      duration: const Duration(milliseconds: 250),
                      margin: const EdgeInsets.symmetric(horizontal: 3),
                      width: _currentTopBannerIndex == index ? 20 : 6,
                      height: 6,
                      decoration: BoxDecoration(
                        color: _currentTopBannerIndex == index
                            ? Colors.white
                            : Colors.white70,
                        borderRadius: BorderRadius.circular(10),
                      ),
                    );
                  }),
                ),
              ),
            ),
            SafeArea(
              bottom: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 12, 20, 0),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Expanded(
                      child: GestureDetector(
                        onTap: _handleAddressClick,
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              children: const [
                                Text(
                                  "Home",
                                  style: TextStyle(
                                    fontFamily: 'CenturyGothic',
                                    fontSize: 16,
                                    color: Colors.white,
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                                SizedBox(width: 4),
                                Icon(
                                  Icons.keyboard_arrow_down_rounded,
                                  color: Colors.white,
                                ),
                              ],
                            ),
                            if (_confirmedAddress.trim().isNotEmpty)
                              Text(
                                _confirmedAddress,
                                maxLines: 2,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  color: Colors.white,
                                  fontSize: 13,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                          ],
                        ),
                      ),
                    ),
                    Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        _buildHeaderIconButton(
                          icon: Icons.notifications_none_rounded,
                          backgroundColor: Colors.white,
                          iconColor: primaryColor,
                          onTap: () => Navigator.push(
                            context,
                            MaterialPageRoute(
                              builder: (c) => const NotificationsScreen(),
                            ),
                          ),
                        ),
                        const SizedBox(width: 10),
                        GestureDetector(
                          onTap: () => Navigator.push(
                            context,
                            MaterialPageRoute(
                              builder: (c) => const ProfileScreen(),
                            ),
                          ),
                          child: CircleAvatar(
                            backgroundColor: Colors.white,
                            radius: 18,
                            child: Icon(
                              Icons.person,
                              color: primaryColor,
                              size: 22,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildTopBar() {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Expanded(
            child: GestureDetector(
              onTap: _handleAddressClick,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Text(
                        "Home",
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          fontSize: 16,
                          color: Colors.grey[600],
                        ),
                      ),
                      const SizedBox(width: 4),
                      Icon(
                        Icons.keyboard_arrow_down_rounded,
                        color: primaryColor,
                      ),
                    ],
                  ),
                  if (_confirmedAddress.trim().isNotEmpty)
                    Text(
                      _confirmedAddress,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        color: Colors.grey[600],
                        fontSize: 13,
                      ),
                    ),
                ],
              ),
            ),
          ),
          Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              _buildHeaderIconButton(
                icon: Icons.notifications_none_rounded,
                backgroundColor: primaryColor,
                iconColor: Colors.white,
                onTap: () => Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (c) => const NotificationsScreen(),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              GestureDetector(
                onTap: () => Navigator.push(
                  context,
                  MaterialPageRoute(builder: (c) => const ProfileScreen()),
                ),
                child: CircleAvatar(
                  backgroundColor: primaryColor,
                  radius: 18,
                  child: const Icon(Icons.person, color: Colors.white, size: 22),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildHeaderIconButton({
    required IconData icon,
    required Color backgroundColor,
    required Color iconColor,
    required VoidCallback onTap,
  }) {
    return GestureDetector(
      onTap: onTap,
      child: CircleAvatar(
        backgroundColor: backgroundColor,
        radius: 18,
        child: Icon(icon, color: iconColor, size: 20),
      ),
    );
  }

  Widget _buildActionCard({required String title, required String imagePath}) {
    return Container(
      height: 140,
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: [const Color(0xFF8B5CF6), primaryColor],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(30),
        boxShadow: [
          BoxShadow(
            color: primaryColor.withOpacity(0.3),
            blurRadius: 12,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: Stack(
        children: [
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisAlignment: MainAxisAlignment.start,
            children: [
              Text(
                title,
                style: TextStyle(
                  fontFamily: 'CenturyGothic',
                  color: Colors.white,
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  height: 1.2,
                ),
              ),
            ],
          ),
          Positioned(
            right: -5,
            bottom: -5,
            child: Image.asset(
              imagePath,
              width: 70,
              height: 70,
              fit: BoxFit.contain,
              errorBuilder: (context, error, stackTrace) {
                return const SizedBox.shrink();
              },
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildSectionHeader({
    required String title,
    required String subtitle,
  }) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          title,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 19,
            fontWeight: FontWeight.w700,
            color: textDark,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          subtitle,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 13,
            color: Colors.grey[600],
            fontWeight: FontWeight.w400,
          ),
        ),
      ],
    );
  }

  Widget _buildServiceItem(int index) {
    final int quantity = _selectedServices[index] ?? 0;
    final bool isSelected = quantity > 0;
    final service = _services[index];

    return Column(
      children: [
        Expanded(
          child: Stack(
            clipBehavior: Clip.none,
            children: [
              GestureDetector(
                onTap: () {
                  Navigator.push(
                    context,
                    MaterialPageRoute(
                      builder: (context) => ServiceDetailScreen(
                        serviceId: (_services[index]['id'] as int?) ?? 0,
                        serviceIndex: index,
                        initialQty: _selectedServices[index] ?? 0,
                        onAdd: () => _incrementService(index),
                        onRemove: () => _decrementService(index),
                        selectedServices: _selectedServices,
                        selectedMinutes: _selectedMinutes,
                        serviceList: _services,
                      ),
                    ),
                  );
                },
                child: AnimatedContainer(
                  duration: const Duration(milliseconds: 300),
                  width: double.infinity,
                  decoration: BoxDecoration(
                    color: serviceBoxColor,
                    borderRadius: BorderRadius.circular(16),
                    border: isSelected
                        ? Border.all(color: primaryColor, width: 2)
                        : null,
                  ),
                  child: Center(
                    child: Padding(
                      padding: const EdgeInsets.all(12.0),
                      child: FutureBuilder<Uint8List?>(
                        future: _loadServiceImageBytes(
                          service['imageUrl'] ?? service['image_url'],
                        ),
                        builder: (context, snapshot) {
                          final bytes = snapshot.data;
                          if (bytes != null && bytes.isNotEmpty) {
                            return Image.memory(bytes, fit: BoxFit.contain);
                          }

                          if (snapshot.connectionState ==
                              ConnectionState.waiting) {
                            return SizedBox(
                              width: 20,
                              height: 20,
                              child: CircularProgressIndicator(
                                strokeWidth: 2,
                                color: primaryColor.withOpacity(0.6),
                              ),
                            );
                          }

                          return Icon(
                            Icons.cleaning_services_outlined,
                            size: 36,
                            color: primaryColor.withOpacity(0.5),
                          );
                        },
                      ),
                    ),
                  ),
                ),
              ),
              // Plus button or counter at bottom-right corner
              Positioned(
                bottom: 8,
                right: 8,
                child: AnimatedSwitcher(
                  duration: const Duration(milliseconds: 300),
                  transitionBuilder:
                      (Widget child, Animation<double> animation) {
                        return ScaleTransition(scale: animation, child: child);
                      },
                  child: isSelected
                      ? _buildCounterControl(index, quantity)
                      : _buildAddButton(index),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 8),
        Text(
          service['name'],
          textAlign: TextAlign.center,
          maxLines: 2,
          overflow: TextOverflow.ellipsis,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 11,
            fontWeight: FontWeight.w600,
            color: isSelected ? primaryColor : textDark,
            height: 1.2,
          ),
        ),
      ],
    );
  }

  Widget _buildAddButton(int index) {
    return GestureDetector(
      key: ValueKey('add_$index'),
      onTap: () => _incrementService(index),
      child: Container(
        height: 36,
        width: 36,
        decoration: BoxDecoration(
          color: const Color(0xFFE9D5FF), // Light lavender
          shape: BoxShape.circle,
          boxShadow: [
            BoxShadow(
              color: Colors.black.withOpacity(0.1),
              blurRadius: 6,
              offset: const Offset(0, 2),
            ),
          ],
        ),
        child: Center(
          child: Icon(
            Icons.add,
            color: primaryColor, // Dark purple
            size: 22,
          ),
        ),
      ),
    );
  }

  Widget _buildCounterControl(int index, int qty) {
    final minutes = _selectedMinutes[index] ?? 30;
    final canDec = minutes > 30;
    final canInc = minutes < 90;
    final service = index < _services.length
        ? _services[index]
        : <String, dynamic>{};
    final unit = (service['durationUnit'] as String?)?.isNotEmpty == true
        ? service['durationUnit'] as String
        : 'Minutes';

    return Stack(
      key: ValueKey('counter_$index'),
      clipBehavior: Clip.none,
      alignment: Alignment.center,
      children: [
        Container(
          height: 36,
          padding: const EdgeInsets.symmetric(horizontal: 4),
          decoration: BoxDecoration(
            color: primaryColor,
            borderRadius: BorderRadius.circular(18),
            boxShadow: [
              BoxShadow(
                color: Colors.black.withOpacity(0.1),
                blurRadius: 6,
                offset: const Offset(0, 2),
              ),
            ],
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              InkWell(
                onTap: canDec
                    ? () =>
                          setState(() => _selectedMinutes[index] = minutes - 30)
                    : () => _decrementService(index),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 6.0),
                  child: Icon(Icons.remove, size: 18, color: Colors.white),
                ),
              ),
              Container(
                constraints: const BoxConstraints(minWidth: 20),
                child: Center(
                  child: Text(
                    "$minutes",
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 14,
                      fontWeight: FontWeight.bold,
                      color: Colors.white,
                    ),
                  ),
                ),
              ),
              InkWell(
                onTap: canInc
                    ? () =>
                          setState(() => _selectedMinutes[index] = minutes + 30)
                    : null,
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 6.0),
                  child: Icon(
                    Icons.add,
                    size: 18,
                    color: canInc ? Colors.white : Colors.white38,
                  ),
                ),
              ),
            ],
          ),
        ),
        Positioned(
          bottom: -8,
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 1),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(8),
              border: Border.all(
                color: primaryColor.withOpacity(0.3),
                width: 1,
              ),
            ),
            child: Text(
              unit,
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 8,
                color: primaryColor,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildReliableSection() {
    return Container(
      width: double.infinity,
      decoration: BoxDecoration(
        color: primaryLight,
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(20, 20, 20, 0),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  "Reliable & Trustworthy",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 20,
                    fontWeight: FontWeight.w700,
                    color: primaryColor,
                    letterSpacing: -0.3,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  "Ensuring integrity through verified standards",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 13,
                    color: Colors.grey[600],
                    fontWeight: FontWeight.w400,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 16),
          ClipRRect(
            borderRadius: BorderRadius.circular(16),
            child: AspectRatio(
              aspectRatio: 1,
              child: PageView.builder(
                controller: _reliableBannerController,
                onPageChanged: (index) {
                  setState(() => _currentReliableBannerIndex = index);
                },
                itemCount: _reliableBannerImages.length,
                itemBuilder: (context, index) {
                  return Image.asset(
                    _reliableBannerImages[index],
                    fit: BoxFit.cover,
                    errorBuilder: (context, error, stackTrace) {
                      return Container(
                        color: Colors.white,
                        alignment: Alignment.center,
                        child: Icon(
                          Icons.image_not_supported_outlined,
                          size: 42,
                          color: Colors.grey[500],
                        ),
                      );
                    },
                  );
                },
              ),
            ),
          ),
          const SizedBox(height: 10),
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(_reliableBannerImages.length, (index) {
              return AnimatedContainer(
                duration: const Duration(milliseconds: 250),
                margin: const EdgeInsets.symmetric(horizontal: 3),
                width: _currentReliableBannerIndex == index ? 20 : 6,
                height: 6,
                decoration: BoxDecoration(
                  color: _currentReliableBannerIndex == index
                      ? primaryColor
                      : const Color(0xFFD1C4E9),
                  borderRadius: BorderRadius.circular(10),
                ),
              );
            }),
          ),
          const SizedBox(height: 12),
        ],
      ),
    );
  }

  Widget _buildFAQSection() {
    final List<Map<String, String>> faqs = _faqsLoaded && _apiFaqs.isNotEmpty
        ? _apiFaqs
        : [
            {
              'question': 'Can I book a recurring Service?',
              'answer':
                  'Yes! You can easily schedule recurring services on a daily, weekly, or monthly basis. Simply select your preferred frequency during booking, and we\'ll handle the rest automatically.',
            },
            {
              'question': 'Do I need to provide cleaning equipment?',
              'answer':
                  'No, our professionals come fully equipped with all necessary cleaning supplies and tools. However, if you have specific products you\'d prefer us to use, feel free to provide them.',
            },
            {
              'question': 'What if I am not satisfied with the service?',
              'answer':
                  'Your satisfaction is our priority. If you\'re not happy with the service, please contact us within 24 hours and we\'ll arrange a re-service at no additional cost or provide a full refund.',
            },
            {
              'question': 'How do I reschedule or cancel a booking?',
              'answer':
                  'You can easily reschedule or cancel through the app under "My Bookings". Please note that cancellations made less than 2 hours before the scheduled time may incur a small fee.',
            },
            {
              'question': 'Are your professionals background verified?',
              'answer':
                  'Absolutely! All our professionals undergo thorough background checks, verification, and training before they can join our platform. Your safety and security are our top priorities.',
            },
          ];

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          "FAQs",
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 19,
            fontWeight: FontWeight.w700,
            color: textDark,
          ),
        ),
        const SizedBox(height: 15),
        ...List.generate(
          faqs.length,
          (index) => Padding(
            padding: EdgeInsets.only(bottom: index < faqs.length - 1 ? 10 : 0),
            child: _buildFAQItem(
              index,
              faqs[index]['question']!,
              faqs[index]['answer']!,
            ),
          ),
        ),
      ],
    );
  }

  Widget _buildFAQItem(int index, String question, String answer) {
    final bool isExpanded = _expandedFAQIndex == index;

    return GestureDetector(
      onTap: () {
        setState(() {
          // Toggle: if already expanded, collapse it; otherwise expand it
          _expandedFAQIndex = isExpanded ? null : index;
        });
      },
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 300),
        curve: Curves.easeInOut,
        width: double.infinity,
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
        decoration: BoxDecoration(
          color: const Color(0xFFF3EAFF), // Soft pastel purple
          borderRadius: BorderRadius.circular(16),
          boxShadow: [
            BoxShadow(
              color: Colors.black.withOpacity(0.03),
              blurRadius: 8,
              offset: const Offset(0, 2),
            ),
          ],
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    question,
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: const Color(0xFF4A148C),
                      height: 1.4,
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                AnimatedRotation(
                  duration: const Duration(milliseconds: 300),
                  turns: isExpanded ? 0.125 : 0, // 45 degrees for minus effect
                  child: Container(
                    width: 32,
                    height: 32,
                    decoration: BoxDecoration(
                      color: Colors.white,
                      shape: BoxShape.circle,
                      boxShadow: [
                        BoxShadow(
                          color: Colors.black.withOpacity(0.05),
                          blurRadius: 4,
                          offset: const Offset(0, 2),
                        ),
                      ],
                    ),
                    child: Icon(
                      isExpanded ? Icons.remove : Icons.add,
                      color: const Color(0xFF6E40C9),
                      size: 20,
                    ),
                  ),
                ),
              ],
            ),
            AnimatedSize(
              duration: const Duration(milliseconds: 300),
              curve: Curves.easeInOut,
              child: isExpanded
                  ? Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const SizedBox(height: 12),
                        Text(
                          answer,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 13,
                            fontWeight: FontWeight.w400,
                            color: const Color(0xFF6B4A8C),
                            height: 1.5,
                          ),
                        ),
                      ],
                    )
                  : const SizedBox.shrink(),
            ),
          ],
        ),
      ),
    );
  }
}

// Data
final List<Map<String, dynamic>> serviceList = [
  {'name': 'Pre-Party\nExpress Clean', 'price': 499},
  {'name': 'After-Party\nExpress Clean', 'price': 599},
  {'name': 'Packing or\nUnpacking', 'price': 349},
  {'name': 'Sweeping &\nMopping', 'price': 299},
  {'name': 'Utensils', 'price': 199},
  {'name': 'Bathroom &\nSurface clean...', 'price': 399},
  {'name': 'Kitchen Prep', 'price': 249},
  {'name': 'Ironing', 'price': 149},
  {'name': 'Sweeping', 'price': 99},
  {'name': 'Dusting', 'price': 129},
  {'name': 'Window', 'price': 199},
  {'name': 'Staircase', 'price': 89},
];
