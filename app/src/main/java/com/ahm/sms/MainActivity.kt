package com.ahm.sms

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.ahm.sms.data.local.AhmSmsDatabase
import com.ahm.sms.platform.SmsRole
import com.ahm.sms.ui.InboxScreen

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultSmsApp = SmsRole.isDefault(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isDefaultSmsApp = SmsRole.isDefault(this)
        val dao = AhmSmsDatabase.getInstance(applicationContext).smsMessageDao()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF315CE8),
                secondary = Color(0xFF596A91),
                background = Color(0xFFF4F6FC),
                surface = Color.White
            )) {
                Surface {
                    InboxScreen(
                        dao = dao,
                        isDefaultSmsApp = isDefaultSmsApp,
                        onRequestDefaultSmsApp = { SmsRole.requestIntent(this)?.let(roleRequest::launch) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDefaultSmsApp = SmsRole.isDefault(this)
    }
}
