package com.ahm.sms.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptivePerformanceProfileTest {
    private fun snapshot(
        lowRam: Boolean = false, memoryClass: Int = 256, available: Long = 256,
        cores: Int = 8, storage: Long = 4096, powerSave: Boolean = false,
        pressure: Boolean = false
    ) = DeviceSnapshot(lowRam, memoryClass, available, cores, storage, powerSave, pressure)

    @Test fun lowRamDeviceSelectsLiteProfile() {
        val profile = AdaptivePerformanceProfile.from(snapshot(lowRam = true))
        assertEquals(PerformanceTier.LITE, profile.tier)
        assertFalse(profile.allowDecorativeMotion)
        assertFalse(profile.allowBackgroundPrecomputation)
    }

    @Test fun memoryPressureSelectsLiteProfile() {
        assertEquals(PerformanceTier.LITE, AdaptivePerformanceProfile.from(snapshot(pressure = true)).tier)
    }

    @Test fun batterySaverSelectsLiteProfile() {
        assertEquals(PerformanceTier.LITE, AdaptivePerformanceProfile.from(snapshot(powerSave = true)).tier)
    }

    @Test fun moderateHardwareSelectsBalancedProfile() {
        assertEquals(PerformanceTier.BALANCED, AdaptivePerformanceProfile.from(snapshot(memoryClass = 192)).tier)
    }

    @Test fun capableHardwareSelectsFullProfile() {
        val profile = AdaptivePerformanceProfile.from(snapshot(memoryClass = 512))
        assertEquals(PerformanceTier.FULL, profile.tier)
        assertTrue(profile.allowDecorativeMotion)
        assertTrue(profile.allowBackgroundPrecomputation)
    }
}
