import 'dart:math' as math;

import 'package:flex_color_picker/flex_color_picker.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_animate/flutter_animate.dart';
import 'package:qr_flutter/qr_flutter.dart';

import '../../../core/localization/app_localizations.dart';
import '../../../core/state/app_controller.dart';
import '../../../core/widgets/glass_card.dart';
import '../../history/domain/qr_history_item.dart';
import '../data/qr_export_service.dart';
import '../domain/qr_content_type.dart';

class _ColorPreset {
  const _ColorPreset(this.name, this.fg, this.bg);

  final String name;
  final Color fg;
  final Color bg;
}

class GeneratorScreen extends StatefulWidget {
  const GeneratorScreen({super.key});

  @override
  State<GeneratorScreen> createState() => _GeneratorScreenState();
}

class _GeneratorScreenState extends State<GeneratorScreen> {
  final _previewKey = GlobalKey();

  final _textController = TextEditingController();
  final _urlController = TextEditingController(text: 'https://github.com/k2rim-samy/KimQR');
  final _wifiSsidController = TextEditingController();
  final _wifiPasswordController = TextEditingController();
  final _phoneController = TextEditingController();
  final _smsPhoneController = TextEditingController();
  final _smsMessageController = TextEditingController();
  final _emailToController = TextEditingController();
  final _emailSubjectController = TextEditingController();
  final _emailBodyController = TextEditingController();
  final _vcardNameController = TextEditingController();
  final _vcardPhoneController = TextEditingController();
  final _vcardEmailController = TextEditingController();
  final _vcardOrgController = TextEditingController();
  final _vcardWebsiteController = TextEditingController();
  final _latController = TextEditingController();
  final _lngController = TextEditingController();
  final _locationLabelController = TextEditingController();
  final _socialHandleController = TextEditingController();

  QrContentType _type = QrContentType.url;
  QrVisualStyle _style = QrVisualStyle.rounded;
  WifiSecurity _wifiSecurity = WifiSecurity.wpa;
  bool _wifiHidden = false;
  bool _obscureWifiPassword = true;
  SocialPlatform _socialPlatform = SocialPlatform.github;
  int _errorCorrectionLevel = QrErrorCorrectLevel.M;

  Color _foreground = const Color(0xFF4F46E5);
  Color _background = Colors.white;
  bool _gradient = true;
  bool _isExporting = false;

