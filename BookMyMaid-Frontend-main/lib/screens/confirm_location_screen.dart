import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:geocoding/geocoding.dart';
import 'package:geolocator/geolocator.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:http/http.dart' as http;
import 'package:latlong2/latlong.dart' hide Path;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class ConfirmLocationScreen extends StatefulWidget {
  const ConfirmLocationScreen({super.key});

  @override
  State<ConfirmLocationScreen> createState() => _ConfirmLocationScreenState();
}

class _ConfirmLocationScreenState extends State<ConfirmLocationScreen> {
  final MapController _mapController = MapController();
  final TextEditingController _searchController = TextEditingController();
  final FocusNode _searchFocus = FocusNode();

  LatLng _centerPosition = const LatLng(28.6139, 77.2090);
  String _addressText = 'Fetching address...';
  String _shortName = '';
  bool _isLoadingAddress = false;
  bool _isConfirming = false;

  // Autocomplete state
  List<Map<String, dynamic>> _suggestions = [];
  bool _isLoadingSuggestions = false;
  Timer? _debounce;

  static const Color _green = Color(0xFF00A550);
  static const String _apiKey = 'AIzaSyC_Atv9XAJhhehbjEvruoQ8TJH3qozKSDw';

  @override
  void initState() {
    super.initState();
    _goToCurrentLocation();
  }

  @override
  void dispose() {
    _searchController.dispose();
    _searchFocus.dispose();
    _debounce?.cancel();
    super.dispose();
  }

