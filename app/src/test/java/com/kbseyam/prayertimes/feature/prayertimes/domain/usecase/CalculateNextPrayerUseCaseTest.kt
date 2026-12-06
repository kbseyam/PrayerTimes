package com.kbseyam.prayertimes.feature.prayertimes.domain.usecase

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class CalculateNextPrayerUseCaseTest {

    private val useCase = CalculateNextPrayerUseCase()

    @Test
    fun `invoke correctly identifies next and current prayer`() {
        val baseInstant = Instant.parse("2026-11-14T12:00:00Z")
        val fajrInstant = Instant.parse("2026-11-14T05:00:00Z")
        val dhuhrInstant = Instant.parse("2026-11-14T11:45:00Z")
        val asrInstant = Instant.parse("2026-11-14T15:00:00Z")

        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 14),
            hijrahDate = null,
            hijriDateFormatted = "15 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, fajrInstant, LocalTime.of(5, 0)),
                PrayerItem(PrayerType.DHUHR, dhuhrInstant, LocalTime.of(11, 45)),
                PrayerItem(PrayerType.ASR, asrInstant, LocalTime.of(15, 0)),
            ),
            nextPrayer = null,
            currentPrayer = null,
            timeRemainingToNext = null,
            locationData = LocationData.MAKKAH_DEFAULT,
        )

        val updated = useCase(schedule, referenceInstant = baseInstant)

        assertNotNull(updated.nextPrayer)
        assertEquals(PrayerType.ASR, updated.nextPrayer?.type)
        assertTrue(updated.nextPrayer?.isNext == true)

        assertNotNull(updated.currentPrayer)
        assertEquals(PrayerType.DHUHR, updated.currentPrayer?.type)
        assertTrue(updated.currentPrayer?.isCurrent == true)

        assertEquals(Duration.ofHours(3), updated.timeRemainingToNext)
    }

    @Test
    fun `invoke returns null nextPrayer and currentPrayer when schedule date is not today`() {
        val baseInstant = Instant.parse("2026-11-14T12:00:00Z")
        val tomorrowFajr = Instant.parse("2026-11-15T05:00:00Z")

        val tomorrowSchedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 15),
            hijrahDate = null,
            hijriDateFormatted = "16 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, tomorrowFajr, LocalTime.of(5, 0)),
            ),
            nextPrayer = null,
            currentPrayer = null,
            timeRemainingToNext = null,
            locationData = LocationData.MAKKAH_DEFAULT,
            nextDayFajr = PrayerItem(PrayerType.FAJR, tomorrowFajr.plusSeconds(86400), LocalTime.of(5, 1)),
        )

        val updated = useCase(tomorrowSchedule, referenceInstant = baseInstant)

        org.junit.Assert.assertNull(updated.nextPrayer)
        org.junit.Assert.assertNull(updated.currentPrayer)
        org.junit.Assert.assertNull(updated.timeRemainingToNext)
        org.junit.Assert.assertNull(updated.nextDayFajr)
        assertTrue(updated.prayers.none { it.isNext || it.isCurrent })
    }

    @Test
    fun `invoke preserves yesterday Isha and evaluates today Fajr when post-midnight`() {
        val midnightInstant = Instant.parse("2026-11-14T01:00:00Z")
        val fajrInstant = Instant.parse("2026-11-14T04:30:00Z")
        val yesterdayIshaInstant = Instant.parse("2026-11-13T20:00:00Z")

        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 14),
            hijrahDate = null,
            hijriDateFormatted = "15 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, fajrInstant, LocalTime.of(4, 30)),
            ),
            nextPrayer = null,
            currentPrayer = PrayerItem(PrayerType.ISHA, yesterdayIshaInstant, LocalTime.of(20, 0), isCurrent = true),
            timeRemainingToNext = null,
            locationData = LocationData.MAKKAH_DEFAULT.copy(timeZoneId = "UTC"),
        )

        val updated = useCase(schedule, referenceInstant = midnightInstant)

        assertNotNull(updated.nextPrayer)
        assertEquals(PrayerType.FAJR, updated.nextPrayer?.type)
        assertEquals(Duration.ofMinutes(210), updated.timeRemainingToNext)

        assertNotNull(updated.currentPrayer)
        assertEquals(PrayerType.ISHA, updated.currentPrayer?.type)
    }

    @Test
    fun `invoke preserves tomorrow Fajr when after today Isha`() {
        val lateNightInstant = Instant.parse("2026-11-14T22:00:00Z")
        val ishaInstant = Instant.parse("2026-11-14T19:30:00Z")
        val tomorrowFajrInstant = Instant.parse("2026-11-15T04:30:00Z")

        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 14),
            hijrahDate = null,
            hijriDateFormatted = "15 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.ISHA, ishaInstant, LocalTime.of(19, 30)),
            ),
            nextPrayer = PrayerItem(PrayerType.FAJR, tomorrowFajrInstant, LocalTime.of(4, 30), isNext = true),
            currentPrayer = null,
            timeRemainingToNext = null,
            locationData = LocationData.MAKKAH_DEFAULT.copy(timeZoneId = "UTC"),
        )

        val updated = useCase(schedule, referenceInstant = lateNightInstant)

        assertNotNull(updated.nextPrayer)
        assertEquals(PrayerType.FAJR, updated.nextPrayer?.type)
        assertEquals(Duration.ofHours(6).plusMinutes(30), updated.timeRemainingToNext)
        assertEquals(PrayerType.ISHA, updated.currentPrayer?.type)
    }

    @Test
    fun `invoke clears currentPrayer between sunrise and dhuhr because sunrise is not a prayer`() {
        val midMorningInstant = Instant.parse("2026-11-14T08:00:00Z")
        val fajrInstant = Instant.parse("2026-11-14T05:00:00Z")
        val sunriseInstant = Instant.parse("2026-11-14T06:20:00Z")
        val dhuhrInstant = Instant.parse("2026-11-14T12:15:00Z")

        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 14),
            hijrahDate = null,
            hijriDateFormatted = "15 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, fajrInstant, LocalTime.of(5, 0)),
                PrayerItem(PrayerType.SUNRISE, sunriseInstant, LocalTime.of(6, 20)),
                PrayerItem(PrayerType.DHUHR, dhuhrInstant, LocalTime.of(12, 15)),
            ),
            nextPrayer = null,
            currentPrayer = null,
            timeRemainingToNext = null,
            locationData = LocationData.MAKKAH_DEFAULT.copy(timeZoneId = "UTC"),
        )

        val updated = useCase(schedule, referenceInstant = midMorningInstant)

        assertEquals(PrayerType.DHUHR, updated.nextPrayer?.type)
        org.junit.Assert.assertNull(updated.currentPrayer)
        assertTrue(updated.prayers.none { it.isCurrent })
    }

    @Test
    fun `invoke keeps fajr current and marks sunrise next between fajr and sunrise`() {
        val afterFajrInstant = Instant.parse("2026-11-14T05:30:00Z")
        val fajrInstant = Instant.parse("2026-11-14T05:00:00Z")
        val sunriseInstant = Instant.parse("2026-11-14T06:20:00Z")
        val dhuhrInstant = Instant.parse("2026-11-14T12:15:00Z")

        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 14),
            hijrahDate = null,
            hijriDateFormatted = "15 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.FAJR, fajrInstant, LocalTime.of(5, 0)),
                PrayerItem(PrayerType.SUNRISE, sunriseInstant, LocalTime.of(6, 20)),
                PrayerItem(PrayerType.DHUHR, dhuhrInstant, LocalTime.of(12, 15)),
            ),
            nextPrayer = null,
            currentPrayer = null,
            timeRemainingToNext = null,
            locationData = LocationData.MAKKAH_DEFAULT.copy(timeZoneId = "UTC"),
        )

        val updated = useCase(schedule, referenceInstant = afterFajrInstant)

        assertEquals(PrayerType.SUNRISE, updated.nextPrayer?.type)
        assertEquals(PrayerType.FAJR, updated.currentPrayer?.type)
        assertTrue(updated.currentPrayer?.isCurrent == true)
    }

    @Test
    fun `invoke transitions to nextDayFajr when isha passes`() {
        val afterIshaInstant = Instant.parse("2026-11-14T20:00:00Z")
        val ishaInstant = Instant.parse("2026-11-14T19:30:00Z")
        val tomorrowFajrInstant = Instant.parse("2026-11-15T04:30:00Z")

        val schedule = DailyPrayerSchedule(
            date = LocalDate.of(2026, 11, 14),
            hijrahDate = null,
            hijriDateFormatted = "15 Jumada al-Awwal 1448 AH",
            prayers = listOf(
                PrayerItem(PrayerType.ISHA, ishaInstant, LocalTime.of(19, 30), isNext = true),
            ),
            nextPrayer = PrayerItem(PrayerType.ISHA, ishaInstant, LocalTime.of(19, 30), isNext = true),
            currentPrayer = null,
            timeRemainingToNext = Duration.ofMinutes(30),
            locationData = LocationData.MAKKAH_DEFAULT.copy(timeZoneId = "UTC"),
            nextDayFajr = PrayerItem(PrayerType.FAJR, tomorrowFajrInstant, LocalTime.of(4, 30)),
        )

        val updated = useCase(schedule, referenceInstant = afterIshaInstant)

        assertNotNull(updated.nextPrayer)
        assertEquals(PrayerType.FAJR, updated.nextPrayer?.type)
        assertTrue(updated.nextPrayer?.isNext == true)
        assertEquals(tomorrowFajrInstant, updated.nextPrayer?.instant)
        assertEquals(Duration.ofHours(8).plusMinutes(30), updated.timeRemainingToNext)
        assertEquals(PrayerType.ISHA, updated.currentPrayer?.type)
        assertTrue(updated.currentPrayer?.isCurrent == true)
    }
}
