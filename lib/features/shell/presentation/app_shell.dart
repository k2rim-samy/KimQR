import 'package:flutter/material.dart';
import 'package:flutter_animate/flutter_animate.dart';

import '../../../core/localization/app_localizations.dart';
import '../../../core/state/app_controller.dart';
import '../../generator/presentation/generator_screen.dart';
import '../../history/presentation/history_screen.dart';
import '../../scanner/presentation/scanner_screen.dart';
import '../../settings/presentation/settings_screen.dart';

class AppShell extends StatelessWidget {
  const AppShell({super.key});

  static const _pages = [
    GeneratorScreen(),
    ScannerScreen(),
    HistoryScreen(),
    SettingsScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final controller = AppScope.of(context);
    final index = controller.selectedTab;
    final historyCount = controller.history.length;
    final scheme = Theme.of(context).colorScheme;

    final labels = [
      l10n.t('generator'),
      l10n.t('scanner'),
      l10n.t('history'),
      l10n.t('settings'),
    ];

    return Scaffold(
      extendBody: true,
      appBar: AppBar(
        title: Row(
          children: [
            Container(
              width: 38,
              height: 38,
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(14),
                gradient: LinearGradient(
                  colors: [scheme.primary, scheme.secondary],
                ),
              ),
              child: const Icon(Icons.qr_code_2_rounded, color: Colors.white),
            ),
            const SizedBox(width: 12),
            Text(l10n.t('appName')),
          ],
        ),
        actions: [
          IconButton(
            tooltip: l10n.t('theme'),
            onPressed: () {
              final isDark = Theme.of(context).brightness == Brightness.dark;
              controller.setThemeMode(isDark ? ThemeMode.light : ThemeMode.dark);
            },
            icon: Icon(
              Theme.of(context).brightness == Brightness.dark
                  ? Icons.light_mode_rounded
                  : Icons.dark_mode_rounded,
            ),
          ),
          const SizedBox(width: 8),
        ],
      ),
      body: Stack(
        children: [
          const _AmbientBackground(),
          SafeArea(
            child: AnimatedSwitcher(
              duration: const Duration(milliseconds: 240),
              switchInCurve: Curves.easeOutCubic,
              child: KeyedSubtree(
                key: ValueKey(index),
                child: _pages[index],
              ),
            ),
          ),
        ],
      ),
      bottomNavigationBar: Padding(
        padding: const EdgeInsets.fromLTRB(16, 0, 16, 16),
        child: ClipRRect(
          borderRadius: BorderRadius.circular(28),
          child: NavigationBar(
            selectedIndex: index,
            onDestinationSelected: controller.selectTab,
            destinations: [
              NavigationDestination(
                icon: const Icon(Icons.qr_code_2_outlined),
                selectedIcon: const Icon(Icons.qr_code_2_rounded),
                label: labels[0],
              ),
              NavigationDestination(
                icon: const Icon(Icons.qr_code_scanner_outlined),
                selectedIcon: const Icon(Icons.qr_code_scanner_rounded),
                label: labels[1],
              ),
              NavigationDestination(
                icon: Badge(
                  isLabelVisible: historyCount > 0,
                  label: Text(historyCount > 99 ? '99+' : '$historyCount'),
                  child: const Icon(Icons.history_outlined),
                ),
                selectedIcon: Badge(
                  isLabelVisible: historyCount > 0,
                  label: Text(historyCount > 99 ? '99+' : '$historyCount'),
                  child: const Icon(Icons.history_rounded),
                ),
                label: labels[2],
              ),
              NavigationDestination(
                icon: const Icon(Icons.settings_outlined),
                selectedIcon: const Icon(Icons.settings_rounded),
                label: labels[3],
              ),
            ],
          ),
        ),
      ).animate().fadeIn(duration: 380.ms).slideY(begin: .2, end: 0),
    );
  }
}

class _AmbientBackground extends StatelessWidget {
  const _AmbientBackground();

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return DecoratedBox(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [
            scheme.primary.withValues(alpha: 0.12),
            Theme.of(context).scaffoldBackgroundColor,
            scheme.secondary.withValues(alpha: 0.08),
          ],
        ),
      ),
      child: const SizedBox.expand(),
    );
  }
}
