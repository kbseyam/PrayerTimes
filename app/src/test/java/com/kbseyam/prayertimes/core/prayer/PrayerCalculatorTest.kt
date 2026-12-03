package com.kbseyam.prayertimes.core.prayer

import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoUnit

class PrayerCalculatorTest {

    private val fakeHijriOffsetProvider = object : HijriOffsetProvider {
        override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
            return HijrahDate.from(localDate.plusDays(offsetDays.toLong()))
        }

        override fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int): String {
            return "15 Ramadan 1447 AH"
        }
    }

    private val calculator = PrayerCalculator(fakeHijriOffsetProvider)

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
}
