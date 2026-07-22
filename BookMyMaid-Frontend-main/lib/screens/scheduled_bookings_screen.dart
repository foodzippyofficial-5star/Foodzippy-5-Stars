import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'cart_screen.dart';
import 'service_detail_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class ScheduledBookingsScreen extends StatefulWidget {
  const ScheduledBookingsScreen({super.key});

  @override
  State<ScheduledBookingsScreen> createState() =>
      _ScheduledBookingsScreenState();
}

class _ScheduledBookingsScreenState extends State<ScheduledBookingsScreen> {
  static const Color _primary = Color(0xFF6E40C9);
  static const Color _primaryLight = Color(0xFFF3EAFF);
  static const Color _textDark = Color(0xFF2D2D2D);
  static const Color _boxColor = Color(0xFFF5F5F5);

  final Map<int, int> _selectedServices = {};
  final Map<int, int> _selectedMinutes =
      {}; // minutes per service index (30/60/90)
  List<Map<String, dynamic>> _services = [];
  bool _isLoadingServices = false;
  String? _servicesError;

  @override
  void initState() {
    super.initState();
    _loadServices();
  }

  Future<void> _loadServices() async {
    setState(() {
      _isLoadingServices = true;
      _servicesError = null;
      _services = [];
    });

    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) {
        if (mounted) {
          setState(() {
            _servicesError = 'Please login to load services.';
          });
        }
        return;
      }

      const pageSize = 10;
      final uniqueServices = <Map<String, dynamic>>[];
      final seenIds = <int>{};
      final seenSignatures = <String>{};
      var page = 1;
      var hasMorePages = true;
      const maxPageGuard = 500;
      var loops = 0;

      while (hasMorePages && loops < maxPageGuard) {
        loops += 1;
        final result = await AuthApi.getServices(
          token: token,
          page: page,
          limit: pageSize,
        );

        final pageData = result.data ?? [];
        var addedInThisPage = 0;

        for (final d in pageData) {
          final id = d.id;
          final signature =
              '${(d.name ?? '').trim().toLowerCase()}|${d.price ?? 0}|${d.duration ?? ''}';

          if (id != null) {
            if (seenIds.contains(id)) continue;
            seenIds.add(id);
          } else {
            if (seenSignatures.contains(signature)) continue;
          }

          seenSignatures.add(signature);
          uniqueServices.add({
            'id': d.id,
            'name': d.name ?? '',
            'price': d.price ?? 0,
            'imageUrl': d.imageUrl,
            'category': d.category ?? '',
            'description': d.description ?? '',
            'rating': d.rating,
            'reviewsCount': d.reviewsCount,
            'duration': d.duration,
            'durationUnit': d.durationUnit ?? '',
          });
          addedInThisPage += 1;
        }

        final currentPage = result.pagination?.currentPage ?? page;
        final lastPage = result.pagination?.lastPage;

        if (lastPage != null) {
          hasMorePages = currentPage < lastPage;
          page = currentPage + 1;
        } else {
          hasMorePages = pageData.isNotEmpty && pageData.length >= pageSize;
          page += 1;
        }

        // If the API repeats the same page payload, stop to avoid duplicate loops.
        if (addedInThisPage == 0) {
          hasMorePages = false;
        }
      }

