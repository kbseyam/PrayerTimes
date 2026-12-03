package com.kbseyam.prayertimes.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WidgetThemeStateTest {

    @Test
    fun readThemeMode_defaultsToSystemWhenMissing() {
        val mode = WidgetThemeState.readThemeMode(emptyPreferences())
        assertEquals(WidgetThemeMode.SYSTEM, mode)
    }

    @Test
    fun readThemeMode_defaultsToSystemWhenInvalidValue() {
        val prefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to "UNSUPPORTED_MODE",
        )
        val mode = WidgetThemeState.readThemeMode(prefs)
        assertEquals(WidgetThemeMode.SYSTEM, mode)
    }

    @Test
    fun readThemeMode_returnsStoredModeWhenValid() {
        val lightPrefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.LIGHT.name,
        )
        val darkPrefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.DARK.name,
        )
        val systemPrefs = mutablePreferencesOf(
            WidgetThemeState.THEME_MODE_KEY to WidgetThemeMode.SYSTEM.name,
        )

        assertEquals(WidgetThemeMode.LIGHT, WidgetThemeState.readThemeMode(lightPrefs))
        assertEquals(WidgetThemeMode.DARK, WidgetThemeState.readThemeMode(darkPrefs))
        assertEquals(WidgetThemeMode.SYSTEM, WidgetThemeState.readThemeMode(systemPrefs))
    }

    @Test
    fun resolvePreviewWidgetSize_picksMatchingOrientationSize() {
        val portraitSize = DpSize(180.dp, 220.dp)
        val landscapeSize = DpSize(310.dp, 92.dp)
        val sizes = listOf(portraitSize, landscapeSize)

        assertEquals(portraitSize, resolvePreviewWidgetSize(sizes, isLandscape = false))
        assertEquals(landscapeSize, resolvePreviewWidgetSize(sizes, isLandscape = true))
    }

    @Test
    fun resolvePreviewWidgetSize_fallsBackWhenEmptyOrZero() {
        val emptySizes = listOf(DpSize.Zero)

        val portraitFallback = resolvePreviewWidgetSize(emptySizes, isLandscape = false)
        val landscapeFallback = resolvePreviewWidgetSize(emptySizes, isLandscape = true)

        assertEquals(DpSize(220.dp, 220.dp), portraitFallback)
        assertEquals(DpSize(300.dp, 96.dp), landscapeFallback)
    }

    @Test
    fun calculateFittedPreviewSize_scalesProportionallyWhenConstrained() {
        val fitted = calculateFittedPreviewSize(
            widgetSize = DpSize(320.dp, 100.dp),
            maxAvailableWidth = 240.dp,
        )

        assertEquals(240f, fitted.width.value, 0.01f)
        assertEquals(75f, fitted.height.value, 0.01f)
    }

    @Test
    fun calculateFittedPreviewSize_doesNotUpscaleWhenRoomIsAmple() {
        val fitted = calculateFittedPreviewSize(
            widgetSize = DpSize(220.dp, 220.dp),
            maxAvailableWidth = 400.dp,
        )

        assertEquals(220f, fitted.width.value, 0.01f)
        assertEquals(220f, fitted.height.value, 0.01f)
    }

    @Test
    fun calculatePreviewScale_returnsClampedScale() {
        assertEquals(
            0.75f,
            calculatePreviewScale(DpSize(320.dp, 100.dp), maxAvailableWidth = 240.dp),
            0.001f,
        )
        assertEquals(
            1.0f,
            calculatePreviewScale(DpSize(220.dp, 220.dp), maxAvailableWidth = 400.dp),
            0.001f,
        )
        assertEquals(
            0f,
            calculatePreviewScale(DpSize.Zero, maxAvailableWidth = 240.dp),
            0.001f,
        )
    }

    @Test
    fun resolveLocationZoneId_parsesValidAndFallsBackOnInvalid() {
        assertEquals(ZoneId.of("Asia/Riyadh"), resolveLocationZoneId("Asia/Riyadh"))
        assertEquals(ZoneId.systemDefault(), resolveLocationZoneId("Invalid/Timezone"))
    }

    @Test
    fun resolveWidgetPrayerNameResId_returnsJumuahForDhuhrOnFriday() {
        val friday = LocalDate.of(2026, 12, 4)
        val thursday = LocalDate.of(2026, 12, 3)

        assertEquals(R.string.prayer_jumuah, resolveWidgetPrayerNameResId(PrayerType.DHUHR, friday))
        assertEquals(R.string.prayer_dhuhr, resolveWidgetPrayerNameResId(PrayerType.DHUHR, thursday))
        assertEquals(R.string.prayer_fajr, resolveWidgetPrayerNameResId(PrayerType.FAJR, friday))
    }
}
