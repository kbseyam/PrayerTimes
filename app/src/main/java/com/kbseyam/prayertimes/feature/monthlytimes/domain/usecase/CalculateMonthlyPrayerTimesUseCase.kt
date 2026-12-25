package com.kbseyam.prayertimes.feature.monthlytimes.domain.usecase

import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.HijriYearMonth
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerDayRow
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerTable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class CalculateMonthlyPrayerTimesUseCase @Inject constructor(
    private val prayerCalculator: PrayerCalculator,
    private val hijriOffsetProvider: HijriOffsetProvider,
) {
    fun forGregorianMonth(
        yearMonth: YearMonth,
        locationData: LocationData,
        config: CalculationConfig,
        referenceInstant: Instant,
    ): MonthlyPrayerTable {
        val zoneId = locationData.getZoneId()
        val cityToday = referenceInstant.atZone(zoneId).toLocalDate()
        val daysCount = yearMonth.lengthOfMonth()

        val rows = (1..daysCount).map { day ->
            val gregorianDate = yearMonth.atDay(day)
            buildDayRow(
                gregorianDate = gregorianDate,
                hijrahDate = hijriOffsetProvider.getHijrahDate(gregorianDate, config.hijriOffsetDays),
                locationData = locationData,
                config = config,
                referenceInstant = referenceInstant,
                cityToday = cityToday,
            )
        }

        val firstHijrah = rows.first().hijrahDate
        val lastHijrah = rows.last().hijrahDate
        val representativeHijrah = rows.firstOrNull { it.isToday }?.hijrahDate
            ?: rows[daysCount / 2].hijrahDate

        return MonthlyPrayerTable(
            calendarMode = MonthlyCalendarMode.GREGORIAN,
            gregorianMonth = yearMonth,
            hijriMonth = HijriYearMonth.from(representativeHijrah),
            firstDayHijrah = firstHijrah,
            lastDayHijrah = lastHijrah,
            locationData = locationData,
            calculationConfig = config,
            cityToday = cityToday,
            days = rows,
        )
    }

    fun forHijriMonth(
        hijriMonth: HijriYearMonth,
        locationData: LocationData,
        config: CalculationConfig,
        referenceInstant: Instant,
    ): MonthlyPrayerTable {
        val zoneId = locationData.getZoneId()
        val cityToday = referenceInstant.atZone(zoneId).toLocalDate()
        val firstHijrah = HijrahChronology.INSTANCE.date(hijriMonth.year, hijriMonth.month, 1)
        val daysCount = firstHijrah.lengthOfMonth()

        val rows = (0 until daysCount).map { offset ->
            val hijrahDate = firstHijrah.plus(offset.toLong(), ChronoUnit.DAYS) as HijrahDate
            val gregorianDate = LocalDate.from(hijrahDate).minusDays(config.hijriOffsetDays.toLong())
            buildDayRow(
                gregorianDate = gregorianDate,
                hijrahDate = hijrahDate,
                locationData = locationData,
                config = config,
                referenceInstant = referenceInstant,
                cityToday = cityToday,
            )
        }

        val lastHijrah = rows.last().hijrahDate
        val representativeGregorian = rows.firstOrNull { it.isToday }?.gregorianDate
            ?: rows[daysCount / 2].gregorianDate

        return MonthlyPrayerTable(
            calendarMode = MonthlyCalendarMode.HIJRI,
            gregorianMonth = YearMonth.from(representativeGregorian),
            hijriMonth = hijriMonth,
            firstDayHijrah = firstHijrah,
            lastDayHijrah = lastHijrah,
            locationData = locationData,
            calculationConfig = config,
            cityToday = cityToday,
            days = rows,
        )
    }

    fun stepHijriMonth(current: HijriYearMonth, deltaMonths: Long): HijriYearMonth {
        val firstDay = HijrahChronology.INSTANCE.date(current.year, current.month, 1)
        val shifted = if (deltaMonths >= 0L) {
            var cursor = firstDay
            repeat(deltaMonths.toInt()) {
                cursor = cursor.plus(cursor.lengthOfMonth().toLong(), ChronoUnit.DAYS) as HijrahDate
            }
            cursor
        } else {
            var cursor = firstDay
            repeat((-deltaMonths).toInt()) {
                cursor = cursor.minus(1L, ChronoUnit.DAYS) as HijrahDate
            }
            HijrahChronology.INSTANCE.date(
                HijriYearMonth.from(cursor).year,
                HijriYearMonth.from(cursor).month,
                1,
            )
        }
        return HijriYearMonth.from(shifted)
    }

    fun hijriMonthForDate(date: LocalDate, hijriOffsetDays: Int): HijriYearMonth {
        val hijrahDate = hijriOffsetProvider.getHijrahDate(date, hijriOffsetDays)
        return HijriYearMonth.from(hijrahDate)
    }

    private fun buildDayRow(
        gregorianDate: LocalDate,
        hijrahDate: HijrahDate,
        locationData: LocationData,
        config: CalculationConfig,
        referenceInstant: Instant,
        cityToday: LocalDate,
    ): MonthlyPrayerDayRow {
        val schedule = prayerCalculator.calculateSchedule(
            date = gregorianDate,
            locationData = locationData,
            config = config,
            referenceInstant = referenceInstant,
        )
        val timesByType = schedule.prayers.associate { it.type to it.localTime }
        return MonthlyPrayerDayRow(
            gregorianDate = gregorianDate,
            hijrahDate = hijrahDate,
            fajr = timesByType[PrayerType.FAJR],
            sunrise = timesByType[PrayerType.SUNRISE],
            dhuhr = timesByType[PrayerType.DHUHR],
            asr = timesByType[PrayerType.ASR],
            maghrib = timesByType[PrayerType.MAGHRIB],
            isha = timesByType[PrayerType.ISHA],
            isToday = gregorianDate == cityToday,
            isFriday = gregorianDate.dayOfWeek == DayOfWeek.FRIDAY,
        )
    }
}
