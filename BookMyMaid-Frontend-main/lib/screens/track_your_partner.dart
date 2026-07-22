import 'package:flutter/material.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:latlong2/latlong.dart' hide Path;
import 'package:url_launcher/url_launcher.dart';

class TrackYourPartner extends StatelessWidget {
  final int bookingId;
  final String? address;
  final String? customerName;
  final String? customerPhone;
  final String? statusLabel;
  final double? totalAmount;
  final String? serviceLabel;
  final String? dateLabel;
  final String? timeSlot;
  final String? bookingType;
  final double? lat;
  final double? lng;
  final int? etaMinutes;
  final double? serviceCharge;
  final double? gstAmount;
  final double? platformFee;

  const TrackYourPartner({
    super.key,
    required this.bookingId,
    this.address,
    this.customerName,
    this.customerPhone,
    this.statusLabel,
    this.totalAmount,
    this.serviceLabel,
    this.dateLabel,
    this.timeSlot,
    this.bookingType,
    this.lat,
    this.lng,
    this.etaMinutes,
    this.serviceCharge,
    this.gstAmount,
    this.platformFee,
  });

  static const _primaryColor = Color(0xFF7D42F1);
  static const _defaultLat = 19.0760;
  static const _defaultLng = 72.8777;

  // Static partner location — slightly offset from booking point
  static const _partnerLatOffset = 0.0045;
  static const _partnerLngOffset = 0.0038;

