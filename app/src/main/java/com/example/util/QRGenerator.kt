package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QRGenerator {

    enum class QrStyle { SQUARE, DOTS, ROUNDED, DIAMOND }
    enum class EyeStyle { SQUARE, CIRCLE, ROUNDED, LEAF }
    enum class LogoType {
        NONE, WIFI, FACEBOOK, INSTAGRAM, TELEGRAM, WHATSAPP, GOOGLE, YOUTUBE, CUSTOM
    }

    data class BuiltInTemplate(
        val id: String,
        val nameKey: String,
        val primaryColorHex: String,
        val secondaryColorHex: String,
        val backgroundColorHex: String,
        val isGradient: Boolean,
        val qrStyle: QrStyle,
        val eyeStyle: EyeStyle,
        val logoType: LogoType,
        val defaultFrameText: String = ""
    )

    val BUILT_IN_TEMPLATES = listOf(
        BuiltInTemplate(
            id = "minimal",
            nameKey = "minimal",
            primaryColorHex = "#0F172A",
            secondaryColorHex = "#0F172A",
            backgroundColorHex = "#FFFFFF",
            isGradient = false,
            qrStyle = QrStyle.SQUARE,
            eyeStyle = EyeStyle.SQUARE,
            logoType = LogoType.NONE,
            defaultFrameText = ""
        ),
        BuiltInTemplate(
            id = "dark",
            nameKey = "dark",
            primaryColorHex = "#E2E8F0",
            secondaryColorHex = "#38BDF8",
            backgroundColorHex = "#0F172A",
            isGradient = true,
            qrStyle = QrStyle.ROUNDED,
            eyeStyle = EyeStyle.ROUNDED,
            logoType = LogoType.NONE,
            defaultFrameText = "SCAN ME"
        ),
        BuiltInTemplate(
            id = "colorful",
            nameKey = "colorful",
            primaryColorHex = "#2563EB",
            secondaryColorHex = "#0D9488",
            backgroundColorHex = "#FFFFFF",
            isGradient = true,
            qrStyle = QrStyle.DOTS,
            eyeStyle = EyeStyle.CIRCLE,
            logoType = LogoType.NONE,
            defaultFrameText = "Scan me"
        ),
        BuiltInTemplate(
            id = "business",
            nameKey = "business",
            primaryColorHex = "#1E293B",
            secondaryColorHex = "#334155",
            backgroundColorHex = "#F8FAFC",
            isGradient = false,
            qrStyle = QrStyle.ROUNDED,
            eyeStyle = EyeStyle.LEAF,
            logoType = LogoType.NONE,
            defaultFrameText = "Business Card"
        ),
        BuiltInTemplate(
            id = "restaurant",
            nameKey = "restaurant",
            primaryColorHex = "#9A3412",
            secondaryColorHex = "#D97706",
            backgroundColorHex = "#FFFBEB",
            isGradient = true,
            qrStyle = QrStyle.ROUNDED,
            eyeStyle = EyeStyle.ROUNDED,
            logoType = LogoType.NONE,
            defaultFrameText = "Digital Menu"
        ),
        BuiltInTemplate(
            id = "wifi",
            nameKey = "wifi",
            primaryColorHex = "#0369A1",
            secondaryColorHex = "#0D9488",
            backgroundColorHex = "#F0F9FF",
            isGradient = true,
            qrStyle = QrStyle.DOTS,
            eyeStyle = EyeStyle.ROUNDED,
            logoType = LogoType.WIFI,
            defaultFrameText = "Free Wi-Fi"
        ),
        BuiltInTemplate(
            id = "event",
            nameKey = "event",
            primaryColorHex = "#6D28D9",
            secondaryColorHex = "#DB2777",
            backgroundColorHex = "#FAF5FF",
            isGradient = true,
            qrStyle = QrStyle.DIAMOND,
            eyeStyle = EyeStyle.LEAF,
            logoType = LogoType.NONE,
            defaultFrameText = "Event Pass"
        )
    )

    fun safeParseColor(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }

    fun generate(
        content: String,
        size: Int = 512,
        primaryColorHex: String = "#0F172A",
        secondaryColorHex: String = "#1E293B",
        backgroundColorHex: String = "#FFFFFF",
        isGradient: Boolean = false,
        qrStyle: QrStyle = QrStyle.SQUARE,
        eyeStyle: EyeStyle = EyeStyle.SQUARE,
        logoType: LogoType = LogoType.NONE,
        customLogoBitmap: Bitmap? = null,
        logoScale: Float = 0.22f,
        quietZoneModules: Int = 4,
        frameText: String = ""
    ): Bitmap {
        val trimmedFrame = frameText.trim()
        val hasFrame = trimmedFrame.isNotEmpty()
        val extraFooter = if (hasFrame) (size * 0.16f).toInt() else 0
        val totalHeight = size + extraFooter

        val bitmap = Bitmap.createBitmap(size, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgColor = safeParseColor(backgroundColorHex, Color.WHITE)
        val fgStartColor = safeParseColor(primaryColorHex, Color.BLACK)
        val fgEndColor = safeParseColor(secondaryColorHex, fgStartColor)
        canvas.drawColor(bgColor)

        try {
            val hasCenterLogo = logoType != LogoType.NONE || customLogoBitmap != null
            val ecLevel = if (hasCenterLogo || qrStyle == QrStyle.DOTS || qrStyle == QrStyle.DIAMOND) {
                ErrorCorrectionLevel.H
            } else {
                ErrorCorrectionLevel.M
            }

            val hints = HashMap<EncodeHintType, Any>()
            hints[EncodeHintType.ERROR_CORRECTION] = ecLevel
            hints[EncodeHintType.MARGIN] = 0
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"

            val rawMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val matrixSize = rawMatrix.width

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val paddingModules = quietZoneModules.coerceIn(1, 8)
            val virtualGridSize = matrixSize + 2 * paddingModules
            val blockSize = size.toFloat() / virtualGridSize
            val offset = paddingModules * blockSize

            if (isGradient) {
                paint.shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    fgStartColor, fgEndColor, Shader.TileMode.CLAMP
                )
            } else {
                paint.color = fgStartColor
            }

            val clampedScale = logoScale.coerceIn(0.14f, 0.30f)
            val logoHalfWidthPx = if (hasCenterLogo) (size * clampedScale) / 2f else -1f
            val centerPx = size / 2f

            fun isEye(col: Int, row: Int): Boolean {
                val limit = 7
                if (row < limit && col < limit) return true
                if (row < limit && col >= matrixSize - limit) return true
                if (row >= matrixSize - limit && col < limit) return true
                return false
            }

            fun isInCenterLogoZone(col: Int, row: Int): Boolean {
                if (!hasCenterLogo) return false
                val cx = offset + (col + 0.5f) * blockSize
                val cy = offset + (row + 0.5f) * blockSize
                val exclusionRadius = logoHalfWidthPx + blockSize * 0.45f
                return kotlin.math.abs(cx - centerPx) <= exclusionRadius &&
                    kotlin.math.abs(cy - centerPx) <= exclusionRadius
            }

            for (row in 0 until matrixSize) {
                for (col in 0 until matrixSize) {
                    if (rawMatrix.get(col, row)) {
                        if (isEye(col, row) || isInCenterLogoZone(col, row)) continue

                        val left = offset + col * blockSize
                        val top = offset + row * blockSize
                        val right = left + blockSize
                        val bottom = top + blockSize

                        when (qrStyle) {
                            QrStyle.SQUARE -> {
                                canvas.drawRect(left, top, right + 0.4f, bottom + 0.4f, paint)
                            }
                            QrStyle.DOTS -> {
                                val radius = blockSize / 2.1f
                                canvas.drawCircle(left + blockSize / 2f, top + blockSize / 2f, radius, paint)
                            }
                            QrStyle.ROUNDED -> {
                                val rect = RectF(
                                    left + blockSize * 0.03f,
                                    top + blockSize * 0.03f,
                                    right - blockSize * 0.03f,
                                    bottom - blockSize * 0.03f
                                )
                                canvas.drawRoundRect(rect, blockSize * 0.28f, blockSize * 0.28f, paint)
                            }
                            QrStyle.DIAMOND -> {
                                val cx = left + blockSize / 2f
                                val cy = top + blockSize / 2f
                                val r = blockSize * 0.52f
                                val diamond = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r, cy)
                                    lineTo(cx, cy + r)
                                    lineTo(cx - r, cy)
                                    close()
                                }
                                canvas.drawPath(diamond, paint)
                            }
                        }
                    }
                }
            }

            fun drawCustomEye(colStart: Int, rowStart: Int) {
                val left = offset + colStart * blockSize
                val top = offset + rowStart * blockSize
                val right = left + 7 * blockSize
                val bottom = top + 7 * blockSize
                val strokeWidth = blockSize

                val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    this.strokeWidth = strokeWidth
                    if (isGradient) shader = paint.shader else color = paint.color
                }
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    if (isGradient) shader = paint.shader else color = paint.color
                }

                when (eyeStyle) {
                    EyeStyle.SQUARE -> {
                        val halfStroke = strokeWidth / 2f
                        canvas.drawRect(
                            left + halfStroke, top + halfStroke,
                            right - halfStroke, bottom - halfStroke, eyePaint
                        )
                        canvas.drawRect(
                            left + 2 * blockSize, top + 2 * blockSize,
                            right - 2 * blockSize, bottom - 2 * blockSize, innerPaint
                        )
                    }
                    EyeStyle.CIRCLE -> {
                        val cx = left + 3.5f * blockSize
                        val cy = top + 3.5f * blockSize
                        canvas.drawCircle(cx, cy, 3f * blockSize, eyePaint)
                        canvas.drawCircle(cx, cy, 1.5f * blockSize, innerPaint)
                    }
                    EyeStyle.ROUNDED -> {
                        val halfStroke = strokeWidth / 2f
                        val rectOuter = RectF(
                            left + halfStroke, top + halfStroke,
                            right - halfStroke, bottom - halfStroke
                        )
                        canvas.drawRoundRect(rectOuter, 2f * blockSize, 2f * blockSize, eyePaint)
                        val rectInner = RectF(
                            left + 2.15f * blockSize, top + 2.15f * blockSize,
                            right - 2.15f * blockSize, bottom - 2.15f * blockSize
                        )
                        canvas.drawRoundRect(rectInner, 1f * blockSize, 1f * blockSize, innerPaint)
                    }
                    EyeStyle.LEAF -> {
                        val halfStroke = strokeWidth / 2f
                        val outerPath = Path().apply {
                            val r = 2.4f * blockSize
                            addRoundRect(
                                RectF(left + halfStroke, top + halfStroke, right - halfStroke, bottom - halfStroke),
                                floatArrayOf(r, r, 0.4f * blockSize, 0.4f * blockSize, r, r, 0.4f * blockSize, 0.4f * blockSize),
                                Path.Direction.CW
                            )
                        }
                        canvas.drawPath(outerPath, eyePaint)
                        val innerPath = Path().apply {
                            val r = 1.2f * blockSize
                            addRoundRect(
                                RectF(left + 2.1f * blockSize, top + 2.1f * blockSize, right - 2.1f * blockSize, bottom - 2.1f * blockSize),
                                floatArrayOf(r, r, 0.25f * blockSize, 0.25f * blockSize, r, r, 0.25f * blockSize, 0.25f * blockSize),
                                Path.Direction.CW
                            )
                        }
                        canvas.drawPath(innerPath, innerPaint)
                    }
                }
            }

            drawCustomEye(0, 0)
            drawCustomEye(matrixSize - 7, 0)
            drawCustomEye(0, matrixSize - 7)

            // Draw Center Logo (custom photo or built-in vector mark)
            if (hasCenterLogo) {
                val badgeRadius = logoHalfWidthPx + blockSize * 0.2f
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(centerPx, centerPx, badgeRadius, badgePaint)

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (size * 0.005f).coerceAtLeast(1.5f)
                    color = fgStartColor
                    alpha = 65
                }
                canvas.drawCircle(centerPx, centerPx, badgeRadius, borderPaint)

                if (customLogoBitmap != null) {
                    val targetSide = (logoHalfWidthPx * 1.55f).toInt().coerceAtLeast(16)
                    val scaledLogo = Bitmap.createScaledBitmap(customLogoBitmap, targetSide, targetSide, true)
                    val leftLogo = centerPx - targetSide / 2f
                    val topLogo = centerPx - targetSide / 2f
                    val saveCount = canvas.save()
                    val clipPath = Path().apply {
                        addCircle(centerPx, centerPx, targetSide / 2f, Path.Direction.CW)
                    }
                    canvas.clipPath(clipPath)
                    canvas.drawBitmap(scaledLogo, leftLogo, topLogo, null)
                    canvas.restoreToCount(saveCount)
                } else {
                    drawBuiltInLogo(canvas, centerPx, centerPx, logoHalfWidthPx * 1.8f, logoType, fgStartColor, bgColor, paint.shader)
                }
            }

            // Optional Framed Caption Banner below code
            if (hasFrame) {
                val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgStartColor
                    style = Paint.Style.FILL
                }
                val marginX = size * 0.08f
                val bannerTop = size.toFloat() - size * 0.01f
                val bannerBottom = totalHeight.toFloat() - size * 0.03f
                val rect = RectF(marginX, bannerTop, size - marginX, bannerBottom)
                canvas.drawRoundRect(rect, size * 0.04f, size * 0.04f, bannerPaint)

                val textColor = if (QRReadabilityChecker.relativeLuminance(fgStartColor) > 0.45) {
                    Color.BLACK
                } else {
                    Color.WHITE
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColor
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = (extraFooter * 0.44f).coerceAtLeast(14f)
                }
                val maxLabelWidth = rect.width() - size * 0.06f
                var displayLabel = trimmedFrame
                while (displayLabel.length > 3 && textPaint.measureText(displayLabel) > maxLabelWidth) {
                    displayLabel = displayLabel.dropLast(2) + "…"
                }
                val baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(displayLabel, rect.centerX(), baseline, textPaint)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return bitmap
    }

    private fun drawBuiltInLogo(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        logoSize: Float,
        logoType: LogoType,
        fgColor: Int,
        bgColor: Int,
        fgShader: Shader?
    ) {
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            style = Paint.Style.FILL
        }
        val half = logoSize * 0.36f
        when (logoType) {
            LogoType.WIFI -> {
                logoPaint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy + half * 0.58f, logoSize * 0.08f, logoPaint)
                logoPaint.style = Paint.Style.STROKE
                logoPaint.strokeWidth = logoSize * 0.08f
                logoPaint.strokeCap = Paint.Cap.ROUND
                canvas.drawArc(
                    RectF(cx - half * 0.6f, cy - half * 0.2f, cx + half * 0.6f, cy + half),
                    220f, 100f, false, logoPaint
                )
                canvas.drawArc(
                    RectF(cx - half, cy - half * 0.6f, cx + half, cy + half * 1.4f),
                    220f, 100f, false, logoPaint
                )
            }
            LogoType.FACEBOOK -> {
                logoPaint.apply {
                    textSize = logoSize * 0.78f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create("serif", Typeface.BOLD)
                }
                canvas.drawText("f", cx, cy + half * 0.75f, logoPaint)
            }
            LogoType.INSTAGRAM -> {
                logoPaint.style = Paint.Style.STROKE
                logoPaint.strokeWidth = logoSize * 0.085f
                canvas.drawRoundRect(
                    RectF(cx - half, cy - half, cx + half, cy + half),
                    half * 0.4f, half * 0.4f, logoPaint
                )
                canvas.drawCircle(cx, cy, half * 0.4f, logoPaint)
                logoPaint.style = Paint.Style.FILL
                canvas.drawCircle(cx + half * 0.46f, cy - half * 0.46f, logoSize * 0.04f, logoPaint)
            }
            LogoType.TELEGRAM -> {
                val path = Path().apply {
                    moveTo(cx - half * 0.72f, cy)
                    lineTo(cx + half * 0.8f, cy - half * 0.62f)
                    lineTo(cx + half * 0.22f, cy + half * 0.78f)
                    lineTo(cx - half * 0.1f, cy + half * 0.28f)
                    close()
                }
                canvas.drawPath(path, logoPaint)
            }
            LogoType.WHATSAPP -> {
                val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    if (fgShader != null) shader = fgShader else color = fgColor
                    style = Paint.Style.FILL
                }
                val r = half * 0.92f
                val bubblePath = Path().apply {
                    addCircle(cx, cy, r, Path.Direction.CW)
                    moveTo(cx - r * 0.45f, cy + r * 0.75f)
                    lineTo(cx - r * 0.95f, cy + r * 0.95f)
                    lineTo(cx - r * 0.75f, cy + r * 0.45f)
                    close()
                }
                canvas.drawPath(bubblePath, bubblePaint)

                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(-45f)
                val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.FILL
                }
                val s = half * 0.10f
                val phonePath = Path().apply {
                    moveTo(-2.5f * s, -4.0f * s)
                    cubicTo(-1.5f * s, -4.8f * s, 1.8f * s, -3.8f * s, 1.2f * s, -1.8f * s)
                    lineTo(0.3f * s, -1.2f * s)
                    quadTo(-1.2f * s, 0f, 0.3f * s, 1.2f * s)
                    lineTo(1.2f * s, 1.8f * s)
                    cubicTo(1.8f * s, 3.8f * s, -1.5f * s, 4.8f * s, -2.5f * s, 4.0f * s)
                    quadTo(-4.5f * s, 0f, -2.5f * s, -4.0f * s)
                    close()
                }
                canvas.drawPath(phonePath, phonePaint)
                canvas.restore()
            }
            LogoType.YOUTUBE -> {
                val rect = RectF(cx - half, cy - half * 0.68f, cx + half, cy + half * 0.68f)
                canvas.drawRoundRect(rect, half * 0.32f, half * 0.32f, logoPaint)
                val playPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.FILL
                }
                val play = Path().apply {
                    moveTo(cx - half * 0.25f, cy - half * 0.32f)
                    lineTo(cx + half * 0.38f, cy)
                    lineTo(cx - half * 0.25f, cy + half * 0.32f)
                    close()
                }
                canvas.drawPath(play, playPaint)
            }
            LogoType.GOOGLE -> {
                logoPaint.apply {
                    textSize = logoSize * 0.72f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                }
                canvas.drawText("G", cx, cy + half * 0.7f, logoPaint)
            }
            else -> {}
        }
    }
}
