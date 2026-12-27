package com.ahm.sms.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SmsMessageEntity::class], version = 1, exportSchema = true)
abstract class AhmSmsDatabase : RoomDatabase() {
    abstract fun smsMessageDao(): SmsMessageDao

    companion object {
        @Volatile private var INSTANCE: AhmSmsDatabase? = null

        fun getInstance(context: Context): AhmSmsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AhmSmsDatabase::class.java,
                    "ahm_sms.db"
                ).build().also { INSTANCE = it }
            }
    }
}
