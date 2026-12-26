package com.ahm.sms.messaging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.ahm.sms.data.local.AhmSmsDatabase
import com.ahm.sms.data.local.SmsMessageEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class IncomingSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val pending = goAsync()
        val entities = messages.mapNotNull { sms ->
            val sender = sms.originatingAddress ?: return@mapNotNull null
            SmsMessageEntity(
                address = sender,
                threadAddress = sender,
                body = sms.messageBody.orEmpty(),
                dateMillis = sms.timestampMillis,
                type = Telephony.Sms.MESSAGE_TYPE_INBOX,
                read = false,
                seen = false
            )
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (entities.isNotEmpty()) {
                    AhmSmsDatabase.getInstance(context).smsMessageDao().insertAll(entities)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
