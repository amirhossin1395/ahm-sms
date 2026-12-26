package com.ahm.sms.messaging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.ahm.sms.data.local.AhmSmsDatabase
import com.ahm.sms.data.local.SmsMessageEntity
import com.ahm.sms.notifications.IncomingMessageNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class IncomingSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return
        val sender = parts.first().originatingAddress ?: return
        val entity = SmsMessageEntity(
            address = sender,
            threadAddress = sender,
            body = parts.joinToString(separator = "") { it.messageBody.orEmpty() },
            dateMillis = parts.first().timestampMillis,
            type = Telephony.Sms.MESSAGE_TYPE_INBOX
        )
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SmsProviderWriter.insertIncoming(context, entity)
                AhmSmsDatabase.getInstance(context).smsMessageDao().insert(entity)
                IncomingMessageNotifier.show(context, sender, entity.body)
            } finally { pending.finish() }
        }
    }
}
