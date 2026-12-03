package com.kbseyam.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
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
        val manager = GlanceAppWidgetManager(context)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, PrayerTimesWidgetReceiver::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

        val widget = PrayerTimesWidget()
        for (appWidgetId in appWidgetIds) {
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            widget.update(context, glanceId)
        }
    } catch (_: Exception) {}
}
