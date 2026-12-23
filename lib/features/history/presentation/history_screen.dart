import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:qr_flutter/qr_flutter.dart';

import '../../../core/localization/app_localizations.dart';
import '../../../core/state/app_controller.dart';
import '../../../core/widgets/glass_card.dart';
import '../../generator/domain/qr_content_type.dart';
import '../domain/qr_history_item.dart';

enum _HistoryFilter { all, generated, scanned, favorites }

class HistoryScreen extends StatefulWidget {
  const HistoryScreen({super.key});

  @override
  State<HistoryScreen> createState() => _HistoryScreenState();
}

class _HistoryScreenState extends State<HistoryScreen> {
  final _searchController = TextEditingController();
  _HistoryFilter _filter = _HistoryFilter.all;

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  List<QrHistoryItem> _filteredItems(List<QrHistoryItem> items) {
    final query = _searchController.text.trim().toLowerCase();
    return items.where((item) {
      final matchesFilter = switch (_filter) {
        _HistoryFilter.all => true,
        _HistoryFilter.generated => item.source == QrItemSource.generated,
        _HistoryFilter.scanned => item.source == QrItemSource.scanned,
        _HistoryFilter.favorites => item.isFavorite,
      };
      if (!matchesFilter) return false;
      if (query.isEmpty) return true;
      return item.label.toLowerCase().contains(query) ||
          item.content.toLowerCase().contains(query) ||
          item.type.label.toLowerCase().contains(query);
    }).toList();
  }

  String _formatTimestamp(DateTime dt) {
    final two = (int n) => n.toString().padLeft(2, '0');
    return '${dt.year}-${two(dt.month)}-${two(dt.day)}  ${two(dt.hour)}:${two(dt.minute)}';
  }

