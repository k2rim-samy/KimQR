import '../../generator/domain/qr_content_type.dart';

enum QrItemSource {
  generated,
  scanned;

  static QrItemSource fromName(String? value) {
    return QrItemSource.values.firstWhere(
      (item) => item.name == value,
      orElse: () => QrItemSource.generated,
    );
  }
}

class QrHistoryItem {
  const QrHistoryItem({
    required this.id,
    required this.content,
    required this.label,
    required this.type,
    required this.source,
    required this.createdAt,
    this.isFavorite = false,
  });

  final String id;
  final String content;
  final String label;
  final QrContentType type;
  final QrItemSource source;
  final DateTime createdAt;
  final bool isFavorite;

  QrHistoryItem copyWith({
    String? id,
    String? content,
    String? label,
    QrContentType? type,
    QrItemSource? source,
    DateTime? createdAt,
    bool? isFavorite,
  }) {
    return QrHistoryItem(
      id: id ?? this.id,
      content: content ?? this.content,
      label: label ?? this.label,
      type: type ?? this.type,
      source: source ?? this.source,
      createdAt: createdAt ?? this.createdAt,
      isFavorite: isFavorite ?? this.isFavorite,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'content': content,
      'label': label,
      'type': type.name,
      'source': source.name,
      'createdAt': createdAt.toIso8601String(),
      'isFavorite': isFavorite,
    };
  }

  factory QrHistoryItem.fromJson(Map<String, dynamic> json) {
    final content = json['content'] as String? ?? '';
    final typeName = json['type'] as String?;
    final type = QrContentType.values.firstWhere(
      (item) => item.name == typeName,
      orElse: () => QrPayloadBuilder.detect(content),
    );
    return QrHistoryItem(
      id: json['id'] as String? ?? DateTime.now().microsecondsSinceEpoch.toString(),
      content: content,
      label: (json['label'] as String?)?.isNotEmpty == true
          ? json['label'] as String
          : QrPayloadBuilder.previewLabel(content, type),
      type: type,
      source: QrItemSource.fromName(json['source'] as String?),
      createdAt: DateTime.tryParse(json['createdAt'] as String? ?? '') ?? DateTime.now(),
      isFavorite: json['isFavorite'] as bool? ?? false,
    );
  }
}
