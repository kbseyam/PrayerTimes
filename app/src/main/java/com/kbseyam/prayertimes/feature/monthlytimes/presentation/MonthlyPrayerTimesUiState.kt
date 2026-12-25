package com.kbseyam.prayertimes.feature.monthlytimes.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerTable

@Immutable
sealed interface MonthlyPrayerTimesUiState {
    data object Loading : MonthlyPrayerTimesUiState

    @Immutable
    data class Content(
        val table: MonthlyPrayerTable,
        val scrollToTodayRequestId: Int = 0,
    ) : MonthlyPrayerTimesUiState {
        val calendarMode: MonthlyCalendarMode get() = table.calendarMode
    }

    @Immutable
    data class Error(
        @StringRes val messageResId: Int,
        val canRetry: Boolean = true,
    ) : MonthlyPrayerTimesUiState
}
