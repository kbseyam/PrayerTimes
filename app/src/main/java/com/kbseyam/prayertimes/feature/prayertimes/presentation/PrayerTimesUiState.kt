package com.kbseyam.prayertimes.feature.prayertimes.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import java.time.LocalDate

@Immutable
data class PrayerTimesUiState(
    val schedule: DailyPrayerSchedule? = null,
    val isLoadingLocation: Boolean = false,
    val userErrorMessage: String? = null,
    @StringRes val userErrorResId: Int? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val cityToday: LocalDate = selectedDate,
)
