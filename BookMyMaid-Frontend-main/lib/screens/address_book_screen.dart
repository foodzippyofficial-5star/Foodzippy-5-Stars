import 'package:flutter/material.dart';
// using app's CenturyGothic via TextStyle
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/list_addressmodels.dart';
import 'package:maid_app/screens/address_details_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';
import 'package:shared_preferences/shared_preferences.dart';

class AddressBookScreen extends StatefulWidget {
  final int? selectedAddressId;
  const AddressBookScreen({super.key, this.selectedAddressId});

  @override
  State<AddressBookScreen> createState() => _AddressBookScreenState();
}

class _AddressBookScreenState extends State<AddressBookScreen> {
  final Color primaryPurple = const Color(0xFF7D42F1);
  final Color scaffoldBg = const Color(0xFFF5F7FB);

  List<Datum> _addresses = [];
  bool _isLoading = false;
  int? _deletingAddressId;
  int? _selectedAddressId;

  @override
  void initState() {
    super.initState();
    _selectedAddressId = widget.selectedAddressId;
    _loadAddresses();
  }

  Future<void> _loadAddresses() async {
    setState(() => _isLoading = true);
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final result = await AuthApi.getAddresses(token: token);
      if (mounted) setState(() => _addresses = result.data ?? []);
    } catch (e) {
      debugPrint('[AddressBook] Failed to load addresses: $e');
    } finally {
      if (mounted) setState(() => _isLoading = false);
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

  Future<void> _promoteFallbackConfirmedAddress() async {
    final prefs = await SharedPreferences.getInstance();
    if (_addresses.isEmpty) {
      await prefs.remove('confirmed_address');
      return;
    }

    final fallbackAddress = _formatAddress(_addresses.first).trim();
    if (fallbackAddress.isEmpty) {
      await prefs.remove('confirmed_address');
      return;
    }

    await prefs.setString('confirmed_address', fallbackAddress);
  }

  Future<void> _confirmAndDeleteAddress(Datum addr) async {
    final addressId = addr.id;
    if (addressId == null) return;

    final shouldDelete = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('Delete address?'),
        content: const Text('Do you want to delete this address?'),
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
    if (token == null || token.isEmpty) return;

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
            success ? 'Address deleted' : (result['message'] ?? 'Failed'),
          ),
          backgroundColor: success ? Colors.green : Colors.red,
        ),
      );
      if (success) {
        final deletedAddress = _formatAddress(addr);
        final prefs = await SharedPreferences.getInstance();
        final stored = (prefs.getString('confirmed_address') ?? '').trim();
        final wasConfirmedAddress =
            stored.isNotEmpty &&
            _normalizeAddressForCompare(stored) ==
                _normalizeAddressForCompare(deletedAddress);

        setState(() => _addresses.removeWhere((a) => a.id == addressId));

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

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: scaffoldBg,
      body: Stack(
        children: [
          Column(
            children: [
              Container(height: 280, color: primaryPurple),
              Expanded(child: Container(color: scaffoldBg)),
            ],
          ),
          AppSafeArea(
            child: SingleChildScrollView(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const SizedBox(height: 16),
                  Row(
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
                        "My Addresses",
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 30),

                  // Add Address Button
                  GestureDetector(
                    onTap: () async {
                      await Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (_) => const AddressDetailsScreen(),
                        ),
                      );
                      _loadAddresses();
                    },
                    child: Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 16,
                        vertical: 14,
                      ),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Row(
                            children: [
                              Icon(Icons.add, color: primaryPurple, size: 24),
                              const SizedBox(width: 12),
                              Text(
                                "Add Address",
                                style: const TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  color: Color(0xFF7D42F1),
                                  fontSize: 15,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                            ],
                          ),
                          Icon(Icons.chevron_right, color: Colors.grey[400]),
                        ],
                      ),
                    ),
                  ),

                  const SizedBox(height: 24),

                  Text(
                    "SAVED ADDRESSES",
                    style: TextStyle(
                      fontFamily: 'CenturyGothic',
                      color: Colors.white.withOpacity(0.95),
                      fontSize: 13,
                      fontWeight: FontWeight.w600,
                      letterSpacing: 0.5,
                    ),
                  ),

                  const SizedBox(height: 12),

                  if (_isLoading)
                    Center(
                      child: Padding(
                        padding: const EdgeInsets.symmetric(vertical: 24),
                        child: SpinKitWave(color: Colors.white, size: 30.0),
                      ),
                    )
                  else if (_addresses.isEmpty)
                    Padding(
                      padding: const EdgeInsets.symmetric(vertical: 16),
                      child: Text(
                        'No saved addresses yet.',
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white70,
                          fontSize: 13,
                        ),
                      ),
                    )
                  else
                    ...List.generate(_addresses.length, (i) {
                      final addr = _addresses[i];
                      return Padding(
                        padding: EdgeInsets.only(
                          bottom: i < _addresses.length - 1 ? 12 : 0,
                        ),
                        child: GestureDetector(
                          onTap: () {
                            setState(() => _selectedAddressId = addr.id);
                            Navigator.pop(context, addr);
                          },
                          child: _buildAddressCard(addr),
                        ),
                      );
                    }),

                  const SizedBox(height: 30),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  @override
  void dispose() {
    super.dispose();
  }

  Widget _buildAddressCard(Datum addr) {
    final label = addr.label ?? 'Address';
    final address = _formatAddress(addr);
    final isDeleting = _deletingAddressId == addr.id;
    final isSelected = _selectedAddressId == addr.id;

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        border: isSelected ? Border.all(color: primaryPurple, width: 2) : null,
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.08),
            blurRadius: 15,
            offset: const Offset(0, 5),
          ),
        ],
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: Colors.grey[100],
              borderRadius: BorderRadius.circular(8),
            ),
            child: Icon(Icons.location_on, color: Colors.grey[600], size: 24),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  label,
                  style: const TextStyle(
                    fontFamily: 'CenturyGothic',
                    color: Colors.black87,
                    fontSize: 16,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  address.isNotEmpty ? address : 'No details available',
                  style: const TextStyle(
                    fontFamily: 'CenturyGothic',
                    color: Colors.grey,
                    fontSize: 13,
                    height: 1.5,
                    fontWeight: FontWeight.w400,
                  ),
                ),
                const SizedBox(height: 16),
                Row(
                  children: [
                    GestureDetector(
                      onTap: () async {
                        await Navigator.push(
                          context,
                          MaterialPageRoute(
                            builder: (_) =>
                                AddressDetailsScreen(existingAddress: addr),
                          ),
                        );
                        _loadAddresses();
                      },
                      child: Text(
                        "EDIT",
                        style: const TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Color(0xFF7D42F1),
                          fontSize: 12,
                          fontWeight: FontWeight.w700,
                          letterSpacing: 0.5,
                        ),
                      ),
                    ),
                    const Spacer(),
                    InkWell(
                      onTap: isDeleting
                          ? null
                          : () => _confirmAndDeleteAddress(addr),
                      borderRadius: BorderRadius.circular(20),
                      child: Padding(
                        padding: const EdgeInsets.all(4),
                        child: isDeleting
                            ? SpinKitWave(
                                color: const Color(0xFFE31E9D),
                                size: 16.0,
                              )
                            : const Icon(
                                Icons.delete_outline,
                                size: 20,
                                color: Colors.red,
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
    );
  }
}
