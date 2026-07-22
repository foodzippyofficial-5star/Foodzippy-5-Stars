import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:image_picker/image_picker.dart';
import 'package:file_picker/file_picker.dart';
import 'dart:io';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/partner_success_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER DOCUMENT UPLOAD SCREEN - Document Verification
// ═══════════════════════════════════════════════════════════════════════════
//
// PARTNER FLOW:
// 1. After professional details → Navigate to PartnerDocumentUpload
// 2. Partner uploads ID proof (Government ID: Passport, Aadhar, Voter ID)
// 3. Partner uploads other proof (Utility bill or bank statement)
// 4. Partner enters emergency contact number
// 5. Click "Next" → Navigate to Partner Dashboard

class PartnerDocumentUpload extends StatefulWidget {
  final String phone;
  final String name;
  final List<String> services;
  final String experience;
  final List<String> availableDays;
  final String timeSlot;
  final String workingArea;
  // When true, pops back with success message instead of navigating to PartnerSuccessScreen
  final bool fromProfile;

  const PartnerDocumentUpload({
    super.key,
    this.phone = '',
    this.name = '',
    this.services = const [],
    this.experience = '',
    this.availableDays = const [],
    this.timeSlot = '',
    this.workingArea = '',
    this.fromProfile = false,
  });

  @override
  State<PartnerDocumentUpload> createState() => _PartnerDocumentUploadState();
}

class _PartnerDocumentUploadState extends State<PartnerDocumentUpload> {
  static const primaryColor = Color(0xFF7D42F1);

  // Form Key
  final _formKey = GlobalKey<FormState>();

  // Controllers
  final _emergencyContactController = TextEditingController();

  // State Variables
  File? _govIdDocument;
  File? _otherDocument;
  bool _isLoading = false;

  // Existing uploaded doc URLs (loaded from verification-status API)
  String? _existingGovIdUrl;
  String? _existingOtherDocUrl;
  bool _loadingExisting = false;

  @override
  void initState() {
    super.initState();
    if (widget.fromProfile) _loadExistingDocs();
  }

