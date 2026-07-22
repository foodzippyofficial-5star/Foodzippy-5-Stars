import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/api/models/getverificationstatus_models.dart'
    as verification_model;
import 'package:maid_app/api/models/gethelpsupport_models.dart'
    as help_support_model;
import 'package:maid_app/screens/chat_support_screen.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER VERIFICATION STATUS SCREEN - Detailed Status Tracking
// ═══════════════════════════════════════════════════════════════════════════

class PartnerVerificationStatusScreen extends StatefulWidget {
  const PartnerVerificationStatusScreen({super.key});

  @override
  State<PartnerVerificationStatusScreen> createState() =>
      _PartnerVerificationStatusScreenState();
}

class _PartnerVerificationStatusScreenState
    extends State<PartnerVerificationStatusScreen> {
  late final Future<verification_model.GetVerificationStatus> _statusFuture;

  static const primaryColor = Color(0xFF7D42F1);

  @override
  void initState() {
    super.initState();
    _statusFuture = _loadVerificationStatus();
  }

  Future<verification_model.GetVerificationStatus>
  _loadVerificationStatus() async {
    final token = await AuthStorage.getPartnerToken();
    if (token == null || token.isEmpty) {
      throw Exception('Partner token not found. Please login again.');
    }

    final response = await AuthApi.getPartnerVerificationStatus(token: token);
    if (response.success != true) {
      throw Exception('Unable to load verification status.');
    }

    return response;
  }

  Color _statusColor(String status) {
    switch (status.toLowerCase()) {
      case 'verified':
      case 'approved':
      case 'completed':
        return Colors.green;
      case 'under_review':
      case 'under review':
      case 'in_progress':
      case 'in progress':
        return Colors.orange;
      case 'rejected':
      case 'failed':
        return Colors.red;
      default:
        return Colors.grey;
    }
  }

  IconData _iconForChecklistKey(String key) {
    final lower = key.toLowerCase();
    if (lower.contains('identity') || lower.contains('id')) {
      return Icons.badge_outlined;
    }
    if (lower.contains('address')) {
      return Icons.home_outlined;
    }
    if (lower.contains('background') || lower.contains('police')) {
      return Icons.shield_outlined;
    }
    if (lower.contains('bank')) {
      return Icons.account_balance_outlined;
    }
    return Icons.description_outlined;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        automaticallyImplyLeading: false,
        leading: Navigator.canPop(context)
            ? IconButton(
                icon: const Icon(Icons.arrow_back, color: Colors.black87),
                onPressed: () => Navigator.pop(context),
              )
            : null,
        title: Text(
          'Verification Status',
          style: GoogleFonts.inter(
            fontSize: 16,
            fontWeight: FontWeight.w600,
            color: Colors.black87,
          ),
        ),
        centerTitle: true,
      ),
      body: FutureBuilder<verification_model.GetVerificationStatus>(
        future: _statusFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
          }

          if (snapshot.hasError || snapshot.data?.data == null) {
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(24.0),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Icon(
                      Icons.error_outline,
                      color: Colors.red,
                      size: 42,
                    ),
                    const SizedBox(height: 12),
                    Text(
                      snapshot.error?.toString() ??
                          'Failed to load verification status',
                      textAlign: TextAlign.center,
                      style: GoogleFonts.inter(
                        fontSize: 14,
                        fontWeight: FontWeight.w500,
                        color: Colors.black87,
                      ),
                    ),
                  ],
                ),
              ),
            );
          }

          final statusData = snapshot.data!.data!;
          final header = statusData.header;
          final checklist =
              statusData.checklist ?? const <verification_model.Checklist>[];
          final banner = statusData.banner;
          final overallStatusText = (header?.title?.isNotEmpty ?? false)
              ? header!.title!
              : 'Verification Status';
          final estimatedCompletion = header?.estimatedCompletion;
          final description =
              header?.description ??
              'Our team is carefully reviewing your documents to ensure the highest safety standards for our community.';

          return Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: double.infinity,
                height: 200,
                decoration: BoxDecoration(
                  gradient: LinearGradient(
                    begin: Alignment.topCenter,
                    end: Alignment.bottomCenter,
                    colors: [primaryColor.withValues(alpha: 0.1), Colors.white],
                  ),
                ),
                child: Center(
                  child: Container(
                    width: 120,
                    height: 120,
                    decoration: BoxDecoration(
                      color: primaryColor.withValues(alpha: 0.2),
                      shape: BoxShape.circle,
                    ),
                    child: const Icon(
                      Icons.person,
                      size: 60,
                      color: primaryColor,
                    ),
                  ),
                ),
              ),
              Expanded(
                child: SingleChildScrollView(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const SizedBox(height: 20),
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 24.0),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              children: [
                                Container(
                                  width: 12,
                                  height: 12,
                                  decoration: BoxDecoration(
                                    color: _statusColor(
                                      statusData.overallStatus ?? '',
                                    ),
                                    shape: BoxShape.circle,
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Text(
                                  overallStatusText,
                                  style: GoogleFonts.inter(
                                    fontSize: 14,
                                    fontWeight: FontWeight.w700,
                                    color: Colors.black87,
                                  ),
                                ),
                              ],
                            ),
                            if (estimatedCompletion != null &&
                                estimatedCompletion.trim().isNotEmpty) ...[
                              const SizedBox(height: 8),
                              Text(
                                'Estimated completion: $estimatedCompletion',
                                style: GoogleFonts.inter(
                                  fontSize: 12,
                                  fontWeight: FontWeight.w500,
                                  color: primaryColor,
                                ),
                              ),
                            ],
                            const SizedBox(height: 12),
                            Text(
                              description,
                              style: GoogleFonts.inter(
                                fontSize: 12,
                                fontWeight: FontWeight.w400,
                                color: Colors.black54,
                                height: 1.5,
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (banner != null &&
                          ((banner.title?.isNotEmpty ?? false) ||
                              (banner.message?.isNotEmpty ?? false))) ...[
                        const SizedBox(height: 20),
                        Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 24.0),
                          child: Container(
                            width: double.infinity,
                            padding: const EdgeInsets.all(14),
                            decoration: BoxDecoration(
                              color: Colors.orange.withValues(alpha: 0.09),
                              borderRadius: BorderRadius.circular(12),
                              border: Border.all(
                                color: Colors.orange.withValues(alpha: 0.35),
                              ),
                            ),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                if (banner.title != null &&
                                    banner.title!.isNotEmpty)
                                  Text(
                                    banner.title!,
                                    style: GoogleFonts.inter(
                                      fontSize: 13,
                                      fontWeight: FontWeight.w700,
                                      color: Colors.black87,
                                    ),
                                  ),
                                if (banner.message != null &&
                                    banner.message!.isNotEmpty)
                                  Padding(
                                    padding: EdgeInsets.only(
                                      top:
                                          banner.title != null &&
                                              banner.title!.isNotEmpty
                                          ? 6
                                          : 0,
                                    ),
                                    child: Text(
                                      banner.message!,
                                      style: GoogleFonts.inter(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w400,
                                        color: Colors.black87,
                                        height: 1.4,
                                      ),
                                    ),
                                  ),
                              ],
                            ),
                          ),
                        ),
                      ],
                      const SizedBox(height: 32),
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 24.0),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'VERIFICATION CHECKLIST',
                              style: GoogleFonts.inter(
                                fontSize: 11,
                                fontWeight: FontWeight.w700,
                                color: Colors.black54,
                                letterSpacing: 0.5,
                              ),
                            ),
                            const SizedBox(height: 16),
                            if (checklist.isEmpty)
                              Text(
                                'No checklist items found.',
                                style: GoogleFonts.inter(
                                  fontSize: 12,
                                  fontWeight: FontWeight.w500,
                                  color: Colors.black54,
                                ),
                              )
                            else
                              ...() {
                                final filtered = checklist.where((item) {
                                  final k = (item.key ?? '').toLowerCase();
                                  return !k.contains('background') &&
                                      !k.contains('bank');
                                }).toList();
                                return List.generate(filtered.length, (index) {
                                  final item = filtered[index];
                                  final rawStatus = item.status ?? 'Pending';
                                  final isComplete =
                                      rawStatus.toLowerCase() == 'verified' ||
                                      rawStatus.toLowerCase() == 'approved' ||
                                      item.uploaded == true;
                                  final color = _statusColor(rawStatus);

                                  return Padding(
                                    padding: EdgeInsets.only(
                                      bottom: index == filtered.length - 1
                                          ? 0
                                          : 12,
                                    ),
                                    child: _buildChecklistItem(
                                      icon: _iconForChecklistKey(item.key ?? ''),
                                      title: item.label ?? item.key ?? 'Document',
                                      status: rawStatus,
                                      statusColor: color,
                                      iconColor: isComplete ? primaryColor : color,
                                      iconBgColor: isComplete
                                          ? primaryColor.withValues(alpha: 0.1)
                                          : color.withValues(alpha: 0.12),
                                      isComplete: isComplete,
                                    ),
                                  );
                                });
                              }(),
                          ],
                        ),
                      ),
                      const SizedBox(height: 32),
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 24.0),
                        child: SizedBox(
                          width: double.infinity,
                          height: 52,
                          child: ElevatedButton(
                            onPressed: () {
                              Navigator.push(
                                context,
                                MaterialPageRoute(
                                  builder: (context) =>
                                      const PartnerHelpSupportScreen(),
                                ),
                              );
                            },
                            style: ElevatedButton.styleFrom(
                              backgroundColor: primaryColor,
                              foregroundColor: Colors.white,
                              elevation: 0,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(30),
                              ),
                            ),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                const Icon(Icons.help_outline, size: 20),
                                const SizedBox(width: 8),
                                Text(
                                  'Help & Support',
                                  style: GoogleFonts.inter(
                                    fontSize: 14,
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(height: 64),
                    ],
                  ),
                ),
              ),
              
            ],
          );
        },
      ),
    );
  }

  Widget _buildChecklistItem({
    required IconData icon,
    required String title,
    required String status,
    required Color statusColor,
    required Color iconColor,
    required Color iconBgColor,
    required bool isComplete,
  }) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: Colors.grey[200]!, width: 1),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.03),
            blurRadius: 8,
            offset: const Offset(0, 2),
          ),
        ],
      ),
      child: Row(
        children: [
          // Icon
          Container(
            width: 48,
            height: 48,
            decoration: BoxDecoration(
              color: iconBgColor,
              borderRadius: BorderRadius.circular(12),
            ),
            child: Icon(icon, color: iconColor, size: 24),
          ),
          const SizedBox(width: 12),
          // Title and Status
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: GoogleFonts.inter(
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                    color: Colors.black87,
                  ),
                ),
                const SizedBox(height: 4),
                Row(
                  children: [
                    Container(
                      width: 8,
                      height: 8,
                      decoration: BoxDecoration(
                        color: statusColor,
                        shape: BoxShape.circle,
                      ),
                    ),
                    const SizedBox(width: 6),
                    Text(
                      status,
                      style: GoogleFonts.inter(
                        fontSize: 11,
                        fontWeight: FontWeight.w500,
                        color: statusColor,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
          // Checkmark or Arrow
          // if (isComplete)
          //   Container(
          //     width: 28,
          //     height: 28,
          //     decoration: const BoxDecoration(
          //       color: Colors.green,
          //       shape: BoxShape.circle,
          //     ),
          //     // child: const Icon(Icons.check, color: Colors.white, size: 16),
          //   )
          // else
          //   Icon(Icons.chevron_right, color: Colors.grey[400], size: 24),
        ],
      ),
    );
  }
}

