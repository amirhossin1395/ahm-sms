package com.ahm.sms.intelligence

enum class MessageActionType { TRACKING_CODE, PHONE_NUMBER, DATE }

data class MessageAction(
    val type: MessageActionType,
    val value: String,
    val label: String
)

/**
 * Extracts simple, user-reviewable actions from SMS text.
 * This is deterministic on-device parsing, not an AI model and not a date reminder scheduler.
 */
object MessageActionExtractor {
    private val trackingLabel = Regex(
        "(?i)(?:tracking|track(?:ing)?\\s*(?:code|no|number)?|order\\s*(?:code|no|number)|پیگیری|رهگیری|کد\\s*(?:رهگیری|پیگیری|سفارش))\\s*[:：#-]?\\s*([A-Z0-9-]{5,24})"
    )
    private val phone = Regex("(?<![\\p{L}\\d])(?:\\+?\\d[\\d() .-]{6,}\\d)(?![\\p{L}\\d])")
    private val isoDate = Regex("\\b(?:20\\d{2})[-/.](?:0?[1-9]|1[0-2])[-/.](?:0?[1-9]|[12]\\d|3[01])\\b")

    fun extract(text: String): List<MessageAction> {
        if (text.isBlank()) return emptyList()
        val result = mutableListOf<MessageAction>()

        trackingLabel.findAll(text).forEach { match ->
            val code = match.groupValues[1].trim().trimEnd('.', ',', ';')
            if (code.length in 5..24) {
                result += MessageAction(MessageActionType.TRACKING_CODE, code, "کد پیگیری")
            }
        }

        phone.findAll(text).forEach { match ->
            val value = match.value.trim()
            val digits = value.count(Char::isDigit)
            val isDate = isoDate.matches(value)
            if (digits in 8..15 && !isDate) {
                result += MessageAction(MessageActionType.PHONE_NUMBER, value, "شماره تلفن")
            }
        }

        isoDate.findAll(text).forEach { match ->
            result += MessageAction(MessageActionType.DATE, match.value, "تاریخ")
        }

        return result.distinctBy { it.type to it.value }.take(8)
    }
}