  @override
  Widget build(BuildContext context) {
    final double mapLat = (lat != null && lat != 0.0) ? lat! : _defaultLat;
    final double mapLng = (lng != null && lng != 0.0) ? lng! : _defaultLng;
    final mapCenter = LatLng(mapLat, mapLng);
    final partnerPos = LatLng(mapLat + _partnerLatOffset, mapLng + _partnerLngOffset);

    return Scaffold(
      backgroundColor: const Color(0xFFF5F3FF),
      appBar: AppBar(
        backgroundColor: _primaryColor,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: Colors.white),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'Track Partner',
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w700,
            color: Colors.white,
          ),
        ),
        centerTitle: true,
      ),
      body: Column(
        children: [
          // ── Map ───────────────────────────────────────────────────────
          SizedBox(
            height: 300,
            child: Stack(
              children: [
                FlutterMap(
                  options: MapOptions(
                    initialCenter: mapCenter,
                    initialZoom: 15.0,
                    interactionOptions: const InteractionOptions(
                      flags: InteractiveFlag.pinchZoom | InteractiveFlag.drag,
                    ),
                  ),
                  children: [
                    TileLayer(
                      urlTemplate:
                          'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                      userAgentPackageName: 'com.example.maid_app',
                    ),
                    // Polyline from partner → booking location
                    PolylineLayer(
                      polylines: [
                        Polyline(
                          points: [partnerPos, mapCenter],
                          strokeWidth: 4.0,
                          color: _primaryColor,
                          pattern: const StrokePattern.dotted(),
                        ),
                      ],
                    ),
                    MarkerLayer(
                      markers: [
                        // Booking / destination marker
                        Marker(
                          point: mapCenter,
                          width: 48,
                          height: 48,
                          child: Container(
                            width: 36,
                            height: 36,
                            decoration: BoxDecoration(
                              color: _primaryColor,
                              shape: BoxShape.circle,
                              border: Border.all(color: Colors.white, width: 2.5),
                              boxShadow: [
                                BoxShadow(
                                  color: _primaryColor.withValues(alpha: 0.4),
                                  blurRadius: 8,
                                  offset: const Offset(0, 3),
                                ),
                              ],
                            ),
                            child: const Icon(
                              Icons.home,
                              color: Colors.white,
                              size: 18,
                            ),
                          ),
                        ),
                        // Maid mascot marker
                        Marker(
                          point: partnerPos,
                          width: 70,
                          height: 70,
                          child: const _MaidMarker(),
                        ),
                      ],
                    ),
                  ],
                ),
                if ((address ?? '').isNotEmpty)
                  Positioned(
                    left: 12,
                    right: 12,
                    bottom: 12,
                    child: Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 12, vertical: 8),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(10),
                        boxShadow: [
                          BoxShadow(
                            color: Colors.black.withOpacity(0.1),
                            blurRadius: 8,
                            offset: const Offset(0, 2),
                          ),
                        ],
                      ),
                      child: Row(
                        children: [
                          const Icon(Icons.location_on,
                              color: _primaryColor, size: 16),
                          const SizedBox(width: 6),
                          Expanded(
                            child: Text(
                              address!,
                              style: GoogleFonts.inter(
                                fontSize: 12,
                                fontWeight: FontWeight.w500,
                                color: Colors.black87,
                              ),
                              maxLines: 2,
                              overflow: TextOverflow.ellipsis,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
              ],
            ),
          ),

          // ── Billing Details ───────────────────────────────────────────
          Expanded(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _card(
                    child: Row(
                      children: [
                        Container(
                          width: 48,
                          height: 48,
                          decoration: BoxDecoration(
                            color: _primaryColor.withOpacity(0.1),
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(Icons.person,
                              color: _primaryColor, size: 26),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                (customerName ?? '').trim().isEmpty
                                    ? 'Partner'
                                    : customerName!,
                                style: GoogleFonts.inter(
                                  fontSize: 15,
                                  fontWeight: FontWeight.w700,
                                  color: Colors.black87,
                                ),
                              ),
                              if ((customerPhone ?? '').isNotEmpty)
                                Text(
                                  customerPhone!,
                                  style: GoogleFonts.inter(
                                    fontSize: 12,
                                    color: Colors.black54,
                                  ),
                                ),
                            ],
                          ),
                        ),
                        Column(
                          mainAxisSize: MainAxisSize.min,
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            if ((statusLabel ?? '').isNotEmpty) ...[  
                              _statusBadge(statusLabel!),
                              const SizedBox(height: 6),
                            ],
                            Row(
                              mainAxisSize: MainAxisSize.min,
                              crossAxisAlignment: CrossAxisAlignment.center,
                              children: [
                                GestureDetector(
                                  onTap: (customerPhone ?? '').isNotEmpty
                                      ? () async {
                                          final normalized = customerPhone!
                                              .trim()
                                              .replaceAll(RegExp(r'[^0-9+]'), '');
                                          final uri = Uri(scheme: 'tel', path: normalized);
                                          if (await canLaunchUrl(uri)) {
                                            await launchUrl(uri);
                                          } else if (context.mounted) {
                                            ScaffoldMessenger.of(context).showSnackBar(
                                              const SnackBar(
                                                  content: Text('Unable to place call right now.')),
                                            );
                                          }
                                        }
                                      : null,
                                  child: Container(
                                    width: 40,
                                    height: 40,
                                    decoration: BoxDecoration(
                                      color: (customerPhone ?? '').isNotEmpty
                                          ? const Color(0xFF4A1EA0)
                                          : Colors.grey.shade300,
                                      shape: BoxShape.circle,
                                    ),
                                    child: const Icon(
                                      Icons.call,
                                      color: Colors.white,
                                      size: 20,
                                    ),
                                  ),
                                ),
                                if (etaMinutes != null) ...[  
                                  const SizedBox(width: 8),
                                  Container(
                                    padding: const EdgeInsets.symmetric(
                                        horizontal: 8, vertical: 6),
                                    decoration: BoxDecoration(
                                      color: Colors.green.shade50,
                                      borderRadius:
                                          BorderRadius.circular(10),
                                    ),
                                    child: Column(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        Text(
                                          '~$etaMinutes',
                                          style: GoogleFonts.inter(
                                            fontSize: 13,
                                            fontWeight: FontWeight.w800,
                                            color: Colors.green.shade700,
                                          ),
                                        ),
                                        Text(
                                          'min',
                                          style: GoogleFonts.inter(
                                            fontSize: 9,
                                            fontWeight: FontWeight.w600,
                                            color: Colors.green.shade600,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 12),
                  _paymentSummaryCard(),
                  const SizedBox(height: 16),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _paymentSummaryCard() {
    final hasBreakdown =
        serviceCharge != null || gstAmount != null || platformFee != null;
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 6,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Payment Summary',
            style: GoogleFonts.inter(
              fontSize: 15,
              fontWeight: FontWeight.w700,
              color: Colors.black87,
            ),
          ),
          const SizedBox(height: 14),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
            decoration: BoxDecoration(
              color: _primaryColor.withOpacity(0.07),
              borderRadius: BorderRadius.circular(14),
            ),
            child: Column(
              children: [
                if (serviceCharge != null) ...[
                  _payRow(
                    'Service Charge${(serviceLabel ?? '').isNotEmpty ? ' (${serviceLabel!})' : ''}',
                    '₹${serviceCharge!.toStringAsFixed(0)}',
                  ),
                ],
                if (gstAmount != null) ...[
                  _payRow('GST (18%)', '₹${gstAmount!.toStringAsFixed(0)}'),
                ],
                if (platformFee != null) ...[
                  _payRow(
                      'Platform Fee', '₹${platformFee!.toStringAsFixed(0)}'),
                ],
                if (hasBreakdown) ...[
                  const SizedBox(height: 4),
                  Divider(
                    color: _primaryColor.withOpacity(0.25),
                    thickness: 1,
                    height: 16,
                  ),
                ],
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      'Total Amount',
                      style: GoogleFonts.inter(
                        fontSize: 14,
                        fontWeight: FontWeight.w800,
                        color: Colors.black87,
                      ),
                    ),
                    Text(
                      '₹${(totalAmount ?? 0).toStringAsFixed(0)}',
                      style: GoogleFonts.inter(
                        fontSize: 16,
                        fontWeight: FontWeight.w800,
                        color: _primaryColor,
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

  Widget _payRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 5),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(
            label,
            style: GoogleFonts.inter(fontSize: 13, color: Colors.black54),
          ),
          Text(
            value,
            style: GoogleFonts.inter(
              fontSize: 13,
              fontWeight: FontWeight.w600,
              color: Colors.black87,
            ),
          ),
        ],
      ),
    );
  }

  Widget _card({required Widget child}) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(14),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.04),
            blurRadius: 6,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: child,
    );
  }

  Widget _row(String label, String value) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label,
              style: GoogleFonts.inter(fontSize: 13, color: Colors.black54)),
          Flexible(
            child: Text(
              value.isEmpty ? 'N/A' : value,
              style: GoogleFonts.inter(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
              textAlign: TextAlign.right,
              maxLines: 2,
              overflow: TextOverflow.ellipsis,
            ),
          ),
        ],
      ),
    );
  }

  Widget _divider() => Divider(color: Colors.grey.shade100, height: 1);

  Widget _statusBadge(String status) {
    final s = status.toLowerCase().trim();
    Color bg;
    Color fg;
    if (s == 'completed' || s == 'done') {
      bg = Colors.green.shade50;
      fg = Colors.green.shade700;
    } else if (s == 'ongoing' || s == 'started' || s == 'accepted') {
      bg = _primaryColor.withOpacity(0.1);
      fg = _primaryColor;
    } else if (s == 'cancelled' || s == 'rejected') {
      bg = Colors.red.shade50;
      fg = Colors.red.shade600;
    } else {
      bg = Colors.orange.shade50;
      fg = Colors.orange.shade700;
    }
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(20),
      ),
      child: Text(
        status.isEmpty ? 'Pending' : _cap(status),
        style: GoogleFonts.inter(
            fontSize: 11, fontWeight: FontWeight.w700, color: fg),
      ),
    );
  }

  String _cap(String s) =>
      s.isEmpty ? s : s[0].toUpperCase() + s.substring(1).toLowerCase();
}

// ─────────────────────────────────────────────────────────────────────────────
// Maid mascot GPS marker — green circle, pulse animation
// ─────────────────────────────────────────────────────────────────────────────

class _MaidMarker extends StatefulWidget {
  const _MaidMarker();
  @override
  State<_MaidMarker> createState() => _MaidMarkerState();
}

class _MaidMarkerState extends State<_MaidMarker>
    with SingleTickerProviderStateMixin {
  late AnimationController _pulse;
  late Animation<double> _pulseAnim;

  static const _green = Color(0xFF2ECC71);

  @override
  void initState() {
    super.initState();
    _pulse = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1800),
    )..repeat();
    _pulseAnim = Tween<double>(begin: 0.0, end: 1.0).animate(
      CurvedAnimation(parent: _pulse, curve: Curves.easeOut),
    );
  }

  @override
  void dispose() {
    _pulse.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _pulseAnim,
      builder: (context, child) {
        return Stack(
          alignment: Alignment.center,
          children: [
            // Outer pulse ring
            Container(
              width: 70 * _pulseAnim.value,
              height: 70 * _pulseAnim.value,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: _green.withValues(alpha: (1 - _pulseAnim.value) * 0.30),
              ),
            ),
            // Soft halo
            Container(
              width: 56,
              height: 56,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: _green.withValues(alpha: 0.18),
              ),
            ),
            // Main green circle marker
            Container(
              width: 46,
              height: 46,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: _green,
                border: Border.all(color: Colors.white, width: 2.5),
                boxShadow: [
                  BoxShadow(
                    color: _green.withValues(alpha: 0.50),
                    blurRadius: 10,
                    offset: const Offset(0, 4),
                  ),
                ],
              ),
              child: ClipOval(
                child: CustomPaint(
                  painter: _MaidFacePainter(),
                ),
              ),
            ),
          ],
        );
      },
    );
  }
}

