package com.kbseyam.prayertimes.core.model

import java.time.Duration
import java.time.LocalDate

data class DailyPrayerSchedule(
    val date: LocalDate,
    val hijriDateFormatted: String,
    val prayers: List<PrayerItem>,
    val nextPrayer: PrayerItem?,
    val currentPrayer: PrayerItem?,
    val timeRemainingToNext: Duration?,
    val locationData: LocationData
)
