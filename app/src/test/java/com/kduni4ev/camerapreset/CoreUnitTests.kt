package com.kduni4ev.camerapreset

import com.kduni4ev.camerapreset.data.AspectRatioOption
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.ColorTonePreset
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.data.MeteringMode
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import com.kduni4ev.camerapreset.updater.GitHubUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreUnitTests {

    @Test
    fun versionComparison_detectsNewerVersions() {
        assertTrue(GitHubUpdater.isNewerVersion("1.8.0", "1.7.1"))
        assertTrue(GitHubUpdater.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(GitHubUpdater.isNewerVersion("1.7.2", "1.7.1"))
        assertFalse(GitHubUpdater.isNewerVersion("1.7.1", "1.7.1"))
        assertFalse(GitHubUpdater.isNewerVersion("1.6.9", "1.7.1"))
    }

    @Test
    fun shutterFormatting_handlesFractionsAndSeconds() {
        assertEquals("1/1000", CameraSettings.formatShutterSpeedNs(1_000_000L))
        assertEquals("1/60", CameraSettings.formatShutterSpeedNs(16_666_667L))
        assertEquals("1.0s", CameraSettings.formatShutterSpeedNs(1_000_000_000L))
        assertEquals("2.5s", CameraSettings.formatShutterSpeedNs(2_500_000_000L))
    }

    @Test
    fun settingsBadges_reflectActiveOverrides() {
        val settings = CameraSettings(
            isManualExposure = true,
            iso = 800,
            shutterSpeedNs = 8_000_000L, // 1/125
            isManualFocus = true,
            focusNormalized = 0f,
            whiteBalanceMode = WhiteBalanceMode.MANUAL_KELVIN,
            whiteBalanceKelvin = 4200,
            colorTone = ColorTonePreset.MONO,
            meteringMode = MeteringMode.SPOT,
            zoomRatio = 3.0f,
            aspectRatio = AspectRatioOption.RATIO_9_16,
            flashMode = FlashMode.ON,
            timerSeconds = 5
        )
        val badges = settings.summaryBadges()
        assertTrue(badges.contains("ISO 800"))
        assertTrue(badges.contains("S 1/125"))
        assertTrue(badges.contains("MF ∞"))
        assertTrue(badges.contains("WB 4200K"))
        assertTrue(badges.contains("Ч/Б Моно"))
        assertTrue(badges.contains("Замер: Точка"))
        assertTrue(badges.contains("3.0x"))
        assertTrue(badges.contains("9:16"))
        assertTrue(badges.contains("5с"))
    }
}
