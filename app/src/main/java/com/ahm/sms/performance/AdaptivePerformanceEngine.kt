package com.ahm.sms.performance

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import android.os.StatFs

enum class PerformanceTier(val label: String) {
    LITE("سبک"), BALANCED("متعادل"), FULL("کامل")
}

data class DeviceSnapshot(
    val lowRamDevice: Boolean,
    val memoryClassMb: Int,
    val availableMemoryMb: Long,
    val processorCores: Int,
    val freeStorageMb: Long,
    val powerSaveMode: Boolean,
    val memoryPressure: Boolean = false
)

data class AdaptivePerformanceProfile(
    val tier: PerformanceTier,
    val maxInlineHints: Int,
    val imageDecodeLimitPx: Int,
    val cacheBudgetMb: Int,
    val allowDecorativeMotion: Boolean,
    val allowBackgroundPrecomputation: Boolean,
    val reason: String
) {
    companion object {
        fun from(snapshot: DeviceSnapshot): AdaptivePerformanceProfile {
            val constrained = snapshot.lowRamDevice || snapshot.memoryClassMb <= 128 ||
                snapshot.availableMemoryMb < 80 || snapshot.processorCores <= 2 ||
                snapshot.powerSaveMode || snapshot.memoryPressure
            val moderate = snapshot.memoryClassMb <= 256 || snapshot.availableMemoryMb < 160 ||
                snapshot.processorCores <= 4 || snapshot.freeStorageMb < 512

            return when {
                constrained -> AdaptivePerformanceProfile(
                    PerformanceTier.LITE, 1, 720, 4, false, false,
                    when {
                        snapshot.memoryPressure -> "فشار حافظه"
                        snapshot.powerSaveMode -> "صرفه‌جویی باتری"
                        snapshot.lowRamDevice || snapshot.memoryClassMb <= 128 -> "حافظه محدود دستگاه"
                        snapshot.availableMemoryMb < 80 -> "RAM آزاد کم"
                        snapshot.processorCores <= 2 -> "پردازنده کم‌توان"
                        else -> "منابع محدود دستگاه"
                    }
                )
                moderate -> AdaptivePerformanceProfile(
                    PerformanceTier.BALANCED, 2, 1080, 12, true, false,
                    if (snapshot.freeStorageMb < 512) "فضای ذخیره‌سازی محدود" else "تعادل مصرف و امکانات"
                )
                else -> AdaptivePerformanceProfile(
                    PerformanceTier.FULL, 3, 1600, 24, true, true, "منابع کافی دستگاه"
                )
            }
        }
    }
}

object AdaptivePerformanceEngine {
    fun evaluate(context: Context, memoryPressure: Boolean = false): AdaptivePerformanceProfile {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val storage = StatFs(context.filesDir.absolutePath)
        return AdaptivePerformanceProfile.from(
            DeviceSnapshot(
                lowRamDevice = manager.isLowRamDevice,
                memoryClassMb = manager.memoryClass,
                availableMemoryMb = memory.availMem / (1024L * 1024L),
                processorCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                freeStorageMb = storage.availableBytes / (1024L * 1024L),
                powerSaveMode = power.isPowerSaveMode,
                memoryPressure = memoryPressure
            )
        )
    }
}
