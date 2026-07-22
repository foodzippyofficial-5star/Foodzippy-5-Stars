import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/home_models.dart';
import 'cart_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class ServiceDetailScreen extends StatefulWidget {
  // Keep references if parent wants to share state
  final Map<int, int> selectedServices;
  final Map<int, int>? selectedMinutes;
  final List<Map<String, dynamic>> serviceList;
  final int serviceId;
  final int serviceIndex;
  final int initialQty;
  final VoidCallback? onAdd;
  final VoidCallback? onRemove;

  const ServiceDetailScreen({
    super.key,
    required this.selectedServices,
    this.selectedMinutes,
    required this.serviceList,
    required this.serviceId,
    required this.serviceIndex,
    this.initialQty = 0,
    this.onAdd,
    this.onRemove,
  });

  @override
  State<ServiceDetailScreen> createState() => _ServiceDetailScreenState();
}

class _ServiceDetailScreenState extends State<ServiceDetailScreen> {
  static const int _minDurationMinutes = 30;
  static const int _maxDurationMinutes = 90;

  // --- Brand Colors extracted from Image ---
  final Color primaryPurple = const Color(
    0xFF7F57F1,
  ); // The main purple button color
  final Color greenColor = const Color(0xFF00C853);
  final Color redColor = const Color(0xFFFF3D00);
  final Color bgLight = const Color(
    0xFFF9F9F9,
  ); // Light background for sections
  final Color textDark = const Color(0xFF1D1D1D);
  final Color textGrey = const Color(0xFF757575);

  bool isAdded = false;
  late int qty;
  late Map<String, dynamic> _serviceData;
  bool _isLoadingDetails = false;
  bool _isLoadingDurations = false;
  String? _selectedDurationLabel;
  bool _isSyncingCart = false;
  List<Map<String, dynamic>> _durationOptions = [];
  late int _preferredMinutes;

  // FAQ state
  List<HomeFaq> _faqs = [];
  bool _isLoadingFaqs = false;
  int? _expandedFaqIndex;

  @override
  void initState() {
    super.initState();
    _serviceData = {};
    isAdded = widget.initialQty > 0;
    qty = widget.initialQty;
    _preferredMinutes = _resolvedInitialMinutes();
    _selectedDurationLabel = '$_preferredMinutes min';
    _serviceData['duration'] = _preferredMinutes;
    if (widget.selectedMinutes != null && widget.serviceIndex >= 0) {
      widget.selectedMinutes![widget.serviceIndex] = _preferredMinutes;
    }
    _loadServiceDetails();
    _loadServiceDurations();
    _loadFaqs();
  }

  Future<void> _loadFaqs() async {
    if (mounted) setState(() => _isLoadingFaqs = true);
    try {
      final result = await AuthApi.getHome();
      final loaded = result.data?.faqs ?? [];
      debugPrint('[ServiceDetail] FAQs loaded: ${loaded.length}');
      if (mounted) setState(() => _faqs = loaded);
    } catch (e) {
      debugPrint('[ServiceDetail] FAQ load failed: $e');
    } finally {
      if (mounted) setState(() => _isLoadingFaqs = false);
    }
  }

  Future<void> _loadServiceDurations() async {
    if (widget.serviceId <= 0) return;

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) return;

