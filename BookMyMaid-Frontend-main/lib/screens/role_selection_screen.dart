import 'package:flutter/material.dart';
import 'package:maid_app/api/auth_storage.dart';
import 'package:maid_app/screens/Auth/loginsignup_screen.dart';
import 'package:maid_app/widgets/app_safe_area.dart';


class RoleSelectionScreen extends StatelessWidget {
  const RoleSelectionScreen({super.key});

  @override
  Widget build(BuildContext context) {
    const titleColor = Color(0xFFE31E9D);
    const primaryButton = Color(0xFFD91B98);
    const secondaryButton = Color(0xFFF0C8E4);

    return Scaffold(
      resizeToAvoidBottomInset: true,
      backgroundColor: Colors.white,
      body: AppSafeArea(
        top: false,
        child: LayoutBuilder(
          builder: (context, constraints) {
            final topSectionHeight = constraints.maxHeight * 0.52;

            return Stack(
              children: [
                Positioned(
                  top: 0,
                  left: 0,
                  right: 0,
                  height: topSectionHeight,
                  child: Container(
                    color: const Color(0xFFE3F2E7),
                    child: ClipRect(
                      child: Image.asset(
                        'assets/images/f72df8dd3a6553ecfc5f69683390f5b8.jpg',
                        width: double.infinity,
                        height: double.infinity,
                        fit: BoxFit.cover,
                        alignment: Alignment.topCenter,
                      ),
                    ),
                  ),
                ),
                Positioned(
                  top: constraints.maxHeight * 0.48,
                  left: 0,
                  right: 0,
                  bottom: 0,
                  child: Container(
                    decoration: const BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.only(
                        topLeft: Radius.circular(42),
                        topRight: Radius.circular(42),
                      ),
                    ),
                    child: SingleChildScrollView(
                      physics: const ClampingScrollPhysics(),
                      child: Padding(
                        padding: const EdgeInsets.fromLTRB(30, 34, 30, 24),
                        child: Column(
                          children: [
                            const Text(
                              'Book trusted help or find work all in one place',
                              textAlign: TextAlign.center,
                              style: TextStyle(
                                color: titleColor,
                                fontSize: 22,
                                fontWeight: FontWeight.w700,
                                height: 1.20,
                                fontFamily: 'CenturyGothic',
                              ),
                            ),
                          const SizedBox(height: 38),
                          const Text(
                            'Tell us how you’d like to continue.\nFind skilled help for your daily needs or join\nas a partner and discover flexible work\nopportunities near you.',
                            textAlign: TextAlign.center,
                            style: TextStyle(
                              color: Color.fromARGB(255, 18, 18, 19),
                              fontSize: 14,
                              fontWeight: FontWeight.w400,
                              height: 1.15,
                              fontFamily: 'CenturyGothic',
                            ),
                          ),
                          const SizedBox(height: 50),
                          SizedBox(
                            width: double.infinity,
                            height: 50,
                            child: ElevatedButton(
                              onPressed: () async {
                                await AuthStorage.setCurrentRole(AuthRole.user);
                                Navigator.push(
                                  context,
                                  MaterialPageRoute(
                                    builder: (context) =>
                                        const RoleAuthScreen(isPartner: false),
                                  ),
                                );
                              },
                              style: ElevatedButton.styleFrom(
                                backgroundColor: primaryButton,
                                foregroundColor: Colors.white,
                                elevation: 0,
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(30),
                                ),
                              ),
                              child: const Text(
                                'Continue as User',
                                style: TextStyle(
                                  fontSize: 16,
                                  fontWeight: FontWeight.w400,
                                  fontFamily: 'CenturyGothic',
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 12),
                          SizedBox(
                            width: double.infinity,
                            height: 50,
                            child: ElevatedButton(
                              onPressed: () async {
                                await AuthStorage.setCurrentRole(
                                  AuthRole.partner,
                                );
                                Navigator.push(
                                  context,
                                  MaterialPageRoute(
                                    builder: (context) =>
                                        const RoleAuthScreen(isPartner: true),
                                  ),
                                );
                              },
                              style: ElevatedButton.styleFrom(
                                backgroundColor: secondaryButton,
                                foregroundColor: const Color(0xFF56515B),
                                elevation: 0,
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(30),
                                ),
                              ),
                              child: const Text(
                                'Continue as Partner',
                                style: TextStyle(
                                  fontSize: 16,
                                  fontWeight: FontWeight.w400,
                                  fontFamily: 'CenturyGothic',
                                ),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            ],
          );
        },
      ),
      )
    );
  }
}
