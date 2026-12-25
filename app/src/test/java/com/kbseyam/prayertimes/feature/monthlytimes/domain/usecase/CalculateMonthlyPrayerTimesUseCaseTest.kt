package com.kbseyam.prayertimes.feature.monthlytimes.domain.usecase

import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.HijriYearMonth
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoField

class CalculateMonthlyPrayerTimesUseCaseTest {

    private val hijriOffsetProvider = HijriOffsetProvider()
    private val prayerCalculator = PrayerCalculator(hijriOffsetProvider)
    private val useCase = CalculateMonthlyPrayerTimesUseCase(
        prayerCalculator = prayerCalculator,
        hijriOffsetProvider = hijriOffsetProvider,
    )

    private val makkah = LocationData(
        latitude = 21.4225,
        longitude = 39.8262,
        cityName = "Makkah",
        countryName = "Saudi Arabia",
        timeZoneId = "Asia/Riyadh",
        countryCode = "SA",
    )

    private val defaultConfig = CalculationConfig(
        method = CalculationMethod.UMM_AL_QURA,
        hijriOffsetDays = 0,
    )

    @Test
    fun `forGregorianMonth generates expected day count and leap year handling`() {
        val referenceInstant = Instant.parse("2026-12-25T09:00:00Z")

        val dec2026 = useCase.forGregorianMonth(YearMonth.of(2026, 12), makkah, defaultConfig, referenceInstant)
        val feb2026 = useCase.forGregorianMonth(YearMonth.of(2026, 2), makkah, defaultConfig, referenceInstant)
        val feb2024 = useCase.forGregorianMonth(YearMonth.of(2024, 2), makkah, defaultConfig, referenceInstant)

        assertEquals(MonthlyCalendarMode.GREGORIAN, dec2026.calendarMode)
        assertEquals(31, dec2026.days.size)
        assertEquals(28, feb2026.days.size)
        assertEquals(29, feb2024.days.size)
    }

    @Test
    fun `forGregorianMonth marks today and fridays accurately`() {
        // 2026-12-25 is a Friday in Asia/Riyadh (UTC+3)
        val referenceInstant = Instant.parse("2026-12-24T22:00:00Z") // 2026-12-25 01:00 in Riyadh
        val table = useCase.forGregorianMonth(YearMonth.of(2026, 12), makkah, defaultConfig, referenceInstant)

        val todayRows = table.days.filter { it.isToday }
        assertEquals(1, todayRows.size)
        assertEquals(LocalDate.of(2026, 12, 25), todayRows.single().gregorianDate)
        assertTrue(todayRows.single().isFriday)

        val expectedFridays = table.days.filter { it.gregorianDate.dayOfWeek == DayOfWeek.FRIDAY }.size
        val flaggedFridays = table.days.count { it.isFriday }
        assertEquals(expectedFridays, flaggedFridays)
        assertTrue(table.days.all { it.fajr != null && it.maghrib != null && it.isha != null })
    }

    @Test
    fun `forHijriMonth respects hijriOffsetDays round trip`() {
        val referenceInstant = Instant.parse("2026-12-25T09:00:00Z")
        val offsetConfig = defaultConfig.copy(hijriOffsetDays = 2)
        val targetHijriMonth = HijriYearMonth(year = 1448, month = 7) // Rajab 1448

        val table = useCase.forHijriMonth(targetHijriMonth, makkah, offsetConfig, referenceInstant)

        assertEquals(MonthlyCalendarMode.HIJRI, table.calendarMode)
        assertEquals(targetHijriMonth, table.hijriMonth)
        assertTrue(table.days.size in 29..30)
        table.days.forEach { row ->
            val recomputedHijrah = hijriOffsetProvider.getHijrahDate(row.gregorianDate, offsetConfig.hijriOffsetDays)
            assertEquals(recomputedHijrah[ChronoField.YEAR], row.hijrahDate[ChronoField.YEAR])
            assertEquals(recomputedHijrah[ChronoField.MONTH_OF_YEAR], row.hijrahDate[ChronoField.MONTH_OF_YEAR])
            assertEquals(recomputedHijrah[ChronoField.DAY_OF_MONTH], row.hijrahDate[ChronoField.DAY_OF_MONTH])
            assertNotNull(row.fajr)
        }
    }

    @Test
    fun `stepHijriMonth crosses year boundaries cleanly`() {
        val dhulHijjah = HijriYearMonth(year = 1447, month = 12)
        val next = useCase.stepHijriMonth(dhulHijjah, 1L)
        assertEquals(HijriYearMonth(year = 1448, month = 1), next)

        val back = useCase.stepHijriMonth(next, -1L)
        assertEquals(dhulHijjah, back)
    }

    @Test
    fun `forGregorianMonth matches prayerCalculator schedule times`() {
        val referenceInstant = Instant.parse("2026-12-25T09:00:00Z")
        val table = useCase.forGregorianMonth(YearMonth.of(2026, 12), makkah, defaultConfig, referenceInstant)
        val day15 = table.days.first { it.gregorianDate == LocalDate.of(2026, 12, 15) }
        val directSchedule = prayerCalculator.calculateSchedule(
            date = LocalDate.of(2026, 12, 15),
            locationData = makkah,
            config = defaultConfig,
            referenceInstant = referenceInstant,
        )
        val directByType = directSchedule.prayers.associate { it.type to it.localTime }

        assertEquals(directByType[com.kbseyam.prayertimes.core.model.PrayerType.FAJR], day15.fajr)
        assertEquals(directByType[com.kbseyam.prayertimes.core.model.PrayerType.SUNRISE], day15.sunrise)
        assertEquals(directByType[com.kbseyam.prayertimes.core.model.PrayerType.DHUHR], day15.dhuhr)
        assertEquals(directByType[com.kbseyam.prayertimes.core.model.PrayerType.ASR], day15.asr)
        assertEquals(directByType[com.kbseyam.prayertimes.core.model.PrayerType.MAGHRIB], day15.maghrib)
        assertEquals(directByType[com.kbseyam.prayertimes.core.model.PrayerType.ISHA], day15.isha)
    }
}
