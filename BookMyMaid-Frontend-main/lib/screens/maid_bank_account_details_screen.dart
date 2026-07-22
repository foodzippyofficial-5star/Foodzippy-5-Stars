import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:maid_app/api/auth_api.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:flutter_spinkit/flutter_spinkit.dart';

class MaidBankAccountDetailsScreen extends StatefulWidget {
  const MaidBankAccountDetailsScreen({super.key});

  @override
  State<MaidBankAccountDetailsScreen> createState() =>
      _MaidBankAccountDetailsScreenState();
}

class _MaidBankAccountDetailsScreenState
    extends State<MaidBankAccountDetailsScreen> {
  static const Color primaryColor = Color(0xFF7D42F1);

  final List<String> _branchOptions = <String>[
    'Bank of baroda',
    'ICICI Branch',
    'SBI Branch',
    'HDFC Branch',
    'Axis Branch',
  ];

  final TextEditingController _holderController = TextEditingController();
  final TextEditingController _bankNameController = TextEditingController();
  final TextEditingController _accountNumberController =
      TextEditingController();
  final TextEditingController _ifscController = TextEditingController();

  String _selectedBranch = '';
  String? _token;
  bool _loading = true;
  bool _saving = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _selectedBranch = _branchOptions.first;
    _loadDetails();
  }

  @override
  void dispose() {
    _holderController.dispose();
    _bankNameController.dispose();
    _accountNumberController.dispose();
    _ifscController.dispose();
    super.dispose();
  }

  Future<void> _loadDetails() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final token = await AuthStorage.getPartnerToken();
      if (token == null || token.trim().isEmpty) {
        if (!mounted) return;
        setState(() {
          _loading = false;
          _error = 'Missing partner token. Please login again.';
        });
        return;
      }
      _token = token;

      final details = await AuthApi.getPartnerProfessionalDetails(token: token);
      final data = (details['data'] is Map<String, dynamic>)
          ? details['data'] as Map<String, dynamic>
          : <String, dynamic>{};

      final holder = _pickString(data, <String>[
        'account_holder_name',
        'accountHolderName',
        'holder_name',
      ]);
      final bankName = _pickString(data, <String>['bank_name', 'bankName']);
      final accountNumber = _pickString(data, <String>[
        'account_number',
        'accountNumber',
      ]);
      final ifsc = _pickString(data, <String>['ifsc_code', 'ifscCode']);
      final branchName = _pickString(data, <String>[
        'branch_name',
        'branchName',
      ]);

      if (!mounted) return;
      setState(() {
        _holderController.text = holder.isNotEmpty ? holder : 'Sunita Devi';
        _bankNameController.text = bankName.isNotEmpty ? bankName : 'ICICI';
        _accountNumberController.text = accountNumber.isNotEmpty
            ? accountNumber
            : '366678822990';
        _ifscController.text = ifsc.isNotEmpty ? ifsc : '766ghhu8999';

        if (branchName.isNotEmpty) {
          final match = _branchOptions.firstWhere(
            (b) => b.toLowerCase() == branchName.toLowerCase(),
            orElse: () => branchName,
          );
          if (!_branchOptions.contains(match)) {
            _branchOptions.add(match);
          }
          _selectedBranch = match;
        }

        _loading = false;
      });
    } catch (_) {
      if (!mounted) return;
      setState(() {
        _holderController.text = 'Sunita Devi';
        _bankNameController.text = 'ICICI';
        _accountNumberController.text = '366678822990';
        _ifscController.text = '766ghhu8999';
        _selectedBranch = 'Bank of baroda';
        _loading = false;
        _error = 'Unable to load bank details right now.';
      });
    }
  }

  String _pickString(Map<String, dynamic> map, List<String> keys) {
    for (final key in keys) {
      final value = map[key];
      if (value == null) continue;
      final text = value.toString().trim();
      if (text.isNotEmpty) return text;
    }
    return '';
  }

  void _showSnack(String message, {bool isError = false}) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(message),
        backgroundColor: isError ? Colors.red : Colors.green,
      ),
    );
  }

  Future<void> _saveChanges() async {
    final token = _token;
    if (token == null || token.trim().isEmpty) {
      _showSnack('Missing partner token. Please login again.', isError: true);
      return;
    }

    final holder = _holderController.text.trim();
    final bankName = _bankNameController.text.trim();
    final accountNumber = _accountNumberController.text.trim();
    final ifsc = _ifscController.text.trim();
    final branch = _selectedBranch.trim();

    if (holder.isEmpty ||
        bankName.isEmpty ||
        accountNumber.isEmpty ||
        ifsc.isEmpty ||
        branch.isEmpty) {
      _showSnack('Please fill all bank details.', isError: true);
      return;
    }

    setState(() => _saving = true);
    try {
      final response = await AuthApi.updatePartnerProfessionalDetails(
        token: token,
        accountHolderName: holder,
        bankName: bankName,
        accountNumber: accountNumber,
        ifscCode: ifsc,
        branchName: branch,
      );

      final success = response['success'] == true;
      if (!mounted) return;
      if (success) {
        _showSnack('Bank account details updated successfully.');
        Navigator.pop(context, true);
        return;
      }

      _showSnack(
        (response['message'] ?? 'Failed to update bank details.').toString(),
        isError: true,
      );
    } catch (_) {
      _showSnack('Failed to update bank details.', isError: true);
    } finally {
      if (!mounted) return;
      setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF2F2F2),
      body: SafeArea(
        top: false,
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 430),
            child: Column(
              children: [
                Expanded(
                  child: Container(
                    color: Colors.white,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Container(
                          height: 120,
                          padding: const EdgeInsets.symmetric(horizontal: 14),
                          decoration: const BoxDecoration(
                            gradient: LinearGradient(
                              colors: <Color>[
                                Color(0xFF7A46EE),
                                Color(0xFF8A42E8),
                              ],
                            ),
                          ),
                          child: Row(
                            children: [
                              IconButton(
                                onPressed: () => Navigator.pop(context),
                                icon: const Icon(
                                  Icons.arrow_back,
                                  color: Colors.white,
                                  size: 26,
                                ),
                              ),
                              Expanded(
                                child: Text(
                                  'Bank Account Details',
                                  style: GoogleFonts.inter(
                                    fontSize: 22,
                                    fontWeight: FontWeight.w700,
                                    color: Colors.white,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                        Expanded(
                          child: _loading
                              ? Center(child: SpinKitWave(color: primaryColor, size: 30.0))
                              : SingleChildScrollView(
                                  padding: const EdgeInsets.fromLTRB(
                                    20,
                                    20,
                                    20,
                                    12,
                                  ),
                                  child: Column(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      _label('Account Holder Name'),
                                      _field(
                                        controller: _holderController,
                                        keyboardType: TextInputType.name,
                                      ),
                                      const SizedBox(height: 18),
                                      _label('Bank Name'),
                                      _field(
                                        controller: _bankNameController,
                                        keyboardType: TextInputType.text,
                                      ),
                                      const SizedBox(height: 18),
                                      _label('Account Number'),
                                      _field(
                                        controller: _accountNumberController,
                                        keyboardType: TextInputType.number,
                                      ),
                                      const SizedBox(height: 18),
                                      _label('IFSC Code'),
                                      _field(
                                        controller: _ifscController,
                                        keyboardType: TextInputType.text,
                                      ),
                                      const SizedBox(height: 18),
                                      _label('Branch Name'),
                                      _branchField(),
                                      if (_error != null) ...[
                                        const SizedBox(height: 14),
                                        Text(
                                          _error!,
                                          style: GoogleFonts.inter(
                                            fontSize: 13,
                                            fontWeight: FontWeight.w500,
                                            color: Colors.red.shade600,
                                          ),
                                        ),
                                      ],
                                    ],
                                  ),
                                ),
                        ),
                      ],
                    ),
                  ),
                ),
                  Container(
                    padding: const EdgeInsets.fromLTRB(20, 16, 20, 18),
                    decoration: const BoxDecoration(
                      color: Colors.white,
                      boxShadow: [
                        BoxShadow(
                          color: Color(0x1A000000),
                          blurRadius: 8,
                          offset: Offset(0, -2),
                        ),
                      ],
                    ),
                    width: double.infinity,
                    child: SizedBox(
                      width: double.infinity,
                      height: 52,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          gradient: const LinearGradient(
                            colors: [Color(0xFF7A46EE), Color(0xFF8A42E8)],
                          ),
                          borderRadius: BorderRadius.circular(30),
                        ),
                        child: ElevatedButton(
                          onPressed: _saving || _loading ? null : _saveChanges,
                          style: ElevatedButton.styleFrom(
                            elevation: 0,
                            backgroundColor: Colors.transparent,
                            shadowColor: Colors.transparent,
                            foregroundColor: Colors.white,
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(30),
                            ),
                          ),
                          child: _saving
                              ? SpinKitWave(color: Colors.white, size: 22.0)
                              : Text(
                                  'Update Changes',
                                  style: GoogleFonts.inter(
                                    fontSize: 16,
                                    fontWeight: FontWeight.w700,
                                  ),
                                ),
                        ),
                      ),
                    ),
                  ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _label(String text) {
    return Padding(
      padding: const EdgeInsets.only(left: 4, bottom: 8),
      child: Text(
        text,
        style: GoogleFonts.inter(
          fontSize: 13,
          fontWeight: FontWeight.w500,
          color: Colors.black54,
        ),
      ),
    );
  }

  Widget _field({
    required TextEditingController controller,
    required TextInputType keyboardType,
  }) {
    return Container(
      height: 50,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(30),
        border: Border.all(color: primaryColor.withOpacity(0.45)),
        color: const Color(0xFFF3EFFA),
      ),
      child: TextFormField(
        controller: controller,
        keyboardType: keyboardType,
        textAlignVertical: TextAlignVertical.center,
        style: GoogleFonts.inter(fontSize: 14, color: Colors.black87),
        decoration: InputDecoration(
          isDense: true,
          contentPadding: const EdgeInsets.symmetric(horizontal: 16),
          border: InputBorder.none,
          suffixIcon: const Icon(Icons.edit, size: 16, color: primaryColor),
        ),
      ),
    );
  }

  Widget _branchField() {
    return Container(
      height: 50,
      padding: const EdgeInsets.symmetric(horizontal: 16),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(30),
        border: Border.all(color: primaryColor.withOpacity(0.45)),
        color: const Color(0xFFF3EFFA),
      ),
      child: DropdownButtonHideUnderline(
        child: DropdownButton<String>(
          isExpanded: true,
          value: _selectedBranch,
          alignment: Alignment.centerLeft,
          icon: const Icon(Icons.keyboard_arrow_down, color: primaryColor, size: 22),
          style: GoogleFonts.inter(fontSize: 14, color: Colors.black87),
          items: _branchOptions
              .map(
                (branch) => DropdownMenuItem<String>(
                  value: branch,
                  child: Text(branch),
                ),
              )
              .toList(growable: false),
          onChanged: (value) {
            if (value == null) return;
            setState(() => _selectedBranch = value);
          },
        ),
      ),
    );
  }
}