  IconData _typeIcon(QrContentType type) {
    return switch (type) {
      QrContentType.text => Icons.notes_rounded,
      QrContentType.url => Icons.link_rounded,
      QrContentType.wifi => Icons.wifi_rounded,
      QrContentType.phone => Icons.call_rounded,
      QrContentType.sms => Icons.sms_rounded,
      QrContentType.email => Icons.email_rounded,
      QrContentType.vcard => Icons.contact_page_rounded,
      QrContentType.location => Icons.location_on_rounded,
      QrContentType.social => Icons.public_rounded,
    };
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final controller = AppScope.of(context);
    final scheme = Theme.of(context).colorScheme;
    final allItems = controller.history;
    final items = _filteredItems(allItems);

    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 112),
      children: [
        Row(
          children: [
            Expanded(
              child: Text(
                l10n.t('history'),
                style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                      fontWeight: FontWeight.w900,
                    ),
              ),
            ),
            if (allItems.isNotEmpty)
              TextButton.icon(
                onPressed: () => _confirmClear(context, controller, l10n),
                icon: const Icon(Icons.delete_sweep_rounded, size: 20),
                label: Text(l10n.t('clear')),
                style: TextButton.styleFrom(foregroundColor: scheme.error),
              ),
          ],
        ),
        const SizedBox(height: 14),
        if (allItems.isNotEmpty) ...[
          TextField(
            controller: _searchController,
            onChanged: (_) => setState(() {}),
            decoration: InputDecoration(
              hintText: l10n.t('searchHistory'),
              prefixIcon: const Icon(Icons.search_rounded),
              suffixIcon: _searchController.text.isEmpty
                  ? null
                  : IconButton(
                      onPressed: () {
                        _searchController.clear();
                        setState(() {});
                      },
                      icon: const Icon(Icons.close_rounded),
                    ),
            ),
          ),
          const SizedBox(height: 12),
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              children: [
                _buildFilterChip(_HistoryFilter.all, l10n.t('filterAll')),
                const SizedBox(width: 8),
                _buildFilterChip(_HistoryFilter.generated, l10n.t('filterGenerated')),
                const SizedBox(width: 8),
                _buildFilterChip(_HistoryFilter.scanned, l10n.t('filterScanned')),
                const SizedBox(width: 8),
                _buildFilterChip(_HistoryFilter.favorites, l10n.t('filterFavorites')),
              ],
            ),
          ),
          const SizedBox(height: 16),
        ],
        if (items.isEmpty)
          GlassCard(
            padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 36),
            child: Column(
              children: [
                Icon(
                  allItems.isEmpty ? Icons.history_rounded : Icons.search_off_rounded,
                  size: 52,
                  color: scheme.primary,
                ),
                const SizedBox(height: 12),
                Text(
                  allItems.isEmpty ? l10n.t('emptyHistory') : l10n.t('noMatches'),
                  textAlign: TextAlign.center,
                  style: Theme.of(context).textTheme.bodyLarge?.copyWith(
                        color: scheme.onSurfaceVariant,
                      ),
                ),
              ],
            ),
          )
        else
          ...List.generate(items.length, (i) {
            final item = items[i];
            final originalIndex = allItems.indexWhere((e) => e.id == item.id);
            return Padding(
              padding: const EdgeInsets.only(bottom: 12),
              child: Dismissible(
                key: ValueKey(item.id),
                direction: DismissDirection.endToStart,
                background: Container(
                  alignment: AlignmentDirectional.centerEnd,
                  padding: const EdgeInsetsDirectional.only(end: 24),
                  decoration: BoxDecoration(
                    color: scheme.errorContainer,
                    borderRadius: BorderRadius.circular(28),
                  ),
                  child: Icon(Icons.delete_rounded, color: scheme.onErrorContainer),
                ),
                onDismissed: (_) => _deleteWithUndo(
                  context,
                  controller,
                  l10n,
                  item,
                  originalIndex,
                ),
                child: GlassCard(
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Container(
                            padding: const EdgeInsets.all(6),
                            decoration: BoxDecoration(
                              color: Colors.white,
                              borderRadius: BorderRadius.circular(14),
                              border: Border.all(
                                color: scheme.outlineVariant.withValues(alpha: 0.4),
                              ),
                            ),
                            child: QrImageView(
                              data: item.content,
                              size: 58,
                              padding: EdgeInsets.zero,
                              backgroundColor: Colors.white,
                            ),
                          ),
                          const SizedBox(width: 14),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Row(
                                  children: [
                                    Icon(
                                      _typeIcon(item.type),
                                      size: 15,
                                      color: scheme.primary,
                                    ),
                                    const SizedBox(width: 5),
                                    Text(
                                      l10n.t(item.type.l10nKey),
                                      style: Theme.of(context).textTheme.labelMedium?.copyWith(
                                            color: scheme.primary,
                                            fontWeight: FontWeight.w800,
                                          ),
                                    ),
                                    const SizedBox(width: 8),
                                    Container(
                                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                                      decoration: BoxDecoration(
                                        color: item.source == QrItemSource.scanned
                                            ? scheme.secondaryContainer
                                            : scheme.primaryContainer,
                                        borderRadius: BorderRadius.circular(999),
                                      ),
                                      child: Text(
                                        item.source == QrItemSource.scanned
                                            ? l10n.t('filterScanned')
                                            : l10n.t('filterGenerated'),
                                        style: Theme.of(context).textTheme.labelSmall?.copyWith(
                                              fontWeight: FontWeight.w700,
                                            ),
                                      ),
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 6),
                                Text(
                                  item.label,
                                  maxLines: 2,
                                  overflow: TextOverflow.ellipsis,
                                  style: Theme.of(context).textTheme.titleSmall?.copyWith(
                                        fontWeight: FontWeight.w800,
                                      ),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  _formatTimestamp(item.createdAt),
                                  style: Theme.of(context).textTheme.labelSmall?.copyWith(
                                        color: scheme.onSurfaceVariant,
                                      ),
                                ),
                              ],
                            ),
                          ),
                          IconButton(
                            onPressed: () => controller.toggleFavorite(item.id),
                            icon: Icon(
                              item.isFavorite ? Icons.star_rounded : Icons.star_outline_rounded,
                              color: item.isFavorite ? Colors.amber : scheme.onSurfaceVariant,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
                      const Divider(height: 1),
                      const SizedBox(height: 6),
                      Row(
                        children: [
                          TextButton.icon(
                            onPressed: () async {
                              await Clipboard.setData(ClipboardData(text: item.content));
                              if (!context.mounted) return;
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(content: Text(l10n.t('copied'))),
                              );
                            },
                            icon: const Icon(Icons.copy_rounded, size: 17),
                            label: Text(l10n.t('copy')),
                          ),
                          TextButton.icon(
                            onPressed: () => controller.openInGenerator(
                              item.content,
                              type: item.type,
                            ),
                            icon: const Icon(Icons.qr_code_2_rounded, size: 17),
                            label: Text(l10n.t('editInGenerator')),
                          ),
                          const Spacer(),
                          IconButton(
                            tooltip: l10n.t('delete'),
                            onPressed: () => _deleteWithUndo(
                              context,
                              controller,
                              l10n,
                              item,
                              originalIndex,
                            ),
                            icon: Icon(Icons.delete_outline_rounded, size: 20, color: scheme.error),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
            );
          }),
      ],
    );
  }

  Widget _buildFilterChip(_HistoryFilter filter, String label) {
    return ChoiceChip(
      selected: _filter == filter,
      label: Text(label),
      onSelected: (_) => setState(() => _filter = filter),
    );
  }

  Future<void> _deleteWithUndo(
    BuildContext context,
    AppController controller,
    AppLocalizations l10n,
    QrHistoryItem item,
    int originalIndex,
  ) async {
    await controller.deleteHistoryItem(item.id);
    if (!context.mounted) return;
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(
        SnackBar(
          content: Text(l10n.t('deletedItem')),
          action: SnackBarAction(
            label: l10n.t('undo'),
            onPressed: () => controller.restoreHistoryItem(item, originalIndex),
          ),
        ),
      );
  }

  Future<void> _confirmClear(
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
