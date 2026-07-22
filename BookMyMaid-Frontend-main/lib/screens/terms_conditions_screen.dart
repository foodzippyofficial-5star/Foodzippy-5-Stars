import 'package:flutter/material.dart';

class TermsConditionsScreen extends StatelessWidget {
  const TermsConditionsScreen({super.key});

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
                        "Terms & Conditions",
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

                        _buildSection(
                          number: "1",
                          title: "Acceptance of Terms",
                          content:
                              "By downloading, installing, or using the Pronto application, you agree to be bound by these Terms and Conditions. If you do not agree with any part of these terms, you must not use our services. These terms apply to all users including customers and service partners.",
                        ),

                        _buildSection(
                          number: "2",
                          title: "Services Provided",
                          content:
                              "Pronto acts as an intermediary platform connecting customers with independent service professionals. We do not directly employ service providers. The quality of service is the responsibility of the respective service partner. Pronto strives to ensure all partners are verified and trained.",
                        ),

                        _buildSection(
                          number: "3",
                          title: "User Accounts",
                          content:
                              "You must create an account to access our services. You are responsible for maintaining the confidentiality of your account credentials. You must provide accurate, complete, and up-to-date information. Pronto reserves the right to suspend or terminate accounts that violate these terms.",
                        ),

                        _buildSection(
                          number: "4",
                          title: "Booking & Cancellations",
                          content:
                              "Bookings are confirmed upon successful payment or confirmation. Cancellations must be made at least 2 hours before the scheduled service. Late cancellations or no-shows may attract a cancellation fee. Pronto reserves the right to modify cancellation policies.",
                        ),

                        _buildSection(
                          number: "5",
                          title: "Payments & Refunds",
                          content:
                              "All payments are processed securely through our payment gateway. Prices are inclusive of applicable taxes unless stated otherwise. Refunds, if applicable, will be processed within 5–7 business days. Pronto is not responsible for third-party payment gateway issues.",
                        ),

                        _buildSection(
                          number: "6",
                          title: "Prohibited Activities",
                          content:
                              "Users must not misuse the platform, engage in fraudulent activities, harass service professionals, or attempt to solicit services outside the platform. Any violation may result in immediate account termination and legal action.",
                        ),

                        _buildSection(
                          number: "7",
                          title: "Limitation of Liability",
                          content:
                              "Pronto shall not be liable for any indirect, incidental, or consequential damages arising from the use of our services. Our maximum liability is limited to the amount paid for the specific service in question. We are not responsible for losses due to force majeure events.",
                        ),

                        _buildSection(
                          number: "8",
                          title: "Intellectual Property",
                          content:
                              "All content, trademarks, logos, and intellectual property on the Pronto platform are owned by Pronto. Unauthorized use, reproduction, or distribution of any content is strictly prohibited.",
                        ),

                        _buildSection(
                          number: "9",
                          title: "Governing Law",
                          content:
                              "These Terms shall be governed by and construed in accordance with the laws of India. Any disputes arising shall be subject to the exclusive jurisdiction of the courts in India.",
                        ),

                        _buildSection(
                          number: "10",
                          title: "Changes to Terms",
                          content:
                              "Pronto reserves the right to modify these Terms & Conditions at any time. Users will be notified of significant changes. Continued use of the platform after changes constitutes acceptance of the updated terms.",
                        ),

                        // Contact info
                        Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(20),
                          decoration: BoxDecoration(
                            color: primaryPurple.withValues(alpha: 0.06),
                            borderRadius: BorderRadius.circular(16),
                            border: Border.all(
                              color: primaryPurple.withValues(alpha: 0.15),
                            ),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const Text(
                                "Questions about our Terms?",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 14,
                                  fontWeight: FontWeight.w700,
                                  color: primaryPurple,
                                ),
                              ),
                              const SizedBox(height: 6),
                              const Text(
                                "Contact us at legal@prontobe.com",
                                style: TextStyle(
                                  fontFamily: 'CenturyGothic',
                                  fontSize: 13,
                                  color: textGrey,
                                ),
                              ),
                            ],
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
            child: const Icon(Icons.edit_note_rounded, color: primaryPurple, size: 28),
          ),
          const SizedBox(width: 16),
          const Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  "Terms & Conditions",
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

  Widget _buildSection({
    required String number,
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
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: 28,
                height: 28,
                alignment: Alignment.center,
                decoration: BoxDecoration(
                  color: primaryPurple,
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  number,
                  style: const TextStyle(
                    fontFamily: 'CenturyGothic',
                    color: Colors.white,
                    fontSize: 13,
                    fontWeight: FontWeight.w700,
                  ),
                ),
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
