package com.ahm.sms

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.core.content.ContextCompat
import com.ahm.sms.data.local.AhmSmsDatabase
import com.ahm.sms.platform.SmsRole
import com.ahm.sms.ui.InboxScreen

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private var notificationsAllowed by mutableStateOf(false)

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultSmsApp = SmsRole.isDefault(this)
    }
    private val notificationRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = it
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isDefaultSmsApp = SmsRole.isDefault(this)
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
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
                        onRequestDefaultSmsApp = { SmsRole.requestIntent(this)?.let(roleRequest::launch) },
                        notificationsAllowed = notificationsAllowed,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= 33) notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else notificationsAllowed = true
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDefaultSmsApp = SmsRole.isDefault(this)
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}