      if (mounted) {
        setState(() {
          _services = uniqueServices;
        });
      }
    } catch (e) {
      if (mounted) {
        setState(() {
          _servicesError = 'Unable to load services. Please try again.';
        });
      }
      debugPrint('[ScheduledBookingsScreen] Failed to load services: $e');
    } finally {
      if (mounted) setState(() => _isLoadingServices = false);
    }
  }

  void _increment(int index) {
    setState(() {
      _selectedServices[index] = 1;
      _selectedMinutes.putIfAbsent(index, () => 30);
    });
  }

  void _decrement(int index) {
    setState(() {
      _selectedServices.remove(index);
      _selectedMinutes.remove(index);
    });
  }

  void _incrementMinutes(int index) {
    setState(() {
      final cur = _selectedMinutes[index] ?? 30;
      if (cur < 90) _selectedMinutes[index] = cur + 30;
    });
  }

  void _decrementMinutes(int index) {
    setState(() {
      final cur = _selectedMinutes[index] ?? 30;
      if (cur > 30) _selectedMinutes[index] = cur - 30;
    });
  }

  int get _totalCount => _selectedServices.length;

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
    int total = 0;
    _selectedServices.forEach((index, qty) {
      if (index < 0 || index >= _services.length) return;
      final basePrice = _asIntPrice(_services[index]['price']);
      final minutes = _selectedMinutes[index] ?? 30;
      final unitPrice = _minuteAdjustedUnitPrice(
        basePrice: basePrice,
        minutes: minutes,
      );
      total += unitPrice * (qty > 0 ? qty : 1);
    });
    return total;
  }

  String get _cartSummaryText {
    if (_selectedServices.isEmpty) return '';
    final firstIndex = _selectedServices.keys.first;
    final minutes = _selectedMinutes[firstIndex] ?? 30;
    final name = firstIndex < _services.length
        ? (_services[firstIndex]['name']?.toString() ?? 'Service')
        : 'Service';
    return '$minutes min ${name.replaceAll('\n', ' ')}';
  }

  Future<void> _goToCart() async {
    final result = await Navigator.push<Map<int, int>>(
      context,
      MaterialPageRoute(
        builder: (_) => CartScreen(
          selectedServices: Map.from(_selectedServices),
          serviceList: _services,
          selectedMinutes: Map.from(_selectedMinutes),
          initialTab: 1, // Scheduled tab
        ),
      ),
    );
    // Sync removals done inside cart back to this screen
    if (mounted && result != null) {
      setState(() {
        _selectedServices
          ..clear()
          ..addAll(result);
        _selectedMinutes.removeWhere(
          (k, _) => !_selectedServices.containsKey(k),
        );
      });
    }
  }

  void _openSelectedServiceDetailFromLavenderBar() {
    if (_selectedServices.isEmpty) return;

    final int serviceIndex = _selectedServices.keys.first;
    if (serviceIndex < 0 || serviceIndex >= _services.length) return;

    final item = _services[serviceIndex];
    final dynamic rawId = item['id'];
    final int serviceId = rawId is int
        ? rawId
        : int.tryParse(rawId?.toString() ?? '') ?? 0;

    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => ServiceDetailScreen(
          selectedMinutes: _selectedMinutes,
          selectedServices: _selectedServices,
          serviceList: _services,
          serviceId: serviceId,
          serviceIndex: serviceIndex,
          initialQty: _selectedServices[serviceIndex] ?? 0,
          onAdd: () => _increment(serviceIndex),
          onRemove: () => _decrement(serviceIndex),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: _primary,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.white),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'Scheduled Bookings',
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            color: Colors.white,
            fontSize: 18,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      body: Stack(
        children: [
          // ── Main scrollable content ──
          _isLoadingServices
              ? Center(child: SpinKitWave(color: const Color(0xFF6E40C9), size: 30.0))
              : _servicesError != null
              ? Center(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 24),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          _servicesError!,
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 14,
                            fontWeight: FontWeight.w600,
                            color: _textDark,
                          ),
                        ),
                        const SizedBox(height: 12),
                        ElevatedButton(
                          onPressed: _loadServices,
                          style: ElevatedButton.styleFrom(
                            backgroundColor: _primary,
                            foregroundColor: Colors.white,
                          ),
                          child: const Text('Retry'),
                        ),
                      ],
                    ),
                  ),
                )
              : _services.isEmpty
              ? Center(
                  child: Text(
                    'No services available right now.',
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: _textDark,
                    ),
                  ),
                )
              : Padding(
                  padding: EdgeInsets.only(bottom: _totalCount > 0 ? 120 : 0),
                  child: CustomScrollView(
                    slivers: [
                      SliverToBoxAdapter(
                        child: Padding(
                          padding: const EdgeInsets.fromLTRB(20, 20, 20, 12),
                          child: Text(
                            'Select Services',
                            style: TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 18,
                              fontWeight: FontWeight.w700,
                              color: _textDark,
                            ),
                          ),
                        ),
                      ),
                      SliverPadding(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        sliver: SliverGrid(
                          delegate: SliverChildBuilderDelegate(
                            (context, index) => _buildServiceItem(index),
                            childCount: _services.length,
                          ),
                          gridDelegate:
                              const SliverGridDelegateWithFixedCrossAxisCount(
                                crossAxisCount: 3,
                                childAspectRatio: 0.75,
                                crossAxisSpacing: 12,
                                mainAxisSpacing: 20,
                              ),
                        ),
                      ),
                      const SliverToBoxAdapter(child: SizedBox(height: 32)),
                    ],
                  ),
                ),

          // ── Floating bottom price + cart bar ──
          if (_totalCount > 0)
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
                                  onTap: _showReviewSheet,
                                  child: const Icon(
                                    Icons.keyboard_arrow_down_rounded,
                                    color: _primary,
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
                                color: _primary,
                                fontWeight: FontWeight.w500,
                              ),
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(width: 10),
                      ElevatedButton(
                        onPressed: _goToCart,
                        style: ElevatedButton.styleFrom(
                          backgroundColor: _primary,
                          padding: const EdgeInsets.symmetric(horizontal: 24),
                          minimumSize: const Size(0, 45),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(28),
                          ),
                          elevation: 0,
                        ),
                        child: Text(
                          'Go to cart',
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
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
            ),
            SizedBox(height: MediaQuery.of(context).viewInsets.bottom) // for keyboard
        ],
      ),
    );
  }

  Widget _buildServiceItem(int index) {
    final qty = _selectedServices[index] ?? 0;
    final isSelected = qty > 0;
    final service = _services[index];
    final imageUrl = service['imageUrl'] as String?;

    return Column(
      children: [
        Expanded(
          child: Stack(
            clipBehavior: Clip.none,
            children: [
              GestureDetector(
                onTap: () => Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => ServiceDetailScreen(
                      selectedMinutes: _selectedMinutes,
                      serviceId: (service['id'] as int?) ?? 0,
                      serviceIndex: index,
                      initialQty: qty,
                      onAdd: () => _increment(index),
                      onRemove: () => _decrement(index),
                      selectedServices: _selectedServices,
                      serviceList: _services,
                    ),
                  ),
                ),
                child: AnimatedContainer(
                  duration: const Duration(milliseconds: 300),
                  width: double.infinity,
                  decoration: BoxDecoration(
                    color: _boxColor,
                    borderRadius: BorderRadius.circular(16),
                    border: isSelected
                        ? Border.all(color: _primary, width: 2)
                        : null,
                  ),
                  child: Center(
                    child: Padding(
                      padding: const EdgeInsets.all(12.0),
                      child: _buildServiceImage(imageUrl),
                    ),
                  ),
                ),
              ),
              Positioned(
                bottom: 8,
                right: 8,
                child: AnimatedSwitcher(
                  duration: const Duration(milliseconds: 300),
                  transitionBuilder: (child, anim) =>
                      ScaleTransition(scale: anim, child: child),
                  child: isSelected
                      ? _buildCounter(index)
                      : _buildAddButton(index),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 8),
        Text(
          service['name'] as String? ?? '',
          textAlign: TextAlign.center,
          maxLines: 2,
          overflow: TextOverflow.ellipsis,
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 11,
            fontWeight: FontWeight.w600,
            color: isSelected ? _primary : _textDark,
            height: 1.2,
          ),
        ),
      ],
    );
  }

  Widget _buildServiceImage(String? imageUrl) {
    if (imageUrl != null && imageUrl.isNotEmpty) {
      return Image.network(
        imageUrl,
        fit: BoxFit.contain,
        errorBuilder: (_, __, ___) => const Icon(
          Icons.cleaning_services_outlined,
          color: _primary,
          size: 40,
        ),
      );
    }
    return const Icon(
      Icons.cleaning_services_outlined,
      color: _primary,
      size: 40,
    );
  }

  Widget _buildAddButton(int index) {
    return GestureDetector(
      key: ValueKey('add_$index'),
      onTap: () => _increment(index),
      child: Container(
        height: 36,
        width: 36,
        decoration: BoxDecoration(
          color: _primaryLight,
          shape: BoxShape.circle,
          boxShadow: [
            BoxShadow(
              color: Colors.black.withOpacity(0.1),
              blurRadius: 6,
              offset: const Offset(0, 2),
            ),
          ],
        ),
        child: const Center(child: Icon(Icons.add, color: _primary, size: 22)),
      ),
    );
  }

  Widget _buildCounter(int index) {
    final minutes = _selectedMinutes[index] ?? 30;
    final canIncrease = minutes < 90;

    return Container(
      key: ValueKey('counter_$index'),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            height: 34,
            padding: const EdgeInsets.symmetric(horizontal: 3),
            decoration: BoxDecoration(
              color: _primary,
              borderRadius: BorderRadius.circular(17),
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
                  onTap: () {
                    if (minutes > 30) {
                      _decrementMinutes(index);
                    } else {
                      _decrement(index);
                    }
                  },
                  child: const Padding(
                    padding: EdgeInsets.symmetric(horizontal: 6.0),
                    child: Icon(Icons.remove, size: 18, color: Colors.white),
                  ),
                ),
                SizedBox(
                  width: 28,
                  child: Center(
                    child: Text(
                      '$minutes',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontSize: 16,
                        fontWeight: FontWeight.w700,
                        color: Colors.white,
                      ),
                    ),
                  ),
                ),
                InkWell(
                  onTap: canIncrease ? () => _incrementMinutes(index) : null,
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 6.0),
                    child: Icon(
                      Icons.add,
                      size: 18,
                      color: canIncrease
                          ? Colors.white
                          : Colors.white.withOpacity(0.45),
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 2),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 1),
            decoration: BoxDecoration(
              color: const Color(0xFFEDEDED),
              borderRadius: BorderRadius.circular(8),
            ),
            child: Text(
              'Minutes',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 9,
                color: Colors.grey[700],
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }

  // ── Review Services bottom sheet ──────────────────────────────────────────
  void _showReviewSheet() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      backgroundColor: Colors.transparent,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (_) => _ReviewSheet(
        selectedServices: Map.from(_selectedServices),
        selectedMinutes: Map.from(_selectedMinutes),
        services: _services,
        primary: _primary,
        primaryLight: _primaryLight,
        textDark: _textDark,
        onMinutesChanged: (index, minutes) {
          setState(() => _selectedMinutes[index] = minutes);
        },
        onGoToCart: _goToCart,
      ),
    );
  }
}

