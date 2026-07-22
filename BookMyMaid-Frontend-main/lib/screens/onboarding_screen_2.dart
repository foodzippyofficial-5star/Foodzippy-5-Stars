import 'package:flutter/material.dart';
import 'onboarding_screen_3.dart';
import 'package:maid_app/widgets/app_safe_area.dart';

class OnboardingScreen2 extends StatelessWidget {
  const OnboardingScreen2({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.white,
      body: AppSafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 16),
          child: Column(
            children: [
              Align(
                alignment: Alignment.centerLeft,
                child: _BackCircleButton(onTap: () => Navigator.pop(context)),
              ),
              const SizedBox(height: 10),
              const Text(
                'Fast, Simple &\nConvenient Booking',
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
                    'assets/images/Group 33864.png',
                    fit: BoxFit.contain,
                  ),
                ),
              ),
              const SizedBox(height: 6),
              const Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  _Dot(),
                  SizedBox(width: 6),
                  _Dot(isActive: true),
                  SizedBox(width: 6),
                  _Dot(),
                ],
              ),
              const SizedBox(height: 20),
              const Text(
                'Book your service in seconds with a\nsimple and smooth process.\nSelect what you need, choose your\ntime, and confirm instantly.',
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
                        builder: (_) => const OnboardingScreen3(),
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

class _BackCircleButton extends StatelessWidget {
  final VoidCallback onTap;

  const _BackCircleButton({required this.onTap});

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        width: 38,
        height: 38,
        decoration: BoxDecoration(
          color: const Color.fromARGB(255, 6, 180, 116).withValues(alpha: 0.12),
          shape: BoxShape.circle,
          border: Border.all(
            color: const Color.fromARGB(255, 4, 115, 99).withValues(alpha: 0.3),
            width: 0.3,
          ),
        ),
        child: Center(
          child: Icon(
            Icons.arrow_back,
            size: 26,
            color: Color(0xFF12A58E),
          ),
        ),
      ),
    );
  }
}
