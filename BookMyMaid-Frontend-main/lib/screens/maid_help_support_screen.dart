import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/gethelpsupport_models.dart'
    as help_support_model;
import 'package:maid_app/screens/chat_support_screen.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class MaidHelpSupportScreen extends StatefulWidget {
  const MaidHelpSupportScreen({super.key});

  @override
  State<MaidHelpSupportScreen> createState() => _MaidHelpSupportScreenState();
}

class _MaidHelpSupportScreenState extends State<MaidHelpSupportScreen> {
  static const Color primaryColor = Color(0xFF7D42F1);

  late final Future<help_support_model.GetHelpSupport> _helpFuture;

  // Ticket form
  final _formKey = GlobalKey<FormState>();
  final _subjectController = TextEditingController();
  final _descriptionController = TextEditingController();
  bool _isSubmitting = false;

  final List<Map<String, String>> _fallbackContacts = const [
    {
      'type': 'chat',
      'title': 'Chat with Us',
      'subtitle': 'Online 24/7',
      'phone': '',
    },
    {
      'type': 'call',
      'title': 'Call Support',
      'subtitle': '9am - 6pm',
      'phone': '+91-1234567890',
    },
  ];

  final List<Map<String, String>> _fallbackFaqs = const [
    {
      'question': 'How can I get more job requests?',
      'answer':
          'Complete your profile, stay online, and keep your availability updated. Accept jobs quickly and provide good service to maintain high ratings and receive more bookings.',
    },
    {
      'question': 'When will I receive my payment?',
      'answer':
          'Payments are processed after the job is completed. The amount is transferred to your registered bank account within 2-3 business days.',
    },
    {
      'question': 'My rating is low. How can I improve it?',
      'answer':
          'Provide quality service, arrive on time, and communicate politely with customers. Good service helps improve your rating.',
    },
    {
      'question': 'What should I do if a customer cancels booking?',
      'answer':
          'If a customer cancels, the job will be removed from your schedule and you will receive a notification in the app.',
    },
    {
      'question': 'How do I cancel a job if I cannot go?',
      'answer':
          'Open job details, tap Cancel Job, and select a reason. Try to cancel early to avoid affecting your rating.',
    },
    {
      'question': 'What should I do if the customer is not responding?',
      'answer':
          'Try calling or messaging through the app. If there is no response, report the issue in the Help section.',
    },
  ];

  @override
  void initState() {
    super.initState();
    _helpFuture = _loadHelpSupport();
  }

  @override
  void dispose() {
    _subjectController.dispose();
    _descriptionController.dispose();
    super.dispose();
  }

