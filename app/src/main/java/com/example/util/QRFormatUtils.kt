package com.example.util

import android.content.Context
import com.example.R
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class WifiQrData(
    val ssid: String,
    val password: String,
    val security: String,
    val isHidden: Boolean = false
)

data class VCardQrData(
    val name: String,
    val phone: String = "",
    val email: String = "",
    val org: String = "",
    val title: String = "",
    val url: String = "",
    val address: String = ""
)

data class EmailQrData(
    val address: String,
    val subject: String = "",
    val body: String = ""
)

data class SmsQrData(
    val phone: String,
    val message: String = ""
)

data class GeoQrData(
    val lat: String,
    val lon: String,
    val query: String = ""
)

data class CalendarEventQrData(
    val summary: String,
    val location: String = "",
    val description: String = "",
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val rawStart: String = "",
    val rawEnd: String = ""
)

object QRFormatUtils {

    private val PRODUCT_BARCODE_FORMATS = setOf(
        "EAN_13", "EAN_8", "UPC_A", "UPC_E", "CODE_128", "CODE_39",
        "CODE_93", "ITF", "CODABAR", "ISBN", "PDF_417", "DATA_MATRIX", "AZTEC"
    )

    fun isBarcodeFormat(format: String): Boolean {
        return format != "QR_CODE" && (format in PRODUCT_BARCODE_FORMATS || format == "BARCODE")
    }

    private fun escapeWifiField(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
    }

