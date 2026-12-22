package com.kbseyam.prayertimes.widget

interface PrayerTimesWidgetUpdater {
    suspend fun updateWidget()

    suspend fun updateWidgetConfig(
        appWidgetId: Int,
        mode: WidgetThemeMode,
        cityId: Int?,
        showCityName: Boolean = false,
        showRefreshButton: Boolean = false,
    ): Result<Unit> = Result.success(Unit)
}
