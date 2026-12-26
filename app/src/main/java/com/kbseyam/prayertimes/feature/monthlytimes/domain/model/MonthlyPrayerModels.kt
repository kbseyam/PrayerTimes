package com.kbseyam.prayertimes.feature.monthlytimes.domain.model

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

enum class MonthlyCalendarMode {
    GREGORIAN,
    HIJRI,
}

@Immutable
data class HijriYearMonth(
    val year: Int,
    val month: Int,
) : Comparable<HijriYearMonth> {
    override fun compareTo(other: HijriYearMonth): Int {
        val yearCmp = year.compareTo(other.year)
        return if (yearCmp != 0) yearCmp else month.compareTo(other.month)
    }

    companion object {
        fun from(date: HijrahDate): HijriYearMonth = HijriYearMonth(
            year = date[ChronoField.YEAR],
            month = date[ChronoField.MONTH_OF_YEAR],
        )
    }
}

object MonthlyCalendarBounds {
    const val MIN_GREGORIAN_YEAR = 1900
    const val MAX_GREGORIAN_YEAR = 2100

    val minGregorianMonth: YearMonth = YearMonth.of(MIN_GREGORIAN_YEAR, 1)
    val maxGregorianMonth: YearMonth = YearMonth.of(MAX_GREGORIAN_YEAR, 12)

    fun hijriYearRange(): IntRange {
        val range = HijrahChronology.INSTANCE.range(ChronoField.YEAR)
        val min = range.minimum.toInt().coerceAtLeast(1300)
        val max = range.maximum.toInt().coerceAtMost(1600)
        return if (min < max) min..max else 1302..1600
    }

    fun minHijriMonth(): HijriYearMonth = HijriYearMonth(hijriYearRange().first, 1)
    fun maxHijriMonth(): HijriYearMonth = HijriYearMonth(hijriYearRange().last, 12)
}

@Immutable
data class MonthlyPrayerDayRow(
    val gregorianDate: LocalDate,
    val hijrahDate: HijrahDate,
    val fajr: LocalTime?,
    val sunrise: LocalTime?,
    val dhuhr: LocalTime?,
    val asr: LocalTime?,
    val maghrib: LocalTime?,
    val isha: LocalTime?,
    val isToday: Boolean,
    val isFriday: Boolean,
) {
    fun timeFor(type: PrayerType): LocalTime? = when (type) {
        PrayerType.FAJR -> fajr
        PrayerType.SUNRISE -> sunrise
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }
}

@Immutable
data class MonthlyPrayerTable(
    val calendarMode: MonthlyCalendarMode,
    val gregorianMonth: YearMonth,
    val hijriMonth: HijriYearMonth,
    val firstDayHijrah: HijrahDate,
    val lastDayHijrah: HijrahDate,
    val locationData: LocationData,
    val calculationConfig: CalculationConfig,
    val cityToday: LocalDate,
    val days: List<MonthlyPrayerDayRow>,
) {
    val containsToday: Boolean
        get() = days.any { it.isToday }

    val canGoPreviousMonth: Boolean
        get() = when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> gregorianMonth > MonthlyCalendarBounds.minGregorianMonth
            MonthlyCalendarMode.HIJRI -> hijriMonth > MonthlyCalendarBounds.minHijriMonth()
        }

    val canGoNextMonth: Boolean
        get() = when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> gregorianMonth < MonthlyCalendarBounds.maxGregorianMonth
            MonthlyCalendarMode.HIJRI -> hijriMonth < MonthlyCalendarBounds.maxHijriMonth()
        }
}
