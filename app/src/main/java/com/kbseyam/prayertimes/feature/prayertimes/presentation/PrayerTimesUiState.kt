package com.kbseyam.prayertimes.feature.prayertimes.presentation

import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule

data class PrayerTimesUiState(
    val schedule: DailyPrayerSchedule? = null,
    val isLoadingLocation: Boolean = false,
    val userErrorMessage: String? = null,
    val use24HourFormat: Boolean = false,
)
