package com.ahm.sms

import android.Manifest
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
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
import com.ahm.sms.data.importer.SmsProviderSync
import com.ahm.sms.platform.SmsRole
import com.ahm.sms.performance.AdaptivePerformanceEngine
import com.ahm.sms.performance.AdaptivePerformanceProfile
import com.ahm.sms.ui.AhmSmsTheme
import com.ahm.sms.ui.AppThemeMode
import com.ahm.sms.ui.InboxScreen

class MainActivity : ComponentActivity() {
    private var isDefaultSmsApp by mutableStateOf(false)
    private var notificationsAllowed by mutableStateOf(false)
    private var contactsAllowed by mutableStateOf(false)
    private var historySyncStatus by mutableStateOf<String?>(null)
    private var historySyncRunning = false
    private lateinit var smsDao: com.ahm.sms.data.local.SmsMessageDao
    private var themeMode by mutableStateOf(AppThemeMode.SYSTEM)
    private var performanceProfile by mutableStateOf(
        AdaptivePerformanceProfile.from(
            com.ahm.sms.performance.DeviceSnapshot(false, 256, 256, 4, 1024, false)
        )
    )

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultSmsApp = SmsRole.isDefault(this)
        performanceProfile = AdaptivePerformanceEngine.evaluate(this)
        if (isDefaultSmsApp) syncExistingSmsHistory()
    }
    private val notificationRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = it
    }
    private val contactsRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        contactsAllowed = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        themeMode = AppThemeMode.fromStorage(
            getSharedPreferences("ahm_sms_preferences", MODE_PRIVATE).getString("theme_mode", "system")
        )
        isDefaultSmsApp = SmsRole.isDefault(this)
        notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        contactsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val dao = AhmSmsDatabase.getInstance(applicationContext).smsMessageDao()
        smsDao = dao
        smsDao = dao
        contactsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

        setContent {
            AhmSmsTheme(mode = themeMode) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    InboxScreen(
                        dao = dao,
                        isDefaultSmsApp = isDefaultSmsApp,
                        onRequestDefaultSmsApp = { SmsRole.requestIntent(this)?.let(roleRequest::launch) },
                        notificationsAllowed = notificationsAllowed,
                        contactsAllowed = contactsAllowed,
                        onRequestContacts = { contactsRequest.launch(Manifest.permission.READ_CONTACTS) },
                        historySyncStatus = historySyncStatus,
                        contactsAllowed = contactsAllowed,
                        onRequestContacts = { contactsRequest.launch(Manifest.permission.READ_CONTACTS) },
                        historySyncStatus = historySyncStatus,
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

    private fun syncExistingSmsHistory() {
        if (historySyncRunning || !::smsDao.isInitialized) return
        historySyncRunning = true
        lifecycleScope.launch {
            try {
                val prefs = getSharedPreferences("ahm_sms_preferences", MODE_PRIVATE)
                val since = prefs.getLong("sms_provider_sync_date", 0L)
                val report = SmsProviderSync.synchronize(contentResolver, smsDao, since)
                if (report.newestDateMillis > since) prefs.edit().putLong("sms_provider_sync_date", report.newestDateMillis).apply()
                historySyncStatus = if (since == 0L) {
                    "بازیابی خودکار تاریخچه: ${report.imported} پیام اضافه شد، ${report.duplicates} تکراری."
                } else if (report.imported > 0) {
                    "تاریخچه پیام‌ها به‌روز شد: ${report.imported} پیام جدید."
                } else null
            } catch (_: SecurityException) {
                historySyncStatus = "برای بازیابی خودکار تاریخچه، AHM SMS باید پیام‌رسان پیش‌فرض باشد."
            } catch (_: Exception) {
                historySyncStatus = "بازیابی تاریخچه کامل نشد؛ بعداً دوباره تلاش می‌کنیم."
            } finally {
                historySyncRunning = false
            }
        }
    }

    private fun syncExistingSmsHistory() {
        if (historySyncRunning || !::smsDao.isInitialized) return
        historySyncRunning = true
        lifecycleScope.launch {
            try {
                val prefs = getSharedPreferences("ahm_sms_preferences", MODE_PRIVATE)
                val since = prefs.getLong("sms_provider_sync_date", 0L)
                val report = SmsProviderSync.synchronize(contentResolver, smsDao, since)
                if (report.newestDateMillis > since) {
                    prefs.edit().putLong("sms_provider_sync_date", report.newestDateMillis).apply()
                }
                historySyncStatus = if (since == 0L) {
                    "بازیابی خودکار تاریخچه: ${report.imported} پیام اضافه شد، ${report.duplicates} تکراری."
                } else if (report.imported > 0) {
                    "تاریخچه پیام‌ها به‌روز شد: ${report.imported} پیام جدید."
                } else null
            } catch (_: SecurityException) {
                historySyncStatus = "برای بازیابی خودکار تاریخچه، AHM SMS باید پیام‌رسان پیش‌فرض باشد."
            } catch (_: Exception) {
                historySyncStatus = "بازیابی تاریخچه کامل نشد؛ بعداً دوباره تلاش می‌کنیم."
            } finally {
                historySyncRunning = false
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
        contactsAllowed = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        if (isDefaultSmsApp) syncExistingSmsHistory()
    }
}
