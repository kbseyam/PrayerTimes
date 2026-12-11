package com.kbseyam.prayertimes.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CountryDisplayNameCacheTest {

    @Test
    fun `getCachedDisplayCountry resolves and normalizes country code consistently`() {
        val upper = getCachedDisplayCountry("SA", Locale.US)
        val lower = getCachedDisplayCountry(" sa ", Locale.US)
        assertEquals(upper, lower)
        assertTrue(upper.isNotBlank())
    }

    @Test
    fun `getCachedDisplayCountry returns empty string for blank country code`() {
        assertEquals("", getCachedDisplayCountry("   ", Locale.US))
    }
}
