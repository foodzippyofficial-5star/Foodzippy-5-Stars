import 'package:flutter/material.dart';

class AboutUsScreen extends StatelessWidget {
  const AboutUsScreen({super.key});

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
          // Purple header background
          Container(
            height: 200,
            width: double.infinity,
            color: primaryPurple,
          ),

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
                        "About Us",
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

                const SizedBox(height: 20),

                // Logo / Icon in purple area
                Container(
                  width: 80,
                  height: 80,
                  decoration: BoxDecoration(
                    color: Colors.white,
                    shape: BoxShape.circle,
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: 0.15),
                        blurRadius: 16,
                        offset: const Offset(0, 6),
                      ),
                    ],
                  ),
                  child: const Icon(Icons.cleaning_services_rounded,
                      size: 42, color: primaryPurple),
                ),

                const SizedBox(height: 20),

                // Scrollable content
                Expanded(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                    child: Column(
                      children: [
                        // App name card
                        _buildCard(
                          child: Column(
                            children: [
                              const Text(
                                "Book My Maid",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 26,
                                  fontWeight: FontWeight.w700,
                                  color: primaryPurple,
                                ),
                              ),
                              const SizedBox(height: 4),
                              const Text(
                                "Your Trusted Home Service Partner",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 14,
                                  color: textGrey,
                                  fontWeight: FontWeight.w500,
                                ),
                              ),
                              const SizedBox(height: 16),
                              Divider(color: Colors.grey[100], height: 1),
                              const SizedBox(height: 16),
                              const Text(
                                "Book My Maid is a premium on-demand home services platform "
                                "connecting households with skilled, verified professionals. "
                                "Whether you need a maid, cook, babysitter, or deep-cleaning "
                                "expert — we've got you covered, fast and reliably.",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 14,
                                  color: textGrey,
                                  height: 1.7,
                                ),
                                textAlign: TextAlign.center,
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 16),

                        // Mission
                        _buildSectionCard(
                          icon: Icons.flag_rounded,
                          title: "Our Mission",
                          content:
                              "To simplify everyday living by providing instant access to reliable, "
                              "background-verified home service professionals — so you can focus on "
                              "what matters most to you.",
                        ),

                        const SizedBox(height: 16),

                        // Vision
                        _buildSectionCard(
                          icon: Icons.visibility_rounded,
                          title: "Our Vision",
                          content:
                              "To become India's most trusted home services ecosystem, empowering "
                              "millions of households with quality services while creating dignified "
                              "livelihoods for skilled professionals across the country.",
                        ),

                        const SizedBox(height: 16),

                        // Why choose us
                        _buildCard(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              _sectionHeader(Icons.star_rounded, "Why Choose Book My Maid?"),
                              const SizedBox(height: 16),
                              _buildFeatureRow(
                                Icons.verified_user_rounded,
                                "Verified Professionals",
                                "All our partners undergo strict background checks and training.",
                              ),
                              const SizedBox(height: 14),
                              _buildFeatureRow(
                                Icons.flash_on_rounded,
                                "Instant Booking",
                                "Book a service in under 60 seconds, available 24/7.",
                              ),
                              const SizedBox(height: 14),
                              _buildFeatureRow(
                                Icons.support_agent_rounded,
                                "24/7 Support",
                                "Our dedicated team is always here to assist you.",
                              ),
                              const SizedBox(height: 14),
                              _buildFeatureRow(
                                Icons.currency_rupee_rounded,
                                "Transparent Pricing",
                                "No hidden charges. What you see is what you pay.",
                              ),
                            ],
                          ),
                        ),

                        const SizedBox(height: 16),

                        // Stats
                        _buildCard(
                          child: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceAround,
                            children: [
                              _buildStat("10K+", "Happy\nCustomers"),
                              _buildVerticalDivider(),
                              _buildStat("2K+", "Verified\nPartners"),
                              _buildVerticalDivider(),
                              _buildStat("15+", "Services\nOffered"),
                            ],
                          ),
                        ),

                        const SizedBox(height: 16),

                        // Contact
                        // _buildCard(
                        //   child: Column(
                        //     crossAxisAlignment: CrossAxisAlignment.start,
                        //     children: [
                        //       // _sectionHeader(Icons.contact_mail_rounded, "Get in Touch"),
                        //       const SizedBox(height: 16),
                        //       _buildContactRow(Icons.email_outlined, "support@prontobe.com"),
                        //       const SizedBox(height: 10),
                        //       _buildContactRow(Icons.language_outlined, "www.prontobe.com"),
                        //       const SizedBox(height: 10),
                        //       _buildContactRow(Icons.location_on_outlined, "India"),
                        //     ],
                        //   ),
                        // ),

                        const SizedBox(height: 24),

                        const Text(
                          "© 2025 Book My Maid. All rights reserved.",
                          style: TextStyle(
                            fontFamily: 'CenturyGothic',
                            fontSize: 12,
                            color: textGrey,
                          ),
                        ),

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

  Widget _buildCard({required Widget child}) {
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
      child: child,
    );
  }

  Widget _buildSectionCard({
    required IconData icon,
    required String title,
    required String content,
  }) {
    return _buildCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          _sectionHeader(icon, title),
          const SizedBox(height: 12),
          Text(
            content,
            style: const TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 14,
              color: textGrey,
              height: 1.7,
            ),
          ),
        ],
      ),
    );
  }

  Widget _sectionHeader(IconData icon, String title) {
    return Row(
      children: [
        Container(
          padding: const EdgeInsets.all(8),
          decoration: BoxDecoration(
            color: primaryPurple.withValues(alpha: 0.1),
            borderRadius: BorderRadius.circular(10),
          ),
          child: Icon(icon, color: primaryPurple, size: 20),
        ),
        const SizedBox(width: 12),
        Text(
          title,
          style: const TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 16,
            fontWeight: FontWeight.w700,
            color: textDark,
          ),
        ),
      ],
    );
  }

  Widget _buildFeatureRow(IconData icon, String title, String subtitle) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          padding: const EdgeInsets.all(6),
          decoration: BoxDecoration(
            color: primaryPurple.withValues(alpha: 0.08),
            borderRadius: BorderRadius.circular(8),
          ),
          child: Icon(icon, color: primaryPurple, size: 18),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: const TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: textDark,
                ),
              ),
              const SizedBox(height: 2),
              Text(
                subtitle,
                style: const TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 13,
                  color: textGrey,
                  height: 1.5,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildStat(String value, String label) {
    return Column(
      children: [
        Text(
          value,
          style: const TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 22,
            fontWeight: FontWeight.w700,
            color: primaryPurple,
          ),
        ),
        const SizedBox(height: 4),
        Text(
          label,
          style: const TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 12,
            color: textGrey,
          ),
          textAlign: TextAlign.center,
        ),
      ],
    );
  }

  Widget _buildVerticalDivider() {
    return Container(width: 1, height: 40, color: const Color(0xFFE5E7EB));
  }

  Widget _buildContactRow(IconData icon, String text) {
    return Row(
      children: [
        Icon(icon, color: primaryPurple, size: 18),
        const SizedBox(width: 12),
        Text(
          text,
          style: const TextStyle(
            fontFamily: 'CenturyGothic',
            fontSize: 14,
            color: textGrey,
          ),
        ),
      ],
    );
  }
}
