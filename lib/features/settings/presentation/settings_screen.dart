import 'package:flutter/material.dart';

import '../../../core/localization/app_localizations.dart';
import '../../../core/state/app_controller.dart';
import '../../../core/widgets/glass_card.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final controller = AppScope.of(context);
    final scheme = Theme.of(context).colorScheme;
    final currentLang = controller.localeOverride?.languageCode ?? '';

    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 112),
      children: [
        Text(
          l10n.t('settings'),
          style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                fontWeight: FontWeight.w900,
              ),
        ),
        const SizedBox(height: 18),
        GlassCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Icon(Icons.palette_outlined, color: scheme.primary),
                  const SizedBox(width: 10),
                  Text(
                    l10n.t('theme'),
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(
                          fontWeight: FontWeight.w800,
                        ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              SizedBox(
                width: double.infinity,
                child: SegmentedButton<ThemeMode>(
                  segments: [
                    ButtonSegment(
                      value: ThemeMode.system,
                      icon: const Icon(Icons.brightness_auto_rounded, size: 18),
                      label: Text(l10n.t('themeSystem')),
                    ),
                    ButtonSegment(
                      value: ThemeMode.light,
                      icon: const Icon(Icons.light_mode_rounded, size: 18),
                      label: Text(l10n.t('themeLight')),
                    ),
                    ButtonSegment(
                      value: ThemeMode.dark,
                      icon: const Icon(Icons.dark_mode_rounded, size: 18),
                      label: Text(l10n.t('themeDark')),
                    ),
                  ],
                  selected: {controller.themeMode},
                  onSelectionChanged: (selection) {
                    if (selection.isNotEmpty) {
                      controller.setThemeMode(selection.first);
                    }
                  },
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        GlassCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Icon(Icons.language_rounded, color: scheme.primary),
                  const SizedBox(width: 10),
                  Text(
                    l10n.t('language'),
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(
                          fontWeight: FontWeight.w800,
                        ),
                  ),
                ],
              ),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  _langChip(controller, '', l10n.t('langSystem'), currentLang),
                  _langChip(controller, 'en', 'English', currentLang),
                  _langChip(controller, 'ar', 'العربية', currentLang),
                  _langChip(controller, 'es', 'Español', currentLang),
                  _langChip(controller, 'fr', 'Français', currentLang),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        GlassCard(
          child: Column(
            children: [
              SwitchListTile.adaptive(
                value: controller.autoOpenUrls,
                onChanged: controller.setAutoOpenUrls,
                contentPadding: EdgeInsets.zero,
                secondary: CircleAvatar(
                  backgroundColor: scheme.primary.withValues(alpha: 0.12),
                  child: Icon(Icons.open_in_new_rounded, color: scheme.primary),
                ),
                title: Text(
                  l10n.t('autoOpen'),
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
              ),
              const Divider(),
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: CircleAvatar(
                  backgroundColor: scheme.error.withValues(alpha: 0.12),
                  child: Icon(Icons.delete_sweep_rounded, color: scheme.error),
                ),
                title: Text(
                  l10n.t('clearHistory'),
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
                subtitle: Text('${controller.history.length} ${l10n.t('itemsCount')}'),
                trailing: TextButton(
                  onPressed: controller.history.isEmpty
                      ? null
                      : () => _confirmClearHistory(context, controller, l10n),
                  child: Text(l10n.t('clear')),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        GlassCard(
          child: Column(
            children: [
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: CircleAvatar(
                  backgroundColor: scheme.secondary.withValues(alpha: 0.15),
                  child: Icon(Icons.qr_code_2_rounded, color: scheme.primary),
                ),
                title: Text(
                  l10n.t('about'),
                  style: const TextStyle(fontWeight: FontWeight.w800),
                ),
                subtitle: Text('${l10n.t('version')} • ${l10n.t('developer')}'),
              ),
              const Divider(),
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: CircleAvatar(
                  backgroundColor: scheme.primary.withValues(alpha: 0.12),
                  child: Icon(Icons.shield_outlined, color: scheme.primary),
                ),
                title: Text(
                  l10n.t('privacyNote'),
                  style: Theme.of(context).textTheme.bodyMedium,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _langChip(
    AppController controller,
    String code,
    String label,
    String currentCode,
  ) {
    return ChoiceChip(
      selected: currentCode == code,
      label: Text(label),
      onSelected: (_) {
        controller.setLocaleOverride(code.isEmpty ? null : Locale(code));
      },
    );
  }

  Future<void> _confirmClearHistory(
    BuildContext context,
    AppController controller,
    AppLocalizations l10n,
  ) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(l10n.t('clearHistory')),
        content: Text(l10n.t('clearHistoryConfirm')),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text(l10n.t('cancel')),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text(l10n.t('clear')),
          ),
        ],
      ),
    );
    if (confirmed == true) {
      await controller.clearHistory();
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('historyCleared'))),
      );
    }
  }
}
