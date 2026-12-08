package com.kbseyam.prayertimes.widget

interface PrayerTimesWidgetUpdater {
    suspend fun updateWidget()

    suspend fun updateWidgetConfig(
        appWidgetId: Int,
        mode: WidgetThemeMode,
        cityId: Int?,
    ): Result<Unit> = Result.success(Unit)
}
