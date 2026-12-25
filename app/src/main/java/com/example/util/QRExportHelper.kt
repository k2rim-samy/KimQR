package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import com.example.BuildConfig
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object QRExportHelper {

    fun generateSvg(
        content: String,
        sizePx: Int = 512,
        primaryColorHex: String = "#0F172A",
        secondaryColorHex: String = "#0D9488",
        backgroundColorHex: String = "#FFFFFF",
        isGradient: Boolean = false,
        qrStyle: QRGenerator.QrStyle = QRGenerator.QrStyle.SQUARE,
        quietZoneModules: Int = 4,
        frameText: String = ""
    ): String {
        val hints = HashMap<EncodeHintType, Any>().apply {
            put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
            put(EncodeHintType.MARGIN, 0)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        val n = matrix.width
        val pad = quietZoneModules.coerceIn(1, 8)
        val totalModules = n + 2 * pad
        val moduleSize = sizePx.toFloat() / totalModules
        val offset = pad * moduleSize
        val trimmedFrame = frameText.trim()
        val extraFooter = if (trimmedFrame.isNotEmpty()) (sizePx * 0.16f) else 0f
        val totalHeight = sizePx + extraFooter

        val fillAttr = if (isGradient) "url(#kimqrGrad)" else escapeXml(primaryColorHex)

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine(
                """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $sizePx $totalHeight" width="$sizePx" height="$totalHeight">"""
            )
            if (isGradient) {
                appendLine("""  <defs>""")
                appendLine("""    <linearGradient id="kimqrGrad" x1="0%" y1="0%" x2="100%" y2="100%">""")
                appendLine("""      <stop offset="0%" stop-color="${escapeXml(primaryColorHex)}"/>""")
                appendLine("""      <stop offset="100%" stop-color="${escapeXml(secondaryColorHex)}"/>""")
                appendLine("""    </linearGradient>""")
                appendLine("""  </defs>""")
            }
            appendLine("""  <rect width="$sizePx" height="$totalHeight" fill="${escapeXml(backgroundColorHex)}"/>""")

            for (row in 0 until n) {
                for (col in 0 until n) {
                    if (matrix.get(col, row)) {
                        val x = offset + col * moduleSize
                        val y = offset + row * moduleSize
                        when (qrStyle) {
                            QRGenerator.QrStyle.DOTS -> {
                                val cx = x + moduleSize / 2f
                                val cy = y + moduleSize / 2f
                                val r = moduleSize / 2.1f
                                appendLine("""  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(r)}" fill="$fillAttr"/>""")
                            }
                            QRGenerator.QrStyle.ROUNDED -> {
                                val rx = moduleSize * 0.25f
                                appendLine(
                                    """  <rect x="${fmt(x)}" y="${fmt(y)}" width="${fmt(moduleSize)}" height="${fmt(moduleSize)}" rx="${fmt(rx)}" fill="$fillAttr"/>"""
                                )
                            }
                            QRGenerator.QrStyle.DIAMOND -> {
                                val cx = x + moduleSize / 2f
                                val cy = y + moduleSize / 2f
                                val r = moduleSize * 0.5f
                                appendLine(
                                    """  <polygon points="${fmt(cx)},${fmt(cy - r)} ${fmt(cx + r)},${fmt(cy)} ${fmt(cx)},${fmt(cy + r)} ${fmt(cx - r)},${fmt(cy)}" fill="$fillAttr"/>"""
                                )
                            }
                            QRGenerator.QrStyle.SQUARE -> {
                                appendLine(
                                    """  <rect x="${fmt(x)}" y="${fmt(y)}" width="${fmt(moduleSize + 0.3f)}" height="${fmt(moduleSize + 0.3f)}" fill="$fillAttr"/>"""
                                )
                            }
                        }
                    }
                }
            }

            if (trimmedFrame.isNotEmpty()) {
                val mx = sizePx * 0.08f
                val bw = sizePx - 2 * mx
                val by = sizePx.toFloat()
                val bh = extraFooter * 0.78f
                appendLine(
                    """  <rect x="${fmt(mx)}" y="${fmt(by)}" width="${fmt(bw)}" height="${fmt(bh)}" rx="${fmt(sizePx * 0.04f)}" fill="${escapeXml(primaryColorHex)}"/>"""
                )
                val fontSize = (extraFooter * 0.42f).coerceAtLeast(14f)
                appendLine(
                    """  <text x="${sizePx / 2f}" y="${fmt(by + bh * 0.65f)}" text-anchor="middle" font-family="sans-serif" font-weight="bold" font-size="${fmt(fontSize)}" fill="#FFFFFF">${escapeXml(trimmedFrame)}</text>"""
                )
            }
            appendLine("""</svg>""")
        }
    }

    private fun fmt(v: Float): String = String.format(java.util.Locale.US, "%.2f", v)

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun savePngToGallery(context: Context, bitmap: Bitmap, filePrefix: String = "KimQR"): Boolean {
        return try {
            val filename = "${filePrefix}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KimQR")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return false
                true
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "KimQR"
                ).apply { if (!exists()) mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun writeSvgToUri(context: Context, uri: Uri, svgContent: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(svgContent.toByteArray(Charsets.UTF_8))
            } != null
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun saveFormattedPdfToDownloads(
        context: Context,
        bitmap: Bitmap,
        title: String,
        subtitle: String
    ): Boolean {
        var document: PdfDocument? = null
        return try {
            document = PdfDocument()
            // Standard A4-proportioned page at 72 dpi (595 x 842)
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 24f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(title.ifBlank { "KimQR" }, pageWidth / 2f, 90f, titlePaint)

            val maxCodeSize = 360f
            val aspect = bitmap.height.toFloat() / bitmap.width.toFloat().coerceAtLeast(1f)
            val drawW = maxCodeSize
            val drawH = (drawW * aspect).coerceAtMost(420f)
            val scaled = Bitmap.createScaledBitmap(bitmap, drawW.toInt(), drawH.toInt(), true)
            val left = (pageWidth - drawW) / 2f
            val top = 140f
            canvas.drawBitmap(scaled, left, top, null)
            scaled.recycle()

            if (subtitle.isNotBlank()) {
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#475569")
                    textSize = 13f
                    textAlign = Paint.Align.CENTER
                }
                val snippet = if (subtitle.length > 90) subtitle.take(90) + "…" else subtitle
                canvas.drawText(snippet, pageWidth / 2f, top + drawH + 44f, subPaint)
            }

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 10f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Generated locally by KimQR", pageWidth / 2f, pageHeight - 40f, footerPaint)
            document.finishPage(page)

            val filename = "KimQR_${System.currentTimeMillis()}.pdf"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KimQR")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                val out: OutputStream = context.contentResolver.openOutputStream(uri) ?: return false
                out.use { document.writeTo(it) }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "KimQR"
                ).apply { if (!exists()) mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { document.writeTo(it) }
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            document?.close()
        }
    }

    fun getCacheImageUri(context: Context, bitmap: Bitmap, fileName: String = "kimqr_share.png"): Uri {
        val dir = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        val authority = "${BuildConfig.APPLICATION_ID}.fileprovider"
        return androidx.core.content.FileProvider.getUriForFile(context, authority, file)
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, chooserTitle: String, captionText: String? = null): Boolean {
        return try {
            val uri = getCacheImageUri(context, bitmap)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!captionText.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, captionText)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun copyBitmapToClipboard(context: Context, bitmap: Bitmap): Boolean {
        return try {
            val uri = getCacheImageUri(context, bitmap, "kimqr_clip.png")
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newUri(context.contentResolver, "KimQR Image", uri)
            cb.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun copyTextToClipboard(context: Context, label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun printBitmap(context: Context, bitmap: Bitmap, jobName: String, title: String): Boolean {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
            val adapter = object : android.print.PrintDocumentAdapter() {
                private var pdfDoc: android.print.pdf.PrintedPdfDocument? = null

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: android.os.Bundle?
                ) {
                    pdfDoc = android.print.pdf.PrintedPdfDocument(context, newAttributes)
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = android.print.PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>?,
                    destination: android.os.ParcelFileDescriptor,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val doc = pdfDoc ?: return
                    val page = doc.startPage(0)
                    val c = page.canvas
                    val w = page.info.pageWidth.toFloat()
                    val h = page.info.pageHeight.toFloat()
                    val maxBox = minOf(w, h) * 0.65f
                    val ratio = bitmap.height.toFloat() / bitmap.width.toFloat().coerceAtLeast(1f)
                    val drawW = maxBox
                    val drawH = (drawW * ratio).coerceAtMost(h * 0.7f)
                    val scaled = Bitmap.createScaledBitmap(bitmap, drawW.toInt(), drawH.toInt(), true)
                    c.drawBitmap(scaled, (w - drawW) / 2f, (h - drawH) / 2f, null)
                    scaled.recycle()

                    if (title.isNotBlank()) {
                        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.BLACK
                            textSize = 16f
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.DEFAULT_BOLD
                        }
                        c.drawText(title, w / 2f, ((h - drawH) / 2f - 24f).coerceAtLeast(36f), p)
                    }
                    doc.finishPage(page)
                    try {
                        FileOutputStream(destination.fileDescriptor).use { out -> doc.writeTo(out) }
                        callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage)
                    } finally {
                        doc.close()
                        pdfDoc = null
                    }
                }
            }
            printManager.print(jobName, adapter, null)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
