package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.QRCodeEntity
import com.example.data.database.QRTemplateEntity
import com.example.util.BackupManager
import com.example.util.BarcodeGenerator
import com.example.util.LinkRiskLevel
import com.example.util.LinkRiskReason
import com.example.util.LinkSafetyAnalyzer
import com.example.util.QRFormatUtils
import com.example.util.QRGenerator
import com.example.util.QRReadabilityChecker
import com.example.util.QRReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class KimQRCoreTests {

    @Test
    fun `link safety analyzer detects phishing heuristics accurately offline`() {
        val clean = LinkSafetyAnalyzer.analyze("https://developer.android.com/guide")
        assertEquals(LinkRiskLevel.SAFE, clean.riskLevel)
        assertTrue(clean.reasons.isEmpty())

        val shortener = LinkSafetyAnalyzer.analyze("https://bit.ly/3xyz")
        assertEquals(LinkRiskLevel.CAUTION, shortener.riskLevel)
        assertTrue(LinkRiskReason.SHORTENED_DOMAIN in shortener.reasons)

        val ipHttp = LinkSafetyAnalyzer.analyze("http://192.168.1.55/login")
        assertEquals(LinkRiskLevel.HIGH_RISK, ipHttp.riskLevel)
        assertTrue(LinkRiskReason.IP_ADDRESS_HOST in ipHttp.reasons)
        assertTrue(LinkRiskReason.UNENCRYPTED_HTTP in ipHttp.reasons)

        val userInfo = LinkSafetyAnalyzer.analyze("https://google.com@evil-site.example/verify")
        assertEquals(LinkRiskLevel.HIGH_RISK, userInfo.riskLevel)
        assertTrue(LinkRiskReason.USERINFO_OBFUSCATION in userInfo.reasons)

        val punycode = LinkSafetyAnalyzer.analyze("https://xn--pypal-4ve.com/signin")
        assertEquals(LinkRiskLevel.HIGH_RISK, punycode.riskLevel)
        assertTrue(LinkRiskReason.HOMOGRAPH_OR_IDN in punycode.reasons)
    }

    @Test
    fun `format utils round trip wifi vcard and calendar correctly`() {
        val wifiRaw = QRFormatUtils.formatWiFi("Office;Guest", "pass:1234", "WPA", isHidden = true)
        val wifiParsed = QRFormatUtils.parseWifiQr(wifiRaw)
        assertNotNull(wifiParsed)
        assertEquals("Office;Guest", wifiParsed?.ssid)
        assertEquals("pass:1234", wifiParsed?.password)
        assertEquals(true, wifiParsed?.isHidden)

        val vcardRaw = QRFormatUtils.formatvCard("Karim Samy", "+201000000000", "k@example.com", "KimQR", "Dev", "https://kimqr.app")
        val vcardParsed = QRFormatUtils.parseVCardQr(vcardRaw)
        assertNotNull(vcardParsed)
        assertEquals("Karim Samy", vcardParsed?.name)
        assertEquals("+201000000000", vcardParsed?.phone)

        val eventRaw = QRFormatUtils.formatCalendarEvent("Launch", "2026-05-01 14:30", "2026-05-01 16:00", "Cairo", "Notes")
        val eventParsed = QRFormatUtils.parseCalendarEventQr(eventRaw)
        assertNotNull(eventParsed)
        assertEquals("Launch", eventParsed?.summary)
        assertEquals("Cairo", eventParsed?.location)
        assertNotNull(eventParsed?.startMillis)

        assertTrue(QRFormatUtils.validateSocialInput("TELEGRAM", "@kimqr"))
        assertEquals("https://t.me/kimqr", QRFormatUtils.formatSocialLink("TELEGRAM", "@kimqr"))
    }

    @Test
    fun `qr generator produces decodable QR codes and readability audit distinguishes contrast`() {
        val payload = "https://kimqr.app/verify"
        val goodBmp = QRGenerator.generate(
            content = payload,
            size = 512,
            primaryColorHex = "#0F172A",
            secondaryColorHex = "#2563EB",
            backgroundColorHex = "#FFFFFF",
            isGradient = true,
            qrStyle = QRGenerator.QrStyle.ROUNDED,
            eyeStyle = QRGenerator.EyeStyle.CIRCLE,
            logoType = QRGenerator.LogoType.NONE,
            quietZoneModules = 4,
            frameText = "KimQR"
        )
        val decoded = QRReader.decodeBitmap(goodBmp)
        assertNotNull(decoded)
        assertEquals(payload, decoded?.content)

        val goodReport = QRReadabilityChecker.auditQrDesign(
            content = payload,
            previewBitmap = goodBmp,
            primaryHex = "#0F172A",
            secondaryHex = "#2563EB",
            isGradient = true,
            bgHex = "#FFFFFF",
            hasLogo = false,
            logoScale = 0.2f,
            quietZone = 4
        )
        assertTrue(goodReport.isScannable)

        val lowContrast = QRReadabilityChecker.auditQrDesign(
            content = payload,
            previewBitmap = goodBmp,
            primaryHex = "#E2E8F0",
            secondaryHex = "#E2E8F0",
            isGradient = false,
            bgHex = "#FFFFFF",
            hasLogo = false,
            logoScale = 0.2f,
            quietZone = 4
        )
        assertFalse(lowContrast.isScannable)
    }

    @Test
    fun `barcode generator and multi-code detector round trip successfully`() {
        assertNull(BarcodeGenerator.validateInputCode("123456789012", BarcodeGenerator.BarcodeType.EAN_13))
        assertNotNull(BarcodeGenerator.validateInputCode("123", BarcodeGenerator.BarcodeType.EAN_13))

        val code128 = BarcodeGenerator.generate("KIMQR-2026", BarcodeGenerator.BarcodeType.CODE_128, 700, 300)
        assertNotNull(code128)
        val decoded128 = QRReader.decodeBitmap(code128!!)
        assertEquals("KIMQR-2026", decoded128?.content)
        assertEquals("CODE_128", decoded128?.format)

        // Multi-code canvas holding 2 separate QR codes side by side
        val qr1 = QRGenerator.generate("https://one.kimqr.app", size = 340)
        val qr2 = QRGenerator.generate("https://two.kimqr.app", size = 340)
        val combined = Bitmap.createBitmap(760, 760, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(combined)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(qr1, 20f, 20f, null)
        canvas.drawBitmap(qr2, 400f, 400f, null)

        val multi = QRReader.decodeMultipleFromBitmap(combined)
        val contents = multi.map { it.content }.toSet()
        assertTrue("https://one.kimqr.app" in contents)
        assertTrue("https://two.kimqr.app" in contents)
    }

    @Test
    fun `backup manager exports and imports JSON and CSV losslessly`() {
        val code = QRCodeEntity(
            id = 1,
            content = "https://kimqr.app",
            type = "URL",
            title = "KimQR, Official",
            isScanned = false,
            isFavorite = true,
            note = "My note",
            tags = "brand,official"
        )
        val tpl = QRTemplateEntity(
            id = 1,
            name = "Cobalt Studio",
            primaryColorHex = "#2563EB",
            secondaryColorHex = "#0D9488",
            backgroundColorHex = "#FFFFFF",
            isGradient = true,
            qrStyle = "ROUNDED",
            eyeStyle = "CIRCLE",
            logoType = "NONE"
        )
        val json = BackupManager.exportToJson(listOf(code), listOf(tpl))
        val parsed = BackupManager.importFromJson(json)
        assertNotNull(parsed)
        assertEquals(1, parsed?.codes?.size)
        assertEquals("https://kimqr.app", parsed?.codes?.first()?.content)
        assertEquals(1, parsed?.templates?.size)
        assertEquals("Cobalt Studio", parsed?.templates?.first()?.name)

        val csv = BackupManager.exportToCsv(listOf(code))
        assertTrue(csv.contains("\"KimQR, Official\""))
        assertTrue(csv.contains("https://kimqr.app"))
    }
}
