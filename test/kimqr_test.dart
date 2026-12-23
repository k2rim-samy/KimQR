import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:qr_master/core/state/app_controller.dart';
import 'package:qr_master/features/generator/domain/qr_content_type.dart';
import 'package:qr_master/features/history/domain/qr_history_item.dart';
import 'package:qr_master/main.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  group('QrPayloadBuilder', () {
    test('builds escaped WiFi payload with security and hidden flag', () {
      final result = QrPayloadBuilder.buildWifi(
        ssid: 'Home:5G;Net',
        password: r'p@ss\w;rd',
        security: WifiSecurity.wpa,
        hidden: true,
      );
      expect(result, r'WIFI:T:WPA;S:Home\:5G\;Net;P:p@ss\\w\;rd;H:true;;');
      expect(QrPayloadBuilder.detect(result), QrContentType.wifi);
    });

    test('builds open WiFi payload without password', () {
      final result = QrPayloadBuilder.buildWifi(
        ssid: 'CafeGuest',
        password: 'ignored',
        security: WifiSecurity.none,
      );
      expect(result, 'WIFI:T:nopass;S:CafeGuest;P:;;');
    });

    test('builds complete vCard 3.0 payload', () {
      final result = QrPayloadBuilder.buildVCard(
        fullName: 'Karim Samy',
        organization: 'KimQR',
        phone: '+201000000000',
        email: 'karim@example.com',
        website: 'github.com/k2rim-samy',
      );
      expect(result, contains('BEGIN:VCARD'));
      expect(result, contains('FN:Karim Samy'));
      expect(result, contains('ORG:KimQR'));
      expect(result, contains('TEL:+201000000000'));
      expect(result, contains('EMAIL:karim@example.com'));
      expect(result, contains('URL:https://github.com/k2rim-samy'));
      expect(QrPayloadBuilder.detect(result), QrContentType.vcard);
    });

    test('builds email, sms, location, and social payloads', () {
      expect(
        QrPayloadBuilder.buildSms(phone: '12345', message: 'Hi'),
        'SMSTO:12345:Hi',
      );
      expect(
        QrPayloadBuilder.buildEmail(to: 'a@b.com', subject: 'Hello World'),
        'mailto:a@b.com?subject=Hello%20World',
      );
      expect(
        QrPayloadBuilder.buildLocation(latitude: '30.0444', longitude: '31.2357', label: 'Cairo'),
        'geo:30.0444,31.2357?q=30.0444,31.2357(Cairo)',
      );
      expect(
        QrPayloadBuilder.buildSocial(platform: SocialPlatform.github, handleOrUrl: '@k2rim-samy'),
        'https://github.com/k2rim-samy',
      );
      expect(
        QrPayloadBuilder.buildSocial(platform: SocialPlatform.whatsapp, handleOrUrl: '+20 100-123-4567'),
        'https://wa.me/201001234567',
      );
    });
  });

  group('AppController & persistence', () {
    test('persists history, favorites, theme, and locale', () async {
      final prefs = await SharedPreferences.getInstance();
      final controller = AppController(prefs: prefs);
      await controller.init();

      await controller.addHistoryItem(
        content: 'https://github.com/k2rim-samy/KimQR',
        source: QrItemSource.generated,
        type: QrContentType.url,
      );
      expect(controller.history.length, 1);

      final itemId = controller.history.first.id;
      await controller.toggleFavorite(itemId);
      expect(controller.history.first.isFavorite, isTrue);

      await controller.setThemeMode(ThemeMode.dark);
      await controller.setLocaleOverride(const Locale('ar'));

      final reloaded = AppController(prefs: prefs);
      await reloaded.init();
      expect(reloaded.history.length, 1);
      expect(reloaded.history.first.isFavorite, isTrue);
      expect(reloaded.themeMode, ThemeMode.dark);
      expect(reloaded.localeOverride?.languageCode, 'ar');

      await reloaded.clearHistory();
      expect(reloaded.history, isEmpty);
    });
  });

  group('KimQRApp widget flow', () {
    testWidgets('shows KimQR branding, saves to history, and switches language', (tester) async {
      final prefs = await SharedPreferences.getInstance();
      final controller = AppController(prefs: prefs);
      await controller.init();

      await tester.pumpWidget(KimQRApp(controller: controller));
      await tester.pumpAndSettle();

      expect(find.text('KimQR'), findsOneWidget);
      expect(find.text('Generator'), findsWidgets);

      // Save default QR code to history via AppBar/card icon button.
      await tester.tap(find.byTooltip('Save to History').first);
      await tester.pumpAndSettle();
      expect(controller.history.length, 1);

      // Navigate to History tab and verify the item appears.
      await tester.tap(find.text('History'));
      await tester.pumpAndSettle();
      expect(find.text('https://github.com/k2rim-samy/KimQR'), findsOneWidget);

      // Navigate to Settings tab and switch to Arabic.
      await tester.tap(find.text('Settings'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('العربية'));
      await tester.pumpAndSettle();

      expect(find.text('الإعدادات'), findsWidgets);
    });
  });
}
