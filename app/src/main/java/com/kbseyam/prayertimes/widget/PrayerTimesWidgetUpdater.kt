package com.kbseyam.prayertimes.widget

import com.kbseyam.prayertimes.core.data.WidgetRefresher

interface PrayerTimesWidgetUpdater : WidgetRefresher {
    suspend fun updateWidgetConfig(
        appWidgetId: Int,
        mode: WidgetThemeMode,
        cityId: Int?,
        showCityName: Boolean = false,
        showRefreshButton: Boolean = false,
    ): Result<Unit> = Result.success(Unit)
}
