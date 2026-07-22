import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/widgets/cart_common_widgets.dart';

class ScheduledTab extends StatefulWidget {
  final Map<int, int> items;
  final List<Map<String, dynamic>> services;
  final Function(int, int) onChangeQty;
  final Function(int)? onRemoveService;
  final VoidCallback? onAddMoreServices;
  final VoidCallback? onClearCart;
  final double subtotal;
  final double gst;
  final double total;
  final String? selectedTimeSlot;
  final DateTime? selectedDate;
  final VoidCallback? onChangeSlot;
  final String? addressLabel;
  final String? addressDetails;
  final String? contactName;
  final String? contactPhone;
  final VoidCallback? onChangeAddress;
  final Map<int, int>? minutesMap;
  final Function(int, int)? onChangeMinutes;
  final String? appliedCoupon;
  final Function(Map<String, dynamic>)? onCouponApplied;
  final double couponDiscount;
  final VoidCallback? onCouponRemoved;
  final List<int> tipOptions;
  final int selectedTipAmount;
  final ValueChanged<int> onSelectTip;

  const ScheduledTab({
    super.key,
    required this.items,
    required this.services,
    required this.onChangeQty,
    this.onRemoveService,
    this.onAddMoreServices,
    this.onClearCart,
    required this.subtotal,
    required this.gst,
    required this.total,
    this.selectedTimeSlot,
    this.selectedDate,
    this.onChangeSlot,
    this.addressLabel,
    this.addressDetails,
    this.contactName,
    this.contactPhone,
    this.onChangeAddress,
    this.minutesMap,
    this.onChangeMinutes,
    this.appliedCoupon,
    this.onCouponApplied,
    this.couponDiscount = 0,
    this.onCouponRemoved,
    required this.tipOptions,
    required this.selectedTipAmount,
    required this.onSelectTip,
  });

  @override
  State<ScheduledTab> createState() => _ScheduledTabState();
}

class _ScheduledTabState extends State<ScheduledTab> {
  static const int _pageSize = 10;

  final Map<int, Map<String, dynamic>> _servicesById = {};
  Set<int> _requiredServiceIds = <int>{};

  int _nextPage = 1;
  int _lastPage = 1;
  bool _hasMorePages = true;
  bool _isLoadingServices = false;

  @override
  void initState() {
    super.initState();
    _requiredServiceIds = _extractRequiredServiceIds();
    _loadRequiredServicesWithPagination();
  }

  @override
  void didUpdateWidget(covariant ScheduledTab oldWidget) {
    super.didUpdateWidget(oldWidget);

    final nextRequiredIds = _extractRequiredServiceIds();
    if (_sameIdSet(nextRequiredIds, _requiredServiceIds)) {
      return;
    }

    _requiredServiceIds = nextRequiredIds;

    if (!_isAllRequiredResolved() && !_isLoadingServices) {
      _loadRequiredServicesWithPagination();
    }
  }

  Set<int> _extractRequiredServiceIds() {
    final ids = <int>{};
    for (final key in widget.items.keys) {
      final id = _serviceIdForItemKey(key);
      if (id != null) ids.add(id);
    }
    return ids;
  }

  bool _sameIdSet(Set<int> a, Set<int> b) {
    if (a.length != b.length) return false;
    for (final id in a) {
      if (!b.contains(id)) return false;
    }
    return true;
  }

  bool _isAllRequiredResolved() {
    if (_requiredServiceIds.isEmpty) return true;
    for (final id in _requiredServiceIds) {
      if (!_servicesById.containsKey(id)) return false;
    }
    return true;
  }

  int? _serviceIdForItemKey(int key) {
    final localService = key >= 0 && key < widget.services.length
        ? widget.services[key]
        : null;

    final fromService = _toInt(localService?['id']);
    if (fromService != null) return fromService;

    // If this key points to a local list index but has no id, don't guess.
    if (key >= 0 && key < widget.services.length) {
      return null;
    }

    // Supports maps where item keys are service IDs directly.
    return key;
  }

  Future<void> _loadRequiredServicesWithPagination() async {
    if (_isAllRequiredResolved() || !_hasMorePages || _isLoadingServices) {
      return;
    }

    try {
      if (mounted) {
        setState(() => _isLoadingServices = true);
      } else {
        _isLoadingServices = true;
      }

      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) {
        return;
      }

      while (_hasMorePages && !_isAllRequiredResolved()) {
        final result = await AuthApi.getServices(
          token: token,
          limit: _pageSize,
          page: _nextPage,
        );

        for (final service in result.data ?? []) {
          final id = service.id;
          if (id == null) continue;
          _servicesById[id] = {
            'id': service.id,
            'name': service.name ?? '',
            'price': service.price ?? 0,
            'duration': service.duration,
          };
        }

        final currentPage = result.pagination?.currentPage ?? _nextPage;
        final lastPage = result.pagination?.lastPage;

        if (lastPage != null) {
          _lastPage = lastPage;
          _hasMorePages = currentPage < _lastPage;
        } else {
          _hasMorePages = (result.data ?? []).length >= _pageSize;
        }

        _nextPage = currentPage + 1;

        if (!mounted) return;
        setState(() {});
      }
    } catch (e) {
      debugPrint('[ScheduledTab] Failed to load paginated services: $e');
    } finally {
      if (mounted) {
        setState(() => _isLoadingServices = false);
      } else {
        _isLoadingServices = false;
      }
    }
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

