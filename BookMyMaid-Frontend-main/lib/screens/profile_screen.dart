import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:maid_app/api/api_constants.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/profile_model.dart';
import 'package:maid_app/screens/about_us_screen.dart';
import 'package:maid_app/screens/address_book_screen.dart';
import 'package:maid_app/screens/bookings_screen.dart';
import 'package:maid_app/screens/edit_profile_screen.dart';
import 'package:maid_app/screens/help_support_screen.dart';
import 'package:maid_app/screens/privacy_policy_screen.dart';
import 'package:maid_app/screens/role_selection_screen.dart';
import 'package:maid_app/screens/terms_conditions_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class ProfileScreen extends StatefulWidget {
  const ProfileScreen({super.key});

  @override
  State<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends State<ProfileScreen> {
  // Colors extracted from the UI
  final Color primaryPurple = const Color(0xFF6229E8); // Vibrant Purple
  final Color scaffoldBg = const Color(0xFFF5F7FB);
  final Color textDark = const Color(0xFF1F2937);

  Data? _profileData;
  bool _isLoading = true;
  String? _error;
  bool _isUploadingPhoto = false;

  @override
  void initState() {
    super.initState();
    _loadProfile();
  }

  Future<void> _pickAndUploadPhoto() async {
    final picker = ImagePicker();
    final picked = await picker.pickImage(source: ImageSource.gallery, imageQuality: 85);
    if (picked == null) return;

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) return;

    setState(() => _isUploadingPhoto = true);
    try {
      await AuthApi.uploadProfilePhoto(token: token, photo: File(picked.path));
      await _loadProfile(); // refresh to show updated photo
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Upload failed: $e')),
        );
      }
    } finally {
      if (mounted) setState(() => _isUploadingPhoto = false);
    }
  }


  Future<void> _loadProfile() async {
    setState(() { _isLoading = true; _error = null; });
    try {
      final token = await AuthStorage.getToken();
      if (token == null || token.isEmpty) {
        setState(() { _error = 'Not logged in'; _isLoading = false; });
        return;
      }
      final raw = await AuthApi.getProfile(token: token);
      final model = ProfileModel.fromJson(raw);
      if (mounted) {
        setState(() {
          _profileData = model.data;
          _isLoading = false;
        });
      }
    } catch (e) {
      if (mounted) setState(() { _error = e.toString(); _isLoading = false; });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: scaffoldBg,
      body: Stack(
        children: [
          // --- Layer 1: Purple Background Header ---
          Container(
            height: 280,
            width: double.infinity,
            color: primaryPurple,
          ),

          // --- Layer 2: Scrolling Content ---
          SafeArea(
            child: _isLoading
                ? Center(child: SpinKitWave(color: Colors.white, size: 30.0))
                : _error != null
                    ? Center(
                        child: Column(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            Text(_error!, style: const TextStyle(color: Colors.white)),
                            const SizedBox(height: 12),
                            ElevatedButton(onPressed: _loadProfile, child: const Text('Retry')),
                          ],
                        ),
                      )
                    : _buildContent(),
          ),
        ],
      ),
    );
  }

  Widget _buildContent() {
    final name = (_profileData?.name?.isNotEmpty == true) ? _profileData!.name! : 'User';
    final phone = _profileData?.phone ?? '';
    final rawPhotoUrl = _profileData?.photoUrl;
    final photoUrl = (rawPhotoUrl != null && rawPhotoUrl.isNotEmpty)
        ? ApiConstants.resolveStorageUrl(rawPhotoUrl)
        : null;
    debugPrint('[Profile] photoUrl resolved to: $photoUrl');

    return SingleChildScrollView(
      child: Column(
        children: [
          // 1. App Bar / Navigation
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            child: Row(
              children: [
                GestureDetector(
                  onTap: () => Navigator.pop(context),
                  child: const Icon(Icons.arrow_back, color: Colors.white, size: 24),
                ),
                const SizedBox(width: 16),
                Text(
                  "Profile",
                  style: TextStyle(fontFamily: 'CenturyGothic', 
                    color: Colors.white,
                    fontSize: 18,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 20),

          // 2. Profile Info Section
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 24),
            child: Row(
              children: [
                // Avatar
                GestureDetector(
                  onTap: _isUploadingPhoto ? null : _pickAndUploadPhoto,
                  child: Stack(
                    children: [
                      Container(
                        width: 72,
                        height: 72,
                        decoration: const BoxDecoration(shape: BoxShape.circle),
                        clipBehavior: Clip.antiAlias,
                        child: _isUploadingPhoto
                            ? Container(
                                color: Colors.black38,
                                child: Center(
                                  child: SpinKitWave(color: Colors.white, size: 28.0),
                                ),
                              )
                            : (photoUrl != null
                                ? Image.network(
                                    photoUrl,
                                    key: ValueKey(photoUrl),
                                    fit: BoxFit.cover,
                                    loadingBuilder: (context, child, progress) {
                                      if (progress == null) return child;
                                      return Container(
                                        color: Colors.grey[300],
                                        child: Center(
                                          child: SpinKitWave(color: Colors.white, size: 30.0),
                                        ),
                                      );
                                    },
                                    errorBuilder: (context, error, stack) {
                                      debugPrint('[Profile] Image.network error: $error');
                                      return _defaultAvatar();
                                    },
                                  )
                                : _defaultAvatar()),
                      ),
                      if (!_isUploadingPhoto)
                        Positioned(
                          bottom: 0,
                          right: 0,
                          child: Container(
                            width: 22,
                            height: 22,
                            decoration: BoxDecoration(
                              color: Colors.white,
                              shape: BoxShape.circle,
                              border: Border.all(color: primaryPurple, width: 1.5),
                            ),
                            child: Icon(Icons.camera_alt, size: 13, color: primaryPurple),
                          ),
                        ),
                    ],
                  ),
                ),
                const SizedBox(width: 16),
                // Text Details
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        name,
                        style: TextStyle(fontFamily: 'CenturyGothic', 
                          color: Colors.white,
                          fontSize: 20,
                          fontWeight: FontWeight.w600,
                        ),
                        overflow: TextOverflow.ellipsis,
                      ),
                      const SizedBox(height: 4),
                      Text(
                        phone.isNotEmpty ? '+91 $phone' : '',
                        style: TextStyle(fontFamily: 'CenturyGothic', 
                          color: Colors.white.withOpacity(0.9),
                          fontSize: 14,
                          fontWeight: FontWeight.w400,
                        ),
                      ),
                      const SizedBox(height: 4),
                      GestureDetector(
                        onTap: () {
                          Navigator.push(
                            context,
                            MaterialPageRoute(
                              builder: (context) => const EditProfileScreen(),
                            ),
                          );
                        },
                        child: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text(
                              "Edit Profile",
                              style: TextStyle(fontFamily: 'CenturyGothic', 
                                color: Colors.white,
                                fontSize: 12,
                                fontWeight: FontWeight.w500,
                              ),
                            ),
                            const Icon(Icons.chevron_right, color: Colors.white, size: 16),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 30),

                  // 3. Menu List Section
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16.0),
                    child: Column(
                      children: [
                        // --- Card 1: Bookings & Address ---
                        _buildMenuSection([
                          _buildMenuItem(
                            icon: Icons.calendar_today_outlined,
                            text: "Your bookings",
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => const BookingsScreen()),
                              );
                            },
                          ),
                          _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.book_outlined, // Icon looks like a book/notebook
                            text: "Address Book",
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => const AddressBookScreen()),
                              );
                            },
                          ),
                        ]),

                        const SizedBox(height: 16),

                        // --- Card 2: General Settings (Refer to Logout) ---
                        _buildMenuSection([
                          // _buildMenuItem(
                          //   icon: Icons.share_outlined,
                          //   text: "Refer & Earn",
                          //   onTap: () {},
                          // ),
                          // _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.article_outlined,
                            text: "About us",
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => const AboutUsScreen()),
                              );
                            },
                          ),
                          _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.edit_note,
                            text: "Terms & Conditions",
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => const TermsConditionsScreen()),
                              );
                            },
                          ),
                          _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.gpp_good_outlined,
                            text: "Privacy policy",
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => const PrivacyPolicyScreen()),
                              );
                            },
                          ),
                          _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.headset_mic_outlined,
                            text: "Help & Support",
                            onTap: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(builder: (context) => const HelpSupportScreen()),
                              );
                            },
                          ),
                          _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.description_outlined,
                            text: "Request account deletion",
                            onTap: () => _requestAccountDeletion(),
                          ),
                          _buildDivider(),
                          _buildMenuItem(
                            icon: Icons.logout,
                            text: "Log out",
                            onTap: () => _handleLogout(),
                            isLastItem: true,
                          ),
                        ]),

                        const SizedBox(height: 40), // Bottom padding
                      ],
                    ),
                  ),
                ],
              ),
            );
  }

  Future<void> _handleLogout() async {
    final shouldLogout = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: Text('Log out', style: TextStyle(fontFamily: 'CenturyGothic', fontWeight: FontWeight.w700)),
        content: Text('Are you sure you want to log out?', style: TextStyle(fontFamily: 'CenturyGothic', )),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text('Cancel', style: TextStyle(fontFamily: 'CenturyGothic', color: Colors.grey)),
          ),
          TextButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text('Log out', style: TextStyle(fontFamily: 'CenturyGothic', color: primaryPurple, fontWeight: FontWeight.w600)),
          ),
        ],
      ),
    );

    if (shouldLogout != true) return;

    try {
      final token = await AuthStorage.getToken();
      if (token != null && token.isNotEmpty) {
        await AuthApi.logout(token: token);
      } else {
        await AuthStorage.clearToken();
      }

      if (mounted) {
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(builder: (_) => const RoleSelectionScreen()),
          (route) => false,
        );
      }
    } catch (e) {
      // Even if logout API fails, clear local token and navigate out
      await AuthStorage.clearToken();
      if (mounted) {
        Navigator.of(context).pushAndRemoveUntil(
          MaterialPageRoute(builder: (_) => const RoleSelectionScreen()),
          (route) => false,
        );
      }
    }
  }

  Future<void> _requestAccountDeletion() async {
    final shouldDelete = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: Text('Delete Account', style: TextStyle(fontFamily: 'CenturyGothic', fontWeight: FontWeight.w700)),
        content: Text(
          'Are you sure you want to request account deletion? This action cannot be undone. Your data will be permanently removed.',
          style: TextStyle(fontFamily: 'CenturyGothic', ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text('Cancel', style: TextStyle(fontFamily: 'CenturyGothic', color: Colors.grey)),
          ),
          TextButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text('Delete Account', style: TextStyle(fontFamily: 'CenturyGothic', color: Colors.red, fontWeight: FontWeight.w600)),
          ),
        ],
      ),
    );

    if (shouldDelete != true || !mounted) return;

    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          'Account deletion request submitted. Our team will process it within 48 hours.',
          style: TextStyle(fontFamily: 'CenturyGothic', ),
        ),
        backgroundColor: Colors.orange,
        duration: const Duration(seconds: 4),
      ),
    );
  }


  Widget _defaultAvatar() {
    return Container(
      color: const Color(0xFFD9D9D9),
      child: const Icon(Icons.person, size: 40, color: Colors.white),
    );
  }

  // --- Helper Widgets ---

  // 1. White Card Container
  Widget _buildMenuSection(List<Widget> children) {
    return Container(
      width: double.infinity,
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.03),
            blurRadius: 10,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Column(
        children: children,
      ),
    );
  }

  // 2. Individual Menu Item
  Widget _buildMenuItem({
    required IconData icon,
    required String text,
    required VoidCallback onTap,
    bool isLastItem = false,
  }) {
    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onTap,
        borderRadius: isLastItem 
            ? const BorderRadius.vertical(bottom: Radius.circular(20))
            : null, // Rounds click effect for last item
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
          child: Row(
            children: [
              Icon(icon, color: Colors.grey[600], size: 22),
              const SizedBox(width: 16),
              Expanded(
                child: Text(
                  text,
                  style: TextStyle(fontFamily: 'CenturyGothic', 
                    fontSize: 15,
                    color: textDark,
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ),
              Icon(Icons.chevron_right, color: Colors.grey[900], size: 20),
            ],
          ),
        ),
      ),
    );
  }

  // 3. Divider
  Widget _buildDivider() {
    return Divider(
      height: 1,
      thickness: 1,
      color: Colors.grey[100],
      indent: 0, // Full width divider inside the card
    );
  }
}
