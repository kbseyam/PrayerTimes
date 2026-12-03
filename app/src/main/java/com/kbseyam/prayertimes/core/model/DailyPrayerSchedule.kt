package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable
import java.time.Duration
import java.time.LocalDate
import java.time.chrono.HijrahDate

@Immutable
data class DailyPrayerSchedule(
    val date: LocalDate,
    val hijrahDate: HijrahDate?,
    val hijriDateFormatted: String,
    val prayers: List<PrayerItem>,
    val nextPrayer: PrayerItem?,
    val currentPrayer: PrayerItem?,
    val timeRemainingToNext: Duration?,
    val locationData: LocationData,
    val nextDayFajr: PrayerItem? = null,
)
