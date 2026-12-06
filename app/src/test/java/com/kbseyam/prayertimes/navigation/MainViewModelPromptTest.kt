package com.kbseyam.prayertimes.navigation

import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MainViewModelPromptTest {

    @Test
    fun computePresetPromptState_returnsNullWhenNoPendingPromptCountry() {
        val prefs = UserPreferences(
            pendingPresetPromptCountryCode = null,
        )

        assertNull(MainViewModel.computePresetPromptState(prefs))
    }

    @Test
    fun computePresetPromptState_returnsNullWhenCurrentConfigAlreadyMatchesRecommendedPreset() {
        val prefs = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT.copy(countryCode = "PK"),
            locationData = LocationData(
                latitude = 24.8607,
                longitude = 67.0011,
                cityName = "Karachi",
                countryName = "Pakistan",
                timeZoneId = "Asia/Karachi",
                countryCode = "PK",
            ),
            calculationConfig = CalculationConfig(
                method = CalculationMethod.KARACHI,
                asrJuristic = AsrJuristic.HANAFI,
            ),
            pendingPresetPromptCountryCode = "PK",
        )

        assertNull(MainViewModel.computePresetPromptState(prefs))
    }

    @Test
    fun computePresetPromptState_returnsPromptWhenPendingCountryDiffersFromActiveConfig() {
        val prefs = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT.copy(
                cityNameEn = "Karachi",
                countryCode = "PK",
                latitude = 24.8607,
                longitude = 67.0011,
                timeZoneId = "Asia/Karachi",
            ),
            locationData = LocationData(
                latitude = 24.8607,
                longitude = 67.0011,
                cityName = "Karachi",
                countryName = "Pakistan",
                timeZoneId = "Asia/Karachi",
                countryCode = "PK",
            ),
            calculationConfig = CalculationConfig(
                method = CalculationMethod.UMM_AL_QURA,
                asrJuristic = AsrJuristic.SHAFI,
            ),
            pendingPresetPromptCountryCode = "PK",
        )

        val prompt = MainViewModel.computePresetPromptState(prefs)
        assertNotNull(prompt)
        assertEquals(CalculationMethod.KARACHI, prompt?.recommendedPreset?.method)
        assertEquals(AsrJuristic.HANAFI, prompt?.recommendedPreset?.madhab)
        assertEquals("Karachi", prompt?.locationData?.cityName)
    }

    @Test
    fun computePresetPromptState_fallsBackToPendingCountryCodeWhenUserLocationCountryCodeBlank() {
        val prefs = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT.copy(countryCode = ""),
            locationData = LocationData(
                latitude = 41.0082,
                longitude = 28.9784,
                cityName = "Istanbul",
                countryName = "",
                timeZoneId = "Europe/Istanbul",
                countryCode = "",
            ),
            calculationConfig = CalculationConfig(
                method = CalculationMethod.UMM_AL_QURA,
                asrJuristic = AsrJuristic.SHAFI,
            ),
            pendingPresetPromptCountryCode = "TR",
        )

        val prompt = MainViewModel.computePresetPromptState(prefs)
        assertNotNull(prompt)
        assertEquals(CalculationMethod.TURKEY, prompt?.recommendedPreset?.method)
        assertEquals(AsrJuristic.HANAFI, prompt?.recommendedPreset?.madhab)
    }
}
