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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.ahm.sms.data.local.AhmSmsDatabase
import com.ahm.sms.platform.SmsRole
import com.ahm.sms.performance.AdaptivePerformanceEngine
import com.ahm.sms.performance.AdaptivePerformanceProfile
import com.ahm.sms.ui.AhmSmsTheme
import com.ahm.sms.ui.AppThemeMode
import com.ahm.sms.ui.InboxScreen

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private var notificationsAllowed by mutableStateOf(false)
    private var themeMode by mutableStateOf(AppThemeMode.SYSTEM)
    private var performanceProfile by mutableStateOf(
        AdaptivePerformanceProfile.from(
            com.ahm.sms.performance.DeviceSnapshot(false, 256, 256, 4, 1024, false)
        )
    )

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultSmsApp = SmsRole.isDefault(this)
        performanceProfile = AdaptivePerformanceEngine.evaluate(this)
    }
    private val notificationRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = it
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        themeMode = AppThemeMode.fromStorage(
            getSharedPreferences("ahm_sms_preferences", MODE_PRIVATE).getString("theme_mode", "system")
        )
        isDefaultSmsApp = SmsRole.isDefault(this)
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val dao = AhmSmsDatabase.getInstance(applicationContext).smsMessageDao()

        setContent {
            AhmSmsTheme(mode = themeMode) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    InboxScreen(
                        dao = dao,
                        isDefaultSmsApp = isDefaultSmsApp,
                        onRequestDefaultSmsApp = { SmsRole.requestIntent(this)?.let(roleRequest::launch) },
                        notificationsAllowed = notificationsAllowed,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= 33) notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else notificationsAllowed = true
                        },
                        themeMode = themeMode,
                        performanceProfile = performanceProfile,
                        onThemeModeChange = { selected ->
                            themeMode = selected
                            getSharedPreferences("ahm_sms_preferences", MODE_PRIVATE)
                                .edit().putString("theme_mode", selected.storageKey).apply()
                        }
                    )
                }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            performanceProfile = AdaptivePerformanceEngine.evaluate(this, memoryPressure = true)
        }
    }

    override fun onResume() {
        super.onResume()
        performanceProfile = AdaptivePerformanceEngine.evaluate(this)
        isDefaultSmsApp = SmsRole.isDefault(this)
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}
