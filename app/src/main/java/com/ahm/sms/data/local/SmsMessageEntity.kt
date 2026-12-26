package com.ahm.sms.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sms_messages",
    indices = [
        Index(value = ["threadAddress", "dateMillis"]),
        Index(value = ["address", "dateMillis", "body"], unique = true)
    ]
)
data class SmsMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String,
    val threadAddress: String = address,
    val body: String,
    val dateMillis: Long,
    /** Android Telephony.Sms.MESSAGE_TYPE_* value. */
    val type: Int,
    val read: Boolean = false,
    val seen: Boolean = false,
    val subscriptionId: Int? = null,
    val status: Int = 0,
    val isArchived: Boolean = false,
    val isStarred: Boolean = false,
    val isSpam: Boolean = false
)
