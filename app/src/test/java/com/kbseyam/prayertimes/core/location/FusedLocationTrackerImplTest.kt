package com.kbseyam.prayertimes.core.location

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class FusedLocationTrackerImplTest {

    @Test
    fun `resolveAutoGpsTimeZoneId prefers valid device timezone over nearest city timezone`() {
        val resolved = FusedLocationTrackerImpl.resolveAutoGpsTimeZoneId(
            deviceTimeZoneId = "Asia/Dubai",
            nearestCityTimezone = "Asia/Muscat",
        )

        assertEquals("Asia/Dubai", resolved)
    }

    @Test
    fun `resolveAutoGpsTimeZoneId falls back to nearest city timezone when device timezone is invalid`() {
        val resolved = FusedLocationTrackerImpl.resolveAutoGpsTimeZoneId(
            deviceTimeZoneId = "Invalid/Zone",
            nearestCityTimezone = "Asia/Riyadh",
        )

        assertEquals("Asia/Riyadh", resolved)
    }

    @Test
    fun `resolveAutoGpsTimeZoneId falls back to system default when both are invalid`() {
        val expectedSystemZone = ZoneId.systemDefault().id
        val resolved = FusedLocationTrackerImpl.resolveAutoGpsTimeZoneId(
            deviceTimeZoneId = "",
            nearestCityTimezone = "Not/A/Zone",
        )

        assertEquals(expectedSystemZone, resolved)
    }
}
