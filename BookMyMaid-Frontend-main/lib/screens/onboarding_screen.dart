import 'package:flutter/material.dart';
import 'onboarding_screen_2.dart';
import 'package:maid_app/widgets/app_safe_area.dart';

class OnboardingScreen extends StatelessWidget {
  const OnboardingScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      body: AppSafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 16),
          child: Column(
            children: [
              const SizedBox(height: 18),
              const Text(
                '“Every Home Deserves a\nHelping Hand”',
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: Color(0xFF0F7A6B),
                  fontSize: 24,
                  height: 1.1,
                  fontWeight: FontWeight.w700,
                  fontFamily: 'CenturyGothic',
                ),
              ),
              const SizedBox(height: 20),
              Expanded(
                child: Center(
                  child: Image.asset(
                    'assets/images/4887688_52068 1.png',
                    fit: BoxFit.contain,
                  ),
                ),
              ),
              const SizedBox(height: 6),
              const Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  _Dot(isActive: true),
                  SizedBox(width: 6),
                  _Dot(),
                  SizedBox(width: 6),
                  _Dot(),
                ],
              ),
              const SizedBox(height: 20),
              const Text(
                'Looking for help at home? Book verified\nmaids for cleaning, cooking, and daily\nchores with ease. Reliable services at\nyour fingertips.',
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: Color(0xFF4B5563),
                  fontSize: 14,
                  fontWeight: FontWeight.w400,
                  height: 1.3,
                  fontFamily: 'CenturyGothic',
                ),
              ),
              const SizedBox(height: 30),
              SizedBox(
                width: 220,
                height: 42,
                child: OutlinedButton(
                  onPressed: () {
                    Navigator.push(
                      context,
                      MaterialPageRoute(
                        builder: (_) => const OnboardingScreen2(),
                      ),
                    );
                  },
                  style: OutlinedButton.styleFrom(
                    foregroundColor: const Color(0xFF12A58E),
                    side: const BorderSide(color: Color(0xFFAED7D4)),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(26),
                    ),
                  ),
                  child: const Text(
                    'Next',
                    style: TextStyle(
                      fontSize: 18,
                      fontWeight: FontWeight.w400,
                      fontFamily: 'CenturyGothic',
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 18),
            ],
          ),
        ),
      ),
    );
  }
}

class _Dot extends StatelessWidget {
  final bool isActive;
  final Color activeColor;

  const _Dot({
    this.isActive = false,
    this.activeColor = const Color(0xFF12A58E),
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 7,
      height: 7,
      decoration: BoxDecoration(
        color: isActive ? activeColor : const Color(0xFFD1D5DB),
        shape: BoxShape.circle,
      ),
    );
  }
}
