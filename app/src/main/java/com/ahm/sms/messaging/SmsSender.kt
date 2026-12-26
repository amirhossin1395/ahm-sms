package com.ahm.sms.messaging

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.os.Build

sealed interface SmsSendResult {
    data object QueuedBySystem : SmsSendResult
    data class Failed(val reason: String) : SmsSendResult
}

class SmsSender(private val context: Context) {
    fun send(
        destination: String,
        body: String,
        subscriptionId: Int? = null,
        sentIntent: PendingIntent? = null,
        deliveryIntent: PendingIntent? = null
    ): SmsSendResult {
        if (destination.isBlank() || body.isBlank()) {
            return SmsSendResult.Failed("شماره و متن پیام نباید خالی باشند.")
        }
        return try {
            val manager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val base = context.getSystemService(SmsManager::class.java)
                if (subscriptionId != null && subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                    base.createForSubscriptionId(subscriptionId)
                } else base
            } else {
                @Suppress("DEPRECATION")
                if (subscriptionId != null) SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                else SmsManager.getDefault()
            }

            val parts = manager.divideMessage(body)
            if (parts.size == 1) {
                manager.sendTextMessage(destination, null, body, sentIntent, deliveryIntent)
            } else {
                manager.sendMultipartTextMessage(
                    destination,
                    null,
                    parts,
                    if (sentIntent == null) null else ArrayList(List(parts.size) { sentIntent }),
                    if (deliveryIntent == null) null else ArrayList(List(parts.size) { deliveryIntent })
                )
            }
            SmsSendResult.QueuedBySystem
        } catch (security: SecurityException) {
            SmsSendResult.Failed("مجوز ارسال پیامک یا نقش برنامه پیش‌فرض فعال نیست.")
        } catch (error: Exception) {
            SmsSendResult.Failed(error.message ?: "ارسال پیامک انجام نشد.")
        }
    }
}
