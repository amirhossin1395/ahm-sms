package com.ahm.sms.data.importer

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.provider.Telephony

data class SmsWriteResult(val imported: Int, val duplicates: Int, val failed: Int)

/**
 * Writes imported records into Android's system SMS provider.
 * Android permits this operation only while this app holds the default-SMS role.
 */
class SmsHistoryImporter(private val resolver: ContentResolver) {
    fun import(report: SmsImportReport): SmsWriteResult {
        var imported = 0
        var duplicates = 0
        var failed = 0

        report.messages.forEach { message ->
            try {
                if (alreadyExists(message)) {
                    duplicates++
                } else {
                    val values = ContentValues().apply {
                        put(Telephony.Sms.ADDRESS, message.address)
                        put(Telephony.Sms.BODY, message.body)
                        put(Telephony.Sms.DATE, message.dateMillis)
                        put(Telephony.Sms.TYPE, message.type)
                        put(Telephony.Sms.READ, if (message.read) 1 else 0)
                        put(Telephony.Sms.SEEN, if (message.seen) 1 else 0)
                        message.serviceCenter?.let { put(Telephony.Sms.SERVICE_CENTER, it) }
                    }
                    if (resolver.insert(Telephony.Sms.CONTENT_URI, values) != null) imported++ else failed++
                }
            } catch (_: SecurityException) {
                failed++
            } catch (_: Exception) {
                failed++
            }
        }
        return SmsWriteResult(imported, duplicates, failed)
    }

    private fun alreadyExists(message: ImportedSms): Boolean {
        val projection = arrayOf(Telephony.Sms._ID)
        val selection = "${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.DATE} = ? AND ${Telephony.Sms.BODY} = ? AND ${Telephony.Sms.TYPE} = ?"
        val args = arrayOf(message.address, message.dateMillis.toString(), message.body, message.type.toString())
        return resolver.query(Telephony.Sms.CONTENT_URI, projection, selection, args, null)?.use {
            it.moveToFirst()
        } ?: false
    }
}