  int? _toInt(dynamic raw) {
    if (raw is int) return raw;
    if (raw is String) return int.tryParse(raw);
    return null;
  }

  Map<String, dynamic>? _resolveService(int key) {
    final serviceId = _serviceIdForItemKey(key);
    if (serviceId == null) return null;
    return _servicesById[serviceId];
  }

  @override
  Widget build(BuildContext context) {
    int totalServices = widget.items.values.fold(0, (sum, item) => sum + item);
    final useMinutes =
        widget.onChangeMinutes != null && widget.minutesMap != null;
    final normalizedAppliedCoupon = (widget.appliedCoupon ?? '').trim();
    final hasAppliedCoupon = normalizedAppliedCoupon.isNotEmpty;

    return SingleChildScrollView(
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'Review booking',
                style: GoogleFonts.inter(
                  fontSize: 18,
                  fontWeight: FontWeight.bold,
                ),
              ),
              Row(
                children: [
                  Text(
                    '$totalServices services',
                    style: GoogleFonts.inter(
                      color: Colors.grey[600],
                      fontSize: 14,
                    ),
                  ),
                  const SizedBox(width: 8),
                  GestureDetector(
                    onTap: widget.onClearCart,
                    child: Container(
                      padding: const EdgeInsets.all(6),
                      decoration: BoxDecoration(
                        color: Colors.red.shade50,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Icon(
                        Icons.delete_outline,
                        size: 18,
                        color: Colors.red.shade400,
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: 16),

          ...widget.items.keys.map((key) {
            final qty = widget.items[key]!;
            final service = _resolveService(key);
            if (service == null) {
              return const SizedBox.shrink();
            }

            final mins = widget.minutesMap?[key] ?? 30;
            final basePrice = _asIntPrice(service['price']);
            final displayPrice = useMinutes
                ? _minuteAdjustedUnitPrice(basePrice: basePrice, minutes: mins)
                : basePrice;

            return ServiceItemCard(
              name: (service['name'] ?? '').toString(),
              price: displayPrice,
              quantity: useMinutes ? mins : qty,
              showAsMinutes: useMinutes,
              onDelete: widget.onRemoveService != null
                  ? () => widget.onRemoveService!(key)
                  : null,
              onAdd: useMinutes
                  ? () => widget.onChangeMinutes!(key, 1)
                  : () => widget.onChangeQty(key, 1),
              onRemove: useMinutes
                  ? () => widget.onChangeMinutes!(key, -1)
                  : () => widget.onChangeQty(key, -1),
            );
          }).toList(),

          if (_isLoadingServices)
            const Padding(
              padding: EdgeInsets.only(bottom: 8),
              child: LinearProgressIndicator(minHeight: 2),
            ),

          const SizedBox(height: 8),
          GestureDetector(
            onTap: widget.onAddMoreServices,
            child: Text(
              'Missed something? Add more services 🤔',
              style: GoogleFonts.inter(
                color: kPrimaryColor,
                fontWeight: FontWeight.w500,
                fontSize: 14,
              ),
            ),
          ),

          const SizedBox(height: 16),
          CouponCard(
            orderAmount: widget.total,
            appliedCoupon: widget.appliedCoupon,
            onCouponApplied: widget.onCouponApplied,
            onCouponRemoved: widget.onCouponRemoved,
          ),

          const SizedBox(height: 16),
          AddressDetailsCard(
            scheduledFor:
                widget.selectedTimeSlot != null && widget.selectedDate != null
                ? _formatScheduledFor(
                    widget.selectedDate!,
                    widget.selectedTimeSlot!,
                  )
                : null,
            onChangeSlot: widget.onChangeSlot,
            addressLabel: widget.addressLabel,
            addressDetails: widget.addressDetails,
            contactName: widget.contactName,
            contactPhone: widget.contactPhone,
            onChangeAddress: widget.onChangeAddress,
          ),

          const SizedBox(height: 12),
          TipSection(
            options: widget.tipOptions,
            selectedAmount: widget.selectedTipAmount,
            onSelect: widget.onSelectTip,
          ),

          const SizedBox(height: 16),
          if (hasAppliedCoupon) ...[
            AppliedCouponSummary(couponCode: normalizedAppliedCoupon),
            const SizedBox(height: 12),
          ],
          BillDetailsCard(
            subtotal: widget.subtotal,
            gst: widget.gst,
            total: widget.total,
            discount: widget.couponDiscount,
            tipAmount: widget.selectedTipAmount.toDouble(),
            appliedCouponCode: widget.appliedCoupon,
          ),

          const SizedBox(height: 100),
        ],
      ),
    );
  }

  String _formatScheduledFor(DateTime date, String timeSlot) {
    final now = DateTime.now();
    final today = DateTime(now.year, now.month, now.day);
    final tomorrow = today.add(const Duration(days: 1));
    final d = DateTime(date.year, date.month, date.day);
    const months = [
      'Jan',
      'Feb',
      'Mar',
      'Apr',
      'May',
      'Jun',
      'Jul',
      'Aug',
      'Sep',
      'Oct',
      'Nov',
      'Dec',
    ];
    String dayLabel;
    if (d == today) {
      dayLabel = 'Today';
    } else if (d == tomorrow) {
      dayLabel = 'Tomorrow';
    } else {
      dayLabel = '${date.day} ${months[date.month - 1]}';
    }
    return '$dayLabel at $timeSlot';
  }
}