  Future<void> _submitTicket() async {
    if (!(_formKey.currentState?.validate() ?? false)) return;
    FocusScope.of(context).unfocus();

    final token = await AuthStorage.getPartnerToken();
    if (token == null || token.isEmpty) {
      _showSnack('Not logged in');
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
      if (result['success'] == true) {
        final ticketId = result['data']?['ticket_id']?.toString() ?? '';
        _subjectController.clear();
        _descriptionController.clear();
        _showTicketSuccessDialog(ticketId);
      } else {
        _showSnack(result['message']?.toString() ?? 'Failed to create ticket');
      }
    } catch (e) {
      if (mounted) _showSnack('Error: $e');
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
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
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color: primaryColor.withValues(alpha: 0.1),
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.check_circle_outline_rounded,
                  color: primaryColor, size: 38),
            ),
            const SizedBox(height: 14),
            Text('Ticket Raised!',
                style: GoogleFonts.inter(
                    fontSize: 17,
                    fontWeight: FontWeight.w700,
                    color: Colors.black87)),
            if (ticketId.isNotEmpty) ...[
              const SizedBox(height: 6),
              Text('ID: $ticketId',
                  style: GoogleFonts.inter(
                      fontSize: 13,
                      fontWeight: FontWeight.w700,
                      color: primaryColor)),
            ],
            const SizedBox(height: 8),
            Text(
              'Our support team will get back to you within 30 minutes.',
              textAlign: TextAlign.center,
              style: GoogleFonts.inter(
                  fontSize: 12,
                  color: Colors.black54,
                  height: 1.5),
            ),
            const SizedBox(height: 18),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: () => Navigator.pop(context),
                style: ElevatedButton.styleFrom(
                  backgroundColor: primaryColor,
                  elevation: 0,
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(12)),
                  padding: const EdgeInsets.symmetric(vertical: 12),
                ),
                child: Text('Done',
                    style: GoogleFonts.inter(
                        color: Colors.white,
                        fontWeight: FontWeight.w700,
                        fontSize: 14)),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Future<help_support_model.GetHelpSupport> _loadHelpSupport() async {
    final token = await AuthStorage.getPartnerToken();
    if (token == null || token.trim().isEmpty) {
      return help_support_model.GetHelpSupport(success: false);
    }

    return AuthApi.getPartnerHelpSupport(token: token);
  }

  Widget _buildTicketField({
    required TextEditingController controller,
    required String hint,
    required int maxLines,
    required String? Function(String?) validator,
  }) {
    return TextFormField(
      controller: controller,
      maxLines: maxLines,
      validator: validator,
      style: GoogleFonts.inter(fontSize: 13, color: Colors.black87),
      decoration: InputDecoration(
        hintText: hint,
        hintStyle: GoogleFonts.inter(fontSize: 12, color: Colors.black38),
        filled: true,
        fillColor: Colors.white,
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: BorderSide.none,
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: BorderSide(
              color: primaryColor.withValues(alpha: 0.25), width: 1.2),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: const BorderSide(color: primaryColor, width: 1.6),
        ),
        errorBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: const BorderSide(color: Colors.red, width: 1.2),
        ),
        focusedErrorBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(10),
          borderSide: const BorderSide(color: Colors.red, width: 1.6),
        ),
      ),
    );
  }

  void _showSnack(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  Future<void> _launchDialPad(String phone) async {
    final normalizedPhone = phone.trim();
    if (normalizedPhone.isEmpty) {
      _showSnack('Support is available from 9am to 6pm.');
      return;
    }

    final uri = Uri.parse('tel:$normalizedPhone');
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
      return;
    }

    _showSnack('Unable to open dial pad right now.');
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      body: SafeArea(
        child: FutureBuilder<help_support_model.GetHelpSupport>(
          future: _helpFuture,
          builder: (context, snapshot) {
            final payload = snapshot.data?.data;
            final contacts =
                payload?.contact ?? const <help_support_model.Contact>[];
            final faqs = payload?.faqs ?? const <help_support_model.Faq>[];

            final effectiveContacts = contacts.isNotEmpty
                ? contacts
                : _fallbackContacts
                    .map(
                      (c) => help_support_model.Contact(
                        type: c['type'],
                        label: c['title'],
                        description: c['subtitle'],
                        phone: c['phone'],
                        available: true,
                      ),
                    )
                    .toList(growable: false);

            final effectiveFaqs = faqs.isNotEmpty
                ? faqs
                    .map(
                      (f) => <String, String>{
                        'question': (f.question ?? 'FAQ').trim(),
                        'answer': (f.answer ?? 'Details coming soon.').trim(),
                      },
                    )
                    .where((f) => (f['question'] ?? '').isNotEmpty)
                    .toList(growable: false)
                : _fallbackFaqs;

            if (snapshot.connectionState == ConnectionState.waiting) {
              return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
            }

            return SingleChildScrollView(
              padding: const EdgeInsets.fromLTRB(20, 30, 20, 20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Stack(
                    alignment: Alignment.center,
                    children: [
                      Align(
                        alignment: Alignment.centerLeft,
                        child: InkWell(
                          onTap: () => Navigator.pop(context),
                          borderRadius: BorderRadius.circular(20),
                          child: Container(
                            width: 36,
                            height: 36,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              border: Border.all(
                                color: primaryColor.withOpacity(0.55),
                                width: 1,
                              ),
                            ),
                            child: const Icon(
                              Icons.arrow_back,
                              size: 18,
                              color: primaryColor,
                            ),
                          ),
                        ),
                      ),
                      Text(
                        'Help & Support',
                        style: GoogleFonts.inter(
                          fontSize: 18,
                          fontWeight: FontWeight.w700,
                          color: primaryColor,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 32),
                  Row(
                    children: List.generate(2, (index) {
                      final c = effectiveContacts[index];
                      final title = (c.label ?? '').trim().isEmpty
                          ? ((c.type ?? '').toLowerCase().contains('call')
                              ? 'Call Support'
                              : 'Chat with Us')
                          : c.label!.trim();
                      final subtitle = (c.description ?? '').trim().isEmpty
                          ? ((c.type ?? '').toLowerCase().contains('call')
                              ? '9am - 6pm'
                              : 'Online 24/7')
                          : c.description!.trim();
                      final isCall = (c.type ?? '').toLowerCase().contains(
                            'call',
                          );

                      return Expanded(
                        child: Padding(
                          padding: EdgeInsets.only(
                            right: index == 0 ? 8 : 0,
                            left: index == 1 ? 8 : 0,
                          ),
                          child: InkWell(
                            onTap: () async {
                              if (isCall) {
                                await _launchDialPad(c.phone ?? '');
                                return;
                              }

                              await Navigator.push(
                                context,
                                MaterialPageRoute(
                                  builder: (_) => const ChatSupportScreen(),
                                ),
                              );
                            },
                            borderRadius: BorderRadius.circular(16),
                            child: Container(
                              height: 100,
                              padding: const EdgeInsets.symmetric(
                                horizontal: 16,
                                vertical: 16,
                              ),
                              decoration: BoxDecoration(
                                borderRadius: BorderRadius.circular(16),
                                border: Border.all(
                                  color: primaryColor.withOpacity(0.3),
                                  width: 1,
                                ),
                              ),
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Icon(
                                    isCall ? Icons.call : Icons.chat,
                                    size: 20,
                                    color: primaryColor,
                                  ),
                                  const SizedBox(height: 12),
                                  Text(
                                    title,
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                    style: GoogleFonts.inter(
                                      fontSize: 13,
                                      fontWeight: FontWeight.w700,
                                      color: Colors.black,
                                    ),
                                  ),
                                  const SizedBox(height: 4),
                                  Text(
                                    subtitle,
                                    maxLines: 1,
                                    overflow: TextOverflow.ellipsis,
                                    style: GoogleFonts.inter(
                                      fontSize: 11,
                                      fontWeight: FontWeight.w400,
                                      color: Colors.black87,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ),
                      );
                    }),
                  ),
                  const SizedBox(height: 32),
                  // ── Raise a Ticket ────────────────────────────────────────
                  Form(
                    key: _formKey,
                    child: Container(
                      padding: const EdgeInsets.all(18),
                      decoration: BoxDecoration(
                        color: const Color(0xFFF9F3FF),
                        borderRadius: BorderRadius.circular(16),
                        border: Border.all(
                          color: primaryColor.withValues(alpha: 0.2),
                        ),
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            children: [
                              Container(
                                padding: const EdgeInsets.all(7),
                                decoration: BoxDecoration(
                                  color: primaryColor.withValues(alpha: 0.12),
                                  borderRadius: BorderRadius.circular(8),
                                ),
                                child: const Icon(
                                    Icons.confirmation_number_outlined,
                                    color: primaryColor,
                                    size: 18),
                              ),
                              const SizedBox(width: 10),
                              Text('Raise a Ticket',
                                  style: GoogleFonts.inter(
                                      fontSize: 15,
                                      fontWeight: FontWeight.w700,
                                      color: primaryColor)),
                            ],
                          ),
                          const SizedBox(height: 4),
                          Text('Describe your issue and we\'ll respond shortly.',
                              style: GoogleFonts.inter(
                                  fontSize: 11, color: Colors.black54)),
                          const SizedBox(height: 14),
                          _buildTicketField(
                            controller: _subjectController,
                            hint: 'Subject',
                            maxLines: 1,
                            validator: (v) => (v == null || v.trim().isEmpty)
                                ? 'Subject is required'
                                : null,
                          ),
                          const SizedBox(height: 10),
                          _buildTicketField(
                            controller: _descriptionController,
                            hint: 'Describe your issue in detail...',
                            maxLines: 4,
                            validator: (v) => (v == null || v.trim().isEmpty)
                                ? 'Description is required'
                                : null,
                          ),
                          const SizedBox(height: 14),
                          SizedBox(
                            width: double.infinity,
                            child: ElevatedButton(
                              onPressed: _isSubmitting ? null : _submitTicket,
                              style: ElevatedButton.styleFrom(
                                backgroundColor: primaryColor,
                                disabledBackgroundColor:
                                    primaryColor.withValues(alpha: 0.5),
                                elevation: 0,
                                shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(12)),
                                padding:
                                    const EdgeInsets.symmetric(vertical: 13),
                              ),
                              child: _isSubmitting
                                  ? SpinKitWave(
                                      color: Colors.white, size: 18)
                                  : Text('Submit Ticket',
                                      style: GoogleFonts.inter(
                                          color: Colors.white,
                                          fontSize: 14,
                                          fontWeight: FontWeight.w700)),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 32),
                  // ── FAQs ──────────────────────────────────────────────────
                  for (int i = 0; i < effectiveFaqs.length; i++) ...[
                    FaqCard(
                      question: effectiveFaqs[i]['question'] ?? 'FAQ',
                      answer: effectiveFaqs[i]['answer'] ?? 'Details coming soon.',
                    ),
                    const SizedBox(height: 16),
                  ],
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

// NEW: Extracted FaqCard into its own StatefulWidget to manage expand/collapse state
class FaqCard extends StatefulWidget {
  final String question;
  final String answer;

  const FaqCard({super.key, required this.question, required this.answer});

  @override
  State<FaqCard> createState() => _FaqCardState();
}

class _FaqCardState extends State<FaqCard> {
  bool _isExpanded = false;

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        color: const Color(0xFFF9F3FF),
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          // Tappable Header
          InkWell(
            borderRadius: _isExpanded
                ? const BorderRadius.vertical(top: Radius.circular(16))
                : BorderRadius.circular(16),
            onTap: () {
              setState(() {
                _isExpanded = !_isExpanded;
              });
            },
            child: Padding(
              padding: const EdgeInsets.fromLTRB(16, 16, 16, 14),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Text(
                      widget.question,
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        fontWeight: FontWeight.w500,
                        color: Colors.black87,
                        height: 1.3,
                      ),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Icon(
                    _isExpanded
                        ? Icons.keyboard_arrow_up
                        : Icons.keyboard_arrow_down,
                    size: 22,
                    color: Colors.black87,
                  ),
                ],
              ),
            ),
          ),
          // Smooth Animated Expansion Body
          AnimatedCrossFade(
            firstChild: const SizedBox(width: double.infinity, height: 0),
            secondChild: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Divider(
                  height: 1,
                  thickness: 1,
                  color: const Color(0xFFEADBFF).withOpacity(0.5),
                  indent: 16,
                  endIndent: 16,
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(16, 14, 16, 16),
                  child: Text(
                    widget.answer,
                    style: GoogleFonts.inter(
                      fontSize: 11,
                      fontWeight: FontWeight.w400,
                      color: const Color(0xFF555555),
                      height: 1.4,
                    ),
                  ),
                ),
              ],
            ),
            crossFadeState: _isExpanded
                ? CrossFadeState.showSecond
                : CrossFadeState.showFirst,
            duration: const Duration(milliseconds: 250),
          ),
        ],
      ),
    );
  }
}