// ── Review Services Sheet ────────────────────────────────────────────────────

class _ReviewSheet extends StatefulWidget {
  final Map<int, int> selectedServices;
  final Map<int, int> selectedMinutes;
  final List<Map<String, dynamic>> services;
  final Color primary;
  final Color primaryLight;
  final Color textDark;
  final void Function(int index, int minutes) onMinutesChanged;
  final VoidCallback? onGoToCart;

  const _ReviewSheet({
    required this.selectedServices,
    required this.selectedMinutes,
    required this.services,
    required this.primary,
    required this.primaryLight,
    required this.textDark,
    required this.onMinutesChanged,
    this.onGoToCart,
  });

  @override
  State<_ReviewSheet> createState() => _ReviewSheetState();
}

class _ReviewSheetState extends State<_ReviewSheet> {
  late Map<int, int> _localMinutes;

  @override
  void initState() {
    super.initState();
    _localMinutes = Map.from(widget.selectedMinutes);
    for (final idx in widget.selectedServices.keys) {
      _localMinutes.putIfAbsent(idx, () => 30);
    }
  }

  void _inc(int index) {
    final cur = _localMinutes[index] ?? 30;
    if (cur < 90) {
      setState(() => _localMinutes[index] = cur + 30);
      widget.onMinutesChanged(index, cur + 30);
    }
  }