// ─────────────────────────────────────────────────────────────────────────────
// Maid mascot — matches reference: black rounded hair, small white headband,
// large eyes, white Peter-Pan collar, dark navy dress, white apron
// ─────────────────────────────────────────────────────────────────────────────

class _MaidFacePainter extends CustomPainter {
  static const _skin   = Color(0xFFFDD9B5);
  static const _navy   = Color(0xFF2E4057);
  static const _hair   = Color(0xFF1A1A2E);
  static const _green  = Color(0xFF27AE60);

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final cx = w / 2;
    final p = Paint()..isAntiAlias = true..style = PaintingStyle.fill;

    // ── Background ──
    p.color = _green;
    canvas.drawRect(Rect.fromLTWH(0, 0, w, h), p);

    // ── Hair (rounded blob, behind everything) ──
    p.color = _hair;
    canvas.drawCircle(Offset(cx, h * 0.38), w * 0.295, p);
    // Side volume
    canvas.drawOval(Rect.fromCenter(center: Offset(cx - w * 0.255, h * 0.48), width: w * 0.20, height: h * 0.25), p);
    canvas.drawOval(Rect.fromCenter(center: Offset(cx + w * 0.255, h * 0.48), width: w * 0.20, height: h * 0.25), p);

    // ── Face ──
    p.color = _skin;
    canvas.drawCircle(Offset(cx, h * 0.43), w * 0.240, p);

