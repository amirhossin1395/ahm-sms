package com.ahm.sms.security

import java.net.IDN
import java.net.URI
import java.util.Locale

enum class LinkRisk { SUSPICIOUS, UNKNOWN }
data class LinkAssessment(val url: String, val host: String?, val risk: LinkRisk, val reasons: List<String>)

/** Offline heuristics only. A clean result is never a guarantee of safety. */
object SmsLinkSafetyAnalyzer {
    private val urlRegex = Regex("(?i)\\bhttps?://[^\\s<>\\u0000-\\u001F]+|\\bwww\\.[^\\s<>]+")
    fun inspectText(text: String): List<LinkAssessment> = urlRegex.findAll(text).mapNotNull { inspect(it.value.trimEnd('.', ',', '!', '?', ')', ']', '،', '؛')) }.toList()
    fun inspect(raw: String): LinkAssessment? {
        val candidate = if (raw.startsWith("www.", true)) "https://$raw" else raw
        val uri = try { URI(candidate) } catch (_: Exception) { return null }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val hostRaw = uri.host ?: return LinkAssessment(raw, null, LinkRisk.SUSPICIOUS, listOf("نام میزبان معتبر نیست"))
        val host = try { IDN.toASCII(hostRaw).lowercase(Locale.ROOT) } catch (_: Exception) { hostRaw.lowercase(Locale.ROOT) }
        val reasons = mutableListOf<String>()
        if (scheme != "https") reasons += "اتصال HTTPS ندارد"
        if (hostRaw.any { it.code > 127 } || host.contains("xn--")) reasons += "دامنه دارای نویسه بین‌المللی یا Punycode است"
        if (host.matches(Regex("\\d{1,3}(\\.\\d{1,3}){3}"))) reasons += "نشانی با IP مستقیم مشخص شده است"
        if (host.count { it == '.' } >= 4) reasons += "زیر‌دامنه‌های زیادی دارد"
        if (uri.userInfo != null) reasons += "اطلاعات ورود در خود نشانی وجود دارد"
        if (raw.length > 180) reasons += "نشانی غیرمعمولاً طولانی است"
        val hardFlag = reasons.any { it.contains("IP مستقیم") || it.contains("اطلاعات ورود") || it.contains("Punycode") }
        if (reasons.isEmpty()) reasons += "نشانه مشکوک محلی پیدا نشد؛ اعتبار دامنه از اینترنت بررسی نشده است"
        return LinkAssessment(raw, host, if (hardFlag) LinkRisk.SUSPICIOUS else LinkRisk.UNKNOWN, reasons)
    }
}
