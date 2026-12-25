package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class ReadabilityIssue {
    LOW_CONTRAST,
    DARK_ON_DARK_OR_LIGHT_ON_LIGHT,
    LOGO_TOO_LARGE,
    SMALL_QUIET_ZONE,
    DECODE_SELF_CHECK_FAILED
}

data class ReadabilityReport(
    val isScannable: Boolean,
    val contrastRatio: Double,
    val selfTestPassed: Boolean,
    val issues: List<ReadabilityIssue>
)

object QRReadabilityChecker {

    fun relativeLuminance(colorInt: Int): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(Color.red(colorInt))
        val g = channel(Color.green(colorInt))
        val b = channel(Color.blue(colorInt))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(fgHex: String, bgHex: String): Double {
        val fg = try { Color.parseColor(fgHex) } catch (_: Exception) { Color.BLACK }
        val bg = try { Color.parseColor(bgHex) } catch (_: Exception) { Color.WHITE }
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun auditQrDesign(
        content: String,
        previewBitmap: Bitmap?,
        primaryHex: String,
        secondaryHex: String,
        isGradient: Boolean,
        bgHex: String,
        hasLogo: Boolean,
        logoScale: Float,
        quietZone: Int
    ): ReadabilityReport {
        val issues = mutableListOf<ReadabilityIssue>()
        val ratioPrimary = contrastRatio(primaryHex, bgHex)
        val ratioSecondary = if (isGradient) contrastRatio(secondaryHex, bgHex) else ratioPrimary
        val worstRatio = min(ratioPrimary, ratioSecondary)

        if (worstRatio < 3.0) {
            issues.add(ReadabilityIssue.LOW_CONTRAST)
        }
        if (worstRatio < 1.8) {
            issues.add(ReadabilityIssue.DARK_ON_DARK_OR_LIGHT_ON_LIGHT)
        }
        if (hasLogo && logoScale > 0.25f) {
            issues.add(ReadabilityIssue.LOGO_TOO_LARGE)
        }
        if (quietZone < 2) {
            issues.add(ReadabilityIssue.SMALL_QUIET_ZONE)
        }

        val selfTestPassed = if (previewBitmap != null && content.isNotBlank()) {
            val decoded = QRReader.decodeBitmap(previewBitmap)
            decoded != null && decoded.content == content
        } else {
            false
        }

        if (previewBitmap != null && content.isNotBlank() && !selfTestPassed) {
            issues.add(ReadabilityIssue.DECODE_SELF_CHECK_FAILED)
        }

        return ReadabilityReport(
            isScannable = selfTestPassed && worstRatio >= 3.0,
            contrastRatio = worstRatio,
            selfTestPassed = selfTestPassed,
            issues = issues.distinct()
        )
    }
}
