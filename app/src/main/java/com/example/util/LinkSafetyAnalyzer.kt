package com.example.util

import java.net.IDN
import java.net.URI
import java.util.Locale

enum class LinkRiskLevel {
    SAFE,
    CAUTION,
    HIGH_RISK
}

enum class LinkRiskReason {
    SHORTENED_DOMAIN,
    IP_ADDRESS_HOST,
    HOMOGRAPH_OR_IDN,
    USERINFO_OBFUSCATION,
    LONG_CONFUSING_SUBDOMAIN,
    SUSPICIOUS_KEYWORDS,
    UNENCRYPTED_HTTP,
    DISPLAY_TEXT_MISMATCH
}

data class LinkAnalysis(
    val normalizedUrl: String,
    val displayDomain: String,
    val asciiDomain: String,
    val scheme: String,
    val riskLevel: LinkRiskLevel,
    val reasons: List<LinkRiskReason>
)

object LinkSafetyAnalyzer {

    private val SHORTENER_DOMAINS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
        "rb.gy", "cutt.ly", "shorturl.at", "tiny.cc", "rebrand.ly", "bl.ink",
        "lnkd.in", "soo.gd", "s.id", "v.gd", "t.ly", "qr.ae", "bit.do"
    )

    private val SUSPICIOUS_KEYWORDS = listOf(
        "login", "signin", "verify", "verification", "bank", "banking", "wallet",
        "prize", "winner", "reward", "claim", "urgent", "suspended", "unlock",
        "password", "passcode", "otp", "kyc", "giftcard", "airdrop", "free-money"
    )

    private val BRAND_SPOOF_KEYWORDS = listOf(
        "paypal", "apple", "google", "microsoft", "amazon", "netflix",
        "whatsapp", "instagram", "facebook", "binance", "visa", "mastercard"
    )

    private val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun isWebUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
    }

    /**
     * Performs 100% local heuristic inspection on a scanned link.
     * Never makes any network calls.
     */
    fun analyze(rawInput: String): LinkAnalysis {
        val trimmed = rawInput.trim()
        val reasons = linkedSetOf<LinkRiskReason>()

        // Detect markdown-style mismatch [https://safe.com](https://evil.com) or whitespace-separated URL
        var targetUrl = trimmed
        val mdMatch = Regex("""\[([^\]]+)\]\((https?://[^)\s]+)\)""", RegexOption.IGNORE_CASE).find(trimmed)
        if (mdMatch != null) {
            val labelText = mdMatch.groupValues[1].trim()
            targetUrl = mdMatch.groupValues[2].trim()
            if (labelText.contains(".") && !targetUrl.contains(labelText, ignoreCase = true)) {
                reasons.add(LinkRiskReason.DISPLAY_TEXT_MISMATCH)
            }
        }

        val parsed = try {
            URI(targetUrl)
        } catch (_: Exception) {
            null
        }

        val scheme = parsed?.scheme?.lowercase(Locale.US)
            ?: targetUrl.substringBefore("://", "http").lowercase(Locale.US)

        val authority = parsed?.rawAuthority
            ?: targetUrl.substringAfter("://", targetUrl).substringBefore("/")

        val hasUserInfo = authority.contains("@")
        if (hasUserInfo) {
            reasons.add(LinkRiskReason.USERINFO_OBFUSCATION)
        }

        val hostWithPort = authority.substringAfterLast("@")
        val rawHost = if (hostWithPort.startsWith("[")) {
            hostWithPort.substringAfter("[").substringBefore("]")
        } else {
            hostWithPort.substringBefore(":")
        }.trim().lowercase(Locale.US)

        val asciiHost = try {
            IDN.toASCII(rawHost).lowercase(Locale.US)
        } catch (_: Exception) {
            rawHost
        }
        val unicodeHost = try {
            IDN.toUnicode(asciiHost)
        } catch (_: Exception) {
            rawHost
        }

        // 1. Check IP address host
        val isIp = IPV4_REGEX.matches(rawHost) || rawHost.contains(":")
        if (isIp) {
            reasons.add(LinkRiskReason.IP_ADDRESS_HOST)
        }

        // 2. Check URL shorteners
        if (asciiHost in SHORTENER_DOMAINS || SHORTENER_DOMAINS.any { asciiHost.endsWith(".$it") }) {
            reasons.add(LinkRiskReason.SHORTENED_DOMAIN)
        }

        // 3. Check Homograph / Punycode / Mixed scripts
        val hasNonAscii = rawHost.any { it.code > 127 }
        if (asciiHost.startsWith("xn--") || asciiHost.contains(".xn--") || hasNonAscii) {
            reasons.add(LinkRiskReason.HOMOGRAPH_OR_IDN)
        }

        // 4. Long / confusing subdomains (>= 4 dot-separated parts, or brand name buried in subdomain)
        val labels = asciiHost.split(".").filter { it.isNotEmpty() }
        val registrableDomain = if (labels.size >= 2) {
            "${labels[labels.size - 2]}.${labels[labels.size - 1]}"
        } else {
            asciiHost
        }
        val subdomainPart = if (labels.size > 2) labels.dropLast(2).joinToString(".") else ""
        if (!isIp && (labels.size >= 4 || asciiHost.length > 48 ||
                BRAND_SPOOF_KEYWORDS.any { brand -> subdomainPart.contains(brand) && !registrableDomain.startsWith(brand) })) {
            reasons.add(LinkRiskReason.LONG_CONFUSING_SUBDOMAIN)
        }

        // 5. Suspicious phishing/urgent lure words
        val fullLower = targetUrl.lowercase(Locale.US)
        if (SUSPICIOUS_KEYWORDS.any { kw -> fullLower.contains(kw) }) {
            reasons.add(LinkRiskReason.SUSPICIOUS_KEYWORDS)
        }

        // 6. Unencrypted HTTP check
        if (scheme == "http") {
            reasons.add(LinkRiskReason.UNENCRYPTED_HTTP)
        }

        val riskLevel = when {
            reasons.any {
                it == LinkRiskReason.USERINFO_OBFUSCATION ||
                    it == LinkRiskReason.HOMOGRAPH_OR_IDN ||
                    it == LinkRiskReason.DISPLAY_TEXT_MISMATCH ||
                    it == LinkRiskReason.IP_ADDRESS_HOST
            } || reasons.size >= 2 -> LinkRiskLevel.HIGH_RISK
            reasons.isNotEmpty() -> LinkRiskLevel.CAUTION
            else -> LinkRiskLevel.SAFE
        }

        return LinkAnalysis(
            normalizedUrl = targetUrl,
            displayDomain = unicodeHost.ifBlank { rawHost },
            asciiDomain = asciiHost,
            scheme = scheme,
            riskLevel = riskLevel,
            reasons = reasons.toList()
        )
    }
}
