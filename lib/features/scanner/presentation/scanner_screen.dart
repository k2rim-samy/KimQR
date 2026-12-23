import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_animate/flutter_animate.dart';
import 'package:image_picker/image_picker.dart';
import 'package:mobile_scanner/mobile_scanner.dart';
import 'package:url_launcher/url_launcher.dart';

import '../../../core/localization/app_localizations.dart';
import '../../../core/state/app_controller.dart';
import '../../../core/widgets/glass_card.dart';
import '../../generator/data/qr_export_service.dart';
import '../../generator/domain/qr_content_type.dart';
import '../../history/domain/qr_history_item.dart';

class ScannerScreen extends StatefulWidget {
  const ScannerScreen({super.key});

  @override
  State<ScannerScreen> createState() => _ScannerScreenState();
}

class _ScannerScreenState extends State<ScannerScreen> {
  final MobileScannerController _controller = MobileScannerController(
    detectionSpeed: DetectionSpeed.noDuplicates,
    facing: CameraFacing.back,
    torchEnabled: false,
  );
  String? _lastValue;
  bool _torchOn = false;

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  Uri? _actionableUri(String value) {
    final uri = Uri.tryParse(value.trim());
    if (uri == null) return null;
    const allowed = {'http', 'https', 'tel', 'mailto', 'smsto', 'sms', 'geo'};
    if (allowed.contains(uri.scheme.toLowerCase())) return uri;
    return null;
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context);
    final controller = AppScope.of(context);
    final scheme = Theme.of(context).colorScheme;
    final detectedType = _lastValue != null ? QrPayloadBuilder.detect(_lastValue!) : null;
    final uri = _lastValue != null ? _actionableUri(_lastValue!) : null;

    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 112),
      children: [
        Text(
          l10n.t('scanner'),
          style: Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.w900),
        ),
        const SizedBox(height: 18),
        AspectRatio(
          aspectRatio: 1,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(32),
            child: Stack(
              fit: StackFit.expand,
              children: [
                MobileScanner(
                  controller: _controller,
                  onDetect: _handleDetection,
                  errorBuilder: (context, error, child) {
                    return Container(
                      color: scheme.surfaceContainerHighest,
                      padding: const EdgeInsets.all(24),
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(Icons.videocam_off_rounded, size: 52, color: scheme.primary),
                          const SizedBox(height: 14),
                          Text(
                            l10n.t('cameraUnavailable'),
                            textAlign: TextAlign.center,
                            style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                                  color: scheme.onSurfaceVariant,
                                ),
                          ),
                          const SizedBox(height: 16),
                          FilledButton.icon(
                            onPressed: _scanFromGallery,
                            icon: const Icon(Icons.photo_library_rounded),
                            label: Text(l10n.t('gallery')),
                          ),
                        ],
                      ),
                    );
                  },
                ),
                const _ScanFrame(),
                Align(
                  alignment: Alignment.bottomCenter,
                  child: Container(
                    margin: const EdgeInsets.all(16),
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
                    decoration: BoxDecoration(
                      color: Colors.black.withValues(alpha: 0.50),
                      borderRadius: BorderRadius.circular(999),
                    ),
                    child: Text(
                      l10n.t('scanPrompt'),
                      style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ).animate().fadeIn(duration: 350.ms).scale(begin: const Offset(.97, .97)),
        const SizedBox(height: 18),
        GlassCard(
          child: Column(
            children: [
              SwitchListTile.adaptive(
                value: controller.autoOpenUrls,
                onChanged: controller.setAutoOpenUrls,
                title: Text(l10n.t('autoOpen')),
                contentPadding: EdgeInsets.zero,
              ),
              const Divider(),
              Row(
                children: [
                  Expanded(
                    child: FilledButton.tonalIcon(
                      onPressed: _toggleTorch,
                      icon: Icon(_torchOn ? Icons.flashlight_off_rounded : Icons.flashlight_on_rounded),
                      label: Text(l10n.t('flash')),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: FilledButton.tonalIcon(
                      onPressed: _switchCamera,
                      icon: const Icon(Icons.cameraswitch_rounded),
                      label: Text(l10n.t('switchCamera')),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              SizedBox(
                width: double.infinity,
                child: FilledButton.icon(
                  onPressed: _scanFromGallery,
                  icon: const Icon(Icons.photo_library_rounded),
                  label: Text(l10n.t('gallery')),
                ),
              ),
            ],
          ),
        ),
        if (_lastValue != null) ...[
          const SizedBox(height: 18),
          GlassCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(
                      l10n.t('scanResult'),
                      style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w900),
                    ),
                    const Spacer(),
                    if (detectedType != null)
                      Container(
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                        decoration: BoxDecoration(
                          color: scheme.primaryContainer,
                          borderRadius: BorderRadius.circular(999),
                        ),
                        child: Text(
                          l10n.t(detectedType.l10nKey),
                          style: Theme.of(context).textTheme.labelSmall?.copyWith(
                                fontWeight: FontWeight.w800,
                              ),
                        ),
                      ),
                  ],
                ),
                const SizedBox(height: 10),
                SelectableText(
                  _lastValue!,
                  style: Theme.of(context).textTheme.bodyLarge,
                ),
                const SizedBox(height: 14),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    if (uri != null)
                      FilledButton.icon(
                        onPressed: () => _openUriWithConfirmation(uri, l10n),
                        icon: const Icon(Icons.open_in_new_rounded, size: 18),
                        label: Text(l10n.t('openAction')),
                      ),
                    FilledButton.tonalIcon(
                      onPressed: () async {
                        await Clipboard.setData(ClipboardData(text: _lastValue!));
                        if (!context.mounted) return;
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(content: Text(l10n.t('copied'))),
                        );
                      },
                      icon: const Icon(Icons.copy_rounded, size: 18),
                      label: Text(l10n.t('copy')),
                    ),
                    OutlinedButton.icon(
                      onPressed: () => QrExportService.shareText(_lastValue!),
                      icon: const Icon(Icons.share_rounded, size: 18),
                      label: Text(l10n.t('share')),
                    ),
                    OutlinedButton.icon(
                      onPressed: () => controller.openInGenerator(
                        _lastValue!,
                        type: detectedType,
                      ),
                      icon: const Icon(Icons.qr_code_2_rounded, size: 18),
                      label: Text(l10n.t('editInGenerator')),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ],
    );
  }

  Future<void> _toggleTorch() async {
    try {
      await _controller.toggleTorch();
      if (mounted) setState(() => _torchOn = !_torchOn);
    } catch (_) {
      // Ignore on devices/browsers without torch hardware.
    }
  }

  Future<void> _switchCamera() async {
    try {
      await _controller.switchCamera();
    } catch (_) {
      // Ignore on single-camera devices/browsers.
    }
  }

  Future<void> _handleDetection(BarcodeCapture capture) async {
    final value = capture.barcodes.isEmpty ? null : capture.barcodes.first.rawValue;
    if (value == null || value.trim().isEmpty || value == _lastValue) return;
    await _recordScannedValue(value);
  }

  Future<void> _recordScannedValue(String value) async {
    final l10n = AppLocalizations.of(context);
    final controller = AppScope.of(context);
    setState(() => _lastValue = value);
    await controller.addHistoryItem(
      content: value,
      source: QrItemSource.scanned,
    );

    final uri = _actionableUri(value);
    final isWebUrl = uri != null && (uri.scheme == 'http' || uri.scheme == 'https');
    if (!mounted || !controller.autoOpenUrls || !isWebUrl) return;
    await _openUriWithConfirmation(uri, l10n);
  }

  Future<void> _openUriWithConfirmation(Uri uri, AppLocalizations l10n) async {
    final open = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(l10n.t('openUrlTitle')),
        content: SelectableText(uri.toString()),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: Text(l10n.t('cancel')),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: Text(l10n.t('openAction')),
          ),
        ],
      ),
    );
    if (open == true) {
      await launchUrl(uri, mode: LaunchMode.externalApplication);
    }
  }

  Future<void> _scanFromGallery() async {
    final l10n = AppLocalizations.of(context);
    final image = await ImagePicker().pickImage(source: ImageSource.gallery);
    if (image == null) return;
    final capture = await _controller.analyzeImage(image.path);
    final value = capture == null || capture.barcodes.isEmpty
        ? null
        : capture.barcodes.first.rawValue;
    if (!mounted) return;
    if (value == null || value.trim().isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(l10n.t('noQrDetected'))),
      );
      return;
    }
    await _recordScannedValue(value);
  }
}

class _ScanFrame extends StatelessWidget {
  const _ScanFrame();

  @override
  Widget build(BuildContext context) {
    return IgnorePointer(
      child: Center(
        child: Container(
          width: 240,
          height: 240,
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(32),
            border: Border.all(
              color: Theme.of(context).colorScheme.secondary,
              width: 3,
            ),
          ),
        )
            .animate(onPlay: (controller) => controller.repeat(reverse: true))
            .scaleXY(begin: .96, end: 1, duration: 900.ms),
      ),
    );
  }
}
