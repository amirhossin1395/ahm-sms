package com.ahm.sms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.ahm.sms.data.local.AhmSmsDatabase
import com.ahm.sms.ui.InboxScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AhmSmsDatabase.getInstance(applicationContext).smsMessageDao()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF315CE8),
                secondary = Color(0xFF596A91),
                background = Color(0xFFF4F6FC),
                surface = Color.White
            )) {
                Surface { InboxScreen(dao) }
            }
        }
    }
}
