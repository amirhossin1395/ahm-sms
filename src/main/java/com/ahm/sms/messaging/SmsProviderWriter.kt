package com.ahm.sms.messaging

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony
import com.ahm.sms.data.local.SmsMessageEntity

object SmsProviderWriter {
    fun insertIncoming(context: Context, message: SmsMessageEntity): Boolean =
        insert(context, message, Telephony.Sms.MESSAGE_TYPE_INBOX)

    fun insertSent(context: Context, message: SmsMessageEntity): Boolean =
        insert(context, message, Telephony.Sms.MESSAGE_TYPE_SENT)

    private fun insert(context: Context, message: SmsMessageEntity, type: Int): Boolean = try {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, message.address)
            put(Telephony.Sms.BODY, message.body)
            put(Telephony.Sms.DATE, message.dateMillis)
            put(Telephony.Sms.TYPE, type)
            put(Telephony.Sms.READ, if (type == Telephony.Sms.MESSAGE_TYPE_SENT) 1 else 0)
            put(Telephony.Sms.SEEN, if (type == Telephony.Sms.MESSAGE_TYPE_SENT) 1 else 0)
        }
        context.contentResolver.insert(Telephony.Sms.CONTENT_URI, values) != null
    } catch (_: Exception) { false }
}