    if (mounted) setState(() => _isLoadingDurations = true);
    try {
      final durationsResponse = await AuthApi.getServiceDurations(
        token: token,
        serviceId: widget.serviceId,
      );

      final apiOptions =
          (durationsResponse.data?.durations ?? [])
              .map((d) {
                final parsedFromLabel = int.tryParse(
                  RegExp(
                        r'(\d+)',
                      ).firstMatch((d.duration ?? '').toString())?.group(1) ??
                      '',
                );
                final minutes = d.durationMinutes ?? parsedFromLabel;
                final durationText = (d.duration ?? '').toString().trim();
                final label = durationText.isNotEmpty
                    ? durationText
                    : (minutes != null ? '$minutes min' : 'Duration');
                return {
                  'label': label,
                  'minutes': minutes,
                  'price': d.price,
                  'priceDiscount': d.priceDiscount,
                };
              })
              .where((option) {
                final minutes = option['minutes'];
                if (minutes is! int) return false;
                return minutes >= _minDurationMinutes &&
                    minutes <= _maxDurationMinutes &&
                    minutes % _minDurationMinutes == 0;
              })
              .toList()
            ..sort(
              (a, b) => (a['minutes'] as int).compareTo(b['minutes'] as int),
            );

      final options = <Map<String, dynamic>>[];
      for (final minutes in const [30, 60, 90]) {
        Map<String, dynamic>? fromApi;
        for (final option in apiOptions) {
          if (_durationMinutesFromOption(option) == minutes) {
            fromApi = option;
            break;
          }
        }

        options.add({
          'label': '$minutes min',
          'minutes': minutes,
          'price': fromApi?['price'],
          'priceDiscount': fromApi?['priceDiscount'],
        });
      }

      final preferredMinutes = _preferredMinutes;
      var selectedOption = options.first;
      for (final option in options) {
        if (_durationMinutesFromOption(option) == preferredMinutes) {
          selectedOption = option;
          break;
        }
      }

      if (!mounted) return;
      setState(() {
        _durationOptions = options;
        final selectedMinutes = _durationMinutesFromOption(selectedOption);
        _selectedDurationLabel = selectedOption['label']?.toString();
        _serviceData['duration'] = selectedMinutes;
        _preferredMinutes = selectedMinutes;
        if (widget.selectedMinutes != null && widget.serviceIndex >= 0) {
          widget.selectedMinutes![widget.serviceIndex] = selectedMinutes;
        }
      });
    } catch (_) {
      // Keep UI usable even if durations endpoint fails.
      final fallbackMinutes = _preferredMinutes;
      if (!mounted) return;
      setState(() {
        _durationOptions = [
          {'label': '30 min', 'minutes': 30},
          {'label': '60 min', 'minutes': 60},
          {'label': '90 min', 'minutes': 90},
        ];
        _selectedDurationLabel = '$fallbackMinutes min';
        _serviceData['duration'] = fallbackMinutes;
        _preferredMinutes = fallbackMinutes;
        if (widget.selectedMinutes != null && widget.serviceIndex >= 0) {
          widget.selectedMinutes![widget.serviceIndex] = fallbackMinutes;
        }
      });
    } finally {
      if (mounted) setState(() => _isLoadingDurations = false);
    }
  }

  Future<void> _loadServiceDetails() async {
    if (widget.serviceId <= 0) return;

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Session expired. Please login again.')),
        );
      }
      return;
    }

    if (mounted) setState(() => _isLoadingDetails = true);
    try {
      final details = await AuthApi.getServiceDetails(
        token: token,
        serviceId: widget.serviceId,
      );
      final data = details.data;
      if (!mounted) return;
      if (data == null) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Service details not available for this item.'),
          ),
        );
        return;
      }

      setState(() {
        _serviceData = {
          'id': data.id,
          'name': data.name,
          'price': data.price,
          'imageUrl': data.imageUrl,
          'category': data.category,
          'description': data.description,
          'includes': data.includes,
          'doesNotInclude': data.doesNotInclude,
          'howItsDone': data.howItsDone,
          'rating': data.rating,
          'reviewsCount': data.reviewsCount,
          'duration': data.duration,
        };
      });
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Could not load latest service details: $e')),
        );
      }
    } finally {
      if (mounted) setState(() => _isLoadingDetails = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_isLoadingDetails) {
      return Scaffold(
        backgroundColor: Colors.white,
        body: const Center(child: SpinKitWave(color: Color(0xFF7F57F1), size: 36.0)),
      );
    }
    return Scaffold(
      backgroundColor: Colors.white,
      body: Stack(
        children: [
          SingleChildScrollView(
            padding: EdgeInsets.only(
              bottom: widget.selectedServices.isNotEmpty
                  ? 90 + MediaQuery.of(context).viewPadding.bottom
                  : 24,
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                // 1. Hero Image
                _buildHeroImage(),

                Padding(
                  padding: const EdgeInsets.all(20.0),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      // 2. Title, Price and Add Button
                      _buildHeader(),
                      const SizedBox(height: 24),

                      // 3. Includes Section (Green)
                      if (_parseList(_serviceData['includes']).isNotEmpty)
                        _buildInfoSection(
                          title: "Includes",
                          items: _parseList(_serviceData['includes']),
                          icon: Icons.check_circle,
                          iconColor: greenColor,
                        ),
                      if (_parseList(_serviceData['includes']).isNotEmpty)
                        const SizedBox(height: 16),

                      // 4. Does Not Include Section (Red)
                      if (_parseList(_serviceData['doesNotInclude']).isNotEmpty)
                        _buildInfoSection(
                          title: "Does not include",
                          items: _parseList(_serviceData['doesNotInclude']),
                          icon: Icons.cancel,
                          iconColor: redColor,
                        ),
                      const SizedBox(height: 24),

                      // 5. How it's done Section
                      if (_parseList(
                        _serviceData['howItsDone'],
                      ).isNotEmpty) ...[
                        Text(
                          "How it's done?",
                          style: GoogleFonts.inter(
                            fontSize: 16,
                            fontWeight: FontWeight.bold,
                            color: textDark,
                          ),
                        ),
                        const SizedBox(height: 16),
                        ..._parseList(
                          _serviceData['howItsDone'],
                        ).asMap().entries.map(
                          (e) => _buildStepItem("Step ${e.key + 1}", e.value),
                        ),
                      ],

                      const SizedBox(height: 24),

                      // 6. FAQs Section
                      Text(
                        "FAQs",
                        style: GoogleFonts.inter(
                          fontSize: 16,
                          fontWeight: FontWeight.bold,
                          color: textDark,
                        ),
                      ),
                      const SizedBox(height: 16),

                      if (_isLoadingFaqs)
                        Center(
                          child: Padding(
                            padding: const EdgeInsets.symmetric(vertical: 20),
                            child: SpinKitWave(color: const Color(0xFF7F57F1), size: 24.0),
                          ),
                        )
                      else if (_faqs.isEmpty)
                        Padding(
                          padding: const EdgeInsets.symmetric(vertical: 8),
                          child: Text(
                            'No FAQs available.',
                            style: GoogleFonts.inter(
                              fontSize: 13,
                              color: textGrey,
                            ),
                          ),
                        )
                      else ...[
                        ..._faqs.asMap().entries.map(
                          (e) => _buildFAQItem(
                            index: e.key,
                            question: e.value.question,
                            answer: e.value.answer,
                            initiallyExpanded: e.key == 0,
                          ),
                        ),
                      ],
                    ],
                  ),
                ),
              ],
            ),
          ),

          // Back Button Overlay
          Positioned(
            top: 40,
            left: 16,
            child: CircleAvatar(
              backgroundColor: Colors.black.withOpacity(0.3),
              child: IconButton(
                icon: const Icon(Icons.arrow_back, color: Colors.white),
                onPressed: () => Navigator.pop(context),
              ),
            ),
          ),

          // Floating review bar (shows when there are selected services)
          if (widget.selectedServices.isNotEmpty)
            Positioned(
              bottom: 0,
              left: 0,
              right: 0,
              child: Container(
                padding: EdgeInsets.only(
                  left: 20,
                  right: 20,
                  top: 10,
                  bottom: 10 + MediaQuery.of(context).viewPadding.bottom,
                ),
                decoration: BoxDecoration(
                  color: const Color(0xFFF8F8F8),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withOpacity(0.05),
                      blurRadius: 10,
                      offset: const Offset(0, -2),
                    ),
                  ],
                  border: const Border(
                    top: BorderSide(color: Color(0xFFEEEEEE)),
                  ),
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    InkWell(
                      onTap: _showCartDetails,
                      child: Row(
                        children: [
                          Container(
                            padding: const EdgeInsets.all(6),
                            decoration: const BoxDecoration(
                              shape: BoxShape.circle,
                              color: Colors.white,
                            ),
                            child: Image.network(
                              "https://cdn-icons-png.flaticon.com/512/3014/3014275.png",
                              width: 20,
                              color: Colors.brown[300],
                            ),
                          ),
                          const SizedBox(width: 10),
                          Text(
                            "${widget.selectedServices.values.fold<int>(0, (p, e) => p + e)} Services",
                            style: GoogleFonts.inter(
                              fontSize: 14,
                              fontWeight: FontWeight.bold,
                              color: textDark,
                            ),
                          ),
                          const SizedBox(width: 4),
                          const Icon(
                            Icons.keyboard_arrow_up_rounded,
                            color: Color(0xFF6E40C9),
                            size: 24,
                          ),
                        ],
                      ),
                    ),

                    ElevatedButton(
                      onPressed: _isSyncingCart ? null : _goToCart,
                      style: ElevatedButton.styleFrom(
                        backgroundColor: primaryPurple,
                        padding: const EdgeInsets.symmetric(
                          horizontal: 25,
                          vertical: 12,
                        ),
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(25),
                        ),
                        elevation: 0,
                      ),
                      child: Text(
                        "Go to cart",
                        style: GoogleFonts.inter(
                          fontSize: 13,
                          fontWeight: FontWeight.w600,
                          color: Colors.white,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
        ],
      ),
    );
  }

  void _showCartDetails() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (context) {
        return StatefulBuilder(
          builder: (context, setModalState) {
            void updateQty(int index, bool increment) {
              setModalState(() {
                if (increment) {
                  widget.selectedServices[index] =
                      (widget.selectedServices[index] ?? 0) + 1;
                } else {
                  if (widget.selectedServices.containsKey(index)) {
                    if (widget.selectedServices[index]! > 1) {
                      widget.selectedServices[index] =
                          widget.selectedServices[index]! - 1;
                    } else {
                      widget.selectedServices.remove(index);
                    }
                  }
                }
              });
              // also try to notify parent if this is the same service
              if (index == widget.serviceIndex) {
                if (increment) {
                  widget.onAdd?.call();
                } else {
                  widget.onRemove?.call();
                }
              }
              if (widget.selectedServices.isEmpty) Navigator.pop(context);
              if (mounted) setState(() {});
            }

            final keys = widget.selectedServices.keys.toList();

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
                          style: GoogleFonts.inter(fontWeight: FontWeight.bold),
                        ),
                        Container(
                          width: 32,
                          height: 32,
                          decoration: const BoxDecoration(
                            color: Color(0xFFF2EFF8),
                            shape: BoxShape.circle,
                          ),
                          child: IconButton(
                            padding: EdgeInsets.zero,
                            icon: const Icon(
                              Icons.close,
                              size: 20,
                              color: Color(0xFF6E40C9),
                            ),
                            onPressed: () => Navigator.pop(context),
                          ),
                        ),
                      ],
                    ),
                  ),
                  const Divider(height: 1),
                  Expanded(
                    child: ListView.builder(
                      padding: const EdgeInsets.all(20),
                      itemCount: keys.length,
                      itemBuilder: (ctx, i) {
                        final key = keys[i];
                        final qty = widget.selectedServices[key]!;
                        final item = widget.serviceList[key];
                        final isCurrentService = key == widget.serviceIndex;
                        final unitPrice = isCurrentService
                            ? _selectedDurationUnitPrice().toDouble()
                            : (_toDouble(item['price']) ?? 0);
                        final linePrice = unitPrice * qty;
                        return Padding(
                          padding: const EdgeInsets.only(bottom: 25),
                          child: Row(
                            children: [
                              Container(
                                height: 60,
                                width: 60,
                                decoration: BoxDecoration(
                                  color: bgLight,
                                  borderRadius: BorderRadius.circular(12),
                                ),
                                child: const Icon(
                                  Icons.home_repair_service,
                                  size: 30,
                                  color: Colors.grey,
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      item['name'],
                                      style: GoogleFonts.inter(
                                        fontWeight: FontWeight.w700,
                                      ),
                                    ),
                                    const SizedBox(height: 6),
                                    Text(
                                      "₹${linePrice.toStringAsFixed(linePrice % 1 == 0 ? 0 : 2)}",
                                      style: GoogleFonts.inter(
                                        color: textDark,
                                        fontWeight: FontWeight.w600,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              isCurrentService
                                  ? _buildDurationControl(
                                      compact: true,
                                      onChanged: () => setModalState(() {}),
                                    )
                                  : Container(
                                      height: 36,
                                      padding: const EdgeInsets.symmetric(
                                        horizontal: 6,
                                      ),
                                      decoration: BoxDecoration(
                                        color: Colors.white,
                                        borderRadius: BorderRadius.circular(20),
                                        border: Border.all(
                                          color: primaryPurple.withOpacity(
                                            0.15,
                                          ),
                                        ),
                                      ),
                                      child: Row(
                                        mainAxisSize: MainAxisSize.min,
                                        children: [
                                          InkWell(
                                            onTap: () => updateQty(key, false),
                                            child: const Padding(
                                              padding: EdgeInsets.symmetric(
                                                horizontal: 8.0,
                                              ),
                                              child: Icon(
                                                Icons.remove,
                                                size: 18,
                                                color: Colors.black,
                                              ),
                                            ),
                                          ),
                                          Text(
                                            "$qty",
                                            style: GoogleFonts.inter(
                                              fontWeight: FontWeight.bold,
                                              color: textDark,
                                            ),
                                          ),
                                          InkWell(
                                            onTap: () => updateQty(key, true),
                                            child: const Padding(
                                              padding: EdgeInsets.symmetric(
                                                horizontal: 8.0,
                                              ),
                                              child: Icon(
                                                Icons.add,
                                                size: 18,
                                                color: Colors.black,
                                              ),
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                            ],
                          ),
                        );
                      },
                    ),
                  ),
                  Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 20,
                      vertical: 12,
                    ),
                    child: SizedBox(
                      width: double.infinity,
                      child: ElevatedButton.icon(
                        onPressed: _isSyncingCart
                            ? null
                            : () async {
                                Navigator.pop(context);
                                await _goToCart();
                              },
                        icon: const Icon(
                          Icons.shopping_cart_outlined,
                          size: 20,
                          color: Colors.white,
                        ),
                        label: Text(
                          "Go to Cart",
                          style: GoogleFonts.inter(
                            color: Colors.white,
                            fontWeight: FontWeight.w700,
                            fontSize: 15,
                          ),
                        ),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: primaryPurple,
                          padding: const EdgeInsets.symmetric(vertical: 14),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(18),
                          ),
                          elevation: 0,
                        ),
                      ),
                    ),
                  ),
                ],
              ),
            );
          },
        );
      },
    );
  }

  // --- Widget Builders ---

  List<String> _parseList(dynamic value) {
    if (value == null) return [];
    if (value is List) return value.map((e) => e.toString()).toList();
    if (value is String && value.isNotEmpty) return [value];
    return [];
  }

  Widget _buildHeroImage() {
    final rawUrl = _serviceData['imageUrl'];
    if (rawUrl == null || rawUrl.toString().isEmpty) {
      return Container(
        height: 250,
        width: double.infinity,
        color: const Color(0xFFF3EFFF),
        child: _isLoadingDetails
            ? Center(child: SpinKitWave(color: const Color(0xFF7F57F1), size: 30.0))
            : const Icon(
                Icons.cleaning_services_outlined,
                size: 80,
                color: Color(0xFF7F57F1),
              ),
      );
    }
    final resolvedUrl = ApiConstants.resolveStorageUrl(rawUrl.toString());
    return SizedBox(
      height: 250,
      width: double.infinity,
      child: Image.network(
        resolvedUrl,
        fit: BoxFit.cover,
        loadingBuilder: (context, child, progress) {
          if (progress == null) return child;
          return Container(
            height: 250,
            color: const Color(0xFFF3EFFF),
            child: Center(child: SpinKitWave(color: const Color(0xFF7F57F1), size: 30.0)),
          );
        },
        errorBuilder: (context, error, stack) {
          return Container(
            height: 250,
            color: const Color(0xFFF3EFFF),
            child: const Icon(
              Icons.cleaning_services_outlined,
              size: 80,
              color: Color(0xFF7F57F1),
            ),
          );
        },
      ),
    );
  }

  Widget _buildHeader() {
    final int displayPrice = _selectedDurationUnitPrice() * (qty > 0 ? qty : 1);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        // Title, price, and minutes control row
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    (_serviceData['name'] ?? '').toString().replaceAll(
                      '\n',
                      ' ',
                    ),
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: GoogleFonts.inter(
                      fontSize: 20,
                      fontWeight: FontWeight.w800,
                      color: textDark,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    '₹$displayPrice',
                    style: GoogleFonts.inter(
                      fontSize: 18,
                      fontWeight: FontWeight.w800,
                      color: primaryPurple,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 12),
            if (_selectedDurationLabel != null ||
                _serviceData['duration'] != null)
              _buildDurationControl(),
          ],
        ),
      ],
    );
  }

  int _durationMinutesFromOption(Map<String, dynamic> option) {
    final raw = option['minutes'];
    if (raw is int) return raw;
    if (raw is double) return raw.round();

    final label = option['label']?.toString() ?? '';
    final match = RegExp(r'(\d+)').firstMatch(label);
    return int.tryParse(match?.group(1) ?? '') ?? 30;
  }

  int _selectedDurationOptionIndex() {
    if (_durationOptions.isEmpty) return -1;
    final selectedLabel = _selectedDurationLabel;
    if (selectedLabel == null || selectedLabel.trim().isEmpty) return 0;

    final idx = _durationOptions.indexWhere(
      (option) => option['label']?.toString() == selectedLabel,
    );
    return idx >= 0 ? idx : 0;
  }

  int _normalizeMinutes(int value) {
    final clamped = value.clamp(_minDurationMinutes, _maxDurationMinutes);
    final snapped = ((clamped + 15) ~/ 30) * 30;
    return snapped.clamp(_minDurationMinutes, _maxDurationMinutes);
  }

  int? _parseDurationMinutes(dynamic raw) {
    if (raw == null) return null;
    if (raw is int) return raw;
    if (raw is double) return raw.round();
    final match = RegExp(r'(\d+)').firstMatch(raw.toString());
    return int.tryParse(match?.group(1) ?? '');
  }

  int _resolvedInitialMinutes() {
    final fromSelectedMap = widget.selectedMinutes?[widget.serviceIndex];
    if (fromSelectedMap != null) {
      return _normalizeMinutes(fromSelectedMap);
    }

    if (widget.serviceIndex >= 0 &&
        widget.serviceIndex < widget.serviceList.length) {
      final fromService = _parseDurationMinutes(
        widget.serviceList[widget.serviceIndex]['duration'],
      );
      if (fromService != null) {
        return _normalizeMinutes(fromService);
      }
    }

    return _minDurationMinutes;
  }

  int _selectedDurationMinutes() {
    if (_durationOptions.isNotEmpty) {
      final idx = _selectedDurationOptionIndex();
      if (idx >= 0 && idx < _durationOptions.length) {
        final minutes = _durationMinutesFromOption(_durationOptions[idx]);
        return minutes.clamp(_minDurationMinutes, _maxDurationMinutes);
      }
    }

    final rawDuration = _serviceData['duration'];
    if (rawDuration is int) {
      return rawDuration.clamp(_minDurationMinutes, _maxDurationMinutes);
    }
    if (rawDuration is double) {
      return rawDuration.round().clamp(
        _minDurationMinutes,
        _maxDurationMinutes,
      );
    }

    final label = _selectedDurationLabel ?? rawDuration?.toString() ?? '';
    final match = RegExp(r'(\d+)').firstMatch(label);
    final parsed = int.tryParse(match?.group(1) ?? '') ?? _minDurationMinutes;
    return parsed.clamp(_minDurationMinutes, _maxDurationMinutes);
  }

  int _asIntPrice(dynamic value) {
    if (value is int) return value;
    if (value is double) return value.round();
    if (value is num) return value.toInt();
    return int.tryParse(value?.toString() ?? '') ?? 0;
  }

  int _minuteAdjustedUnitPrice({required int basePrice, required int minutes}) {
    return ((basePrice * minutes) / _minDurationMinutes).round();
  }

  int _baseServiceUnitPrice() {
    if (widget.serviceIndex >= 0 &&
        widget.serviceIndex < widget.serviceList.length) {
      final fromHome = _asIntPrice(
        widget.serviceList[widget.serviceIndex]['price'],
      );
      if (fromHome > 0) return fromHome;
    }

    return _asIntPrice(_serviceData['price']);
  }

  int _unitPriceForMinutes(int minutes) {
    final safeMinutes = minutes.clamp(_minDurationMinutes, _maxDurationMinutes);
    final basePrice = _baseServiceUnitPrice();
    return _minuteAdjustedUnitPrice(basePrice: basePrice, minutes: safeMinutes);
  }

  int _selectedDurationUnitPrice() {
    return _unitPriceForMinutes(_selectedDurationMinutes());
  }

  bool _changeDuration(bool increment) {
    if (_durationOptions.isEmpty) return false;

    final current = _selectedDurationOptionIndex();
    final next = increment ? current + 1 : current - 1;
    if (next < 0 || next >= _durationOptions.length) return false;

    final option = _durationOptions[next];
    final label = option['label']?.toString();
    final minutes = _durationMinutesFromOption(option);
    if (minutes < _minDurationMinutes || minutes > _maxDurationMinutes) {
      return false;
    }

    setState(() {
      _selectedDurationLabel = label;
      _serviceData['duration'] = minutes;
      _preferredMinutes = minutes;
      if (widget.selectedMinutes != null && widget.serviceIndex >= 0) {
        widget.selectedMinutes![widget.serviceIndex] = minutes;
      }
    });

    return true;
  }

  Widget _buildDurationControl({
    bool compact = false,
    VoidCallback? onChanged,
  }) {
    final hasOptions = _durationOptions.isNotEmpty;
    final selectedIndex = _selectedDurationOptionIndex();
    final canDec =
        hasOptions &&
        selectedIndex > 0 &&
        _durationMinutesFromOption(_durationOptions[selectedIndex - 1]) >=
            _minDurationMinutes;
    final canInc =
        hasOptions &&
        selectedIndex >= 0 &&
        selectedIndex < _durationOptions.length - 1 &&
        _durationMinutesFromOption(_durationOptions[selectedIndex + 1]) <=
            _maxDurationMinutes;
    final minutes = _selectedDurationMinutes();

    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(
          height: compact ? 36 : 40,
          padding: const EdgeInsets.symmetric(horizontal: 6),
          decoration: BoxDecoration(
            color: const Color(0xFFF3EAFF),
            borderRadius: BorderRadius.circular(compact ? 20 : 22),
            border: Border.all(
              color: primaryPurple.withOpacity(0.35),
              width: 1.2,
            ),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              GestureDetector(
                onTap: canDec
                    ? () {
                        final changed = _changeDuration(false);
                        if (changed) onChanged?.call();
                      }
                    : null,
                child: Container(
                  width: compact ? 28 : 30,
                  height: compact ? 36 : 40,
                  alignment: Alignment.center,
                  child: Icon(
                    Icons.remove,
                    size: compact ? 16 : 17,
                    color: canDec
                        ? primaryPurple
                        : primaryPurple.withOpacity(0.25),
                  ),
                ),
              ),
              ConstrainedBox(
                constraints: BoxConstraints(minWidth: compact ? 24 : 30),
                child: Text(
                  '$minutes',
                  textAlign: TextAlign.center,
                  style: GoogleFonts.inter(
                    fontSize: compact ? 14 : 15,
                    fontWeight: FontWeight.w700,
                    color: primaryPurple,
                  ),
                ),
              ),
              GestureDetector(
                onTap: canInc
                    ? () {
                        final changed = _changeDuration(true);
                        if (changed) onChanged?.call();
                      }
                    : null,
                child: Container(
                  width: compact ? 28 : 30,
                  height: compact ? 36 : 40,
                  alignment: Alignment.center,
                  child: Icon(
                    Icons.add,
                    size: compact ? 16 : 17,
                    color: canInc
                        ? primaryPurple
                        : primaryPurple.withOpacity(0.25),
                  ),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 4),
        Text(
          'Minutes',
          style: GoogleFonts.inter(
            fontSize: compact ? 10 : 11,
            color: textGrey,
            fontWeight: FontWeight.w500,
          ),
        ),
      ],
    );
  }

  double? _toDouble(dynamic value) {
    if (value == null) return null;
    if (value is num) return value.toDouble();
    return double.tryParse(value.toString());
  }

  Future<void> _goToCart() async {
    if (_isSyncingCart) return;

    // Ensure current service quantity is also reflected before syncing.
    if (qty > 0) {
      widget.selectedServices[widget.serviceIndex] = qty;
    } else {
      widget.selectedServices.remove(widget.serviceIndex);
    }

    if (widget.selectedServices.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Please add at least one service.')),
      );
      return;
    }

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Session expired. Please login again.')),
        );
      }
      return;
    }

    if (mounted) setState(() => _isSyncingCart = true);
    try {
      for (final entry in widget.selectedServices.entries) {
        final itemIndex = entry.key;
        final quantity = entry.value;
        if (quantity <= 0) continue;
        if (itemIndex < 0 || itemIndex >= widget.serviceList.length) continue;

        final item = widget.serviceList[itemIndex];
        final serviceId = (item['id'] is int)
            ? item['id'] as int
            : int.tryParse(item['id']?.toString() ?? '') ?? 0;
        if (serviceId <= 0) continue;

        final effectiveUnitPrice = itemIndex == widget.serviceIndex
            ? _selectedDurationUnitPrice().toDouble()
            : (_toDouble(item['price']) ?? 0);

        await AuthApi.addToCart(
          token: token,
          serviceId: serviceId,
          quantity: quantity,
          duration: itemIndex == widget.serviceIndex
              ? (_selectedDurationLabel ?? '${_selectedDurationMinutes()} min')
              : null,
          unitPrice: effectiveUnitPrice,
        );
      }

      if (!mounted) return;
      int parseMinutes(dynamic raw) =>
          _normalizeMinutes(_parseDurationMinutes(raw) ?? _minDurationMinutes);

      final selectedMinutes = <int, int>{};
      widget.selectedServices.forEach((index, quantity) {
        if (quantity <= 0) return;
        if (index == widget.serviceIndex) {
          selectedMinutes[index] = _selectedDurationMinutes();
        } else if (widget.selectedMinutes != null &&
            widget.selectedMinutes!.containsKey(index)) {
          selectedMinutes[index] = _normalizeMinutes(
            widget.selectedMinutes![index] ?? _minDurationMinutes,
          );
        } else if (index >= 0 && index < widget.serviceList.length) {
          selectedMinutes[index] = parseMinutes(
            widget.serviceList[index]['duration'],
          );
        } else {
          selectedMinutes[index] = _minDurationMinutes;
        }
      });

      final result = await Navigator.push<Map<int, int>>(
        context,
        MaterialPageRoute(
          builder: (c) => CartScreen(
            selectedServices: widget.selectedServices,
            serviceList: widget.serviceList,
            selectedMinutes: selectedMinutes,
          ),
        ),
      );
      // Sync removals back — update the shared map in-place so the
      // parent screen (HomeScreen / ScheduledBookingsScreen / etc.) also
      // reflects the changes when it regains focus.
      if (mounted && result != null) {
        widget.selectedServices
          ..clear()
          ..addAll(result);
        setState(() {});
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(SnackBar(content: Text('Could not sync cart: $e')));
      }
    } finally {
      if (mounted) setState(() => _isSyncingCart = false);
    }
  }

  Widget _buildInfoSection({
    required String title,
    required List<String> items,
    required IconData icon,
    required Color iconColor,
  }) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: bgLight,
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: GoogleFonts.inter(
              fontSize: 14,
              fontWeight: FontWeight.bold,
              color: textDark,
            ),
          ),
          const SizedBox(height: 12),
          ...items.map(
            (item) => Padding(
              padding: const EdgeInsets.only(bottom: 8.0),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Icon(icon, size: 18, color: iconColor),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Text(
                      item,
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        color: const Color(0xFF444444),
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildStepItem(String title, String description) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 20),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Step Thumbnail
          Container(
            width: 60,
            height: 60,
            decoration: BoxDecoration(
              color: const Color(0xFFF3EFFF),
              borderRadius: BorderRadius.circular(12),
            ),
            // Use Icon or Image here
            child: Icon(
              Icons.cleaning_services_outlined,
              color: primaryPurple.withOpacity(0.5),
            ),
          ),
          const SizedBox(width: 16),
          // Step Description
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: GoogleFonts.inter(
                    fontSize: 14,
                    fontWeight: FontWeight.bold,
                    color: textDark,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  description,
                  style: GoogleFonts.inter(
                    fontSize: 13,
                    color: textGrey,
                    height: 1.4,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildFAQItem({
    required int index,
    required String question,
    required String answer,
    bool initiallyExpanded = false,
  }) {
    final isExpanded = _expandedFaqIndex == index;
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: Container(
        decoration: BoxDecoration(
          color: const Color(0xFFF3EFFF).withOpacity(0.5),
          borderRadius: BorderRadius.circular(12),
        ),
        child: Theme(
          data: Theme.of(context).copyWith(dividerColor: Colors.transparent),
          child: ExpansionTile(
            key: PageStorageKey('faq_$index'),
            initiallyExpanded: initiallyExpanded || isExpanded,
            onExpansionChanged: (expanded) =>
                setState(() => _expandedFaqIndex = expanded ? index : null),
            title: Text(
              question,
              style: GoogleFonts.inter(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: textDark,
              ),
            ),
            trailing: Icon(
              isExpanded ? Icons.remove : Icons.add,
              size: 20,
              color: Colors.black,
            ),
            childrenPadding: const EdgeInsets.only(
              left: 16,
              right: 16,
              bottom: 16,
            ),
            children: [
              Text(
                answer,
                style: GoogleFonts.inter(
                  fontSize: 12,
                  color: textGrey,
                  height: 1.4,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
