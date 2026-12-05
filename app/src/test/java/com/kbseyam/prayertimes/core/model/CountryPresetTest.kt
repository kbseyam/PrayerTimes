package com.kbseyam.prayertimes.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CountryPresetTest {

    @Test
    fun defaultUserPreferences_usesUmmAlQuraAndShafiForMakkahDefault() {
        val defaults = UserPreferences()
        assertEquals(UserLocation.MAKKAH_DEFAULT, defaults.userLocation)
        assertEquals(CalculationMethod.UMM_AL_QURA, defaults.calculationConfig.method)
        assertEquals(AsrJuristic.SHAFI, defaults.calculationConfig.asrJuristic)
    }

    @Test
    fun forCountry_resolvesDefaultMakkahLocationToUmmAlQuraAndShafi() {
        val defaultLocation = UserLocation.MAKKAH_DEFAULT.toLocationData()
        val preset = CountryPreset.forCountry(
            countryName = defaultLocation.countryName,
            countryCode = defaultLocation.countryCode,
        )

        assertEquals(CalculationMethod.UMM_AL_QURA, preset.method)
        assertEquals(AsrJuristic.SHAFI, preset.madhab)
    }

    @Test
    fun forCountry_resolvesKnownCountriesAndFallsBackToMwlShafi() {
        assertEquals(
            CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI),
            CountryPreset.forCountry("", "EG"),
        )
        assertEquals(
            CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI),
            CountryPreset.forCountry("", "PK"),
        )
        assertEquals(
            CountryPreset(CalculationMethod.TURKEY, AsrJuristic.HANAFI),
            CountryPreset.forCountry("Türkiye", ""),
        )
        assertEquals(
            CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.SHAFI),
            CountryPreset.forCountry("United Kingdom", "GB"),
        )
        assertEquals(
            CountryPreset(CalculationMethod.SINGAPORE, AsrJuristic.SHAFI),
            CountryPreset.forCountry("Indonesia", "ID"),
        )
        assertEquals(
            CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI),
            CountryPreset.forCountry("Jordan", "JO"),
        )
        assertEquals(
            CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI),
            CountryPreset.forCountry("Afghanistan", "AF"),
        )
        assertEquals(
            CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.HANAFI),
            CountryPreset.forCountry("Uzbekistan", "UZ"),
        )
    }
}
