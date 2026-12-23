import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';

import 'core/localization/app_localizations.dart';
import 'core/state/app_controller.dart';
import 'core/theme/app_theme.dart';
import 'features/shell/presentation/app_shell.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final controller = AppController();
  await controller.init();
  runApp(KimQRApp(controller: controller));
}

class KimQRApp extends StatefulWidget {
  const KimQRApp({super.key, this.controller});

  final AppController? controller;

  @override
  State<KimQRApp> createState() => _KimQRAppState();
}

class _KimQRAppState extends State<KimQRApp> {
  late final AppController _controller;
  late final bool _ownsController;

  @override
  void initState() {
    super.initState();
    _ownsController = widget.controller == null;
    _controller = widget.controller ?? AppController();
  }

  @override
  void dispose() {
    if (_ownsController) {
      _controller.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AppScope(
      controller: _controller,
      child: AnimatedBuilder(
        animation: _controller,
        builder: (context, _) {
          final isArabic = _controller.localeOverride?.languageCode == 'ar' ||
              (_controller.localeOverride == null &&
                  WidgetsBinding.instance.platformDispatcher.locale.languageCode == 'ar');
          return MaterialApp(
            debugShowCheckedModeBanner: false,
            title: 'KimQR',
            themeMode: _controller.themeMode,
            theme: AppTheme.light(isArabic: isArabic),
            darkTheme: AppTheme.dark(isArabic: isArabic),
            locale: _controller.localeOverride,
            supportedLocales: AppLocalizations.supportedLocales,
            localizationsDelegates: const [
              AppLocalizations.delegate,
              GlobalMaterialLocalizations.delegate,
              GlobalCupertinoLocalizations.delegate,
              GlobalWidgetsLocalizations.delegate,
            ],
            home: const AppShell(),
          );
        },
      ),
    );
  }
}

/// Alias kept for any external references or tests expecting the old widget name.
typedef QRMasterApp = KimQRApp;