  Future<void> _goToCurrentLocation() async {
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
        locationSettings: const LocationSettings(accuracy: LocationAccuracy.high),
      );
      final newPos = LatLng(position.latitude, position.longitude);
      if (mounted) {
        setState(() => _centerPosition = newPos);
        _mapController.move(newPos, 17);
        _reverseGeocode(newPos);
      }
    } catch (e) {
      debugPrint('[ConfirmLocation] GPS error: $e');
    }
  }

  Future<void> _reverseGeocode(LatLng position) async {
    if (!mounted) return;
    setState(() => _isLoadingAddress = true);
    try {
      final placemarks = await placemarkFromCoordinates(position.latitude, position.longitude);
      if (!mounted) return;
      if (placemarks.isNotEmpty) {
        final p = placemarks.first;
        final short = p.name ?? p.subLocality ?? p.locality ?? '';
        final full = [p.name, p.subLocality, p.locality, p.administrativeArea, p.postalCode]
            .where((s) => s != null && s.isNotEmpty)
            .join(', ');
        setState(() {
          _shortName = short;
          _addressText = full.isNotEmpty ? full : 'Unknown location';
        });
      }
    } catch (_) {
      if (mounted) setState(() => _addressText = 'Could not fetch address');
    } finally {
      if (mounted) setState(() => _isLoadingAddress = false);
    }
  }

  void _onSearchChanged(String query) {
    _debounce?.cancel();
    if (query.trim().length < 3) {
      setState(() => _suggestions = []);
      return;
    }
    _debounce = Timer(const Duration(milliseconds: 400), () {
      _fetchSuggestions(query.trim());
    });
  }

  Future<void> _fetchSuggestions(String input) async {
    if (!mounted) return;
    setState(() => _isLoadingSuggestions = true);
    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/place/autocomplete/json'
        '?input=${Uri.encodeComponent(input)}'
        '&key=$_apiKey'
        '&components=country:in'
        '&language=en',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 10));
      if (!mounted) return;
      if (response.statusCode == 200) {
        final data = jsonDecode(response.body) as Map<String, dynamic>;
        final predictions = (data['predictions'] as List<dynamic>? ?? [])
            .cast<Map<String, dynamic>>();
        setState(() {
          _suggestions = predictions.map((p) => {
            'place_id': p['place_id'] as String? ?? '',
            'description': p['description'] as String? ?? '',
            'main_text': (p['structured_formatting'] as Map<String, dynamic>?)?['main_text'] as String? ?? p['description'] as String? ?? '',
            'secondary_text': (p['structured_formatting'] as Map<String, dynamic>?)?['secondary_text'] as String? ?? '',
          }).toList();
        });
      }
    } catch (e) {
      debugPrint('[ConfirmLocation] Autocomplete error: $e');
    } finally {
      if (mounted) setState(() => _isLoadingSuggestions = false);
    }
  }

  Future<void> _selectSuggestion(Map<String, dynamic> suggestion) async {
    final placeId = suggestion['place_id'] as String;
    final description = suggestion['description'] as String;

    _searchController.text = description;
    _searchFocus.unfocus();
    setState(() => _suggestions = []);

    try {
      final uri = Uri.parse(
        'https://maps.googleapis.com/maps/api/place/details/json'
        '?place_id=${Uri.encodeComponent(placeId)}'
        '&fields=geometry,formatted_address,name'
        '&key=$_apiKey',
      );
      final response = await http.get(uri).timeout(const Duration(seconds: 10));
      if (!mounted) return;
      if (response.statusCode == 200) {
        final data = jsonDecode(response.body) as Map<String, dynamic>;
        final result = data['result'] as Map<String, dynamic>?;
        final location = (result?['geometry'] as Map<String, dynamic>?)?['location'] as Map<String, dynamic>?;
        if (location != null) {
          final lat = (location['lat'] as num).toDouble();
          final lng = (location['lng'] as num).toDouble();
          final newPos = LatLng(lat, lng);
          setState(() {
            _centerPosition = newPos;
            _addressText = result?['formatted_address'] as String? ?? description;
            _shortName = result?['name'] as String? ?? description.split(',').first;
          });
          _mapController.move(newPos, 17);
        }
      }
    } catch (e) {
      debugPrint('[ConfirmLocation] Place details error: $e');
    }
  }

  Future<void> _confirmLocation() async {
    setState(() => _isConfirming = true);
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('confirmed_address', _addressText);
    await prefs.setDouble('confirmed_lat', _centerPosition.latitude);
    await prefs.setDouble('confirmed_lng', _centerPosition.longitude);
    if (mounted) Navigator.pop(context, _addressText);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Stack(
        children: [
          FlutterMap(
            mapController: _mapController,
            options: MapOptions(
              initialCenter: _centerPosition,
              initialZoom: 17,
              onPositionChanged: (camera, hasGesture) {
                if (hasGesture) _centerPosition = camera.center;
              },
              onMapEvent: (event) {
                if (event is MapEventMoveEnd ||
                    event is MapEventScrollWheelZoom ||
                    event is MapEventDoubleTapZoom) {
                  _reverseGeocode(_centerPosition);
                }
              },
            ),
            children: [
              TileLayer(
                urlTemplate: 'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                userAgentPackageName: 'com.example.maid_app',
              ),
            ],
          ),
          IgnorePointer(
            child: Center(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    constraints: const BoxConstraints(maxWidth: 200),
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                    decoration: BoxDecoration(color: Colors.black87, borderRadius: BorderRadius.circular(12)),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text('Set this as your location',
                            style: GoogleFonts.inter(color: Colors.white, fontSize: 11, fontWeight: FontWeight.w400)),
                        const SizedBox(height: 2),
                        Text(
                          _isLoadingAddress ? '...' : (_shortName.isNotEmpty ? _shortName : _addressText.split(',').first),
                          style: GoogleFonts.inter(color: Colors.white, fontSize: 14, fontWeight: FontWeight.bold),
                          textAlign: TextAlign.center,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                    ),
                  ),
                  CustomPaint(size: const Size(16, 8), painter: _TrianglePainter(Colors.black87)),
                  const SizedBox(height: 2),
                  const Icon(Icons.location_on, color: _green, size: 44),
                  const SizedBox(height: 22),
                ],
              ),
            ),
          ),
          SafeArea(
            child: Column(
              children: [
                // Header
                Container(
                  color: Colors.white,
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                  child: Row(
                    children: [
                      GestureDetector(
                        onTap: () => Navigator.pop(context),
                        child: const Icon(Icons.arrow_back, color: Colors.black87, size: 24),
                      ),
                      const SizedBox(width: 16),
                      Text('Confirm your location',
                          style: GoogleFonts.inter(fontSize: 18, fontWeight: FontWeight.w600, color: Colors.black87)),
                    ],
                  ),
                ),

                // Search bar
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  child: Container(
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(30),
                      boxShadow: [BoxShadow(color: Colors.black.withOpacity(0.12), blurRadius: 8, offset: const Offset(0, 2))],
                    ),
                    child: TextField(
                      controller: _searchController,
                      focusNode: _searchFocus,
                      onChanged: _onSearchChanged,
                      decoration: InputDecoration(
                        hintText: 'Search locality, sector, area',
                        hintStyle: GoogleFonts.inter(color: Colors.grey[400], fontSize: 14),
                        prefixIcon: const Icon(Icons.search, color: _green, size: 22),
                        suffixIcon: _isLoadingSuggestions
                            ? Padding(
                                padding: const EdgeInsets.all(12),
                                child: SpinKitWave(color: _green, size: 16.0),
                              )
                            : _searchController.text.isNotEmpty
                                ? IconButton(
                                    icon: const Icon(Icons.close, size: 18, color: Colors.grey),
                                    onPressed: () {
                                      _searchController.clear();
                                      setState(() => _suggestions = []);
                                    },
                                  )
                                : null,
                        border: InputBorder.none,
                        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
                        isDense: true,
                      ),
                    ),
                  ),
                ),

                // Suggestions dropdown
                if (_suggestions.isNotEmpty)
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Container(
                      constraints: const BoxConstraints(maxHeight: 280),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(16),
                        boxShadow: [BoxShadow(color: Colors.black.withOpacity(0.12), blurRadius: 10, offset: const Offset(0, 4))],
                      ),
                      child: ListView.separated(
                        padding: const EdgeInsets.symmetric(vertical: 6),
                        shrinkWrap: true,
                        itemCount: _suggestions.length,
                        separatorBuilder: (_, __) => Divider(height: 1, color: Colors.grey[100]),
                        itemBuilder: (context, index) {
                          final s = _suggestions[index];
                          return ListTile(
                            dense: true,
                            leading: const Icon(Icons.location_on_outlined, color: _green, size: 20),
                            title: Text(
                              s['main_text'] as String,
                              style: GoogleFonts.inter(fontSize: 13, fontWeight: FontWeight.w600, color: Colors.black87),
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                            ),
                            subtitle: (s['secondary_text'] as String).isNotEmpty
                                ? Text(
                                    s['secondary_text'] as String,
                                    style: GoogleFonts.inter(fontSize: 11, color: Colors.grey[600]),
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                  )
                                : null,
                            onTap: () => _selectSuggestion(s),
                          );
                        },
                      ),
                    ),
                  ),
              ],
            ),
          ),
          Positioned(
            bottom: 148,
            left: 0,
            right: 0,
            child: Center(
              child: GestureDetector(
                onTap: _goToCurrentLocation,
                child: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    borderRadius: BorderRadius.circular(30),
                    boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: 0.15), blurRadius: 10, offset: const Offset(0, 2))],
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      const Icon(Icons.my_location, color: _green, size: 20),
                      const SizedBox(width: 8),
                      Text('Go to current location',
                          style: GoogleFonts.inter(fontWeight: FontWeight.w600, color: Colors.black87, fontSize: 14)),
                    ],
                  ),
                ),
              ),
            ),
          ),
          Positioned(
            bottom: 0,
            left: 0,
            right: 0,
            child: Container(
              padding: const EdgeInsets.fromLTRB(20, 16, 20, 28),
              decoration: const BoxDecoration(
                color: Colors.white,
                boxShadow: [BoxShadow(color: Colors.black12, blurRadius: 12, offset: Offset(0, -2))],
              ),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(Icons.location_on, color: _green, size: 24),
                      const SizedBox(width: 12),
                      Expanded(
                        child: _isLoadingAddress
                            ? const LinearProgressIndicator(color: _green)
                            : Text(_addressText,
                                style: GoogleFonts.inter(fontSize: 13, color: Colors.black87, height: 1.5)),
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  SizedBox(
                    width: double.infinity,
                    height: 52,
                    child: ElevatedButton(
                      onPressed: (_isConfirming || _isLoadingAddress) ? null : _confirmLocation,
                      style: ElevatedButton.styleFrom(
                        backgroundColor: _green,
                        disabledBackgroundColor: _green.withOpacity(0.6),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                        elevation: 0,
                      ),
                      child: _isConfirming
                          ? SpinKitWave(color: Colors.white, size: 24.0)
                          : Text('Confirm location',
                              style: GoogleFonts.inter(color: Colors.white, fontSize: 16, fontWeight: FontWeight.w600)),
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
}

class _TrianglePainter extends CustomPainter {
  final Color color;
  const _TrianglePainter(this.color);

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..color = color;
    final path = Path()
      ..moveTo(0, 0)
      ..lineTo(size.width, 0)
      ..lineTo(size.width / 2, size.height)
      ..close();
    canvas.drawPath(path, paint);
  }

  @override
  bool shouldRepaint(_TrianglePainter _) => false;
}