// ═══════════════════════════════════════════════════════════════════════════
// PARTNER HELP & SUPPORT SCREEN - Support and FAQs
// ═══════════════════════════════════════════════════════════════════════════

class PartnerHelpSupportScreen extends StatefulWidget {
  const PartnerHelpSupportScreen({super.key});

  @override
  State<PartnerHelpSupportScreen> createState() =>
      _PartnerHelpSupportScreenState();
}

class _PartnerHelpSupportScreenState extends State<PartnerHelpSupportScreen> {
  static const primaryColor = Color(0xFF7D42F1);

  // Track which FAQ is expanded
  int? _expandedFaqIndex;

  late final Future<help_support_model.GetHelpSupport> _helpFuture;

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

  final List<Map<String, String>> _fallbackFaqs = [
    {
      'question': 'How can I get more job requests?',
      'answer':
          'To increase your visibility, make sure your profile is complete and updated. Accept jobs quickly and provide good service to maintain a high rating and receive more bookings.',
    },
    {
      'question': 'When will I receive my payment?',
      'answer':
          'Payments are processed after the job is completed. The amount is transferred to your registered bank account within 2-3 business days after completion.',
    },
  
    {
      'question': 'My rating is low. How can I improve it?',
      'answer':
          'Provide quality service, arrive on time, and communicate politely with customers. Good service will lead to better ratings. Respond to customer needs promptly.',
    },
    {
      'question': 'What should I do if a customer cancels booking?',
      'answer':
          'If a customer cancels, the job will be removed from your schedule and you will receive a notification in the app. Check the cancellation policy for compensation details.',
    },
    {
      'question': 'How do I cancel a job if I cannot go?',
      'answer':
          'Open the job details, tap Cancel Job, and select a reason. Try to cancel early to avoid affecting your rating. Frequent cancellations may affect your account.',
    },
    {
      'question': 'What should I do if the customer is not responding?',
      'answer':
          'Try calling or messaging the customer through the app. If there is still no response, report the issue in the Help section and our support team will assist you.',
    },
  ];