  Future<void> _loadExistingDocs() async {
    setState(() => _loadingExisting = true);
    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.isEmpty) return;
      final response = await AuthApi.getPartnerVerificationStatus(token: token);
      if (!mounted) return;
      final checklist = response.data?.checklist ?? [];
      for (final item in checklist) {
        final key = (item.key ?? '').toLowerCase();
        final url = (item.docUrl ?? '').trim();
        if (url.isEmpty) continue;
        if (key.contains('identity') || key.contains('id_proof')) {
          _existingGovIdUrl = url;
        } else if (key.contains('address')) {
          _existingOtherDocUrl = url;
        }
      }
    } catch (_) {
    } finally {
      if (mounted) setState(() => _loadingExisting = false);
    }
  }

  @override
  void dispose() {
    _emergencyContactController.dispose();
    super.dispose();
  }

  bool _isPdf(File file) => file.path.toLowerCase().endsWith('.pdf');

  String _fileName(File file) => file.path.split(Platform.pathSeparator).last;

  // ═══════════════════════════════════════════════════════════════════════════
  // Pick Document (Government ID)
  // ═══════════════════════════════════════════════════════════════════════════
  Future<void> _pickGovIdDocument() async {
    final ImagePicker picker = ImagePicker();

    showModalBottomSheet(
      context: context,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) => Container(
        padding: const EdgeInsets.all(24),
        height: 230,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Upload Government ID',
              style: GoogleFonts.inter(
                fontSize: 18,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
            ),
            const SizedBox(height: 8),
            Text(
              'Passport, Aadhar Card, Voter ID card',
              style: GoogleFonts.inter(fontSize: 13, color: Colors.black54),
            ),
            const SizedBox(height: 20),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                _pickerOption(
                  icon: Icons.camera_alt,
                  label: 'Camera',
                  onTap: () async {
                    Navigator.pop(context);
                    final XFile? image = await picker.pickImage(source: ImageSource.camera);
                    if (image != null) setState(() => _govIdDocument = File(image.path));
                  },
                ),
                _pickerOption(
                  icon: Icons.photo_library,
                  label: 'Gallery',
                  onTap: () async {
                    Navigator.pop(context);
                    final XFile? image = await picker.pickImage(source: ImageSource.gallery);
                    if (image != null) setState(() => _govIdDocument = File(image.path));
                  },
                ),
                _pickerOption(
                  icon: Icons.picture_as_pdf,
                  label: 'PDF',
                  onTap: () async {
                    Navigator.pop(context);
                    final result = await FilePicker.platform.pickFiles(
                      type: FileType.custom,
                      allowedExtensions: ['pdf'],
                    );
                    if (result != null && result.files.single.path != null) {
                      setState(() => _govIdDocument = File(result.files.single.path!));
                    }
                  },
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Pick Other Document (Utility Bill / Bank Statement)
  // ═══════════════════════════════════════════════════════════════════════════
  Future<void> _pickOtherDocument() async {
    final ImagePicker picker = ImagePicker();

    showModalBottomSheet(
      context: context,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) => Container(
        padding: const EdgeInsets.all(24),
        height: 230,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Upload Proof',
              style: GoogleFonts.inter(
                fontSize: 18,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
            ),
            const SizedBox(height: 8),
            Text(
              'Utility bill or bank statement',
              style: GoogleFonts.inter(fontSize: 13, color: Colors.black54),
            ),
            const SizedBox(height: 20),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                _pickerOption(
                  icon: Icons.camera_alt,
                  label: 'Camera',
                  onTap: () async {
                    Navigator.pop(context);
                    final XFile? image = await picker.pickImage(source: ImageSource.camera);
                    if (image != null) setState(() => _otherDocument = File(image.path));
                  },
                ),
                _pickerOption(
                  icon: Icons.photo_library,
                  label: 'Gallery',
                  onTap: () async {
                    Navigator.pop(context);
                    final XFile? image = await picker.pickImage(source: ImageSource.gallery);
                    if (image != null) setState(() => _otherDocument = File(image.path));
                  },
                ),
                _pickerOption(
                  icon: Icons.picture_as_pdf,
                  label: 'PDF',
                  onTap: () async {
                    Navigator.pop(context);
                    final result = await FilePicker.platform.pickFiles(
                      type: FileType.custom,
                      allowedExtensions: ['pdf'],
                    );
                    if (result != null && result.files.single.path != null) {
                      setState(() => _otherDocument = File(result.files.single.path!));
                    }
                  },
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  Widget _pickerOption({
    required IconData icon,
    required String label,
    required VoidCallback onTap,
  }) {
    return GestureDetector(
      onTap: onTap,
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 60,
            height: 60,
            decoration: BoxDecoration(
              color: primaryColor.withValues(alpha: 0.1),
              shape: BoxShape.circle,
            ),
            child: Icon(icon, size: 30, color: primaryColor),
          ),
          const SizedBox(height: 8),
          Text(
            label,
            style: GoogleFonts.inter(
              fontSize: 14,
              fontWeight: FontWeight.w500,
              color: Colors.black87,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildDocumentPreview(
    File? file,
    String uploadLabel,
    String uploadSubLabel,
    VoidCallback onTap, {
    String? existingUrl,
  }) {
    final hasNew = file != null;
    final hasExisting = !hasNew && (existingUrl?.isNotEmpty ?? false);

    return GestureDetector(
      onTap: onTap,
      child: Container(
        width: double.infinity,
        decoration: BoxDecoration(
          color: primaryColor.withValues(alpha: 0.05),
          borderRadius: BorderRadius.circular(16),
          border: Border.all(
            color: (hasNew || hasExisting)
                ? primaryColor.withValues(alpha: 0.5)
                : primaryColor.withValues(alpha: 0.3),
            width: 2,
          ),
        ),
        child: hasNew
            ? (_isPdf(file!)
                ? Padding(
                    padding: const EdgeInsets.all(16),
                    child: Row(
                      children: [
                        Container(
                          width: 56,
                          height: 56,
                          decoration: BoxDecoration(
                            color: Colors.red.withValues(alpha: 0.1),
                            borderRadius: BorderRadius.circular(12),
                          ),
                          child: const Icon(Icons.picture_as_pdf, size: 36, color: Colors.red),
                        ),
                        const SizedBox(width: 16),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                _fileName(file),
                                maxLines: 2,
                                overflow: TextOverflow.ellipsis,
                                style: GoogleFonts.inter(fontSize: 14, fontWeight: FontWeight.w600, color: Colors.black87),
                              ),
                              const SizedBox(height: 4),
                              Text('PDF • Tap to change', style: GoogleFonts.inter(fontSize: 12, color: Colors.black54)),
                            ],
                          ),
                        ),
                        const Icon(Icons.check_circle, color: Colors.green, size: 24),
                      ],
                    ),
                  )
                : ClipRRect(
                    borderRadius: BorderRadius.circular(14),
                    child: Stack(
                      children: [
                        Image.file(file, width: double.infinity, height: 180, fit: BoxFit.cover),
                        Positioned(
                          bottom: 0, left: 0, right: 0,
                          child: Container(
                            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                            decoration: BoxDecoration(
                              gradient: LinearGradient(
                                begin: Alignment.bottomCenter,
                                end: Alignment.topCenter,
                                colors: [Colors.black.withValues(alpha: 0.6), Colors.transparent],
                              ),
                            ),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Text('Tap to change', style: GoogleFonts.inter(fontSize: 12, color: Colors.white)),
                                const Icon(Icons.check_circle, color: Colors.greenAccent, size: 20),
                              ],
                            ),
                          ),
                        ),
                      ],
                    ),
                  ))
            : hasExisting
                ? ClipRRect(
                    borderRadius: BorderRadius.circular(14),
                    child: Stack(
                      children: [
                        Image.network(
                          existingUrl!,
                          width: double.infinity,
                          height: 180,
                          fit: BoxFit.cover,
                          errorBuilder: (ctx, e, st) => Container(
                            height: 180,
                            color: primaryColor.withValues(alpha: 0.08),
                            child: const Center(child: Icon(Icons.broken_image_outlined, size: 48, color: Colors.grey)),
                          ),
                          loadingBuilder: (_, child, progress) => progress == null
                              ? child
                              : Container(
                                  height: 180,
                                  color: primaryColor.withValues(alpha: 0.05),
                                  child: const Center(child: CircularProgressIndicator()),
                                ),
                        ),
                        Positioned(
                          bottom: 0, left: 0, right: 0,
                          child: Container(
                            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                            decoration: BoxDecoration(
                              gradient: LinearGradient(
                                begin: Alignment.bottomCenter,
                                end: Alignment.topCenter,
                                colors: [Colors.black.withValues(alpha: 0.6), Colors.transparent],
                              ),
                            ),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Text('Already uploaded • Tap to change', style: GoogleFonts.inter(fontSize: 12, color: Colors.white)),
                                const Icon(Icons.check_circle, color: Colors.greenAccent, size: 20),
                              ],
                            ),
                          ),
                        ),
                      ],
                    ),
                  )
                : Padding(
                    padding: const EdgeInsets.symmetric(vertical: 32),
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Icon(Icons.upload_file, size: 48, color: primaryColor.withValues(alpha: 0.7)),
                        const SizedBox(height: 12),
                        Text(uploadLabel, style: GoogleFonts.inter(fontSize: 15, fontWeight: FontWeight.w600, color: primaryColor)),
                        const SizedBox(height: 4),
                        Text(uploadSubLabel, style: GoogleFonts.inter(fontSize: 12, color: primaryColor.withValues(alpha: 0.7))),
                      ],
                    ),
                  ),
      ),
    );
  }

  // ═══════════════════════════════════════════════════════════════════════════
  // Submit Documents
  // ═══════════════════════════════════════════════════════════════════════════
  Future<void> _submitDocuments() async {
    if (!_formKey.currentState!.validate()) return;

    if (_govIdDocument == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please upload your government ID proof'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    if (_otherDocument == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Please upload other proof document'),
          backgroundColor: Colors.red,
        ),
      );
      return;
    }

    setState(() => _isLoading = true);

    try {
      print('[PartnerDocumentUpload] Submitting documents...');
      print('[PartnerDocumentUpload] Phone: ${widget.phone}');
      print('[PartnerDocumentUpload] Name: ${widget.name}');
      print('[PartnerDocumentUpload] Gov ID: ${_govIdDocument?.path}');
      print('[PartnerDocumentUpload] Other Doc: ${_otherDocument?.path}');
      print('[PartnerDocumentUpload] Emergency Contact: ${_emergencyContactController.text}');

      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.isEmpty) {
        throw Exception('Partner token not found. Please login again.');
      }

      final idProofResponse = await AuthApi.uploadPartnerProfessionalIdProof(
        token: token,
        idProof: _govIdDocument!,
        idProofType: 'aadhar',
      );

      final idProofSuccess = idProofResponse['success'] == true;
      if (!idProofSuccess) {
        final message =
            (idProofResponse['message']?.toString().trim().isNotEmpty ?? false)
            ? idProofResponse['message'].toString()
            : 'Failed to upload ID proof.';
        throw Exception(message);
      }

      print('[PartnerDocumentUpload] ID proof uploaded response: $idProofResponse');

      if (!mounted) return;

      // 2. Upload other proof document (utility bill / bank statement)
      final otherProofResponse = await AuthApi.uploadPartnerOtherProof(
        token: token,
        otherProof: _otherDocument!,
        otherProofType: 'utility_bill',
      );

      final otherProofSuccess = otherProofResponse['success'] == true;
      if (!otherProofSuccess) {
        final message =
            (otherProofResponse['message']?.toString().trim().isNotEmpty ?? false)
            ? otherProofResponse['message'].toString()
            : 'Failed to upload other proof.';
        throw Exception(message);
      }

      print('[PartnerDocumentUpload] Other proof uploaded: $otherProofResponse');

      if (!mounted) return;

      // 3. Submit partner profile for verification
      final submitResult = await AuthApi.submitPartnerProfile(token: token);
      print('[PartnerDocumentUpload] Submit profile result: $submitResult');

      if (!mounted) return;

      if (widget.fromProfile) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Documents uploaded successfully!'),
            backgroundColor: Colors.green,
          ),
        );
        Navigator.of(context).pop(true);
      } else {
        // Navigate to Success Screen with Animation
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (context) => PartnerSuccessScreen(
              phone: widget.phone,
              name: widget.name,
              services: widget.services,
              experience: widget.experience,
              availableDays: widget.availableDays,
              timeSlot: widget.timeSlot,
              workingArea: widget.workingArea,
              emergencyContact: _emergencyContactController.text,
            ),
          ),
          (route) => false,
        );
      }
    } catch (e) {
      print('[PartnerDocumentUpload] Error: $e');
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Error: $e'),
          backgroundColor: Colors.red,
        ),
      );
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      resizeToAvoidBottomInset: true,
      backgroundColor: Colors.white,
      body: SafeArea(
        child: SingleChildScrollView(
          child: Padding(
            padding: const EdgeInsets.all(24.0),
            child: Form(
              key: _formKey,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // ═══════════════════════════════════════════════════════════
                  // BACK BUTTON
                  // ═══════════════════════════════════════════════════════════
                  IconButton(
                    icon: const Icon(
                      Icons.arrow_back,
                      color: primaryColor,
                    ),
                    onPressed: () => Navigator.pop(context),
                    padding: EdgeInsets.zero,
                    alignment: Alignment.centerLeft,
                  ),

                  const SizedBox(height: 24),

                  // ═══════════════════════════════════════════════════════════
                  // TITLE & SUBTITLE
                  // ═══════════════════════════════════════════════════════════
                  Center(
                    child: Text(
                      'Verification',
                      style: GoogleFonts.inter(
                        fontSize: 24,
                        fontWeight: FontWeight.w700,
                        color: primaryColor,
                      ),
                    ),
                  ),

                  const SizedBox(height: 8),

                  Center(
                    child: Text(
                      'Please upload your documents to secure\nyour account',
                      textAlign: TextAlign.center,
                      style: GoogleFonts.inter(
                        fontSize: 14,
                        fontWeight: FontWeight.w400,
                        color: primaryColor,
                      ),
                    ),
                  ),

                  const SizedBox(height: 40),

                  // ═══════════════════════════════════════════════════════════
                  // UPLOAD ID PROOF SECTION
                  // ═══════════════════════════════════════════════════════════
                  Text(
                    'Upload ID Proof',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: primaryColor,
                    ),
                  ),

                  const SizedBox(height: 12),

                  _buildDocumentPreview(
                    _govIdDocument,
                    'Click to upload government ID',
                    'Passport, Aadhar Card, voter ID card',
                    _pickGovIdDocument,
                    existingUrl: _existingGovIdUrl,
                  ),

                  const SizedBox(height: 32),

                  // ═══════════════════════════════════════════════════════════
                  // OTHERS ID PROOF SECTION
                  // ═══════════════════════════════════════════════════════════
                  Text(
                    'Others ID Proof',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: primaryColor,
                    ),
                  ),

                  const SizedBox(height: 12),

                  _buildDocumentPreview(
                    _otherDocument,
                    'Upload proof',
                    'Utility bill or bank statement',
                    _pickOtherDocument,
                    existingUrl: _existingOtherDocUrl,
                  ),

                  const SizedBox(height: 32),

                  // ═══════════════════════════════════════════════════════════
                  // EMERGENCY CONTACT SECTION
                  // ═══════════════════════════════════════════════════════════
                  Text(
                    'Emergency Contact',
                    style: GoogleFonts.inter(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: Colors.red,
                    ),
                  ),

                  const SizedBox(height: 12),

                  TextFormField(
                    controller: _emergencyContactController,
                    keyboardType: TextInputType.phone,
                    maxLength: 10,
                    validator: (value) {
                      if (value == null || value.isEmpty) {
                        return 'Please enter emergency contact number';
                      }
                      if (value.length != 10) {
                        return 'Please enter valid 10-digit number';
                      }
                      if (!RegExp(r'^[0-9]+$').hasMatch(value)) {
                        return 'Please enter only digits';
                      }
                      return null;
                    },
                    style: GoogleFonts.inter(
                      fontSize: 15,
                      color: Colors.red,
                      fontWeight: FontWeight.w500,
                    ),
                    decoration: InputDecoration(
                      hintText: '9827BXXXXXX',
                      hintStyle: GoogleFonts.inter(
                        color: Colors.red.withOpacity(0.4),
                        fontSize: 14,
                      ),
                      counterText: '',
                      contentPadding: const EdgeInsets.symmetric(
                        horizontal: 20,
                        vertical: 16,
                      ),
                      border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(25),
                        borderSide: BorderSide(
                          color: Colors.red.withOpacity(0.3),
                        ),
                      ),
                      enabledBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(25),
                        borderSide: BorderSide(
                          color: Colors.red.withOpacity(0.3),
                        ),
                      ),
                      focusedBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(25),
                        borderSide: const BorderSide(
                          color: Colors.red,
                          width: 2,
                        ),
                      ),
                      errorBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(25),
                        borderSide: const BorderSide(
                          color: Colors.red,
                        ),
                      ),
                      focusedErrorBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(25),
                        borderSide: const BorderSide(
                          color: Colors.red,
                          width: 2,
                        ),
                      ),
                    ),
                  ),

                  const SizedBox(height: 40),

                  // ═══════════════════════════════════════════════════════════
                  // NEXT BUTTON
                  // ═══════════════════════════════════════════════════════════
                  SizedBox(
                    width: double.infinity,
                    height: 52,
                    child: ElevatedButton(
                      onPressed: _isLoading ? null : _submitDocuments,
                      style: ElevatedButton.styleFrom(
                        backgroundColor: primaryColor,
                        foregroundColor: Colors.white,
                        elevation: 0,
                        shape: RoundedRectangleBorder(
                          borderRadius: BorderRadius.circular(30),
                        ),
                      ),
                      child: _isLoading
                          ? SpinKitWave(color: Colors.white, size: 24.0)
                          : Text(
                              'Next',
                              style: GoogleFonts.inter(
                                fontSize: 16,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                    ),
                  ),

                  const SizedBox(height: 20),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
