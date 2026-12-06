package com.kbseyam.prayertimes.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

private val widgetUpdateMutex = Mutex()

suspend fun updatePrayerTimesWidgets(context: Context) {
    widgetUpdateMutex.withLock {
        try {
            val glanceIds = GlanceAppWidgetManager(context)
                .getGlanceIds(PrayerTimesWidget::class.java)
            if (glanceIds.isNotEmpty()) {
                PrayerTimesWidget().updateAll(context)
            }
            WidgetUpdateWorker.scheduleNextTransitionUpdate(context)
        } catch (_: Exception) {}
    }
}
