enum QrContentType {
  text('Text'),
  url('URL'),
  wifi('WiFi'),
  phone('Phone'),
  sms('SMS'),
  email('Email'),
  vcard('vCard'),
  location('Location'),
  social('Social');

  const QrContentType(this.label);
  final String label;

  String get l10nKey => 'type_${name}';
}

enum QrVisualStyle {
  square('Square'),
  rounded('Rounded'),
  dots('Dots'),
  modern('Modern');

  const QrVisualStyle(this.label);
  final String label;

  String get l10nKey => 'style_${name}';
}

enum WifiSecurity {
  wpa('WPA', 'WPA/WPA2'),
  wep('WEP', 'WEP'),
  none('nopass', 'Open');

  const WifiSecurity(this.protocol, this.label);
  final String protocol;
  final String label;
}

enum SocialPlatform {
  instagram('Instagram', 'https://instagram.com/'),
  x('X / Twitter', 'https://x.com/'),
  github('GitHub', 'https://github.com/'),
  linkedin('LinkedIn', 'https://linkedin.com/in/'),
  tiktok('TikTok', 'https://tiktok.com/@'),
  youtube('YouTube', 'https://youtube.com/@'),
  telegram('Telegram', 'https://t.me/'),
  whatsapp('WhatsApp', 'https://wa.me/'),
  custom('Custom URL', '');

  const SocialPlatform(this.label, this.baseUrl);
  final String label;
  final String baseUrl;
}

class QrPayloadBuilder {
  const QrPayloadBuilder._();

