package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

enum class BarcodeValidationError {
    EMPTY,
    NON_ASCII,
    INVALID_CODE_39,
    INVALID_EAN_13_LENGTH,
    INVALID_EAN_8_LENGTH,
    INVALID_UPC_A_LENGTH,
    INVALID_UPC_E_LENGTH,
    DIGITS_ONLY_REQUIRED,
    ITF_EVEN_DIGITS,
    INVALID_CODABAR,
    INVALID_ISBN
}

object BarcodeGenerator {

    enum class BarcodeType(val displayName: String, val is2D: Boolean = false) {
        CODE_128("Code 128"),
        CODE_39("Code 39"),
        CODE_93("Code 93"),
        EAN_13("EAN-13"),
        EAN_8("EAN-8"),
        UPC_A("UPC-A"),
        UPC_E("UPC-E"),
        ITF("ITF"),
        CODABAR("Codabar"),
        ISBN("ISBN"),
        PDF_417("PDF417", is2D = true),
        DATA_MATRIX("Data Matrix", is2D = true),
        AZTEC("Aztec", is2D = true)
    }

    fun validateInputCode(content: String, type: BarcodeType): BarcodeValidationError? {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return BarcodeValidationError.EMPTY

        return when (type) {
            BarcodeType.CODE_128, BarcodeType.CODE_93 -> {
                if (trimmed.any { it.code !in 0..127 }) BarcodeValidationError.NON_ASCII else null
            }
            BarcodeType.CODE_39 -> {
                val allowed = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ -.$/+%"
                if (trimmed.uppercase().any { it !in allowed }) BarcodeValidationError.INVALID_CODE_39 else null
            }
            BarcodeType.EAN_13 -> {
                when {
                    trimmed.any { !it.isDigit() } -> BarcodeValidationError.DIGITS_ONLY_REQUIRED
                    trimmed.length != 12 && trimmed.length != 13 -> BarcodeValidationError.INVALID_EAN_13_LENGTH
                    else -> null
                }
            }
            BarcodeType.EAN_8 -> {
                when {
                    trimmed.any { !it.isDigit() } -> BarcodeValidationError.DIGITS_ONLY_REQUIRED
                    trimmed.length != 7 && trimmed.length != 8 -> BarcodeValidationError.INVALID_EAN_8_LENGTH
                    else -> null
                }
            }
            BarcodeType.UPC_A -> {
                when {
                    trimmed.any { !it.isDigit() } -> BarcodeValidationError.DIGITS_ONLY_REQUIRED
                    trimmed.length != 11 && trimmed.length != 12 -> BarcodeValidationError.INVALID_UPC_A_LENGTH
                    else -> null
                }
            }
            BarcodeType.UPC_E -> {
                when {
                    trimmed.any { !it.isDigit() } -> BarcodeValidationError.DIGITS_ONLY_REQUIRED
                    trimmed.length != 7 && trimmed.length != 8 -> BarcodeValidationError.INVALID_UPC_E_LENGTH
                    else -> null
                }
            }
            BarcodeType.ITF -> {
                when {
                    trimmed.any { !it.isDigit() } -> BarcodeValidationError.DIGITS_ONLY_REQUIRED
                    trimmed.length % 2 != 0 -> BarcodeValidationError.ITF_EVEN_DIGITS
                    else -> null
                }
            }
            BarcodeType.CODABAR -> {
                val allowed = "0123456789-$:/.+ABCDabcd"
                if (trimmed.any { it !in allowed }) BarcodeValidationError.INVALID_CODABAR else null
            }
            BarcodeType.ISBN -> {
                val cleaned = trimmed.replace("-", "").replace(" ", "")
                when {
                    cleaned.any { !it.isDigit() } -> BarcodeValidationError.INVALID_ISBN
                    cleaned.length != 10 && cleaned.length != 13 -> BarcodeValidationError.INVALID_ISBN
                    else -> null
                }
            }
            BarcodeType.PDF_417, BarcodeType.DATA_MATRIX, BarcodeType.AZTEC -> null
        }
    }

