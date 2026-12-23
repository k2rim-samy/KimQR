import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../features/generator/domain/qr_content_type.dart';
import '../../features/history/domain/qr_history_item.dart';

class GeneratorDraft {
  const GeneratorDraft({required this.content, required this.type});

  final String content;
  final QrContentType type;
}

class AppController extends ChangeNotifier {
  AppController({SharedPreferences? prefs}) : _prefs = prefs;

  static const _kThemeMode = 'kimqr_theme_mode';
  static const _kLocaleCode = 'kimqr_locale_code';
  static const _kAutoOpenUrls = 'kimqr_auto_open_urls';
  static const _kHistory = 'kimqr_history_v1';
  static const _maxHistoryItems = 200;

  SharedPreferences? _prefs;
  ThemeMode _themeMode = ThemeMode.system;
  Locale? _localeOverride;
  bool _autoOpenUrls = true;
  int _selectedTab = 0;
  List<QrHistoryItem> _history = [];
  GeneratorDraft? _pendingDraft;

  ThemeMode get themeMode => _themeMode;
  Locale? get localeOverride => _localeOverride;
  bool get autoOpenUrls => _autoOpenUrls;
  int get selectedTab => _selectedTab;
  List<QrHistoryItem> get history => List.unmodifiable(_history);

  Future<void> init() async {
    try {
      _prefs ??= await SharedPreferences.getInstance();
      final themeStr = _prefs!.getString(_kThemeMode);
      _themeMode = ThemeMode.values.firstWhere(
        (mode) => mode.name == themeStr,
        orElse: () => ThemeMode.system,
      );

      final localeStr = _prefs!.getString(_kLocaleCode);
      _localeOverride = (localeStr == null || localeStr.isEmpty) ? null : Locale(localeStr);

      _autoOpenUrls = _prefs!.getBool(_kAutoOpenUrls) ?? true;

      final rawHistory = _prefs!.getString(_kHistory);
      if (rawHistory != null && rawHistory.isNotEmpty) {
        final decoded = jsonDecode(rawHistory);
        if (decoded is List) {
          _history = decoded
              .whereType<Map<String, dynamic>>()
              .map(QrHistoryItem.fromJson)
              .toList();
        }
      }
      notifyListeners();
    } catch (_) {
      // Fall back cleanly to in-memory state if storage is unavailable.
    }
  }

  void selectTab(int index) {
    if (_selectedTab == index) return;
    _selectedTab = index;
    notifyListeners();
  }

  void openInGenerator(String content, {QrContentType? type}) {
    final clean = content.trim();
    if (clean.isEmpty) return;
    _pendingDraft = GeneratorDraft(
      content: clean,
      type: type ?? QrPayloadBuilder.detect(clean),
    );
    _selectedTab = 0;
    notifyListeners();
  }

  GeneratorDraft? consumePendingDraft() {
    final draft = _pendingDraft;
    _pendingDraft = null;
    return draft;
  }

  Future<void> setThemeMode(ThemeMode mode) async {
    if (_themeMode == mode) return;
    _themeMode = mode;
    notifyListeners();
    await _prefs?.setString(_kThemeMode, mode.name);
  }

  Future<void> setLocaleOverride(Locale? locale) async {
    if (_localeOverride?.languageCode == locale?.languageCode) return;
    _localeOverride = locale;
    notifyListeners();
    await _prefs?.setString(_kLocaleCode, locale?.languageCode ?? '');
  }

  Future<void> setAutoOpenUrls(bool value) async {
    if (_autoOpenUrls == value) return;
    _autoOpenUrls = value;
    notifyListeners();
    await _prefs?.setBool(_kAutoOpenUrls, value);
  }

  Future<void> addHistoryItem({
    required String content,
    required QrItemSource source,
    QrContentType? type,
    String? label,
  }) async {
    final clean = content.trim();
    if (clean.isEmpty) return;
    final resolvedType = type ?? QrPayloadBuilder.detect(clean);
    final resolvedLabel = (label != null && label.trim().isNotEmpty)
        ? label.trim()
        : QrPayloadBuilder.previewLabel(clean, resolvedType);

    final existingIndex = _history.indexWhere(
      (item) => item.content == clean && item.source == source,
    );
    final existingFav = existingIndex >= 0 ? _history[existingIndex].isFavorite : false;
    final updated = List<QrHistoryItem>.from(_history);
    if (existingIndex >= 0) {
      updated.removeAt(existingIndex);
    }

    updated.insert(
      0,
      QrHistoryItem(
        id: DateTime.now().microsecondsSinceEpoch.toString(),
        content: clean,
        label: resolvedLabel,
        type: resolvedType,
        source: source,
        createdAt: DateTime.now(),
        isFavorite: existingFav,
      ),
    );

    if (updated.length > _maxHistoryItems) {
      updated.removeRange(_maxHistoryItems, updated.length);
    }

    _history = updated;
    notifyListeners();
    await _persistHistory();
  }

  Future<void> toggleFavorite(String id) async {
    final index = _history.indexWhere((item) => item.id == id);
    if (index < 0) return;
    final updated = List<QrHistoryItem>.from(_history);
    updated[index] = updated[index].copyWith(isFavorite: !updated[index].isFavorite);
    _history = updated;
    notifyListeners();
    await _persistHistory();
  }

  Future<void> deleteHistoryItem(String id) async {
    _history = _history.where((item) => item.id != id).toList();
    notifyListeners();
    await _persistHistory();
  }

  Future<void> restoreHistoryItem(QrHistoryItem item, int index) async {
    final updated = List<QrHistoryItem>.from(_history);
    final targetIndex = index.clamp(0, updated.length);
    updated.insert(targetIndex, item);
    _history = updated;
    notifyListeners();
    await _persistHistory();
  }

  Future<void> clearHistory() async {
    if (_history.isEmpty) return;
    _history = [];
    notifyListeners();
    await _persistHistory();
  }

  Future<void> _persistHistory() async {
    final encoded = jsonEncode(_history.map((e) => e.toJson()).toList());
    await _prefs?.setString(_kHistory, encoded);
  }
}

class AppScope extends InheritedNotifier<AppController> {
  const AppScope({
    super.key,
    required AppController controller,
    required super.child,
  }) : super(notifier: controller);

  static AppController of(BuildContext context) {
    final scope = context.dependOnInheritedWidgetOfExactType<AppScope>();
    assert(scope != null, 'AppScope not found in widget tree');
    return scope!.notifier!;
  }
}