  static String escapeWifi(String input) {
    return input
        .replaceAll(r'\', r'\\')
        .replaceAll(';', r'\;')
        .replaceAll(',', r'\,')
        .replaceAll(':', r'\:')
        .replaceAll('"', r'\"');
  }

  static String escapeVCard(String input) {
    return input
        .replaceAll(r'\', r'\\')
        .replaceAll('\n', r'\n')
        .replaceAll(';', r'\;')
        .replaceAll(',', r'\,');
  }

  static String buildUrl(String raw) {
    final value = raw.trim();
    if (value.isEmpty) return '';
    final hasScheme = RegExp(r'^[a-zA-Z][a-zA-Z0-9+\-.]*://').hasMatch(value);
    return hasScheme ? value : 'https://$value';
  }

  static String buildWifi({
    required String ssid,
    String password = '',
    WifiSecurity security = WifiSecurity.wpa,
    bool hidden = false,
  }) {
    final cleanSsid = ssid.trim();
    if (cleanSsid.isEmpty) return '';
    final passPart = security == WifiSecurity.none ? '' : escapeWifi(password);
    final hiddenPart = hidden ? 'H:true;' : '';
    return 'WIFI:T:${security.protocol};S:${escapeWifi(cleanSsid)};P:$passPart;$hiddenPart;';
  }

  static String buildPhone(String raw) {
    final value = raw.trim();
    if (value.isEmpty) return '';
    return 'tel:$value';
  }

  static String buildSms({required String phone, String message = ''}) {
    final cleanPhone = phone.trim();
    if (cleanPhone.isEmpty) return '';
    final cleanMessage = message.trim();
    return cleanMessage.isEmpty
        ? 'SMSTO:$cleanPhone:'
        : 'SMSTO:$cleanPhone:$cleanMessage';
  }

  static String buildEmail({
    required String to,
    String subject = '',
    String body = '',
  }) {
    final cleanTo = to.trim();
    if (cleanTo.isEmpty) return '';
    final params = <String, String>{};
    if (subject.trim().isNotEmpty) params['subject'] = subject.trim();
    if (body.trim().isNotEmpty) params['body'] = body.trim();
    if (params.isEmpty) return 'mailto:$cleanTo';
    final query = params.entries
        .map((e) => '${e.key}=${Uri.encodeComponent(e.value)}')
        .join('&');
    return 'mailto:$cleanTo?$query';
  }

  static String buildVCard({
    required String fullName,
    String phone = '',
    String email = '',
    String organization = '',
    String website = '',
  }) {
    final cleanName = fullName.trim();
    if (cleanName.isEmpty) return '';
    final buffer = StringBuffer()
      ..writeln('BEGIN:VCARD')
      ..writeln('VERSION:3.0')
      ..writeln('FN:${escapeVCard(cleanName)}');
    if (organization.trim().isNotEmpty) {
      buffer.writeln('ORG:${escapeVCard(organization.trim())}');
    }
    if (phone.trim().isNotEmpty) {
      buffer.writeln('TEL:${phone.trim()}');
    }
    if (email.trim().isNotEmpty) {
      buffer.writeln('EMAIL:${email.trim()}');
    }
    if (website.trim().isNotEmpty) {
      buffer.writeln('URL:${buildUrl(website)}');
    }
    buffer.write('END:VCARD');
    return buffer.toString();
  }

  static String buildLocation({
    required String latitude,
    required String longitude,
    String label = '',
  }) {
    final lat = latitude.trim();
    final lng = longitude.trim();
    if (lat.isEmpty || lng.isEmpty) return '';
    final cleanLabel = label.trim();
    if (cleanLabel.isEmpty) return 'geo:$lat,$lng';
    return 'geo:$lat,$lng?q=$lat,$lng(${Uri.encodeComponent(cleanLabel)})';
  }

  static String buildSocial({
    required SocialPlatform platform,
    required String handleOrUrl,
  }) {
    final raw = handleOrUrl.trim();
    if (raw.isEmpty) return '';
    if (platform == SocialPlatform.custom) {
      return buildUrl(raw);
    }
    if (raw.startsWith('http://') || raw.startsWith('https://')) {
      return raw;
    }
    final handle = raw.startsWith('@') ? raw.substring(1) : raw;
    if (platform == SocialPlatform.whatsapp) {
      final digits = handle.replaceAll(RegExp(r'[^\d]'), '');
      return digits.isEmpty ? '' : '${platform.baseUrl}$digits';
    }
    return '${platform.baseUrl}$handle';
  }

  /// Simple single-string builder kept for backwards compatibility and tests.
  static String build(QrContentType type, String raw) {
    final value = raw.trim();
    if (value.isEmpty) return '';
    switch (type) {
      case QrContentType.url:
        return buildUrl(value);
      case QrContentType.wifi:
        return buildWifi(ssid: value);
      case QrContentType.phone:
        return buildPhone(value);
      case QrContentType.sms:
        return buildSms(phone: value);
      case QrContentType.email:
        return buildEmail(to: value);
      case QrContentType.vcard:
        return buildVCard(fullName: value);
      case QrContentType.location:
        final parts = value.split(',').map((e) => e.trim()).toList();
        if (parts.length >= 2) {
          return buildLocation(latitude: parts[0], longitude: parts[1]);
        }
        return 'geo:$value';
      case QrContentType.social:
        return buildSocial(platform: SocialPlatform.custom, handleOrUrl: value);
      case QrContentType.text:
        return value;
    }
  }

  static QrContentType detect(String raw) {
    final value = raw.trim();
    final upper = value.toUpperCase();
    if (upper.startsWith('WIFI:')) return QrContentType.wifi;
    if (upper.startsWith('BEGIN:VCARD')) return QrContentType.vcard;
    if (upper.startsWith('SMSTO:') || upper.startsWith('SMS:')) {
      return QrContentType.sms;
    }
    if (upper.startsWith('MAILTO:')) return QrContentType.email;
    if (upper.startsWith('TEL:')) return QrContentType.phone;
    if (upper.startsWith('GEO:')) return QrContentType.location;
    if (value.startsWith('http://') || value.startsWith('https://')) {
      return QrContentType.url;
    }
    return QrContentType.text;
  }

  static String previewLabel(String raw, QrContentType type) {
    final value = raw.trim();
    if (type == QrContentType.wifi) {
      final match = RegExp(r'S:([^;]+)').firstMatch(value);
      if (match != null) return match.group(1)!.replaceAll(r'\', '');
    }
    if (type == QrContentType.vcard) {
      final match = RegExp(r'^FN:(.*)$', multiLine: true).firstMatch(value);
      if (match != null) return match.group(1)!.trim();
    }
    if (type == QrContentType.email) {
      return value.replaceFirst(RegExp(r'^mailto:', caseSensitive: false), '').split('?').first;
    }
    if (type == QrContentType.phone) {
      return value.replaceFirst(RegExp(r'^tel:', caseSensitive: false), '');
    }
    if (type == QrContentType.sms) {
      final clean = value.replaceFirst(RegExp(r'^smsto?:', caseSensitive: false), '');
      return clean.split(':').first;
    }
    if (type == QrContentType.location) {
      return value.replaceFirst(RegExp(r'^geo:', caseSensitive: false), '').split('?').first;
    }
    return value.replaceAll('\n', ' ');
  }
}
