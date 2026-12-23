import 'dart:io' show File;
import 'dart:ui' as ui;

import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:path_provider/path_provider.dart';
import 'package:pdf/pdf.dart';
import 'package:pdf/widgets.dart' as pw;
import 'package:printing/printing.dart';
import 'package:share_plus/share_plus.dart';

class QrExportService {
  const QrExportService._();

  static Future<Uint8List?> capturePng(
    GlobalKey boundaryKey, {
    double pixelRatio = 3.0,
  }) async {
    final context = boundaryKey.currentContext;
    if (context == null) return null;
    final boundary = context.findRenderObject() as RenderRepaintBoundary?;
    if (boundary == null) return null;
    final image = await boundary.toImage(pixelRatio: pixelRatio);
    final byteData = await image.toByteData(format: ui.ImageByteFormat.png);
    return byteData?.buffer.asUint8List();
  }

  static String _filename(String extension) {
    final stamp = DateTime.now()
        .toIso8601String()
        .replaceAll(':', '-')
        .split('.')
        .first;
    return 'kimqr-$stamp.$extension';
  }

  static Future<String> saveAndSharePng({
    required Uint8List pngBytes,
    required String caption,
    Rect? sharePositionOrigin,
  }) async {
    final name = _filename('png');
    if (kIsWeb) {
      final file = XFile.fromData(
        pngBytes,
        mimeType: 'image/png',
        name: name,
      );
      await Share.shareXFiles(
        [file],
        text: caption,
        sharePositionOrigin: sharePositionOrigin,
      );
      return name;
    }

    final dir = await getTemporaryDirectory();
    final path = '${dir.path}/$name';
    await File(path).writeAsBytes(pngBytes, flush: true);
    await Share.shareXFiles(
      [XFile(path, mimeType: 'image/png', name: name)],
      text: caption,
      sharePositionOrigin: sharePositionOrigin,
    );
    return path;
  }

  static Future<String> exportPdf({
    required Uint8List pngBytes,
    required String title,
    required String payload,
    required String typeLabel,
  }) async {
    final name = _filename('pdf');
    final pdf = pw.Document();
    final image = pw.MemoryImage(pngBytes);

    pdf.addPage(
      pw.Page(
        pageFormat: PdfPageFormat.a4,
        margin: const pw.EdgeInsets.all(40),
        build: (context) => pw.Center(
          child: pw.Column(
            mainAxisAlignment: pw.MainAxisAlignment.center,
            children: [
              pw.Text(
                title,
                style: pw.TextStyle(
                  fontSize: 28,
                  fontWeight: pw.FontWeight.bold,
                  color: PdfColors.indigo700,
                ),
              ),
              pw.SizedBox(height: 8),
              pw.Container(
                padding: const pw.EdgeInsets.symmetric(horizontal: 14, vertical: 6),
                decoration: pw.BoxDecoration(
                  color: PdfColors.indigo50,
                  borderRadius: pw.BorderRadius.circular(20),
                ),
                child: pw.Text(
                  typeLabel,
                  style: const pw.TextStyle(fontSize: 12, color: PdfColors.indigo800),
                ),
              ),
              pw.SizedBox(height: 28),
              pw.Container(
                padding: const pw.EdgeInsets.all(20),
                decoration: pw.BoxDecoration(
                  border: pw.Border.all(color: PdfColors.grey300, width: 1.5),
                  borderRadius: pw.BorderRadius.circular(20),
                ),
                child: pw.Image(image, width: 280, height: 280),
              ),
              pw.SizedBox(height: 24),
              pw.Container(
                width: 420,
                padding: const pw.EdgeInsets.all(14),
                decoration: pw.BoxDecoration(
                  color: PdfColors.grey100,
                  borderRadius: pw.BorderRadius.circular(12),
                ),
                child: pw.Text(
                  payload,
                  textAlign: pw.TextAlign.center,
                  style: const pw.TextStyle(fontSize: 11, color: PdfColors.grey800),
                ),
              ),
              pw.SizedBox(height: 28),
              pw.Text(
                'Generated with KimQR',
                style: const pw.TextStyle(fontSize: 10, color: PdfColors.grey500),
              ),
            ],
          ),
        ),
      ),
    );

    final bytes = await pdf.save();
    await Printing.sharePdf(bytes: bytes, filename: name);
    return name;
  }

  static Future<void> shareText(
    String text, {
    Rect? sharePositionOrigin,
  }) async {
    await Share.share(text, sharePositionOrigin: sharePositionOrigin);
  }
}
