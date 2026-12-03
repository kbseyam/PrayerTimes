package com.kbseyam.prayertimes.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerTimesWidgetUpdaterImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : PrayerTimesWidgetUpdater {
    override suspend fun updateWidget() {
        updatePrayerTimesWidgets(context)
    }
}

suspend fun updatePrayerTimesWidgets(context: Context) {
    try {
        PrayerTimesWidget().updateAll(context)
    } catch (_: Exception) {}
}
