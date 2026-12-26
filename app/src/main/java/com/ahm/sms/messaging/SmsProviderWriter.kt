package com.ahm.sms.messaging

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony
import com.ahm.sms.data.local.SmsMessageEntity

object SmsProviderWriter {
    fun insertIncoming(context: Context, message: SmsMessageEntity): Boolean = try {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, message.address)
            put(Telephony.Sms.BODY, message.body)
            put(Telephony.Sms.DATE, message.dateMillis)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.SEEN, 0)
        }
        context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values) != null
    } catch (_: Exception) { false }
}
