import 'package:flutter/material.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';

class HelpSupportScreen extends StatefulWidget {
  const HelpSupportScreen({super.key});

  @override
  State<HelpSupportScreen> createState() => _HelpSupportScreenState();
}

class _HelpSupportScreenState extends State<HelpSupportScreen> {
  static const Color primaryPurple = Color(0xFF6229E8);
  static const Color scaffoldBg = Color(0xFFF5F7FB);
  static const Color textDark = Color(0xFF1F2937);
  static const Color textGrey = Color(0xFF6B7280);

  int? _expandedIndex;

  // Ticket form
  final _formKey = GlobalKey<FormState>();
  final _subjectController = TextEditingController();
  final _descriptionController = TextEditingController();
  final FocusNode _subjectFocus = FocusNode();
  final FocusNode _descriptionFocus = FocusNode();
  bool _isSubmitting = false;

  final List<Map<String, String>> _faqs = [
    {
      "q": "How do I book a service?",
      "a":
          "Open the app, browse available services on the Home screen, select the service you need, choose your preferred date and time, and confirm your booking. You'll receive a confirmation notification instantly.",
    },
    {
      "q": "How do I cancel a booking?",
      "a":
          "Go to 'Your Bookings' in your Profile, select the booking you want to cancel, and tap 'Cancel Booking'. Cancellations made 2+ hours before the scheduled time are free of charge.",
    },
    {
      "q": "Are the service professionals verified?",
      "a":
          "Yes! All Book My Maid service partners undergo thorough background checks, identity verification, and skill assessments before being onboarded. Your safety is our top priority.",
    },
    {
      "q": "How do I track my service professional?",
      "a":
          "Once your booking is confirmed and the professional is on the way, you can track their live location from the booking details screen.",
    },
    {
      "q": "What if I'm not satisfied with the service?",
      "a":
          "If you're not satisfied, please report the issue within 24 hours of the service completion. Our support team will investigate and arrange a re-service or appropriate refund.",
    },
    {
      "q": "How do I update my address or profile?",
      "a":
          "Go to Profile > Edit Profile to update your personal details, or Profile > Address Book to manage your saved addresses.",
    },
    {
      "q": "What payment methods are accepted?",
      "a":
          "We accept UPI, debit/credit cards, net banking, and popular digital wallets. Cash on delivery may be available for select services.",
    },
    {
      "q": "How do I become a Book My Maid partner?",
      "a":
          "Select 'Partner' on the login screen and complete the partner registration process. Upload your documents for verification and start earning once approved.",
    },
  ];

  @override
  void initState() {
    super.initState();
    _subjectFocus.addListener(() => setState(() {}));
    _descriptionFocus.addListener(() => setState(() {}));
  }

  @override
  void dispose() {
    _subjectController.dispose();
    _descriptionController.dispose();
    _subjectFocus.dispose();
    _descriptionFocus.dispose();
    super.dispose();
  }