    // ── White headband (thin across forehead) ──
    p.color = Colors.white;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(cx - w * 0.245, h * 0.212, w * 0.490, h * 0.065),
        const Radius.circular(20),
      ),
      p,
    );
    // Thin outline on headband
    final hbStroke = Paint()
      ..color = const Color(0xFFDDDDDD)
      ..style = PaintingStyle.stroke
      ..strokeWidth = w * 0.012;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(cx - w * 0.245, h * 0.212, w * 0.490, h * 0.065),
        const Radius.circular(20),
      ),
      hbStroke,
    );

    // ── Large friendly eyes ──
    // Whites
    p.color = Colors.white;
    canvas.drawOval(Rect.fromCenter(center: Offset(cx - w * 0.10, h * 0.428), width: w * 0.135, height: h * 0.105), p);
    canvas.drawOval(Rect.fromCenter(center: Offset(cx + w * 0.10, h * 0.428), width: w * 0.135, height: h * 0.105), p);
    // Iris
    p.color = const Color(0xFF3D2314);
    canvas.drawCircle(Offset(cx - w * 0.10, h * 0.431), w * 0.048, p);
    canvas.drawCircle(Offset(cx + w * 0.10, h * 0.431), w * 0.048, p);
    // Pupil
    p.color = Colors.black;
    canvas.drawCircle(Offset(cx - w * 0.10, h * 0.435), w * 0.028, p);
    canvas.drawCircle(Offset(cx + w * 0.10, h * 0.435), w * 0.028, p);
    // Catchlight
    p.color = Colors.white;
    canvas.drawCircle(Offset(cx - w * 0.088, h * 0.422), w * 0.014, p);
    canvas.drawCircle(Offset(cx + w * 0.112, h * 0.422), w * 0.014, p);
    // Eyelid arc
    final lid = Paint()
      ..color = _hair
      ..style = PaintingStyle.stroke
      ..strokeWidth = w * 0.024
      ..strokeCap = StrokeCap.round;
    canvas.drawArc(
      Rect.fromCenter(center: Offset(cx - w * 0.10, h * 0.428), width: w * 0.155, height: h * 0.115),
      3.14159 + 0.35, 2.44, false, lid,
    );
    canvas.drawArc(
      Rect.fromCenter(center: Offset(cx + w * 0.10, h * 0.428), width: w * 0.155, height: h * 0.115),
      3.14159 + 0.35, 2.44, false, lid,
    );

    // ── Blush cheeks ──
    p.color = const Color(0xFFFF8A80).withValues(alpha: 0.40);
    canvas.drawCircle(Offset(cx - w * 0.185, h * 0.478), w * 0.058, p);
    canvas.drawCircle(Offset(cx + w * 0.185, h * 0.478), w * 0.058, p);

    // ── Nose (tiny dot) ──
    p.color = const Color(0xFFE8A87C);
    canvas.drawCircle(Offset(cx, h * 0.472), w * 0.022, p);

    // ── Smile (open happy) ──
    final smileFill = Paint()..color = const Color(0xFFB03A2E)..style = PaintingStyle.fill;
    final smilePath = Path();
    smilePath.moveTo(cx - w * 0.088, h * 0.508);
    smilePath.quadraticBezierTo(cx, h * 0.558, cx + w * 0.088, h * 0.508);
    smilePath.arcTo(
      Rect.fromCenter(center: Offset(cx, h * 0.517), width: w * 0.176, height: h * 0.05),
      0, 3.14159, false,
    );
    smilePath.close();
    canvas.drawPath(smilePath, smileFill);
    // Teeth
    p.color = Colors.white;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(cx - w * 0.07, h * 0.508, w * 0.14, h * 0.030),
        const Radius.circular(2),
      ),
      p,
    );

    // ── Neck ──
    p.color = _skin;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(cx - w * 0.065, h * 0.585, w * 0.130, h * 0.07),
        const Radius.circular(5),
      ),
      p,
    );

    // ── Navy dress body ──
    p.color = _navy;
    final body = Path();
    body.moveTo(cx - w * 0.45, h);
    body.lineTo(cx - w * 0.27, h * 0.640);
    body.quadraticBezierTo(cx, h * 0.608, cx + w * 0.27, h * 0.640);
    body.lineTo(cx + w * 0.45, h);
    body.close();
    canvas.drawPath(body, p);

    // ── White Peter-Pan collar (both sides) ──
    p.color = Colors.white;
    // Left petal
    final collarL = Path();
    collarL.moveTo(cx, h * 0.610);
    collarL.quadraticBezierTo(cx - w * 0.18, h * 0.600, cx - w * 0.22, h * 0.655);
    collarL.quadraticBezierTo(cx - w * 0.10, h * 0.670, cx, h * 0.650);
    collarL.close();
    canvas.drawPath(collarL, p);
    // Right petal
    final collarR = Path();
    collarR.moveTo(cx, h * 0.610);
    collarR.quadraticBezierTo(cx + w * 0.18, h * 0.600, cx + w * 0.22, h * 0.655);
    collarR.quadraticBezierTo(cx + w * 0.10, h * 0.670, cx, h * 0.650);
    collarR.close();
    canvas.drawPath(collarR, p);
    // Collar outline
    final collarStroke = Paint()
      ..color = const Color(0xFFCCCCCC)
      ..style = PaintingStyle.stroke
      ..strokeWidth = w * 0.010;
    canvas.drawPath(collarL, collarStroke);
    canvas.drawPath(collarR, collarStroke);

    // ── White apron bib ──
    p.color = Colors.white.withValues(alpha: 0.95);
    final apron = Path();
    apron.moveTo(cx - w * 0.14, h * 0.650);
    apron.quadraticBezierTo(cx, h * 0.626, cx + w * 0.14, h * 0.650);
    apron.lineTo(cx + w * 0.155, h);
    apron.lineTo(cx - w * 0.155, h);
    apron.close();
    canvas.drawPath(apron, p);
    // Apron stitching line
    final apronStitch = Paint()
      ..color = const Color(0xFFDDDDDD)
      ..style = PaintingStyle.stroke
      ..strokeWidth = w * 0.010;
    canvas.drawPath(apron, apronStitch);

    // ── Left arm ──
    p.color = _navy;
    canvas.drawOval(Rect.fromCenter(center: Offset(cx - w * 0.345, h * 0.755), width: w * 0.14, height: h * 0.20), p);
    p.color = _skin;
    canvas.drawCircle(Offset(cx - w * 0.345, h * 0.860), w * 0.050, p);

    // ── Right arm ──
    p.color = _navy;
    canvas.drawOval(Rect.fromCenter(center: Offset(cx + w * 0.345, h * 0.755), width: w * 0.14, height: h * 0.20), p);
    p.color = _skin;
    canvas.drawCircle(Offset(cx + w * 0.345, h * 0.860), w * 0.050, p);
  }

  @override
  bool shouldRepaint(_MaidFacePainter _) => false;
}
