package com.kbseyam.prayertimes.feature.citysearch.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class CitySearchRepositoryImplTest {

    @Test
    fun `extractCountryCodeFromLocales returns first valid ISO country`() {
        val locales = listOf(
            Locale.forLanguageTag("ar-EG"),
            Locale.forLanguageTag("en-US"),
        )
        assertEquals("EG", extractCountryCodeFromLocales(locales))
    }

    @Test
    fun `extractCountryCodeFromLocales skips language-only locale and uses fallback system region`() {
        val locales = listOf(
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("en-SA"),
        )
        assertEquals("SA", extractCountryCodeFromLocales(locales))
    }

    @Test
    fun `extractCountryCodeFromLocales skips numeric UN M49 region and returns empty when none`() {
        val withFallback = listOf(
            Locale.forLanguageTag("es-419"),
            Locale.forLanguageTag("en-GB"),
        )
        assertEquals("GB", extractCountryCodeFromLocales(withFallback))

        val noRegion = listOf(
            Locale.forLanguageTag("ar"),
            Locale.forLanguageTag("en"),
        )
        assertEquals("", extractCountryCodeFromLocales(noRegion))
    }
}