  static const _presets = <_ColorPreset>[
    _ColorPreset('Indigo', Color(0xFF4F46E5), Colors.white),
    _ColorPreset('Classic', Color(0xFF111827), Colors.white),
    _ColorPreset('Teal', Color(0xFF0F766E), Color(0xFFF0FDFA)),
    _ColorPreset('Crimson', Color(0xFFBE123C), Color(0xFFFFF1F2)),
    _ColorPreset('Midnight', Color(0xFFF8FAFC), Color(0xFF0F172A)),
    _ColorPreset('Amber', Color(0xFF92400E), Color(0xFFFFFBEB)),
  ];

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final draft = AppScope.of(context).consumePendingDraft();
    if (draft != null) {
      _applyDraft(draft);
    }
  }

  void _applyDraft(GeneratorDraft draft) {
    _type = draft.type;
    switch (draft.type) {
      case QrContentType.url:
        _urlController.text = draft.content;
      case QrContentType.text:
        _textController.text = draft.content;
      case QrContentType.phone:
        _phoneController.text = draft.content.replaceFirst(RegExp(r'^tel:', caseSensitive: false), '');
      case QrContentType.email:
        _emailToController.text = draft.content
            .replaceFirst(RegExp(r'^mailto:', caseSensitive: false), '')
            .split('?')
            .first;
      case QrContentType.sms:
        final clean = draft.content.replaceFirst(RegExp(r'^smsto?:', caseSensitive: false), '');
        final splitIndex = clean.indexOf(':');
        if (splitIndex >= 0) {
          _smsPhoneController.text = clean.substring(0, splitIndex);
          _smsMessageController.text = clean.substring(splitIndex + 1);
        } else {
          _smsPhoneController.text = clean;
        }
      case QrContentType.wifi:
        final ssid = RegExp(r'S:([^;]+)').firstMatch(draft.content)?.group(1) ?? '';
        final pass = RegExp(r'P:([^;]*)').firstMatch(draft.content)?.group(1) ?? '';
        final sec = RegExp(r'T:([^;]+)').firstMatch(draft.content)?.group(1) ?? 'WPA';
        _wifiSsidController.text = ssid.replaceAll(r'\', '');
        _wifiPasswordController.text = pass.replaceAll(r'\', '');
        _wifiHidden = draft.content.contains('H:true');
        _wifiSecurity = WifiSecurity.values.firstWhere(
          (item) => item.protocol.toUpperCase() == sec.toUpperCase(),
          orElse: () => WifiSecurity.wpa,
        );
      case QrContentType.vcard:
        _vcardNameController.text =
            RegExp(r'^FN:(.*)$', multiLine: true).firstMatch(draft.content)?.group(1)?.trim() ?? '';
        _vcardOrgController.text =
            RegExp(r'^ORG:(.*)$', multiLine: true).firstMatch(draft.content)?.group(1)?.trim() ?? '';
        _vcardPhoneController.text =
            RegExp(r'^TEL:(.*)$', multiLine: true).firstMatch(draft.content)?.group(1)?.trim() ?? '';
        _vcardEmailController.text =
            RegExp(r'^EMAIL:(.*)$', multiLine: true).firstMatch(draft.content)?.group(1)?.trim() ?? '';
        _vcardWebsiteController.text =
            RegExp(r'^URL:(.*)$', multiLine: true).firstMatch(draft.content)?.group(1)?.trim() ?? '';
      case QrContentType.location:
        final coords = draft.content
            .replaceFirst(RegExp(r'^geo:', caseSensitive: false), '')
            .split('?')
            .first
            .split(',');
        if (coords.length >= 2) {
          _latController.text = coords[0].trim();
          _lngController.text = coords[1].trim();
        }
      case QrContentType.social:
        _socialPlatform = SocialPlatform.custom;
        _socialHandleController.text = draft.content;
    }
  }

  String get _payload {
    return switch (_type) {
      QrContentType.text => _textController.text.trim(),
      QrContentType.url => QrPayloadBuilder.buildUrl(_urlController.text),
      QrContentType.wifi => QrPayloadBuilder.buildWifi(
          ssid: _wifiSsidController.text,
          password: _wifiPasswordController.text,
          security: _wifiSecurity,
          hidden: _wifiHidden,
        ),
      QrContentType.phone => QrPayloadBuilder.buildPhone(_phoneController.text),
      QrContentType.sms => QrPayloadBuilder.buildSms(
          phone: _smsPhoneController.text,
          message: _smsMessageController.text,
        ),
      QrContentType.email => QrPayloadBuilder.buildEmail(
          to: _emailToController.text,
          subject: _emailSubjectController.text,
          body: _emailBodyController.text,
        ),
      QrContentType.vcard => QrPayloadBuilder.buildVCard(
          fullName: _vcardNameController.text,
          phone: _vcardPhoneController.text,
          email: _vcardEmailController.text,
          organization: _vcardOrgController.text,
          website: _vcardWebsiteController.text,
        ),
      QrContentType.location => QrPayloadBuilder.buildLocation(
          latitude: _latController.text,
          longitude: _lngController.text,
          label: _locationLabelController.text,
        ),
      QrContentType.social => QrPayloadBuilder.buildSocial(
          platform: _socialPlatform,
          handleOrUrl: _socialHandleController.text,
        ),
    };
  }

  double _contrastRatio(Color a, Color b) {
    final l1 = a.computeLuminance();
    final l2 = b.computeLuminance();
    final bright = math.max(l1, l2);
    final dark = math.min(l1, l2);
    return (bright + 0.05) / (dark + 0.05);
  }

  Color _shiftBlue(Color base, int delta) {
    final r = (base.r * 255.0).round().clamp(0, 255);
    final g = (base.g * 255.0).round().clamp(0, 255);
    final b = ((base.b * 255.0).round() + delta).clamp(0, 255);
    return Color.fromARGB(255, r, g, b);
  }

  @override
  void dispose() {
    for (final controller in [
      _textController,
      _urlController,
      _wifiSsidController,
      _wifiPasswordController,
      _phoneController,
      _smsPhoneController,
      _smsMessageController,
      _emailToController,
      _emailSubjectController,
      _emailBodyController,
      _vcardNameController,
      _vcardPhoneController,
      _vcardEmailController,
      _vcardOrgController,
      _vcardWebsiteController,
      _latController,
      _lngController,
      _locationLabelController,
      _socialHandleController,
    ]) {
      controller.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final scheme = Theme.of(context).colorScheme;
    final payload = _payload;
    final hasPayload = payload.isNotEmpty;
    final contrast = _contrastRatio(_foreground, _background);
    final isLowContrast = contrast < 2.6;

    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 112),
      children: [
        Text(
          l10n.t('homeTitle'),
          style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                fontWeight: FontWeight.w900,
              ),
        ).animate().fadeIn(duration: 300.ms).slideY(begin: .06, end: 0),
        const SizedBox(height: 18),
        GlassCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                l10n.t('content'),
                style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w800),
              ),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: QrContentType.values.map((type) {
                  return ChoiceChip(
                    selected: _type == type,
                    label: Text(l10n.t(type.l10nKey)),
                    onSelected: (_) => setState(() => _type = type),
                  );
                }).toList(),
              ),
              const SizedBox(height: 16),
              _buildDynamicForm(l10n),
            ],
          ),
        ),
        const SizedBox(height: 18),
        GlassCard(
          child: Column(
            children: [
              Row(
                children: [
                  Text(
                    l10n.t('livePreview'),
                    style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w900),
                  ),
                  const Spacer(),
                  if (hasPayload)
                    IconButton(
                      tooltip: l10n.t('copy'),
                      onPressed: () => _copyPayload(payload, l10n),
                      icon: const Icon(Icons.copy_rounded, size: 20),
                    ),
                  if (hasPayload)
                    IconButton(
                      tooltip: l10n.t('saveToHistory'),
                      onPressed: () => _saveToHistory(payload, l10n),
                      icon: const Icon(Icons.bookmark_add_outlined, size: 21),
                    ),
                ],
              ),
              const SizedBox(height: 12),
              RepaintBoundary(
                key: _previewKey,
                child: AnimatedContainer(
                  duration: const Duration(milliseconds: 280),
                  curve: Curves.easeOutCubic,
                  padding: const EdgeInsets.all(20),
                  decoration: BoxDecoration(
                    borderRadius: BorderRadius.circular(
                      _style == QrVisualStyle.square ? 12 : 28,
                    ),
                    gradient: _gradient
                        ? LinearGradient(
                            begin: Alignment.topLeft,
                            end: Alignment.bottomRight,
                            colors: [
                              _background,
                              _shiftBlue(_background, 18),
                            ],
                          )
                        : null,
                    color: _gradient ? null : _background,
                    border: _style == QrVisualStyle.modern
                        ? Border.all(color: _foreground.withValues(alpha: 0.25), width: 3)
                        : null,
                    boxShadow: [
                      BoxShadow(
                        color: _foreground.withValues(alpha: 0.16),
                        blurRadius: 22,
                        offset: const Offset(0, 12),
                      ),
                    ],
                  ),
                  child: QrImageView(
                    data: hasPayload ? payload : 'KimQR',
                    size: 220,
                    errorCorrectionLevel: _errorCorrectionLevel,
                    eyeStyle: QrEyeStyle(
                      eyeShape: (_style == QrVisualStyle.square)
                          ? QrEyeShape.square
                          : QrEyeShape.circle,
                      color: _foreground,
                    ),
                    dataModuleStyle: QrDataModuleStyle(
                      dataModuleShape: (_style == QrVisualStyle.dots || _style == QrVisualStyle.modern)
                          ? QrDataModuleShape.circle
                          : QrDataModuleShape.square,
                      color: _foreground,
                    ),
                    backgroundColor: Colors.transparent,
                  ),
                ),
              ),
              if (isLowContrast) ...[
                const SizedBox(height: 14),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                  decoration: BoxDecoration(
                    color: scheme.errorContainer,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Row(
                    children: [
                      Icon(Icons.warning_amber_rounded, size: 18, color: scheme.onErrorContainer),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          l10n.t('lowContrastWarning'),
                          style: Theme.of(context).textTheme.bodySmall?.copyWith(
                                color: scheme.onErrorContainer,
                                fontWeight: FontWeight.w600,
                              ),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ],
          ),
        ),
        const SizedBox(height: 18),
        GlassCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                l10n.t('design'),
                style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w900),
              ),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: QrVisualStyle.values.map((style) {
                  return ChoiceChip(
                    selected: _style == style,
                    label: Text(l10n.t(style.l10nKey)),
                    onSelected: (_) => setState(() => _style = style),
                  );
                }).toList(),
              ),
              const SizedBox(height: 14),
              Text(
                l10n.t('presets'),
                style: Theme.of(context).textTheme.labelLarge?.copyWith(fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 8),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: _presets.map((preset) {
                  final selected = _foreground == preset.fg && _background == preset.bg;
                  return InkWell(
                    borderRadius: BorderRadius.circular(999),
                    onTap: () => setState(() {
                      _foreground = preset.fg;
                      _background = preset.bg;
                    }),
                    child: Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(999),
                        border: Border.all(
                          color: selected ? scheme.primary : scheme.outlineVariant,
                          width: selected ? 2 : 1,
                        ),
                      ),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Container(
                            width: 14,
                            height: 14,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: preset.fg,
                              border: Border.all(color: Colors.black12),
                            ),
                          ),
                          const SizedBox(width: 4),
                          Container(
                            width: 14,
                            height: 14,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color: preset.bg,
                              border: Border.all(color: Colors.black26),
                            ),
                          ),
                          const SizedBox(width: 6),
                          Text(preset.name, style: Theme.of(context).textTheme.labelSmall),
                        ],
                      ),
                    ),
                  );
                }).toList(),
              ),
              const SizedBox(height: 12),
              SwitchListTile.adaptive(
                value: _gradient,
                onChanged: (value) => setState(() => _gradient = value),
                title: Text(l10n.t('gradientBg')),
                contentPadding: EdgeInsets.zero,
              ),
              Row(
                children: [
                  Expanded(
                    child: _ColorButton(
                      label: l10n.t('qrColor'),
                      color: _foreground,
                      onColorChanged: (color) => setState(() => _foreground = color),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: _ColorButton(
                      label: l10n.t('bgColor'),
                      color: _background,
                      onColorChanged: (color) => setState(() => _background = color),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  Text(
                    l10n.t('errorCorrection'),
                    style: Theme.of(context).textTheme.labelLarge?.copyWith(fontWeight: FontWeight.w700),
                  ),
                  const Spacer(),
                  SegmentedButton<int>(
                    segments: const [
                      ButtonSegment(value: QrErrorCorrectLevel.L, label: Text('L')),
                      ButtonSegment(value: QrErrorCorrectLevel.M, label: Text('M')),
                      ButtonSegment(value: QrErrorCorrectLevel.Q, label: Text('Q')),
                      ButtonSegment(value: QrErrorCorrectLevel.H, label: Text('H')),
                    ],
                    selected: {_errorCorrectionLevel},
                    onSelectionChanged: (selection) {
                      if (selection.isNotEmpty) {
                        setState(() => _errorCorrectionLevel = selection.first);
                      }
                    },
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 18),
        Row(
          children: [
            Expanded(
              child: FilledButton.icon(
                onPressed: _isExporting ? null : () => _exportPng(l10n),
                icon: _isExporting
                    ? const SizedBox(
                        width: 18,
                        height: 18,
                        child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                      )
                    : const Icon(Icons.image_rounded),
                label: Text(l10n.t('savePng')),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: FilledButton.tonalIcon(
                onPressed: _isExporting ? null : () => _exportPdf(l10n),
                icon: const Icon(Icons.picture_as_pdf_rounded),
                label: Text(l10n.t('savePdf')),
              ),
            ),
          ],
        ),
        const SizedBox(height: 10),
        Row(
          children: [
            Expanded(
              child: OutlinedButton.icon(
                onPressed: _isExporting ? null : () => _shareQr(l10n),
                icon: const Icon(Icons.share_rounded),
                label: Text(l10n.t('share')),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: OutlinedButton.icon(
                onPressed: hasPayload ? () => _saveToHistory(payload, l10n) : null,
                icon: const Icon(Icons.bookmark_add_outlined),
                label: Text(l10n.t('saveToHistory')),
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _buildDynamicForm(AppLocalizations l10n) {
    return switch (_type) {
      QrContentType.text => TextField(
          controller: _textController,
          minLines: 3,
          maxLines: 5,
          onChanged: (_) => setState(() {}),
          decoration: InputDecoration(hintText: l10n.t('contentHint')),
        ),
      QrContentType.url => TextField(
          controller: _urlController,
          keyboardType: TextInputType.url,
          onChanged: (_) => setState(() {}),
          decoration: InputDecoration(
            labelText: l10n.t('fieldUrl'),
            hintText: 'https://example.com',
            prefixIcon: const Icon(Icons.link_rounded),
          ),
        ),
      QrContentType.wifi => Column(
          children: [
            TextField(
              controller: _wifiSsidController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldSsid'),
                prefixIcon: const Icon(Icons.wifi_rounded),
              ),
            ),
            const SizedBox(height: 10),
            if (_wifiSecurity != WifiSecurity.none) ...[
              TextField(
                controller: _wifiPasswordController,
                obscureText: _obscureWifiPassword,
                onChanged: (_) => setState(() {}),
                decoration: InputDecoration(
                  labelText: l10n.t('fieldPassword'),
                  prefixIcon: const Icon(Icons.lock_outline_rounded),
                  suffixIcon: IconButton(
                    onPressed: () => setState(() => _obscureWifiPassword = !_obscureWifiPassword),
                    icon: Icon(
                      _obscureWifiPassword ? Icons.visibility_outlined : Icons.visibility_off_outlined,
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 10),
            ],
            SizedBox(
              width: double.infinity,
              child: SegmentedButton<WifiSecurity>(
                segments: WifiSecurity.values
                    .map((sec) => ButtonSegment(value: sec, label: Text(sec.label)))
                    .toList(),
                selected: {_wifiSecurity},
                onSelectionChanged: (selection) {
                  if (selection.isNotEmpty) {
                    setState(() => _wifiSecurity = selection.first);
                  }
                },
              ),
            ),
            SwitchListTile.adaptive(
              value: _wifiHidden,
              onChanged: (value) => setState(() => _wifiHidden = value),
              title: Text(l10n.t('fieldHidden')),
              contentPadding: EdgeInsets.zero,
            ),
          ],
        ),
      QrContentType.phone => TextField(
          controller: _phoneController,
          keyboardType: TextInputType.phone,
          onChanged: (_) => setState(() {}),
          decoration: InputDecoration(
            labelText: l10n.t('fieldPhone'),
            hintText: '+201000000000',
            prefixIcon: const Icon(Icons.call_outlined),
          ),
        ),
      QrContentType.sms => Column(
          children: [
            TextField(
              controller: _smsPhoneController,
              keyboardType: TextInputType.phone,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldPhone'),
                prefixIcon: const Icon(Icons.sms_outlined),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _smsMessageController,
              minLines: 2,
              maxLines: 3,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(labelText: l10n.t('fieldMessage')),
            ),
          ],
        ),
      QrContentType.email => Column(
          children: [
            TextField(
              controller: _emailToController,
              keyboardType: TextInputType.emailAddress,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldEmail'),
                prefixIcon: const Icon(Icons.email_outlined),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _emailSubjectController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(labelText: l10n.t('fieldSubject')),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _emailBodyController,
              minLines: 2,
              maxLines: 3,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(labelText: l10n.t('fieldBody')),
            ),
          ],
        ),
      QrContentType.vcard => Column(
          children: [
            TextField(
              controller: _vcardNameController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldFullName'),
                prefixIcon: const Icon(Icons.person_outline_rounded),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _vcardOrgController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldOrg'),
                prefixIcon: const Icon(Icons.business_outlined),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _vcardPhoneController,
              keyboardType: TextInputType.phone,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldPhone'),
                prefixIcon: const Icon(Icons.call_outlined),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _vcardEmailController,
              keyboardType: TextInputType.emailAddress,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldEmail'),
                prefixIcon: const Icon(Icons.email_outlined),
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _vcardWebsiteController,
              keyboardType: TextInputType.url,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldWebsite'),
                prefixIcon: const Icon(Icons.language_rounded),
              ),
            ),
          ],
        ),
      QrContentType.location => Column(
          children: [
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _latController,
                    keyboardType: const TextInputType.numberWithOptions(decimal: true, signed: true),
                    onChanged: (_) => setState(() {}),
                    decoration: InputDecoration(
                      labelText: l10n.t('fieldLat'),
                      hintText: '30.0444',
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: TextField(
                    controller: _lngController,
                    keyboardType: const TextInputType.numberWithOptions(decimal: true, signed: true),
                    onChanged: (_) => setState(() {}),
                    decoration: InputDecoration(
                      labelText: l10n.t('fieldLng'),
                      hintText: '31.2357',
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _locationLabelController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldLabel'),
                prefixIcon: const Icon(Icons.location_on_outlined),
              ),
            ),
          ],
        ),
      QrContentType.social => Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Wrap(
              spacing: 6,
              runSpacing: 6,
              children: SocialPlatform.values.map((platform) {
                return ChoiceChip(
                  selected: _socialPlatform == platform,
                  label: Text(platform.label),
                  onSelected: (_) => setState(() => _socialPlatform = platform),
                );
              }).toList(),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _socialHandleController,
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                labelText: l10n.t('fieldHandle'),
                hintText: _socialPlatform == SocialPlatform.custom
                    ? 'https://example.com'
                    : '@username',
                prefixIcon: const Icon(Icons.alternate_email_rounded),
              ),
            ),
          ],
        ),
    };
  }

  Rect? _shareOrigin() {
    final box = context.findRenderObject() as RenderBox?;
    if (box == null || !box.hasSize) return null;
    return box.localToGlobal(Offset.zero) & box.size;
  }

  Future<void> _copyPayload(String payload, AppLocalizations l10n) async {
    await Clipboard.setData(ClipboardData(text: payload));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(l10n.t('copied'))),
    );
  }

  Future<void> _saveToHistory(String payload, AppLocalizations l10n) async {
    await AppScope.of(context).addHistoryItem(
      content: payload,
      type: _type,
      source: QrItemSource.generated,
    );
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(l10n.t('savedToHistory'))),
    );
  }

  Future<void> _exportPng(AppLocalizations l10n) async {
    final payload = _payload;
    if (payload.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('enterContentFirst'))),
      );
      return;
    }

    setState(() => _isExporting = true);
    try {
      await AppScope.of(context).addHistoryItem(
        content: payload,
        type: _type,
        source: QrItemSource.generated,
      );
      final bytes = await QrExportService.capturePng(_previewKey);
      if (bytes == null) throw StateError('Unable to capture QR image');
      await QrExportService.saveAndSharePng(
        pngBytes: bytes,
        caption: payload,
        sharePositionOrigin: _shareOrigin(),
      );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('exportSuccess'))),
      );
    } catch (_) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('exportError'))),
      );
    } finally {
      if (mounted) setState(() => _isExporting = false);
    }
  }

  Future<void> _exportPdf(AppLocalizations l10n) async {
    final payload = _payload;
    if (payload.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('enterContentFirst'))),
      );
      return;
    }

    setState(() => _isExporting = true);
    try {
      await AppScope.of(context).addHistoryItem(
        content: payload,
        type: _type,
        source: QrItemSource.generated,
      );
      final bytes = await QrExportService.capturePng(_previewKey);
      if (bytes == null) throw StateError('Unable to capture QR image');
      await QrExportService.exportPdf(
        pngBytes: bytes,
        title: l10n.t('appName'),
        payload: payload,
        typeLabel: l10n.t(_type.l10nKey),
      );
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('exportSuccess'))),
      );
    } catch (_) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('exportError'))),
      );
    } finally {
      if (mounted) setState(() => _isExporting = false);
    }
  }

  Future<void> _shareQr(AppLocalizations l10n) async {
    final payload = _payload;
    if (payload.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('enterContentFirst'))),
      );
      return;
    }
    await _exportPng(l10n);
  }
}

class _ColorButton extends StatelessWidget {
  const _ColorButton({
    required this.label,
    required this.color,
    required this.onColorChanged,
  });

  final String label;
  final Color color;
  final ValueChanged<Color> onColorChanged;

  @override
  Widget build(BuildContext context) {
    return OutlinedButton.icon(
      icon: Container(
        width: 18,
        height: 18,
        decoration: BoxDecoration(
          shape: BoxShape.circle,
          color: color,
          border: Border.all(color: Colors.black26),
        ),
      ),
      label: Text(label, overflow: TextOverflow.ellipsis),
      onPressed: () async {
        final selected = await showColorPickerDialog(
          context,
          color,
          heading: Text(label),
          borderRadius: 20,
        );
        onColorChanged(selected);
      },
    );
  }
}
