package com.kbseyam.prayertimes.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.location.LocationTracker
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.widget.PrayerTimesWidgetUpdater
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

class PrayerBootAndChangeReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootReceiverEntryPoint {
        fun prayerAlarmScheduler(): PrayerAlarmScheduler
        fun dataStoreManager(): DataStoreManager
        fun prayerCalculator(): PrayerCalculator
        fun widgetUpdater(): PrayerTimesWidgetUpdater
        fun locationTracker(): LocationTracker
        @IoDispatcher fun ioDispatcher(): CoroutineDispatcher
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isSupportedAction = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_LOCALE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (!isSupportedAction) {
            return
        }

        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            BootReceiverEntryPoint::class.java,
        )

        val scheduler = entryPoint.prayerAlarmScheduler()
        val dataStoreManager = entryPoint.dataStoreManager()
        val prayerCalculator = entryPoint.prayerCalculator()
        val widgetUpdater = entryPoint.widgetUpdater()
        val locationTracker = entryPoint.locationTracker()
        val dispatcher = entryPoint.ioDispatcher()

        CoroutineScope(dispatcher).launch {
            try {
                if (action == Intent.ACTION_LOCALE_CHANGED) {
                    try {
                        locationTracker.regeocodeStoredLocation()
                    } catch (_: Exception) {
                    }
                }

                try {
                    widgetUpdater.updateWidget()
                } catch (_: Exception) {
                }

                val preferences = dataStoreManager.userPreferencesFlow.first()
                if (preferences.isNotificationEnabled) {
                    val today = LocalDate.now()
                    val schedule = prayerCalculator.calculateSchedule(
                        date = today,
                        userPreferences = preferences
                    )
                    val tomorrowSchedule = prayerCalculator.calculateSchedule(
                        date = today.plusDays(1),
                        userPreferences = preferences
                    )
                    scheduler.scheduleAlarms(schedule, tomorrowSchedule)
                }
            } catch (_: Exception) {
                // Silently finish if data not available
            } finally {
                pendingResult.finish()
            }
        }
    }
}