  Future<void> _submitTicket() async {
    if (!(_formKey.currentState?.validate() ?? false)) return;
    FocusScope.of(context).unfocus();

    final token = await AuthStorage.getToken();
    if (token == null || token.isEmpty) {
      _showSnack('Not logged in', isError: true);
      return;
    }

    setState(() => _isSubmitting = true);
    try {
      final result = await AuthApi.createTicket(
        token: token,
        subject: _subjectController.text.trim(),
        description: _descriptionController.text.trim(),
      );
      if (!mounted) return;
      final success = result['success'] == true;
      if (success) {
        final ticketId = result['data']?['ticket_id']?.toString() ?? '';
        _subjectController.clear();
        _descriptionController.clear();
        _showTicketSuccessDialog(ticketId);
      } else {
        _showSnack(result['message']?.toString() ?? 'Failed to create ticket', isError: true);
      }
    } catch (e) {
      if (mounted) _showSnack('Error: $e', isError: true);
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
  }

  void _showSnack(String msg, {bool isError = false}) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(msg, style: const TextStyle(fontFamily: 'CenturyGothic')),
        backgroundColor: isError ? Colors.red : Colors.green,
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
        margin: const EdgeInsets.fromLTRB(16, 0, 16, 12),
      ),
    );
  }

  void _showTicketSuccessDialog(String ticketId) {
    showDialog<void>(
      context: context,
      builder: (_) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
        contentPadding: const EdgeInsets.fromLTRB(24, 28, 24, 20),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: primaryPurple.withValues(alpha:0.1),
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.check_circle_outline_rounded,
                  color: primaryPurple, size: 40),
            ),
            const SizedBox(height: 16),
            const Text(
              'Ticket Raised!',
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 18,
                fontWeight: FontWeight.w700,
                color: textDark,
              ),
            ),
            const SizedBox(height: 8),
            if (ticketId.isNotEmpty) ...[
              Text(
                'Ticket ID: $ticketId',
                style: const TextStyle(
                  fontFamily: 'CenturyGothic',
                  fontSize: 13,
                  fontWeight: FontWeight.w700,
                  color: primaryPurple,
                ),
              ),
              const SizedBox(height: 8),
            ],
            const Text(
              'Our support team will get back to you within 30 minutes.',
              textAlign: TextAlign.center,
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 13,
                color: textGrey,
                height: 1.5,
              ),
            ),
            const SizedBox(height: 20),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: () => Navigator.pop(context),
                style: ElevatedButton.styleFrom(
                  backgroundColor: primaryPurple,
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(12)),
                  elevation: 0,
                  padding: const EdgeInsets.symmetric(vertical: 12),
                ),
                child: const Text(
                  'Done',
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    color: Colors.white,
                    fontWeight: FontWeight.w700,
                    fontSize: 14,
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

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
                        "Help & Support",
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

                Expanded(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.symmetric(horizontal: 16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        _buildHeaderCard(),
                        const SizedBox(height: 16),

                        // _buildContactSection(),
                        // const SizedBox(height: 20),

                        // Raise a Ticket
                        _buildRaiseTicketSection(),
                        const SizedBox(height: 20),

                        // const Padding(
                        //   padding: EdgeInsets.only(left: 4, bottom: 12),
                        //   child: Text(
                        //     "Frequently Asked Questions",
                        //     style: TextStyle(
                        //       fontFamily: 'CenturyGothic',
                        //       fontSize: 16,
                        //       fontWeight: FontWeight.w700,
                        //       color: textDark,
                        //     ),
                        //   ),
                        // ),

                        // ..._faqs.asMap().entries.map((entry) {
                        //   return _buildFaqItem(entry.key, entry.value);
                        // }),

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
            color: Colors.black.withValues(alpha:0.04),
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
              color: primaryPurple.withValues(alpha:0.1),
              borderRadius: BorderRadius.circular(14),
            ),
            child: const Icon(Icons.headset_mic_rounded, color: primaryPurple, size: 28),
          ),
          const SizedBox(width: 16),
          const Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  "We're here to help!",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 16,
                    fontWeight: FontWeight.w700,
                    color: textDark,
                  ),
                ),
                SizedBox(height: 4),
                Text(
                  "Available 24/7 for your queries",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 13,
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

  Widget _buildContactSection() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Padding(
          padding: EdgeInsets.only(left: 4, bottom: 12),
          child: Text(
            "Contact Us",
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 16,
              fontWeight: FontWeight.w700,
              color: textDark,
            ),
          ),
        ),
        Row(
          children: [
            Expanded(
              child: _buildContactCard(
                icon: Icons.chat_bubble_outline_rounded,
                label: "Live Chat",
                sublabel: "Chat with us",
                color: const Color(0xFF6229E8),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: _buildContactCard(
                icon: Icons.phone_outlined,
                label: "Call Us",
                sublabel: "+91 98765 43210",
                color: const Color(0xFFD97706),
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _buildContactCard({
    required IconData icon,
    required String label,
    required String sublabel,
    required Color color,
  }) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha:0.04),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(
              color: color.withValues(alpha:0.1),
              borderRadius: BorderRadius.circular(10),
            ),
            child: Icon(icon, color: color, size: 22),
          ),
          const SizedBox(height: 10),
          Text(
            label,
            style: const TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 13,
              fontWeight: FontWeight.w700,
              color: textDark,
            ),
          ),
          const SizedBox(height: 2),
          Text(
            sublabel,
            style: const TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 11,
              color: textGrey,
            ),
            overflow: TextOverflow.ellipsis,
          ),
        ],
      ),
    );
  }

  Widget _buildRaiseTicketSection() {
    return Form(
      key: _formKey,
      child: Container(
        width: double.infinity,
        padding: const EdgeInsets.all(20),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(20),
          boxShadow: [
            BoxShadow(
              color: Colors.black.withValues(alpha:0.04),
              blurRadius: 12,
              offset: const Offset(0, 4),
            ),
          ],
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  padding: const EdgeInsets.all(8),
                  decoration: BoxDecoration(
                    color: primaryPurple.withValues(alpha:0.1),
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: const Icon(Icons.confirmation_number_outlined,
                      color: primaryPurple, size: 20),
                ),
                const SizedBox(width: 12),
                const Text(
                  "Raise a Ticket",
                  style: TextStyle(
                    fontFamily: 'CenturyGothic',
                    fontSize: 16,
                    fontWeight: FontWeight.w700,
                    color: textDark,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 6),
            const Text(
              "Describe your issue and we'll get back to you shortly.",
              style: TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 12,
                color: textGrey,
              ),
            ),
            const SizedBox(height: 18),

            // Subject field
            _buildField(
              controller: _subjectController,
              focusNode: _subjectFocus,
              hint: 'Subject',
              validator: (v) =>
                  (v == null || v.trim().isEmpty) ? 'Subject is required' : null,
              maxLines: 1,
            ),
            const SizedBox(height: 12),

            // Description field
            _buildField(
              controller: _descriptionController,
              focusNode: _descriptionFocus,
              hint: 'Describe your issue in detail...',
              validator: (v) =>
                  (v == null || v.trim().isEmpty) ? 'Description is required' : null,
              maxLines: 5,
            ),
            const SizedBox(height: 18),

            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: _isSubmitting ? null : _submitTicket,
                style: ElevatedButton.styleFrom(
                  backgroundColor: primaryPurple,
                  disabledBackgroundColor: primaryPurple.withValues(alpha:0.5),
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(14)),
                  elevation: 0,
                  padding: const EdgeInsets.symmetric(vertical: 14),
                ),
                child: _isSubmitting
                    ? const SpinKitWave(color: Colors.white, size: 20)
                    : const Text(
                        'Submit Ticket',
                        style: TextStyle(
                          fontFamily: 'CenturyGothic',
                          color: Colors.white,
                          fontSize: 15,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildField({
    required TextEditingController controller,
    required FocusNode focusNode,
    required String hint,
    required String? Function(String?) validator,
    required int maxLines,
  }) {
    final bool focused = focusNode.hasFocus;
    return TextFormField(
      controller: controller,
      focusNode: focusNode,
      maxLines: maxLines,
      validator: validator,
      style: const TextStyle(
        fontFamily: 'CenturyGothic',
        fontSize: 14,
        color: textDark,
      ),
      decoration: InputDecoration(
        hintText: hint,
        hintStyle: const TextStyle(
          fontFamily: 'CenturyGothic',
          color: textGrey,
          fontSize: 13,
        ),
        filled: true,
        fillColor: const Color(0xFFF7F5FF),
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: BorderSide.none,
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: BorderSide(
              color: focused ? primaryPurple : const Color(0xFFE5E5E5),
              width: 1.5),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: const BorderSide(color: primaryPurple, width: 1.8),
        ),
        errorBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: const BorderSide(color: Colors.red, width: 1.5),
        ),
        focusedErrorBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12),
          borderSide: const BorderSide(color: Colors.red, width: 1.8),
        ),
      ),
    );
  }

  Widget _buildFaqItem(int index, Map<String, String> faq) {
    final isExpanded = _expandedIndex == index;
    return Container(
      margin: const EdgeInsets.only(bottom: 10),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha:0.03),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Theme(
        data: Theme.of(context).copyWith(dividerColor: Colors.transparent),
        child: ExpansionTile(
          tilePadding:
              const EdgeInsets.symmetric(horizontal: 18, vertical: 4),
          childrenPadding:
              const EdgeInsets.only(left: 18, right: 18, bottom: 16),
          onExpansionChanged: (expanded) {
            setState(() => _expandedIndex = expanded ? index : null);
          },
          initiallyExpanded: isExpanded,
          leading: Container(
            width: 30,
            height: 30,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              color: isExpanded
                  ? primaryPurple
                  : primaryPurple.withValues(alpha:0.1),
              borderRadius: BorderRadius.circular(8),
            ),
            child: Icon(
              Icons.help_outline_rounded,
              color: isExpanded ? Colors.white : primaryPurple,
              size: 16,
            ),
          ),
          title: Text(
            faq["q"]!,
            style: TextStyle(
              fontFamily: 'CenturyGothic',
              fontSize: 14,
              fontWeight: FontWeight.w600,
              color: isExpanded ? primaryPurple : textDark,
            ),
          ),
          trailing: Icon(
            isExpanded
                ? Icons.keyboard_arrow_up_rounded
                : Icons.keyboard_arrow_down_rounded,
            color: isExpanded ? primaryPurple : textGrey,
          ),
          children: [
            Text(
              faq["a"]!,
              style: const TextStyle(
                fontFamily: 'CenturyGothic',
                fontSize: 13,
                color: textGrey,
                height: 1.7,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
