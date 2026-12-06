package com.kbseyam.prayertimes.feature.qibla.domain.usecase

import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.feature.qibla.presentation.components.shortestSignedDeltaDegrees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateQiblaUseCaseTest {

    private val useCase = CalculateQiblaUseCase()

    @Test
    fun `riyadh bearing points southwest around 244 degrees`() {
        val riyadh = LocationData(
            latitude = 24.7136,
            longitude = 46.6753,
            cityName = "Riyadh",
            countryName = "Saudi Arabia",
            timeZoneId = "Asia/Riyadh",
        )

        val result = useCase(riyadh)

        assertTrue("Expected bearing ~244°, got ${result.bearingDegrees}", result.bearingDegrees in 240.0..248.0)
        assertFalse(result.isAtKaaba)
    }

    @Test
    fun `new york bearing points northeast around 58 degrees`() {
        val newYork = LocationData(
            latitude = 40.7128,
            longitude = -74.0060,
            cityName = "New York",
            countryName = "United States",
            timeZoneId = "America/New_York",
        )

        val result = useCase(newYork)

        assertTrue("Expected bearing ~58°, got ${result.bearingDegrees}", result.bearingDegrees in 55.0..62.0)
        assertFalse(result.isAtKaaba)
    }

    @Test
    fun `makkah default coordinates resolve as at kaaba`() {
        val result = useCase(LocationData.MAKKAH_DEFAULT)

        assertTrue(result.isAtKaaba)
    }

    @Test
    fun `shortest signed delta handles 360 degree wraparound`() {
        val turnRightAcrossZero = shortestSignedDeltaDegrees(currentAzimuth = 350f, targetBearing = 10.0)
        assertEquals(20f, turnRightAcrossZero, 0.01f)

        val turnLeftAcrossZero = shortestSignedDeltaDegrees(currentAzimuth = 10f, targetBearing = 350.0)
        assertEquals(-20f, turnLeftAcrossZero, 0.01f)
    }
}
