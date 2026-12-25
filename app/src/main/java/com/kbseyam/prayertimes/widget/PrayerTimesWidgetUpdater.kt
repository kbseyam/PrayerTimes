package com.kbseyam.prayertimes.widget

import androidx.compose.ui.unit.DpSize
import com.kbseyam.prayertimes.core.data.WidgetRefresher

data class WidgetConfigSnapshot(
    val mode: WidgetThemeMode,
    val cityId: Int?,
    val showCityName: Boolean,
    val showRefreshButton: Boolean,
    val sizes: List<DpSize>,
    val isConfigured: Boolean = false,
)

interface PrayerTimesWidgetUpdater : WidgetRefresher {
    suspend fun loadWidgetConfig(appWidgetId: Int): WidgetConfigSnapshot? = null

    suspend fun updateWidgetConfig(
        appWidgetId: Int,
        mode: WidgetThemeMode,
        cityId: Int?,
        showCityName: Boolean = false,
        showRefreshButton: Boolean = false,
    ): Result<Unit> = Result.success(Unit)
}
