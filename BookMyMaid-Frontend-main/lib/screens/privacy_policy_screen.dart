import 'package:flutter/material.dart';

class PrivacyPolicyScreen extends StatelessWidget {
  const PrivacyPolicyScreen({super.key});

  static const Color primaryPurple = Color(0xFF6229E8);
  static const Color scaffoldBg = Color(0xFFF5F7FB);
  static const Color textDark = Color(0xFF1F2937);
  static const Color textGrey = Color(0xFF6B7280);

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: scaffoldBg,
      body: Stack(
        children: [
          Container(height: 140, width: double.infinity, color: primaryPurple),
          SafeArea(
            child: Column(
              children: [
                // App Bar
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                  child: Row(
                    children: [
                      GestureDetector(
                        onTap: () => Navigator.pop(context),
                        child: const Icon(Icons.arrow_back, color: Colors.white, size: 24),
                      ),
                      const SizedBox(width: 16),
                      const Text(
                        "Privacy Policy",
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                ),

                const SizedBox(height: 12),

                // Content
                Expanded(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        // Header card
                        _buildHeaderCard(),
                        const SizedBox(height: 16),

                        // Commitment banner
                        _buildCommitmentBanner(),
                        const SizedBox(height: 16),

                        _buildSection(
                          icon: Icons.info_outline_rounded,
                          title: "Information We Collect",
                          content:
                              "We collect information you provide directly, such as your name, phone number, email address, and location. We also collect usage data, device information, and transaction details to improve our services and ensure a personalized experience.",
                        ),

                        _buildSection(
                          icon: Icons.settings_outlined,
                          title: "How We Use Your Information",
                          content:
                              "Your information is used to process bookings, facilitate payments, match you with service professionals, send service updates and notifications, improve our platform, and comply with legal obligations. We never sell your personal data to third parties.",
                        ),

                        _buildSection(
                          icon: Icons.share_outlined,
                          title: "Information Sharing",
                          content:
                              "We share relevant information with service partners to fulfill your bookings (e.g., your name, address, and service requirements). We may share data with payment processors and analytics providers under strict confidentiality agreements.",
                        ),

                        _buildSection(
                          icon: Icons.location_on_outlined,
                          title: "Location Data",
                          content:
                              "We collect location data to provide accurate service delivery and match nearby professionals. Location access is required for the app to function properly. You can manage location permissions in your device settings at any time.",
                        ),

                        _buildSection(
                          icon: Icons.lock_outline_rounded,
                          title: "Data Security",
                          content:
                              "We use industry-standard encryption (TLS/SSL) to protect your data in transit and at rest. Access to your personal information is restricted to authorized personnel only. We conduct regular security audits to maintain the integrity of our systems.",
                        ),

                        _buildSection(
                          icon: Icons.cookie_outlined,
                          title: "Cookies & Tracking",
                          content:
                              "We use cookies and similar technologies to remember your preferences, analyze usage patterns, and deliver relevant content. You can manage cookie preferences in your browser or app settings, though disabling them may affect functionality.",
                        ),

                        _buildSection(
                          icon: Icons.child_care_outlined,
                          title: "Children's Privacy",
                          content:
                              "Book My Maid services are not intended for individuals under the age of 18. We do not knowingly collect personal information from minors. If we discover that a child's data has been collected inadvertently, we will delete it promptly.",
                        ),

                        _buildSection(
                          icon: Icons.manage_accounts_outlined,
                          title: "Your Rights",
                          content:
                              "You have the right to access, update, or delete your personal information at any time. You can request a copy of your data, opt-out of marketing communications, and withdraw consent for data processing by contacting our support team.",
                        ),

                        _buildSection(
                          icon: Icons.update_rounded,
                          title: "Policy Updates",
                          content:
                              "We may update this Privacy Policy periodically to reflect changes in our practices or applicable laws. We will notify you of material changes via the app or email. Your continued use of Book My Maid after updates constitutes acceptance of the revised policy.",
                        ),

                        // Contact info
                        // Container(
                        //   width: double.infinity,
                        //   padding: const EdgeInsets.all(20),
                        //   decoration: BoxDecoration(
                        //     color: primaryPurple.withValues(alpha: 0.06),
                        //     borderRadius: BorderRadius.circular(16),
                        //     border: Border.all(
                        //       color: primaryPurple.withValues(alpha: 0.15),
                        //     ),
                        //   ),
                        //   child: Column(
                        //     crossAxisAlignment: CrossAxisAlignment.start,
                        //     children: [
                        //       const Row(
                        //         children: [
                        //           Icon(Icons.mail_outline_rounded,
                        //               color: primaryPurple, size: 18),
                        //           SizedBox(width: 8),
                        //           Text(
                        //             "Privacy Concerns?",
                        //             style: TextStyle(
                        //               fontFamily: 'CenturyGothic',
                        //               fontSize: 14,
                        //               fontWeight: FontWeight.w700,
                        //               color: primaryPurple,
                        //             ),
                        //           ),
                        //         ],
                        //       ),
                        //       const SizedBox(height: 6),
                        //       const Text(
                        //         "Reach us at privacy@prontobe.com",
                        //         style: TextStyle(
                        //           fontFamily: 'CenturyGothic',
                        //           fontSize: 13,
                        //           color: textGrey,
                        //         ),
                        //       ),
                        //     ],
                        //   ),
                        // ),

                        const SizedBox(height: 32),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildHeaderCard() {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.04),
            blurRadius: 12,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: primaryPurple.withValues(alpha: 0.1),
              borderRadius: BorderRadius.circular(14),
            ),
            child: const Icon(Icons.gpp_good_outlined, color: primaryPurple, size: 28),
          ),
          const SizedBox(width: 16),
          const Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  "Privacy Policy",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 16,
                    fontWeight: FontWeight.w700,
                    color: textDark,
                  ),
                ),
                SizedBox(height: 4),
                Text(
                  "Last updated: January 2025",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 12,
                    color: textGrey,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildCommitmentBanner() {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          colors: [Color(0xFF6229E8), Color(0xFF9B59D0)],
          begin: Alignment.centerLeft,
          end: Alignment.centerRight,
        ),
        borderRadius: BorderRadius.circular(16),
      ),
      child: const Row(
        children: [
          Icon(Icons.security_rounded, color: Colors.white, size: 28),
          SizedBox(width: 14),
          Expanded(
            child: Text(
              "Your privacy is our priority. We are committed to protecting your personal data.",
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                color: Colors.white,
                fontSize: 13,
                height: 1.5,
                fontWeight: FontWeight.w500,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildSection({
    required IconData icon,
    required String title,
    required String content,
  }) {
    return Container(
      width: double.infinity,
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.03),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.center,
            children: [
              Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: primaryPurple.withValues(alpha: 0.1),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Icon(icon, color: primaryPurple, size: 18),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Text(
                  title,
                  style: const TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 15,
                    fontWeight: FontWeight.w700,
                    color: textDark,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Text(
            content,
            style: const TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 13,
              color: textGrey,
              height: 1.7,
            ),
          ),
        ],
      ),
    );
  }
}
