package com.kbseyam.prayertimes.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetWorkerEntryPoint {
        fun dataStoreManager(): DataStoreManager
        fun savedCitiesRepository(): SavedCitiesRepository
        fun prayerCalculator(): PrayerCalculator
        fun clock(): Clock
    }

    override suspend fun doWork(): Result {
        return try {
            updatePrayerTimesWidgets(context)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "prayer_times_widget_update_work"
        internal const val TRANSITION_WORK_NAME = "prayer_times_widget_transition_work"
        internal const val TRANSITION_BUFFER_MS = 1_000L

        fun enqueuePeriodicUpdate(context: Context) {
            val workRequest = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
                1, TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }

        suspend fun scheduleNextTransitionUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val glanceIds = GlanceAppWidgetManager(appContext)
                    .getGlanceIds(PrayerTimesWidget::class.java)
                val workManager = WorkManager.getInstance(appContext)
                if (glanceIds.isEmpty()) {
                    workManager.cancelUniqueWork(TRANSITION_WORK_NAME)
                    return
                }

                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WidgetWorkerEntryPoint::class.java,
                )
                val now = entryPoint.clock().instant()
                val userPreferences = entryPoint.dataStoreManager().userPreferencesFlow.first()
                val savedCities = entryPoint.savedCitiesRepository().observeSavedCities().first()
                val prayerCalculator = entryPoint.prayerCalculator()

                val selectedCityIds = glanceIds.map { glanceId ->
                    runCatching {
                        val prefs: Preferences = getAppWidgetState(
                            context = appContext,
                            definition = PreferencesGlanceStateDefinition,
                            glanceId = glanceId,
                        )
                        WidgetThemeState.readSelectedCityId(prefs)
                    }.getOrNull()
                }.distinct()

                val schedules = selectedCityIds.mapNotNull { cityId ->
                    calculateWidgetSchedule(
                        prayerCalculator = prayerCalculator,
                        userPreferences = userPreferences,
                        savedCities = savedCities,
                        selectedCityId = cityId,
                        referenceInstant = now,
                    )
                }

                val delayMillis = computeNextWidgetTransitionDelayMillis(
                    schedules = schedules,
                    now = now,
                ) ?: return

                val workRequest = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
                    .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                    .build()

                workManager.enqueueUniqueWork(
                    TRANSITION_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    workRequest,
                )
            }
        }

        internal fun computeNextWidgetTransitionDelayMillis(
            schedules: List<DailyPrayerSchedule>,
            now: Instant,
        ): Long? {
            if (schedules.isEmpty()) return null

            val candidateInstants = buildList {
                schedules.forEach { schedule ->
                    schedule.prayers.forEach { prayer ->
                        if (prayer.instant.isAfter(now)) {
                            add(prayer.instant)
                        }
                    }
                    schedule.nextDayFajr?.instant?.let { nextFajr ->
                        if (nextFajr.isAfter(now)) {
                            add(nextFajr)
                        }
                    }
                    val zoneId = resolveLocationZoneId(schedule.locationData.timeZoneId)
                    val nextMidnight = now.atZone(zoneId)
                        .toLocalDate()
                        .plusDays(1)
                        .atStartOfDay(zoneId)
                        .toInstant()
                    if (nextMidnight.isAfter(now)) {
                        add(nextMidnight)
                    }
                }
            }

            val earliestTransition = candidateInstants.minOrNull() ?: return null
            val rawDelayMs = Duration.between(now, earliestTransition).toMillis().coerceAtLeast(0L)
            return rawDelayMs + TRANSITION_BUFFER_MS
        }
    }
}