  void _dec(int index) {
    final cur = _localMinutes[index] ?? 30;
    if (cur > 30) {
      setState(() => _localMinutes[index] = cur - 30);
      widget.onMinutesChanged(index, cur - 30);
    }
  }

  Widget _serviceImage(int index) {
    final imageUrl = index < widget.services.length
        ? (widget.services[index]['imageUrl'] as String?)
        : null;
    if (imageUrl != null && imageUrl.isNotEmpty) {
      return Image.network(
        imageUrl,
        width: 48,
        height: 48,
        fit: BoxFit.contain,
        errorBuilder: (_, __, ___) => Icon(
          Icons.image_not_supported_outlined,
          color: widget.primary,
          size: 32,
        ),
      );
    }
    return Icon(
      Icons.image_not_supported_outlined,
      color: widget.primary,
      size: 32,
    );
  }

  @override
  Widget build(BuildContext context) {
    final selectedIndices = widget.selectedServices.keys.toList()..sort();
    final total = widget.selectedServices.values.fold(0, (s, v) => s + v);

    return Container(
      decoration: const BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      padding: const EdgeInsets.fromLTRB(20, 16, 20, 24),
      child: Column(
        mainAxisSize: MainAxisSize.max,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // drag handle
          Center(
            child: Container(
              width: 40,
              height: 4,
              margin: const EdgeInsets.only(bottom: 16),
              decoration: BoxDecoration(
                color: const Color(0xFFDDDDDD),
                borderRadius: BorderRadius.circular(2),
              ),
            ),
          ),

          // header
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'Review Services',
                style: TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 18,
                  fontWeight: FontWeight.w700,
                  color: widget.textDark,
                ),
              ),
              GestureDetector(
                onTap: () => Navigator.pop(context),
                child: Container(
                  padding: const EdgeInsets.all(6),
                  decoration: const BoxDecoration(
                    shape: BoxShape.circle,
                    color: Color(0xFFEEEEEE),
                  ),
                  child: const Icon(Icons.close, size: 18, color: Colors.grey),
                ),
              ),
            ],
          ),
          const SizedBox(height: 16),

          // services card - scrollable
          Expanded(
            child: Container(
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: const Color(0xFFEEEEEE)),
                boxShadow: const [
                  BoxShadow(
                    color: Color(0x0A000000),
                    blurRadius: 8,
                    offset: Offset(0, 2),
                  ),
                ],
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Padding(
                    padding: const EdgeInsets.fromLTRB(16, 14, 16, 0),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          'Scheduled booking',
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 14,
                            fontWeight: FontWeight.w700,
                            color: widget.textDark,
                          ),
                        ),
                        Text(
                          '$total ${total == 1 ? 'service' : 'services'}',
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 12,
                            fontWeight: FontWeight.w500,
                            color: Colors.grey,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const Divider(height: 20, indent: 16, endIndent: 16),
                  Expanded(
                    child: ListView.separated(
                      shrinkWrap: true,
                      physics: const AlwaysScrollableScrollPhysics(),
                      itemCount: selectedIndices.length,
                      separatorBuilder: (_, __) =>
                          const Divider(height: 1, indent: 16, endIndent: 16),
                      itemBuilder: (_, pos) {
                        final idx = selectedIndices[pos];
                        final service = idx < widget.services.length
                            ? widget.services[idx]
                            : <String, dynamic>{};
                        final name = (service['name'] as String? ?? 'Service')
                            .replaceAll('\n', ' ');
                        final price = service['price'];
                        final minutes = _localMinutes[idx] ?? 30;

                        return Padding(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 16,
                            vertical: 12,
                          ),
                          child: Row(
                            children: [
                              // thumbnail
                              Container(
                                width: 56,
                                height: 56,
                                decoration: BoxDecoration(
                                  color: const Color(0xFFF3EAFF),
                                  borderRadius: BorderRadius.circular(12),
                                ),
                                padding: const EdgeInsets.all(6),
                                child: _serviceImage(idx),
                              ),
                              const SizedBox(width: 12),
                              // name + price
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      name,
                                      maxLines: 2,
                                      overflow: TextOverflow.ellipsis,
                                      style: TextStyle(
                                        fontFamily: 'CenturyGothic',
                                        fontSize: 13,
                                        fontWeight: FontWeight.w600,
                                        color: widget.textDark,
                                      ),
                                    ),
                                    if (price != null) ...[
                                      const SizedBox(height: 2),
                                      Text(
                                        '₹$price',
                                        style: TextStyle(
                                          fontFamily: 'CenturyGothic',
                                          fontSize: 12,
                                          fontWeight: FontWeight.w600,
                                          color: widget.primary,
                                        ),
                                      ),
                                    ],
                                  ],
                                ),
                              ),
                              const SizedBox(width: 8),
                              // minutes counter
                              _buildMinutesCounter(idx, minutes),
                            ],
                          ),
                        );
                      },
                    ),
                  ),
                  const SizedBox(height: 8),
                ],
              ),
            ),
          ),
          const SizedBox(height: 20),

          // Go to cart button
          SizedBox(
            width: double.infinity,
            child: ElevatedButton(
              onPressed: () {
                Navigator.pop(context); // Close the bottom sheet
                WidgetsBinding.instance.addPostFrameCallback((_) {
                  widget.onGoToCart
                      ?.call(); // Navigate to cart after pop animation
                });
              },
              style: ElevatedButton.styleFrom(
                backgroundColor: widget.primary,
                padding: const EdgeInsets.symmetric(
                  horizontal: 25,
                  vertical: 14,
                ),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(25),
                ),
                elevation: 0,
              ),
              child: Text(
                'Go to cart',
                style: TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: Colors.white,
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildMinutesCounter(int index, int minutes) {
    final canDec = minutes > 30;
    final canInc = minutes < 90;
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(
          height: 40,
          decoration: BoxDecoration(
            color: widget.primaryLight,
            borderRadius: BorderRadius.circular(20),
            border: Border.all(
              color: widget.primary.withOpacity(0.35),
              width: 1.2,
            ),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              GestureDetector(
                onTap: canDec ? () => _dec(index) : null,
                child: Container(
                  width: 36,
                  height: 40,
                  alignment: Alignment.center,
                  child: Icon(
                    Icons.remove,
                    size: 18,
                    color: canDec
                        ? widget.primary
                        : widget.primary.withOpacity(0.25),
                  ),
                ),
              ),
              Container(
                constraints: const BoxConstraints(minWidth: 32),
                alignment: Alignment.center,
                child: Text(
                  '$minutes',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 15,
                    fontWeight: FontWeight.w700,
                    color: widget.primary,
                  ),
                ),
              ),
              GestureDetector(
                onTap: canInc ? () => _inc(index) : null,
                child: Container(
                  width: 36,
                  height: 40,
                  alignment: Alignment.center,
                  child: Icon(
                    Icons.add,
                    size: 18,
                    color: canInc
                        ? widget.primary
                        : widget.primary.withOpacity(0.25),
                  ),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 3),
        Text(
          'Minutes',
          style: TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 10,
            color: Colors.grey,
          ),
        ),
      ],
    );
  }
}