  @override
  void initState() {
    super.initState();
    _helpFuture = _loadHelpSupport();
  }

  Future<help_support_model.GetHelpSupport> _loadHelpSupport() async {
    final token = await AuthStorage.getPartnerToken();
    if (token == null || token.isEmpty) {
      throw Exception('Partner token not found. Please login again.');
    }

    final response = await AuthApi.getPartnerHelpSupport(token: token);
    if (response.success != true || response.data == null) {
      throw Exception('Unable to load help & support.');
    }

    return response;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      appBar: AppBar(
        backgroundColor: Colors.white,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back, color: primaryColor),
          onPressed: () => Navigator.pop(context),
        ),
        title: Text(
          'Help & Support',
          style: GoogleFonts.inter(
            fontSize: 18,
            fontWeight: FontWeight.w600,
            color: primaryColor,
          ),
        ),
        centerTitle: true,
      ),
      body: FutureBuilder<help_support_model.GetHelpSupport>(
        future: _helpFuture,
        builder: (context, snapshot) {
          if (snapshot.connectionState == ConnectionState.waiting) {
            return Center(child: SpinKitWave(color: primaryColor, size: 30.0));
          }

          if (snapshot.hasError || snapshot.data?.data == null) {
            return Center(
              child: Padding(
                padding: const EdgeInsets.all(24.0),
                child: Text(
                  snapshot.error?.toString() ?? 'Failed to load help & support',
                  textAlign: TextAlign.center,
                  style: GoogleFonts.inter(
                    fontSize: 14,
                    fontWeight: FontWeight.w500,
                    color: Colors.black87,
                  ),
                ),
              ),
            );
          }

          final payload = snapshot.data!.data!;
          final contacts =
              payload.contact ?? const <help_support_model.Contact>[];
          final faqs = payload.faqs ?? const <help_support_model.Faq>[];

          return SingleChildScrollView(
            child: Padding(
              padding: const EdgeInsets.all(24.0),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // ═══════════════════════════════════════════════════════════════
                  // CONTACT OPTIONS (two-card grid)
                  // ═══════════════════════════════════════════════════════════════
                  LayoutBuilder(
                    builder: (context, constraints) {
                      final data = contacts.isNotEmpty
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
                                .toList();

                      final itemWidth = (constraints.maxWidth - 12) / 2;

                      return Wrap(
                        spacing: 12,
                        runSpacing: 12,
                        children: List.generate(data.length, (index) {
                          final contact = data[index];
                          final title =
                              contact.label ?? contact.type ?? 'Contact';
                          final subtitle = contact.description ?? '';
                          return SizedBox(
                            width: itemWidth,
                            child: _buildContactCard(
                              type: contact.type,
                              title: title,
                              subtitle: subtitle.isNotEmpty
                                  ? subtitle
                                  : 'Available',
                              phone: contact.phone,
                              available: contact.available ?? true,
                            ),
                          );
                        }),
                      );
                    },
                  ),

                  const SizedBox(height: 24),

                  // ═══════════════════════════════════════════════════════════════
                  // FREQUENTLY ASKED QUESTIONS
                  // ═══════════════════════════════════════════════════════════════
                  Text(
                    'Frequently Asked Questions',
                    style: GoogleFonts.inter(
                      fontSize: 16,
                      fontWeight: FontWeight.w700,
                      color: Colors.black87,
                    ),
                  ),

                  const SizedBox(height: 16),

                  if (faqs.isEmpty && _fallbackFaqs.isEmpty)
                    Text(
                      'No FAQs available right now.',
                      style: GoogleFonts.inter(
                        fontSize: 13,
                        fontWeight: FontWeight.w500,
                        color: Colors.black54,
                      ),
                    )
                  else
                    ...List.generate(
                      faqs.isNotEmpty ? faqs.length : _fallbackFaqs.length,
                      (index) {
                        final question = faqs.isNotEmpty
                            ? (faqs[index].question ?? 'FAQ')
                            : _fallbackFaqs[index]['question']!;
                        final answer = faqs.isNotEmpty
                            ? (faqs[index].answer ?? 'Details coming soon.')
                            : _fallbackFaqs[index]['answer']!;
                        final isExpanded = _expandedFaqIndex == index;

                        return Padding(
                          padding: const EdgeInsets.only(bottom: 12.0),
                          child: Container(
                            decoration: BoxDecoration(
                              color: isExpanded
                                  ? primaryColor.withValues(alpha: 0.05)
                                  : Colors.grey[50],
                              borderRadius: BorderRadius.circular(12),
                              border: Border.all(
                                color: isExpanded
                                    ? primaryColor.withValues(alpha: 0.3)
                                    : Colors.grey[200]!,
                              ),
                            ),
                            child: Column(
                              children: [
                                InkWell(
                                  onTap: () {
                                    setState(() {
                                      _expandedFaqIndex = isExpanded
                                          ? null
                                          : index;
                                    });
                                  },
                                  borderRadius: BorderRadius.circular(12),
                                  child: Padding(
                                    padding: const EdgeInsets.all(16.0),
                                    child: Row(
                                      children: [
                                        Expanded(
                                          child: Text(
                                            question,
                                            style: GoogleFonts.inter(
                                              fontSize: 14,
                                              fontWeight: FontWeight.w600,
                                              color: Colors.black87,
                                            ),
                                          ),
                                        ),
                                        Icon(
                                          isExpanded
                                              ? Icons.keyboard_arrow_up
                                              : Icons.keyboard_arrow_down,
                                          color: primaryColor,
                                        ),
                                      ],
                                    ),
                                  ),
                                ),
                                // Answer (shown when expanded)
                                AnimatedCrossFade(
                                  firstChild: const SizedBox.shrink(),
                                  secondChild: Padding(
                                    padding: const EdgeInsets.only(
                                      left: 16,
                                      right: 16,
                                      bottom: 16,
                                    ),
                                    child: Text(
                                      answer,
                                      style: GoogleFonts.inter(
                                        fontSize: 13,
                                        fontWeight: FontWeight.w400,
                                        color: Colors.black54,
                                        height: 1.5,
                                      ),
                                    ),
                                  ),
                                  crossFadeState: isExpanded
                                      ? CrossFadeState.showSecond
                                      : CrossFadeState.showFirst,
                                  duration: const Duration(milliseconds: 200),
                                ),
                              ],
                            ),
                          ),
                        );
                      },
                    ),

                  const SizedBox(height: 24),
                ],
              ),
            ),
          );
        },
      ),
    );
  }

  Widget _buildContactCard({
    required String? type,
    required String title,
    required String subtitle,
    String? phone,
    bool available = true,
  }) {
    return InkWell(
      onTap: () {
        if (phone != null && phone.isNotEmpty) {
          ScaffoldMessenger.of(
            context,
          ).showSnackBar(SnackBar(content: Text('Call: $phone')));
        } else {
          Navigator.push(
            context,
            MaterialPageRoute(builder: (context) => const ChatSupportScreen()),
          );
        }
      },
      borderRadius: BorderRadius.circular(12),
      child: Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: primaryColor.withValues(alpha: 0.35), width: 1.4),
        ),
        child: Column(
          children: [
            Container(
              width: 44,
              height: 44,
              decoration: BoxDecoration(
                color: primaryColor.withValues(alpha: 0.12),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(
                _iconForContactType(type),
                color: primaryColor,
                size: 24,
              ),
            ),
            const SizedBox(height: 8),
            Text(
              title,
              style: GoogleFonts.inter(
                fontSize: 14,
                fontWeight: FontWeight.w600,
                color: Colors.black87,
              ),
            ),
            const SizedBox(height: 2),
            Text(
              subtitle,
              style: GoogleFonts.inter(
                fontSize: 11,
                fontWeight: FontWeight.w400,
                color: Colors.black54,
              ),
            ),
            if (!available) ...[
              const SizedBox(height: 6),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                decoration: BoxDecoration(
                  color: Colors.orange.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  'Currently unavailable',
                  style: GoogleFonts.inter(
                    fontSize: 10,
                    fontWeight: FontWeight.w600,
                    color: Colors.orange,
                  ),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }

  IconData _iconForContactType(String? type) {
    final t = (type ?? '').toLowerCase();
    if (t.contains('chat') || t.contains('support'))
      return Icons.chat_bubble_outline;
    if (t.contains('call') || t.contains('phone')) return Icons.phone_outlined;
    if (t.contains('email') || t.contains('mail')) return Icons.mail_outline;
    return Icons.support_agent;
  }
}
