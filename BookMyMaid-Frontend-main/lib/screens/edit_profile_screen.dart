import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/profile_model.dart';
import 'package:maid_app/widgets/app_safe_area.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class EditProfileScreen extends StatefulWidget {
  const EditProfileScreen({super.key});

  @override
  State<EditProfileScreen> createState() => _EditProfileScreenState();
}

class _EditProfileScreenState extends State<EditProfileScreen> {
  // Controllers for text fields
  final TextEditingController _nameController = TextEditingController();
  final TextEditingController _mobileController = TextEditingController();
  final TextEditingController _emailController = TextEditingController();

  // Focus nodes
  final FocusNode _nameFocus = FocusNode();
  final FocusNode _mobileFocus = FocusNode();
  final FocusNode _emailFocus = FocusNode();

  // Editing state
  String? _editingField;
  bool _isSaving = false;
  bool _isDeletingPhoto = false;

  @override
  void initState() {
    super.initState();
    _loadProfile();
  }

  Future<void> _loadProfile() async {
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) return;
      final raw = await AuthApi.getProfile(token: token);
      final model = ProfileModel.fromJson(raw);
      if (mounted && model.data != null) {
        final d = model.data!;
        _nameController.text = d.name ?? '';
        _mobileController.text = d.phone ?? '';
        _emailController.text = (d.email as String?) ?? '';
        if (d.photoUrl != null && d.photoUrl!.isNotEmpty) {
          _profilePhotoUrl = d.photoUrl;
        }
        setState(() {});
      }
    } catch (_) {}
  }

  // Image picker
  final ImagePicker _picker = ImagePicker();
  File? _selectedImage;
  String? _profilePhotoUrl;

  // Colors
  final Color primaryPurple = const Color(0xFF6229E8);
  final Color lightPurple = const Color(0xFF8B5CF6);
  final Color iconPurple = const Color(0xFF7C3AED);
  final Color textDark = const Color(0xFF1F2937);
  final Color textGrey = const Color(0xFF6B7280);
  final Color cardGrey = const Color(0xFFF5F7FB);
  final Color blueOutline = const Color(0xFF3B82F6);

  @override
  void dispose() {
    _nameController.dispose();
    _mobileController.dispose();
    _emailController.dispose();
    _nameFocus.dispose();
    _mobileFocus.dispose();
    _emailFocus.dispose();
    super.dispose();
  }

  void _startEditing(String field, FocusNode focusNode) {
    setState(() {
      _editingField = field;
    });
    Future.delayed(const Duration(milliseconds: 50), () {
      focusNode.requestFocus();
    });
  }

  void _stopEditing() {
    setState(() {
      _editingField = null;
    });
    _nameFocus.unfocus();
    _mobileFocus.unfocus();
    _emailFocus.unfocus();
  }

  Future<void> _pickImageFromGallery() async {
    try {
      final XFile? image = await _picker.pickImage(
        source: ImageSource.gallery,
        imageQuality: 85,
      );

      if (image != null) {
        setState(() {
          _selectedImage = File(image.path);
        });
      }
    } catch (e) {
      // Handle error
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('Failed to pick image: $e'),
          backgroundColor: Colors.red,
        ),
      );
    }
  }

  Future<void> _deletePhoto() async {
    if (_isDeletingPhoto) return;
    final confirm = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('Delete photo'),
        content: const Text('Are you sure you want to delete your profile photo?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancel'),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(context, true),
            style: ElevatedButton.styleFrom(backgroundColor: Colors.redAccent),
            child: const Text('Delete', style: TextStyle(color: Colors.white)),
          ),
        ],
      ),
    );
    if (confirm != true) return;

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) return;

    setState(() => _isDeletingPhoto = true);
    try {
      final res = await AuthApi.deleteUserProfilePhoto(token: token);
      if (!mounted) return;
      if (res['success'] == true) {
        setState(() {
          _profilePhotoUrl = null;
          _selectedImage = null;
        });
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Profile photo deleted.')),
        );
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(res['message']?.toString() ?? 'Unable to delete photo.')),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Delete failed: $e')),
        );
      }
    } finally {
      if (mounted) setState(() => _isDeletingPhoto = false);
    }
  }

  Future<void> _updateProfile() async {
    final name = _nameController.text.trim();
    final email = _emailController.text.trim();

    if (name.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Name cannot be empty'), backgroundColor: Colors.red),
      );
      return;
    }

    setState(() => _isSaving = true);
    _stopEditing();
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) throw Exception('Not logged in');

      final result = await AuthApi.updateProfile(token: token, name: name, email: email);
      final success = result['success'] as bool? ?? false;
      final message = result['message'] as String? ?? 'Profile updated';

      // Upload photo if a new one was selected
      if (_selectedImage != null) {
        try {
          await AuthApi.uploadProfilePhoto(
            token: token,
            photo: _selectedImage!,
          );
        } catch (_) {
          // Photo upload failed but profile update succeeded
        }
      }

      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(message),
          backgroundColor: success ? primaryPurple : Colors.red,
          behavior: SnackBarBehavior.floating,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
        ),
      );
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Error: $e'), backgroundColor: Colors.red),
      );
    } finally {
      if (mounted) setState(() => _isSaving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: _stopEditing,
      child: Scaffold(
        backgroundColor: cardGrey,
        body: AppSafeArea(
          top: false,
          child: Stack(
            children: [
              // Scrollable Content
              SingleChildScrollView(
                child: Column(
                  children: [
                    // Top Image Section with Rounded Bottom Corners
                    Stack(
                      children: [
                        // Profile Image
                        Container(
                          width: double.infinity,
                          height: 400,
                          decoration: BoxDecoration(
                            color: Colors.grey[300],
                            borderRadius: const BorderRadius.only(
                              bottomLeft: Radius.circular(30),
                              bottomRight: Radius.circular(30),
                            ),
                          ),
                          child: ClipRRect(
                            borderRadius: const BorderRadius.only(
                              bottomLeft: Radius.circular(30),
                              bottomRight: Radius.circular(30),
                            ),
                            child: _selectedImage != null
                                ? Image.file(
                                    _selectedImage!,
                                    fit: BoxFit.cover,
                                    width: double.infinity,
                                  )
                                : _profilePhotoUrl != null && _profilePhotoUrl!.isNotEmpty
                                    ? Image.network(
                                        _profilePhotoUrl!.startsWith('http')
                                            ? _profilePhotoUrl!
                                            : 'http://184.168.98.37/storage/${_profilePhotoUrl!}',
                                        fit: BoxFit.cover,
                                        width: double.infinity,
                                        errorBuilder: (context, error, stackTrace) {
                                          return Container(
                                            color: Colors.grey[300],
                                            child: Icon(
                                              Icons.person,
                                              size: 100,
                                              color: Colors.grey[500],
                                            ),
                                          );
                                        },
                                      )
                                    : Container(
                                        color: Colors.grey[300],
                                        child: Icon(
                                          Icons.person,
                                          size: 100,
                                          color: Colors.grey[500],
                                        ),
                                      ),
                          ),
                        ),

                        // Overlay Buttons
                        Positioned(
                        top: MediaQuery.of(context).padding.top + 16,
                        left: 16,
                        right: 16,
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            // Back Button - Blue Outlined Circle
                            GestureDetector(
                              onTap: () => Navigator.pop(context),
                              child: Container(
                                width: 50,
                                height: 50,
                                decoration: BoxDecoration(
                                  shape: BoxShape.circle,
                                  border: Border.all(
                                    color: blueOutline,
                                    width: 2.5,
                                  ),
                                  color: Colors.white.withValues(alpha: 0.3),
                                ),
                                child: Icon(
                                  Icons.arrow_back,
                                  color: blueOutline,
                                  size: 24,
                                ),
                              ),
                            ),

                            // Upload + Delete buttons column
                            Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                GestureDetector(
                                  onTap: _pickImageFromGallery,
                                  child: Container(
                                    width: 50,
                                    height: 50,
                                    decoration: BoxDecoration(
                                      shape: BoxShape.circle,
                                      gradient: LinearGradient(
                                        colors: [primaryPurple, lightPurple],
                                        begin: Alignment.topLeft,
                                        end: Alignment.bottomRight,
                                      ),
                                      boxShadow: [
                                        BoxShadow(
                                          color: primaryPurple.withValues(alpha: 0.4),
                                          blurRadius: 12,
                                          offset: const Offset(0, 4),
                                        ),
                                      ],
                                    ),
                                    child: const Icon(
                                      Icons.upload,
                                      color: Colors.white,
                                      size: 22,
                                    ),
                                  ),
                                ),
                                if (_profilePhotoUrl != null || _selectedImage != null) ...[
                                  const SizedBox(height: 8),
                                  GestureDetector(
                                    onTap: _isDeletingPhoto ? null : _deletePhoto,
                                    child: Container(
                                      width: 50,
                                      height: 50,
                                      decoration: BoxDecoration(
                                        shape: BoxShape.circle,
                                        color: Colors.redAccent,
                                        boxShadow: [
                                          BoxShadow(
                                            color: Colors.redAccent.withValues(alpha: 0.4),
                                            blurRadius: 12,
                                            offset: const Offset(0, 4),
                                          ),
                                        ],
                                      ),
                                      child: _isDeletingPhoto
                                          ? Center(child: SpinKitWave(color: Colors.white, size: 18.0))
                                          : const Icon(Icons.delete_outline, color: Colors.white, size: 22),
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),

                  const SizedBox(height: 24),

                  // Profile Details Card
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 20),
                    child: Container(
                      width: double.infinity,
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(28),
                        boxShadow: [
                          BoxShadow(
                            color: Colors.black.withValues(alpha: 0.04),
                            blurRadius: 20,
                            offset: const Offset(0, 4),
                          ),
                        ],
                      ),
                      child: Padding(
                        padding: const EdgeInsets.all(24),
                        child: Column(
                          children: [
                            // Name Field
                            _buildEditableField(
                              icon: Icons.person_outline,
                              label: 'Name',
                              controller: _nameController,
                              focusNode: _nameFocus,
                              fieldKey: 'name',
                              keyboardType: TextInputType.name,
                            ),

                            _buildDivider(),

                            // Mobile Field
                            _buildEditableField(
                              icon: Icons.phone_outlined,
                              label: 'Mobile',
                              controller: _mobileController,
                              focusNode: _mobileFocus,
                              fieldKey: 'mobile',
                              keyboardType: TextInputType.phone,
                            ),

                            // _buildDivider(),

                            // Email Field
                            // _buildEditableField(
                            //   icon: Icons.email_outlined,
                            //   label: 'Email',
                            //   controller: _emailController,
                            //   focusNode: _emailFocus,
                            //   fieldKey: 'email',
                            //   keyboardType: TextInputType.emailAddress,
                            //   isLast: true,
                            // ),
                          ],
                        ),
                      ),
                    ),
                  ),

                  const SizedBox(height: 32),

                  // Update Profile Button
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 20),
                    child: Container(
                      width: double.infinity,
                      height: 56,
                      decoration: BoxDecoration(
                        gradient: LinearGradient(
                          colors: [primaryPurple, lightPurple],
                          begin: Alignment.centerLeft,
                          end: Alignment.centerRight,
                        ),
                        borderRadius: BorderRadius.circular(28),
                        boxShadow: [
                          BoxShadow(
                            color: primaryPurple.withValues(alpha: 0.3),
                            blurRadius: 16,
                            offset: const Offset(0, 8),
                          ),
                        ],
                      ),
                      child: Material(
                        color: Colors.transparent,
                        child: InkWell(
                          onTap: _isSaving ? null : _updateProfile,
                          borderRadius: BorderRadius.circular(28),
                          child: Center(
                            child: _isSaving
                                ? SpinKitWave(color: Colors.white, size: 24.0)
                                : Text(
                                    'Update profile',
                                    style: TextStyle(fontFamily: 'CenturyGothic', 
                                      fontSize: 16,
                                      fontWeight: FontWeight.w600,
                                      color: Colors.white,
                                      letterSpacing: 0.3,
                                    ),
                                  ),
                          ),
                        ),
                      ),
                    ),
                  ),

                  const SizedBox(height: 40),
                ],
              ),
            ),
          ],
        ),
      ),
      )
    );
  }

  Widget _buildEditableField({
    required IconData icon,
    required String label,
    required TextEditingController controller,
    required FocusNode focusNode,
    required String fieldKey,
    required TextInputType keyboardType,
    bool isLast = false,
  }) {
    final bool isEditing = _editingField == fieldKey;

    return GestureDetector(
      onTap: () {
        if (!isEditing) {
          _startEditing(fieldKey, focusNode);
        }
      },
      child: Padding(
        padding: EdgeInsets.only(top: 4, bottom: isLast ? 4 : 8),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            // Icon
            Container(
              width: 44,
              height: 44,
              decoration: BoxDecoration(
                color: iconPurple.withValues(alpha: 0.1),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(icon, color: iconPurple, size: 22),
            ),

            const SizedBox(width: 16),

            // Label and Value/TextField
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    label,
                    style: TextStyle(fontFamily: 'CenturyGothic', 
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: textDark,
                      letterSpacing: -0.2,
                    ),
                  ),
                  const SizedBox(height: 4),
                  isEditing
                      ? TextField(
                          controller: controller,
                          focusNode: focusNode,
                          keyboardType: keyboardType,
                          style: TextStyle(fontFamily: 'CenturyGothic', 
                            fontSize: 15,
                            fontWeight: FontWeight.w400,
                            color: textDark,
                            letterSpacing: 0,
                          ),
                          decoration: InputDecoration(
                            isDense: true,
                            contentPadding: const EdgeInsets.symmetric(
                              vertical: 4,
                              horizontal: 0,
                            ),
                            border: InputBorder.none,
                            enabledBorder: InputBorder.none,
                            focusedBorder: UnderlineInputBorder(
                              borderSide: BorderSide(
                                color: primaryPurple.withValues(alpha: 0.3),
                                width: 1,
                              ),
                            ),
                          ),
                          cursorColor: primaryPurple,
                          onEditingComplete: _stopEditing,
                        )
                      : Text(
                          controller.text,
                          style: TextStyle(fontFamily: 'CenturyGothic', 
                            fontSize: 15,
                            fontWeight: FontWeight.w400,
                            color: textGrey,
                            letterSpacing: 0,
                          ),
                        ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildDivider() {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 16),
      child: Divider(height: 1, thickness: 1, color: Colors.grey[200]),
    );
  }
}