    fun generate(
        content: String,
        type: BarcodeType,
        width: Int = 800,
        height: Int = 400,
        primaryHex: String = "#000000",
        backgroundHex: String = "#FFFFFF",
        showText: Boolean = true
    ): Bitmap? {
        val trimmed = content.trim()
        if (validateInputCode(trimmed, type) != null) return null

        val format = when (type) {
            BarcodeType.CODE_128 -> BarcodeFormat.CODE_128
            BarcodeType.CODE_39 -> BarcodeFormat.CODE_39
            BarcodeType.CODE_93 -> BarcodeFormat.CODE_93
            BarcodeType.EAN_13 -> BarcodeFormat.EAN_13
            BarcodeType.EAN_8 -> BarcodeFormat.EAN_8
            BarcodeType.UPC_A -> BarcodeFormat.UPC_A
            BarcodeType.UPC_E -> BarcodeFormat.UPC_E
            BarcodeType.ITF -> BarcodeFormat.ITF
            BarcodeType.CODABAR -> BarcodeFormat.CODABAR
            BarcodeType.ISBN -> BarcodeFormat.EAN_13
            BarcodeType.PDF_417 -> BarcodeFormat.PDF_417
            BarcodeType.DATA_MATRIX -> BarcodeFormat.DATA_MATRIX
            BarcodeType.AZTEC -> BarcodeFormat.AZTEC
        }

        var encodeStr = trimmed
        if (type == BarcodeType.ISBN) {
            val cleaned = trimmed.replace("-", "").replace(" ", "")
            encodeStr = if (cleaned.length == 10) {
                val base = "978" + cleaned.substring(0, 9)
                base + calculateEan13CheckDigit(base)
            } else {
                cleaned
            }
        } else if (type == BarcodeType.CODE_39) {
            encodeStr = trimmed.uppercase()
        }

        val actualHeight = if (type.is2D && !showText) width else height
        val contentHeight = if (showText) (actualHeight * 0.76f).toInt() else actualHeight
        val textHeight = actualHeight - contentHeight

        val bitmap = Bitmap.createBitmap(width, actualHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val barColor = try { Color.parseColor(primaryHex) } catch (_: Exception) { Color.BLACK }
        val bgColor = try { Color.parseColor(backgroundHex) } catch (_: Exception) { Color.WHITE }
        canvas.drawColor(bgColor)

        return try {
            val hints = HashMap<EncodeHintType, Any>()
            hints[EncodeHintType.MARGIN] = 4
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"

            val bitMatrix = MultiFormatWriter().encode(encodeStr, format, width, contentHeight, hints)
            val paint = Paint().apply {
                color = barColor
                isAntiAlias = false
            }

            // Fast pixel array rendering instead of 320k drawPoint calls
            val mw = bitMatrix.width
            val mh = bitMatrix.height
            val pixels = IntArray(mw * mh)
            for (y in 0 until mh) {
                val offset = y * mw
                for (x in 0 until mw) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) barColor else bgColor
                }
            }
            val matrixBitmap = Bitmap.createBitmap(pixels, mw, mh, Bitmap.Config.ARGB_8888)
            val leftOffset = ((width - mw) / 2f).coerceAtLeast(0f)
            val topOffset = ((contentHeight - mh) / 2f).coerceAtLeast(0f)
            canvas.drawBitmap(matrixBitmap, leftOffset, topOffset, paint)
            matrixBitmap.recycle()

            if (showText) {
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = barColor
                    textSize = (textHeight * 0.48f).coerceAtLeast(14f)
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                val displayText = if (type == BarcodeType.ISBN && trimmed.contains("-")) trimmed else encodeStr
                val yBaseline = contentHeight + (textHeight * 0.65f)
                canvas.drawText(displayText, width / 2f, yBaseline, textPaint)
            }

            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            bitmap.recycle()
            null
        }
    }

    private fun calculateEan13CheckDigit(input: String): Int {
        var sum = 0
        for (i in 0..11) {
            val digit = Character.getNumericValue(input[i])
            sum += if (i % 2 == 0) digit else digit * 3
        }
        val remainder = sum % 10
        return if (remainder == 0) 0 else 10 - remainder
    }
}
