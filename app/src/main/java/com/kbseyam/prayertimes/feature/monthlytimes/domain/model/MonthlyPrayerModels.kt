package com.kbseyam.prayertimes.feature.monthlytimes.domain.model

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerType
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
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
) {
    companion object {
        fun from(date: HijrahDate): HijriYearMonth = HijriYearMonth(
            year = date[ChronoField.YEAR],
            month = date[ChronoField.MONTH_OF_YEAR],
        )
    }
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
}