    private fun unescapeWifiField(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            if (value[i] == '\\' && i + 1 < value.length) {
                sb.append(value[i + 1])
                i += 2
            } else {
                sb.append(value[i])
                i++
            }
        }
        return sb.toString()
    }

    fun parseWifiQr(raw: String): WifiQrData? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("WIFI:", ignoreCase = true)) return null
        val body = trimmed.substring(5)
        val fields = mutableMapOf<String, String>()
        val token = StringBuilder()
        var escaped = false

        fun commitToken() {
            val part = token.toString()
            token.clear()
            val sep = part.indexOf(':')
            if (sep > 0) {
                val key = part.substring(0, sep).uppercase(Locale.US)
                val value = unescapeWifiField(part.substring(sep + 1))
                fields[key] = value
            }
        }

        for (ch in body) {
            when {
                escaped -> {
                    token.append('\\').append(ch)
                    escaped = false
                }
                ch == '\\' -> escaped = true
                ch == ';' -> commitToken()
                else -> token.append(ch)
            }
        }
        if (token.isNotEmpty()) commitToken()

        val ssid = fields["S"].orEmpty()
        if (ssid.isBlank()) return null
        val password = fields["P"].orEmpty()
        val security = fields["T"]?.uppercase(Locale.US)?.ifBlank { "WPA" }
            ?: if (password.isBlank()) "NOPASS" else "WPA"
        val isHidden = fields["H"]?.equals("true", ignoreCase = true) == true
        return WifiQrData(ssid = ssid, password = password, security = security, isHidden = isHidden)
    }

    fun parseVCardQr(raw: String): VCardQrData? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("BEGIN:VCARD", ignoreCase = true)) {
            val lines = trimmed.lines().map { it.trim() }
            fun valueFor(prefix: String): String {
                val line = lines.firstOrNull {
                    it.startsWith("$prefix:", ignoreCase = true) ||
                        it.startsWith("$prefix;", ignoreCase = true)
                } ?: return ""
                return line.substringAfter(":", "").trim()
            }
            val fn = valueFor("FN").ifBlank { valueFor("N").replace(";", " ").trim() }
            return VCardQrData(
                name = fn.ifBlank { "Contact" },
                phone = valueFor("TEL"),
                email = valueFor("EMAIL"),
                org = valueFor("ORG"),
                title = valueFor("TITLE"),
                url = valueFor("URL"),
                address = valueFor("ADR").replace(";", ", ").trim(' ', ',')
            )
        }
        if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
            val body = trimmed.substring(7)
            val fields = body.split(";").mapNotNull { part ->
                val sep = part.indexOf(':')
                if (sep > 0) part.substring(0, sep).uppercase(Locale.US) to part.substring(sep + 1) else null
            }.toMap()
            return VCardQrData(
                name = fields["N"].orEmpty().ifBlank { "Contact" },
                phone = fields["TEL"].orEmpty(),
                email = fields["EMAIL"].orEmpty(),
                org = fields["ORG"].orEmpty(),
                url = fields["URL"].orEmpty(),
                address = fields["ADR"].orEmpty()
            )
        }
        return null
    }

    fun parseCalendarEventQr(raw: String): CalendarEventQrData? {
        val trimmed = raw.trim()
        if (!trimmed.contains("BEGIN:VEVENT", ignoreCase = true)) return null
        val lines = trimmed.lines().map { it.trim() }
        fun valueFor(key: String): String {
            val line = lines.firstOrNull {
                it.startsWith("$key:", ignoreCase = true) ||
                    it.startsWith("$key;", ignoreCase = true)
            } ?: return ""
            return line.substringAfter(":", "").trim()
        }
        val summary = valueFor("SUMMARY").ifBlank { "Event" }
        val rawStart = valueFor("DTSTART")
        val rawEnd = valueFor("DTEND")
        return CalendarEventQrData(
            summary = summary,
            location = valueFor("LOCATION"),
            description = valueFor("DESCRIPTION").replace("\\n", "\n"),
            startMillis = parseICalDate(rawStart),
            endMillis = parseICalDate(rawEnd),
            rawStart = rawStart,
            rawEnd = rawEnd
        )
    }

    private fun parseICalDate(value: String): Long? {
        if (value.isBlank()) return null
        val clean = value.trim()
        val formats = listOf(
            "yyyyMMdd'T'HHmmss'Z'" to true,
            "yyyyMMdd'T'HHmmss" to false,
            "yyyyMMdd" to false,
            "yyyy-MM-dd HH:mm" to false,
            "yyyy-MM-dd" to false
        )
        for ((pattern, isUtc) in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    if (isUtc) timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(clean)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun parseEmailQr(raw: String): EmailQrData? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("mailto:", ignoreCase = true)) return null
        val withoutScheme = trimmed.substring(7)
        val address = withoutScheme.substringBefore("?").trim()
        val query = withoutScheme.substringAfter("?", "")
        var subject = ""
        var body = ""
        if (query.isNotBlank()) {
            query.split("&").forEach { pair ->
                val k = pair.substringBefore("=").lowercase(Locale.US)
                val v = try {
                    URLDecoder.decode(pair.substringAfter("=", ""), "UTF-8")
                } catch (_: Exception) {
                    pair.substringAfter("=", "")
                }
                if (k == "subject") subject = v
                if (k == "body") body = v
            }
        }
        return EmailQrData(address = address, subject = subject, body = body)
    }

    fun parseSmsQr(raw: String): SmsQrData? {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("smsto:", ignoreCase = true) -> {
                val payload = trimmed.substring(6)
                val phone = payload.substringBefore(":")
                val message = if (payload.contains(":")) payload.substringAfter(":") else ""
                SmsQrData(phone = phone, message = message)
            }
            trimmed.startsWith("sms:", ignoreCase = true) -> {
                val payload = trimmed.substring(4)
                val phone = payload.substringBefore("?")
                val bodyParam = payload.substringAfter("body=", "")
                val msg = try {
                    if (payload.contains("body=")) URLDecoder.decode(bodyParam.substringBefore("&"), "UTF-8") else ""
                } catch (_: Exception) {
                    bodyParam
                }
                SmsQrData(phone = phone, message = msg)
            }
            else -> null
        }
    }

    fun parseGeoQr(raw: String): GeoQrData? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("geo:", ignoreCase = true)) return null
        val body = trimmed.substring(4)
        val coordsPart = body.substringBefore("?")
        val parts = coordsPart.split(",")
        val lat = parts.getOrNull(0)?.trim().orEmpty()
        val lon = parts.getOrNull(1)?.trim().orEmpty()
        val query = body.substringAfter("q=", "")
        return GeoQrData(lat = lat, lon = lon, query = query)
    }

    fun formatWiFi(ssid: String, password: String, security: String, isHidden: Boolean = false): String {
        val type = if (security.equals("None", ignoreCase = true)) "nopass" else security
        val hiddenFlag = if (isHidden) "H:true;" else ""
        return "WIFI:S:${escapeWifiField(ssid)};T:$type;P:${escapeWifiField(password)};$hiddenFlag;"
    }

    fun formatPhone(number: String): String = "tel:${number.trim()}"

    fun formatSMS(number: String, message: String): String = "smsto:${number.trim()}:$message"

    fun formatEmail(email: String, subject: String, body: String): String {
        val s = URLEncoder.encode(subject, "UTF-8").replace("+", "%20")
        val b = URLEncoder.encode(body, "UTF-8").replace("+", "%20")
        return "mailto:${email.trim()}?subject=$s&body=$b"
    }

    fun formatLocation(lat: String, lon: String): String = "geo:${lat.trim()},${lon.trim()}"

    fun formatvCard(
        name: String,
        phone: String,
        email: String,
        org: String,
        title: String,
        url: String
    ): String {
        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${name.trim()}")
            if (org.isNotBlank()) appendLine("ORG:${org.trim()}")
            if (title.isNotBlank()) appendLine("TITLE:${title.trim()}")
            if (phone.isNotBlank()) appendLine("TEL:${phone.trim()}")
            if (email.isNotBlank()) appendLine("EMAIL:${email.trim()}")
            if (url.isNotBlank()) appendLine("URL:${url.trim()}")
            append("END:VCARD")
        }
    }

    fun formatCalendarEvent(
        title: String,
        startDateTime: String,
        endDateTime: String,
        location: String,
        description: String
    ): String {
        val formattedStart = normalizeDateTimeToICal(startDateTime)
        val formattedEnd = normalizeDateTimeToICal(endDateTime.ifBlank { startDateTime })
        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("BEGIN:VEVENT")
            appendLine("SUMMARY:${title.trim()}")
            if (formattedStart.isNotBlank()) appendLine("DTSTART:$formattedStart")
            if (formattedEnd.isNotBlank()) appendLine("DTEND:$formattedEnd")
            if (location.isNotBlank()) appendLine("LOCATION:${location.trim()}")
            if (description.isNotBlank()) appendLine("DESCRIPTION:${description.trim().replace("\n", "\\n")}")
            appendLine("END:VEVENT")
            append("END:VCALENDAR")
        }
    }

    private fun normalizeDateTimeToICal(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""
        // Accept YYYY-MM-DD HH:MM -> YYYYMMDDTHHMM00, or raw YYYYMMDDTHHMMSS
        val regex = Regex("""^(\d{4})-(\d{2})-(\d{2})(?:[ T](\d{2}):(\d{2}))?$""")
        val match = regex.matchEntire(trimmed) ?: return trimmed
        val y = match.groupValues[1]
        val m = match.groupValues[2]
        val d = match.groupValues[3]
        val hh = match.groupValues[4].ifBlank { "09" }
        val mm = match.groupValues[5].ifBlank { "00" }
        return "${y}${m}${d}T${hh}${mm}00"
    }

    fun formatWhatsApp(phone: String, message: String): String {
        val digits = phone.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return if (message.isBlank()) {
            "https://wa.me/$digits"
        } else {
            val encoded = URLEncoder.encode(message.trim(), "UTF-8").replace("+", "%20")
            "https://wa.me/$digits?text=$encoded"
        }
    }

    fun formatSocialLink(platform: String, handleOrUrl: String): String {
        val clean = handleOrUrl.trim()
        if (clean.isBlank()) return ""
        if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            return clean
        }
        val handle = clean.removePrefix("@").trim('/')
        return when (platform.uppercase(Locale.US)) {
            "TELEGRAM" -> "https://t.me/$handle"
            "INSTAGRAM" -> "https://instagram.com/$handle"
            "FACEBOOK" -> "https://facebook.com/$handle"
            "YOUTUBE" -> if (clean.startsWith("@")) "https://youtube.com/@$handle" else "https://youtube.com/@$handle"
            "TIKTOK" -> "https://www.tiktok.com/@$handle"
            "X" -> "https://x.com/$handle"
            "LINKEDIN" -> if (handle.startsWith("in/") || handle.startsWith("company/")) {
                "https://www.linkedin.com/$handle"
            } else {
                "https://www.linkedin.com/in/$handle"
            }
            else -> clean
        }
    }

    fun validateSocialInput(platform: String, input: String): Boolean {
        val clean = input.trim()
        if (clean.isBlank()) return false
        if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            return clean.substringAfter("://").contains(".")
        }
        val handle = clean.removePrefix("@")
        if (handle.length < 2 || handle.contains(" ")) return false
        return when (platform.uppercase(Locale.US)) {
            "WHATSAPP" -> handle.count { it.isDigit() } >= 6
            else -> true
        }
    }

    /**
     * Determines the human readable content type and friendly description.
     */
    fun parseTypeAndDescription(context: Context, content: String): Pair<String, String> {
        val trimmed = content.trim()
        return when {
            trimmed.startsWith("WIFI:", ignoreCase = true) -> {
                val ssid = parseWifiQr(trimmed)?.ssid ?: trimmed.substringAfter("S:").substringBefore(";")
                "WIFI" to context.getString(R.string.type_wifi, ssid)
            }
            trimmed.contains("BEGIN:VEVENT", ignoreCase = true) -> {
                val summary = parseCalendarEventQr(trimmed)?.summary ?: "Event"
                "CALENDAR" to context.getString(R.string.type_calendar, summary)
            }
            trimmed.startsWith("BEGIN:VCARD", ignoreCase = true) || trimmed.startsWith("MECARD:", ignoreCase = true) -> {
                val name = parseVCardQr(trimmed)?.name ?: "Contact"
                "VCARD" to context.getString(R.string.type_vcard, name)
            }
            trimmed.startsWith("mailto:", ignoreCase = true) -> {
                val email = parseEmailQr(trimmed)?.address ?: trimmed.substringAfter("mailto:")
                "EMAIL" to context.getString(R.string.type_email, email)
            }
            trimmed.startsWith("tel:", ignoreCase = true) -> {
                val num = trimmed.substringAfter("tel:")
                "PHONE" to context.getString(R.string.type_phone, num)
            }
            trimmed.startsWith("smsto:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true) -> {
                val num = parseSmsQr(trimmed)?.phone.orEmpty()
                "SMS" to context.getString(R.string.type_sms, num)
            }
            trimmed.startsWith("geo:", ignoreCase = true) -> {
                val latLon = trimmed.substringAfter("geo:").substringBefore("?")
                "LOCATION" to context.getString(R.string.type_location, latLon)
            }
            trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> {
                val domain = LinkSafetyAnalyzer.analyze(trimmed).displayDomain.ifBlank {
                    trimmed.substringAfter("://").substringBefore("/")
                }
                "URL" to context.getString(R.string.type_url, domain)
            }
            else -> {
                val snippet = "${trimmed.take(30)}${if (trimmed.length > 30) "…" else ""}"
                "TEXT" to context.getString(R.string.type_text, snippet)
            }
        }
    }
}
