package com.ahm.sms.data.importer

import android.content.ContentResolver
import android.provider.Telephony
import com.ahm.sms.data.local.SmsMessageDao
import com.ahm.sms.data.local.SmsMessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ProviderSyncReport(
    val imported: Int,
    val duplicates: Int,
    val skipped: Int,
    val newestDateMillis: Long
)

/**
 * Imports the device's existing SMS Provider history into AHM's local Room index.
 * This is intentionally read-only: it never deletes or rewrites the system SMS store.
 * Android grants access after the user makes this app the default SMS handler.
 */
object SmsProviderSync {
    suspend fun synchronize(
        resolver: ContentResolver,
        dao: SmsMessageDao,
        sinceDateMillis: Long
    ): ProviderSyncReport = withContext(Dispatchers.IO) {
        var imported = 0
        var duplicates = 0
        var skipped = 0
        var newest = sinceDateMillis
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
            Telephony.Sms.SEEN,
            Telephony.Sms.THREAD_ID
        )
        val selection = if (sinceDateMillis > 0) "${Telephony.Sms.DATE} >= ?" else null
        val selectionArgs = if (sinceDateMillis > 0) arrayOf((sinceDateMillis - 1000L).coerceAtLeast(0L).toString()) else null

        resolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${Telephony.Sms.DATE} ASC"
        )?.use { cursor ->
            val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
            val typeIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
            val readIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
            val seenIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.SEEN)

            val batch = ArrayList<SmsMessageEntity>(200)
            suspend fun flush() {
                if (batch.isEmpty()) return
                val inserted = dao.insertAll(batch)
                val count = inserted.count { it != -1L }
                imported += count
                duplicates += inserted.size - count
                batch.clear()
            }

            while (cursor.moveToNext()) {
                val address = cursor.getString(addressIndex)?.trim().orEmpty()
                val body = cursor.getString(bodyIndex).orEmpty()
                val date = cursor.getLong(dateIndex)
                val type = cursor.getInt(typeIndex)
                if (address.isBlank() || date <= 0L) {
                    skipped++
                    continue
                }
                newest = maxOf(newest, date)
                batch += SmsMessageEntity(
                    address = address,
                    threadAddress = address,
                    body = body,
                    dateMillis = date,
                    type = type,
                    read = cursor.getInt(readIndex) != 0,
                    seen = cursor.getInt(seenIndex) != 0
                )
                if (batch.size >= 200) flush()
            }
            flush()
        } ?: throw IllegalStateException("Android SMS Provider returned no cursor")

        ProviderSyncReport(imported, duplicates, skipped, newest)
    }
}
