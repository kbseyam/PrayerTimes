package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class PrayerTimesFormatUtilsTest {

    @Test
    fun `resolveCityLocalDate uses target city timezone rather than system timezone`() {
        val fixedInstant = Instant.parse("2026-12-04T04:14:30Z")

        val riyadhDate = resolveCityLocalDate(
            instant = fixedInstant,
            timeZoneId = "Asia/Riyadh",
            fallbackZoneId = ZoneOffset.UTC,
        )
        val newYorkDate = resolveCityLocalDate(
            instant = fixedInstant,
            timeZoneId = "America/New_York",
            fallbackZoneId = ZoneOffset.UTC,
        )

        assertEquals(LocalDate.of(2026, 12, 4), riyadhDate)
        assertEquals(LocalDate.of(2026, 12, 3), newYorkDate)
    }

    @Test
    fun `resolveCityLocalDate falls back cleanly on invalid or blank timezone`() {
        val fixedInstant = Instant.parse("2026-12-04T04:14:30Z")
        val fallbackZone = ZoneId.of("America/Los_Angeles")

        assertEquals(
            LocalDate.of(2026, 12, 3),
            resolveCityLocalDate(fixedInstant, "", fallbackZone),
        )
        assertEquals(
            LocalDate.of(2026, 12, 3),
            resolveCityLocalDate(fixedInstant, "Invalid/Timezone", fallbackZone),
        )
    }

    @Test
    fun `resolveCityLocalTime uses target city timezone rather than system timezone`() {
        val fixedInstant = Instant.parse("2026-12-04T04:14:30Z")

        val riyadhTime = resolveCityLocalTime(
            instant = fixedInstant,
            timeZoneId = "Asia/Riyadh",
            fallbackZoneId = ZoneOffset.UTC,
        )
        val newYorkTime = resolveCityLocalTime(
            instant = fixedInstant,
            timeZoneId = "America/New_York",
            fallbackZoneId = ZoneOffset.UTC,
        )
        val tokyoTime = resolveCityLocalTime(
            instant = fixedInstant,
            timeZoneId = "Asia/Tokyo",
            fallbackZoneId = ZoneOffset.UTC,
        )

        assertEquals(LocalTime.of(7, 14, 30), riyadhTime)
        assertEquals(LocalTime.of(23, 14, 30), newYorkTime)
        assertEquals(LocalTime.of(13, 14, 30), tokyoTime)
    }

    @Test
    fun `resolveCityLocalTime falls back cleanly on invalid or blank timezone`() {
        val fixedInstant = Instant.parse("2026-12-04T04:14:30Z")
        val fallbackZone = ZoneId.of("Europe/London")

        assertEquals(
            LocalTime.of(4, 14, 30),
            resolveCityLocalTime(fixedInstant, "", fallbackZone),
        )
        assertEquals(
            LocalTime.of(4, 14, 30),
            resolveCityLocalTime(fixedInstant, "Invalid/Timezone", fallbackZone),
        )
    }
}
