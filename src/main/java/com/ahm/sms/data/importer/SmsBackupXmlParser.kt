package com.ahm.sms.data.importer

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

/**
 * Reads the XML format produced by the widely used "SMS Backup & Restore" app.
 * Parsing is streaming so large message archives do not need to be loaded into memory.
 */
data class ImportedSms(
    val address: String,
    val body: String,
    val dateMillis: Long,
    /** Android Telephony.Sms.MESSAGE_TYPE_* values. */
    val type: Int,
    val read: Boolean,
    val seen: Boolean,
    val serviceCenter: String? = null
)

data class SmsImportReport(
    val messages: List<ImportedSms>,
    val skipped: Int,
    val warnings: List<String>
)

object SmsBackupXmlParser {
    private const val TAG_SMS = "sms"
    private const val TYPE_INBOX = 1
    private const val TYPE_SENT = 2
    private const val TYPE_DRAFT = 3
    private const val TYPE_OUTBOX = 4
    private const val TYPE_FAILED = 5
    private const val TYPE_QUEUED = 6

    fun parse(input: InputStream): SmsImportReport {
        val parser = Xml.newPullParser()
        parser.setInput(input, null)
        val messages = mutableListOf<ImportedSms>()
        val warnings = mutableListOf<String>()
        var skipped = 0

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == TAG_SMS) {
                val address = parser.getAttributeValue(null, "address").orEmpty().trim()
                val body = parser.getAttributeValue(null, "body").orEmpty()
                val date = parser.getAttributeValue(null, "date")?.toLongOrNull()
                val backupType = parser.getAttributeValue(null, "type")?.toIntOrNull()
                val type = when (backupType) {
                    TYPE_INBOX -> TYPE_INBOX
                    TYPE_SENT -> TYPE_SENT
                    TYPE_DRAFT -> TYPE_DRAFT
                    TYPE_OUTBOX -> TYPE_OUTBOX
                    TYPE_FAILED -> TYPE_FAILED
                    TYPE_QUEUED -> TYPE_QUEUED
                    else -> null
                }

                if (address.isBlank() || date == null || type == null) {
                    skipped++
                    if (warnings.size < 20) warnings += "A message had missing or unsupported fields."
                } else {
                    messages += ImportedSms(
                        address = address,
                        body = body,
                        dateMillis = date,
                        type = type,
                        read = parser.getAttributeValue(null, "read") != "0",
                        seen = parser.getAttributeValue(null, "seen") != "0",
                        serviceCenter = parser.getAttributeValue(null, "service_center")
                    )
                }
            }
            parser.next()
        }
        return SmsImportReport(messages, skipped, warnings)
    }
}
