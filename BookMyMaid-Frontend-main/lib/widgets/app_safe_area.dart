import 'package:flutter/material.dart';

class AppSafeArea extends StatelessWidget {
  const AppSafeArea({
    super.key,
    required this.child,
    this.top = true,
    this.bottomPadding = true,
  });

  final Widget child;
  final bool top;
  final bool bottomPadding;

  @override
  Widget build(BuildContext context) {
    final bottomInset = MediaQuery.of(context).padding.bottom;

    return SafeArea(
      top: top,
      bottom: false,
      child: Padding(
        padding: EdgeInsets.only(bottom: bottomPadding ? bottomInset : 0),
        child: child,
      ),
    );
  }
}

class AppBottomInset extends StatelessWidget {
  const AppBottomInset({super.key, required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) {
    final bottomInset = MediaQuery.of(context).padding.bottom;

    return Padding(
      padding: EdgeInsets.only(bottom: bottomInset),
      child: child,
    );
  }
}
