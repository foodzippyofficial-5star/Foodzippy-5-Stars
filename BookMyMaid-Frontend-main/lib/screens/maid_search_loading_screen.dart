import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter_svg/flutter_svg.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/booking_confirmed_screen.dart';
import 'package:maid_app/screens/home_screen.dart';

class MaidSearchLoadingScreen extends StatefulWidget {
  final double totalAmount;
  final String address;
  final String serviceTime;
  final int? bookingId;

  const MaidSearchLoadingScreen({
    super.key,
    required this.totalAmount,
    this.address = '',
    this.serviceTime = '',
    this.bookingId,
  });

  @override
  State<MaidSearchLoadingScreen> createState() =>
      _MaidSearchLoadingScreenState();
}

class _MaidSearchLoadingScreenState extends State<MaidSearchLoadingScreen>
    with SingleTickerProviderStateMixin {
  late AnimationController _animationController;
  double _progress = 0.0;
  String _searchMessage = 'Finding maids nearby...';
  int _nearbyCount = 0;
  double _selectedTip = 0;
  bool _findPartnerCalled = false;
  bool _isPollingStatus = false;
  bool _hasNavigated = false;
  bool _hasTimedOut = false;
  bool _hasShownTimeoutDialog = false;
  static const Color _primaryColor = Color.fromARGB(255, 62, 18, 150);
  static const String _maidTiredAsset = 'assets/images/maid_tired.svg';
  Timer? _countdownTimer;
  int _remainingSeconds = 300;

  static const Set<String> _waitingStatuses = {
    'pending',
    'finding',
    'searching',
    'requested',
    'queued',
    'waiting',
  };

  static const Set<String> _confirmedStatuses = {
    'accepted',
    'confirmed',
    'partner_assigned',
    'assigned',
    'in_progress',
    'completed',
  };

  @override
  void initState() {
    super.initState();
    _animationController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 3),
    );

    _animationController.addListener(() {
      if (mounted) setState(() => _progress = _animationController.value);
    });

    _animationController.addStatusListener((status) {
      if (status == AnimationStatus.completed) {
        _onLoaderCycleCompleted();
      }
    });

    _startCountdown();

    // Start one cycle and refresh booking status whenever loader reaches end.
    _animationController.forward(from: 0);
    _callFindPartner();
  }

  void _startCountdown() {
    _countdownTimer?.cancel();
    _remainingSeconds = 300;
    _countdownTimer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (!mounted) return;
      final nextValue = _remainingSeconds - 1;
      setState(() {
        _remainingSeconds = nextValue;
      });
      if (nextValue <= 0) {
        timer.cancel();
        _handleTimeout();
      }
    });
  }

  String _formatCountdown(int totalSeconds) {
    final minutes = (totalSeconds ~/ 60).toString().padLeft(2, '0');
    final seconds = (totalSeconds % 60).toString().padLeft(2, '0');
    return '$minutes:$seconds';
  }

  Future<void> _onLoaderCycleCompleted() async {
    if (!mounted || _hasNavigated || _hasTimedOut) return;
    if (!_findPartnerCalled) {
      await _callFindPartner();
    } else {
      await _pollStatus();
    }
    if (!mounted || _hasNavigated || _hasTimedOut) return;
    _animationController.forward(from: 0);
  }

  bool _isApiSuccess(Map<String, dynamic> response) {
    final success = response['success'];
    if (success is bool) return success;

    final status = response['status']?.toString().trim().toLowerCase();
    return status == 'success' || status == 'ok';
  }

  Map<String, dynamic> _extractPayload(Map<String, dynamic> response) {
    final rawData = response['data'];
    if (rawData is Map<String, dynamic>) return rawData;
    if (rawData is Map) return Map<String, dynamic>.from(rawData);
    return response;
  }

  String _extractStatus(Map<String, dynamic> payload) {
    final raw = payload['status'] ?? payload['booking_status'] ?? '';
    return raw.toString().trim().toLowerCase();
  }

  Future<void> _callFindPartner() async {
    if (_findPartnerCalled) return;

    if (widget.bookingId == null) {
      if (mounted) {
        setState(() {
          _searchMessage = 'Waiting for booking details...';
        });
      }
      return;
    }

    try {
      final token = await AuthStorage.getUserToken();
      if (token == null) {
        if (mounted) {
          setState(() => _searchMessage = 'Please log in again');
        }
        return;
      }

      final response = await AuthApi.findPartner(
        token: token,
        bookingId: widget.bookingId!,
      );

      if (!mounted) return;
      _findPartnerCalled = true;

      if (_isApiSuccess(response)) {
        final data = _extractPayload(response);
        setState(() {
          final nearbyRaw = data['nearby_partners_count'] ?? 0;
          _nearbyCount = nearbyRaw is num ? nearbyRaw.toInt() : 0;
          _searchMessage = _nearbyCount > 0
              ? 'Found $_nearbyCount partners nearby...'
              : 'Searching for partners...';
        });
        await _pollStatus();
      } else {
        final apiMessage = (response['message'] ?? 'Search failed').toString();
        final normalized = apiMessage.toLowerCase();
        final canKeepPolling =
            normalized.contains('already') ||
            normalized.contains('finding') ||
            normalized.contains('pending');

        if (mounted) {
          setState(() {
            _searchMessage = canKeepPolling
                ? 'Searching for partners...'
                : apiMessage;
          });
        }

        if (canKeepPolling) {
          await _pollStatus();
        }
      }
    } catch (e) {
      print('[MaidSearch] findPartner error: $e');
      if (mounted) {
        setState(() => _searchMessage = 'Error searching for partners');
      }
    }
  }

  Future<void> _pollStatus() async {
    if (widget.bookingId == null ||
        _isPollingStatus ||
        _hasNavigated ||
        _hasTimedOut) {
      return;
    }

    _isPollingStatus = true;

    try {
      final token = await AuthStorage.getUserToken();
      if (token == null) return;

      final response = await AuthApi.pollBookingStatus(
        token: token,
        bookingId: widget.bookingId!,
      );

      if (!mounted) return;

      final isSuccess = _isApiSuccess(response);
      if (isSuccess) {
        final data = _extractPayload(response);
        final status = _extractStatus(data);
        final nearbyRaw = data['nearby_partners_count'] ?? data['nearby_count'];
        final nearbyCount = nearbyRaw is num ? nearbyRaw.toInt() : _nearbyCount;

        if (_waitingStatuses.contains(status)) {
          setState(() {
            _nearbyCount = nearbyCount;
            _searchMessage = nearbyCount > 0
                ? 'Found $nearbyCount partners nearby...'
                : 'Waiting for partner to accept...';
          });
        } else if (_confirmedStatuses.contains(status)) {
          await _handlePartnerConfirmed();
        } else if (status == 'cancelled' || status == 'rejected') {
          _animationController.stop();
          if (mounted) {
            ScaffoldMessenger.of(context).showSnackBar(
              const SnackBar(
                content: Text('Booking was cancelled'),
                backgroundColor: Colors.red,
              ),
            );
            Navigator.pop(context);
          }
        } else {
          setState(() {
            _searchMessage = status.isNotEmpty
                ? 'Booking status: $status'
                : 'Searching for partners...';
          });
        }
      } else if (mounted) {
        final message = (response['message'] ?? '').toString().trim();
        setState(() {
          _searchMessage = message.isNotEmpty
              ? message
              : 'Waiting for partner to accept...';
        });
      }
    } catch (e) {
      print('[MaidSearch] pollStatus error: $e');
    } finally {
      _isPollingStatus = false;
    }
  }

  Future<void> _handlePartnerConfirmed() async {
    if (_hasNavigated || _hasTimedOut) return;
    _hasNavigated = true;
    _animationController.stop();
    if (mounted) {
      setState(() {
        _searchMessage = 'Partner found!';
        _progress = 1.0;
      });
    }
    await Future.delayed(const Duration(milliseconds: 350));
    if (mounted) _navigateToConfirmed();
  }

  void _navigateToConfirmed() {
    if (_hasNavigated == false) {
      _hasNavigated = true;
    }
    Navigator.pushReplacement(
      context,
      MaterialPageRoute(
        builder: (context) => BookingConfirmedScreen(
          totalAmount: widget.totalAmount,
          bookingId: widget.bookingId,
        ),
      ),
    );
  }

  Future<void> _addTip(double amount) async {
    if (widget.bookingId == null) return;

    setState(() => _selectedTip = amount);

    try {
      final token = await AuthStorage.getUserToken();
      if (token == null) return;

      final response = await AuthApi.addTip(
        token: token,
        bookingId: widget.bookingId!,
        tipAmount: amount,
      );

      if (!mounted) return;

      if (response['success'] == true) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('₹${amount.toInt()} tip added!'),
            backgroundColor: const Color(0xFF7D42F1),
          ),
        );
      }
    } catch (e) {
      print('[MaidSearch] addTip error: $e');
    }
  }

  Future<void> _handleTimeout() async {
    if (!mounted || _hasTimedOut) return;
    _hasTimedOut = true;
    _animationController.stop();
    if (mounted) {
      setState(() {
        _searchMessage = 'No partners available right now';
        _progress = 1.0;
      });
    }
    await _showTimeoutDialog();
  }

  Future<void> _showTimeoutDialog() async {
    if (!mounted || _hasShownTimeoutDialog) return;
    _hasShownTimeoutDialog = true;
    final rootContext = context;
    await showDialog<void>(
      context: rootContext,
      barrierDismissible: true,
      builder: (dialogContext) {
        return Dialog(
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(20),
          ),
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                SvgPicture.asset( 
                  _maidTiredAsset,
                  width: 200,
                  height: 150,
                ),
                const SizedBox(height: 16),
                const Text(
                  'Oops! Maid seems busy',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 16,
                    fontWeight: FontWeight.w700, 
                    color: Colors.black87,
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  'Book again later.',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 13,
                    color: Colors.grey[700],
                  ),
                ),
                const SizedBox(height: 16),
                SizedBox(
                  width: double.infinity,
                  child: ElevatedButton(
                    onPressed: () {
                      Navigator.of(dialogContext).pop();
                      _restartSearch();
                    },
                    style: ElevatedButton.styleFrom(
                      backgroundColor: _primaryColor,
                      padding: const EdgeInsets.symmetric(vertical: 12),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(10),
                      ),
                      elevation: 0,
                    ),
                    child: const Text(
                      'Try again',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                ),
                const SizedBox(height: 10),
                SizedBox(
                  width: double.infinity,
                  child: OutlinedButton(
                    onPressed: () {
                      Navigator.of(dialogContext).pop();
                      _goToHome();
                    },
                    style: OutlinedButton.styleFrom(
                      side: const BorderSide(color: _primaryColor),
                      padding: const EdgeInsets.symmetric(vertical: 12),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(10),
                      ),
                    ),
                    child: const Text(
                      'Go back to home screen',
                      style: TextStyle(
                        fontFamily: 'CenturyGothic',
                        fontWeight: FontWeight.w700,
                        color: _primaryColor,
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
  }

  void _restartSearch() {
    if (!mounted) return;
    setState(() {
      _hasTimedOut = false;
      _hasShownTimeoutDialog = false;
      _findPartnerCalled = false;
      _isPollingStatus = false;
      _nearbyCount = 0;
      _searchMessage = 'Finding maids nearby...';
      _progress = 0.0;
    });
    _startCountdown();
    _animationController.forward(from: 0);
    _callFindPartner();
  }

  void _goToHome() {
    if (!mounted) return;
    _animationController.stop();
    _countdownTimer?.cancel();
    Navigator.of(context).pushAndRemoveUntil(
      MaterialPageRoute(builder: (_) => const HomeScreen()),
      (route) => false,
    );
  }

  @override
  void dispose() {
    _countdownTimer?.cancel();
    _animationController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color.fromARGB(255, 240, 231, 255),
      body: SafeArea(
        child: Center(
          child: Padding(
            padding: const EdgeInsets.all(24.0),
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                const Spacer(),
                // Main Card
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(24),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(20),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(0.08),
                        blurRadius: 20,
                        offset: const Offset(0, 4),
                      ),
                    ],
                  ),
                  child: Column(
                    children: [
                      // Title
                      Text(
                        'Maid Service requested',
                        style: TextStyle(fontFamily: 'CenturyGothic', 
                          fontSize: 18,
                          fontWeight: FontWeight.w700,
                          color: Colors.black87,
                        ),
                      ),
                      const SizedBox(height: 8),
                      Text(
                        _searchMessage,
                        style: TextStyle(fontFamily: 'CenturyGothic', 
                          fontSize: 13,
                          color: Colors.grey[600],
                        ),
                      ),
                      const SizedBox(height: 24),

                      // Progress Bar
                      ClipRRect(
                        borderRadius: BorderRadius.circular(10),
                        child: LinearProgressIndicator(
                          value: _progress,
                          backgroundColor: Colors.grey[200],
                          valueColor: const AlwaysStoppedAnimation<Color>(
                            _primaryColor,
                          ),
                          minHeight: 8,
                        ),
                      ),
                      const SizedBox(height: 12),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(
                            Icons.access_time,
                            color: _primaryColor.withOpacity(0.2),
                            size: 18,
                          ),
                          const SizedBox(width: 8),
                          Text(
                            _formatCountdown(_remainingSeconds),
                            style: const TextStyle(
                              fontFamily: 'CenturyGothic',
                              fontSize: 14,
                              fontWeight: FontWeight.w700,
                              color: _primaryColor,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 32),

                      // Service Details Section
                      // Container(
                      //   padding: const EdgeInsets.all(16),
                      //   decoration: BoxDecoration(
                      //     color: Colors.grey[50],
                      //     borderRadius: BorderRadius.circular(12),
                      //     border: Border.all(
                      //       color: Colors.grey[200]!,
                      //     ),
                      //   ),
                      //   child: Column(
                      //     crossAxisAlignment: CrossAxisAlignment.start,
                      //     children: [
                      //       Row(
                      //         children: [
                      //           Text(
                      //             'SERVICE DETAILS',
                      //             style: TextStyle(fontFamily: 'CenturyGothic', 
                      //               fontSize: 11,
                      //               fontWeight: FontWeight.w600,
                      //               color: Colors.grey[500],
                      //               letterSpacing: 0.5,
                      //             ),
                      //           ),
                      //           const Spacer(),
                      //           Container(
                      //             padding: const EdgeInsets.all(6),
                      //             decoration: BoxDecoration(
                      //               color: primaryColor,
                      //               borderRadius: BorderRadius.circular(8),
                      //             ),
                      //             child: const Icon(
                      //               Icons.chat_bubble_outline,
                      //               color: Colors.white,
                      //               size: 16,
                      //             ),
                      //           ),
                      //         ],
                      //       ),
                      //       const SizedBox(height: 12),
                      //       Text(
                      //         'Maid will arrive at: ',
                      //         style: TextStyle(fontFamily: 'CenturyGothic', 
                      //           fontSize: 14,
                      //           fontWeight: FontWeight.w700,
                      //           color: Colors.black87,
                      //         ),
                      //       ),
                      //       const SizedBox(height: 4),
                      //       Text(
                      //         widget.address,
                      //         style: TextStyle(fontFamily: 'CenturyGothic', 
                      //           fontSize: 13,
                      //           color: Colors.black87,
                      //         ),
                      //       ),
                      //     ],
                      //   ),
                      // ),
                      const SizedBox(height: 16),

                      // Tip Section
                      // Container(
                      //   padding: const EdgeInsets.all(16),
                      //   decoration: BoxDecoration(
                      //     color: const Color(0xFFF8F0FF),
                      //     borderRadius: BorderRadius.circular(12),
                      //     border: Border.all(
                      //       color: primaryColor.withOpacity(0.2),
                      //     ),
                      //   ),
                      //   child: Column(
                      //     crossAxisAlignment: CrossAxisAlignment.start,
                      //     children: [
                      //       Text(
                      //         'Add tip for your maid',
                      //         style: TextStyle(fontFamily: 'CenturyGothic', 
                      //           fontSize: 14,
                      //           fontWeight: FontWeight.w700,
                      //           color: Colors.black87,
                      //         ),
                      //       ),
                      //       const SizedBox(height: 12),
                      //       Row(
                      //         children: [
                      //           _buildTipButton('+₹10', 10),
                      //           const SizedBox(width: 8),
                      //           _buildTipButton('+₹20', 20),
                      //           const SizedBox(width: 8),
                      //           _buildTipButton('+₹30', 30),
                      //         ],
                      //       ),
                      //       const SizedBox(height: 12),
                      //       Text(
                      //         'Current price: ₹${widget.totalAmount.toStringAsFixed(2)}',
                      //         style: TextStyle(fontFamily: 'CenturyGothic', 
                      //           fontSize: 12,
                      //           color: Colors.grey[700],
                      //         ),
                      //       ),
                      //     ],
                      //   ),
                      // ),
                    ],
                  ),
                ),
                const Spacer(),
                // Searching radius info
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Icon(
                      Icons.location_on_outlined,
                      size: 16,
                      color: Colors.grey[600],
                    ),
                    const SizedBox(width: 4),
                    Text(
                      'Searching within 10km radius',
                      style: TextStyle(fontFamily: 'CenturyGothic', 
                        fontSize: 12,
                        color: Colors.grey[600],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildTipButton(String label, double amount) {
    const primaryColor = Color(0xFF7D42F1);
    final isSelected = _selectedTip == amount;
    return Expanded(
      child: OutlinedButton(
        onPressed: () => _addTip(amount),
        style: OutlinedButton.styleFrom(
          side: BorderSide(color: isSelected ? primaryColor : primaryColor.withOpacity(0.5)),
          backgroundColor: isSelected ? primaryColor.withOpacity(0.1) : Colors.white,
          padding: const EdgeInsets.symmetric(vertical: 10),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(8),
          ),
        ),
        child: Text(
          label,
          style: TextStyle(fontFamily: 'CenturyGothic', 
            fontSize: 14,
            fontWeight: FontWeight.w600,
            color: primaryColor,
          ),
        ),
      ),
    );
  }
}

