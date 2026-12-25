package com.kbseyam.prayertimes.core.prayer

import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class PrayerCalculatorTest {

    private val calculator = PrayerCalculator(HijriOffsetProvider())

    @Test
    fun `calculateSchedule populates nextDayFajr when date is today`() {
        val location = LocationData.MAKKAH_DEFAULT
        val zoneId = ZoneId.of(location.timeZoneId)
        val today = LocalDate.of(2026, 12, 3)
        val middayToday = today.atTime(12, 0).atZone(zoneId).toInstant()

        val todaySchedule = calculator.calculateSchedule(
            date = today,
            locationData = location,
            config = CalculationConfig(),
            referenceInstant = middayToday,
        )
        val tomorrowSchedule = calculator.calculateSchedule(
            date = today.plusDays(1),
            locationData = location,
            config = CalculationConfig(),
            referenceInstant = middayToday,
        )

        val expectedTomorrowFajr = tomorrowSchedule.prayers.first { it.type == PrayerType.FAJR }
        assertNotNull(todaySchedule.nextDayFajr)
        assertEquals(PrayerType.FAJR, todaySchedule.nextDayFajr?.type)
        assertEquals(
            expectedTomorrowFajr.instant.truncatedTo(ChronoUnit.SECONDS),
            todaySchedule.nextDayFajr?.instant?.truncatedTo(ChronoUnit.SECONDS),
        )
        assertEquals(
            expectedTomorrowFajr.localTime.truncatedTo(ChronoUnit.SECONDS),
            todaySchedule.nextDayFajr?.localTime?.truncatedTo(ChronoUnit.SECONDS),
        )
        assertFalse(todaySchedule.nextDayFajr?.isNext == true)
    }

    @Test
    fun `calculateSchedule sets nextDayFajr to null when date is not today`() {
        val location = LocationData.MAKKAH_DEFAULT
        val zoneId = ZoneId.of(location.timeZoneId)
        val today = LocalDate.of(2026, 12, 3)
        val middayToday = today.atTime(12, 0).atZone(zoneId).toInstant()

        val tomorrowSchedule = calculator.calculateSchedule(
            date = today.plusDays(1),
            locationData = location,
            config = CalculationConfig(),
            referenceInstant = middayToday,
        )
        val yesterdaySchedule = calculator.calculateSchedule(
            date = today.minusDays(1),
            locationData = location,
            config = CalculationConfig(),
            referenceInstant = middayToday,
        )

        assertNull(tomorrowSchedule.nextDayFajr)
        assertNull(yesterdaySchedule.nextDayFajr)
    }

    @Test
    fun `calculateSchedule applies fajr adjustment to nextDayFajr`() {
        val location = LocationData.MAKKAH_DEFAULT
        val zoneId = ZoneId.of(location.timeZoneId)
        val today = LocalDate.of(2026, 12, 3)
        val middayToday = today.atTime(12, 0).atZone(zoneId).toInstant()

        val baseSchedule = calculator.calculateSchedule(
            date = today,
            locationData = location,
            config = CalculationConfig(fajrAdjustmentMinutes = 0),
            referenceInstant = middayToday,
        )
        val adjustedSchedule = calculator.calculateSchedule(
            date = today,
            locationData = location,
            config = CalculationConfig(fajrAdjustmentMinutes = 5),
            referenceInstant = middayToday,
        )

        assertNotNull(baseSchedule.nextDayFajr)
        assertNotNull(adjustedSchedule.nextDayFajr)
        assertEquals(
            baseSchedule.nextDayFajr!!.instant.truncatedTo(ChronoUnit.SECONDS).plusSeconds(300),
            adjustedSchedule.nextDayFajr!!.instant.truncatedTo(ChronoUnit.SECONDS),
        )
    }

    @Test
    fun `turkey method applies diyanet method adjustments`() {
        val istanbul = LocationData(
            latitude = 41.0082,
            longitude = 28.9784,
            cityName = "Istanbul",
            countryName = "Turkey",
            timeZoneId = "Europe/Istanbul",
        )
        val date = LocalDate.of(2026, 6, 15)
        val midday = date.atTime(12, 0).atZone(ZoneId.of(istanbul.timeZoneId)).toInstant()

        val mwlSchedule = calculator.calculateSchedule(
            date = date,
            locationData = istanbul,
            config = CalculationConfig(method = CalculationMethod.MUSLIM_WORLD_LEAGUE),
            referenceInstant = midday,
        )
        val turkeySchedule = calculator.calculateSchedule(
            date = date,
            locationData = istanbul,
            config = CalculationConfig(method = CalculationMethod.TURKEY),
            referenceInstant = midday,
        )

        val mwlByType = mwlSchedule.prayers.associateBy { it.type }
        val turkeyByType = turkeySchedule.prayers.associateBy { it.type }

        // MWL has (0, 0, +1, 0, 0, 0), Turkey Diyanet has (0, -7, +5, +4, +7, 0)
        assertEquals(
            -7L,
            Duration.between(mwlByType.getValue(PrayerType.SUNRISE).instant, turkeyByType.getValue(PrayerType.SUNRISE).instant).toMinutes(),
        )
        assertEquals(
            4L,
            Duration.between(mwlByType.getValue(PrayerType.DHUHR).instant, turkeyByType.getValue(PrayerType.DHUHR).instant).toMinutes(),
        )
        assertEquals(
            4L,
            Duration.between(mwlByType.getValue(PrayerType.ASR).instant, turkeyByType.getValue(PrayerType.ASR).instant).toMinutes(),
        )
        assertEquals(
            7L,
            Duration.between(mwlByType.getValue(PrayerType.MAGHRIB).instant, turkeyByType.getValue(PrayerType.MAGHRIB).instant).toMinutes(),
        )
    }

    @Test
    fun `tehran method computes maghrib at 4_5 degrees after sunset`() {
        val tehran = LocationData(
            latitude = 35.6892,
            longitude = 51.3890,
            cityName = "Tehran",
            countryName = "Iran",
            timeZoneId = "Asia/Tehran",
        )
        val date = LocalDate.of(2026, 6, 15)
        val midday = date.atTime(12, 0).atZone(ZoneId.of(tehran.timeZoneId)).toInstant()

        val tehranSchedule = calculator.calculateSchedule(
            date = date,
            locationData = tehran,
            config = CalculationConfig(method = CalculationMethod.TEHRAN),
            referenceInstant = midday,
        )
        val mwlSchedule = calculator.calculateSchedule(
            date = date,
            locationData = tehran,
            config = CalculationConfig(method = CalculationMethod.MUSLIM_WORLD_LEAGUE),
            referenceInstant = midday,
        )

        val tehranMaghrib = tehranSchedule.prayers.first { it.type == PrayerType.MAGHRIB }.instant
        val sunsetMaghrib = mwlSchedule.prayers.first { it.type == PrayerType.MAGHRIB }.instant
        val diffMinutes = Duration.between(sunsetMaghrib, tehranMaghrib).toMinutes()

        assertTrue("Expected Tehran Maghrib to be ~15-25 min after sunset, was $diffMinutes", diffMinutes in 14L..30L)
    }

    @Test
    fun `polar coordinates do not throw IllegalStateException`() {
        val tromso = LocationData(
            latitude = 69.6492,
            longitude = 18.9553,
            cityName = "Tromso",
            countryName = "Norway",
            timeZoneId = "Europe/Oslo",
        )
        val summerSolstice = LocalDate.of(2026, 6, 21)
        val midday = summerSolstice.atTime(12, 0).atZone(ZoneId.of(tromso.timeZoneId)).toInstant()

        val schedule = calculator.calculateSchedule(
            date = summerSolstice,
            locationData = tromso,
            config = CalculationConfig(
                method = CalculationMethod.TEHRAN,
                highLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
            ),
            referenceInstant = midday,
        )

        assertNotNull(schedule)
    }

    @Test
    fun `Friday Dhuhr uses isJumuahNotificationEnabled independently from Dhuhr toggle`() {
        val thursday = LocalDate.of(2026, 12, 3)
        val friday = LocalDate.of(2026, 12, 4)
        val location = LocationData.MAKKAH_DEFAULT

        val thursdayDisabledDhuhr = calculator.calculateSchedule(
            date = thursday,
            locationData = location,
            config = CalculationConfig(),
            disabledPrayerNotifications = setOf(PrayerType.DHUHR),
            isJumuahNotificationEnabled = true,
        )
        val fridayDisabledDhuhrEnabledJumuah = calculator.calculateSchedule(
            date = friday,
            locationData = location,
            config = CalculationConfig(),
            disabledPrayerNotifications = setOf(PrayerType.DHUHR),
            isJumuahNotificationEnabled = true,
        )
        val fridayEnabledDhuhrDisabledJumuah = calculator.calculateSchedule(
            date = friday,
            locationData = location,
            config = CalculationConfig(),
            disabledPrayerNotifications = emptySet(),
            isJumuahNotificationEnabled = false,
        )

        assertEquals(false, thursdayDisabledDhuhr.prayers.first { it.type == PrayerType.DHUHR }.isNotificationEnabled)
        assertEquals(true, fridayDisabledDhuhrEnabledJumuah.prayers.first { it.type == PrayerType.DHUHR }.isNotificationEnabled)
        assertEquals(false, fridayEnabledDhuhrDisabledJumuah.prayers.first { it.type == PrayerType.DHUHR }.isNotificationEnabled)
    }

    @Test
    fun `isHighLatitude enforces 48 degree threshold for north and south hemispheres`() {
        assertEquals(false, PrayerCalculator.isHighLatitude(0.0))
        assertEquals(false, PrayerCalculator.isHighLatitude(LocationData.MAKKAH_LATITUDE))
        assertEquals(false, PrayerCalculator.isHighLatitude(47.9999))
        assertEquals(false, PrayerCalculator.isHighLatitude(-47.9999))
        assertEquals(true, PrayerCalculator.isHighLatitude(48.0))
        assertEquals(true, PrayerCalculator.isHighLatitude(-48.0))
        assertEquals(true, PrayerCalculator.isHighLatitude(59.3293))
        assertEquals(true, PrayerCalculator.isHighLatitude(-54.8019))
        assertEquals(true, PrayerCalculator.isHighLatitude(90.0))
        assertEquals(true, PrayerCalculator.isHighLatitude(-90.0))
        assertEquals(false, PrayerCalculator.isHighLatitude(90.1))
        assertEquals(false, PrayerCalculator.isHighLatitude(-90.1))
        assertEquals(false, PrayerCalculator.isHighLatitude(Double.NaN))
    }
}
