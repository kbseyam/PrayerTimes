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
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetWorkerEntryPoint {
        fun dataStoreManager(): DataStoreManager
        fun savedCitiesRepository(): SavedCitiesRepository
        fun prayerCalculator(): PrayerCalculator
        fun clock(): Clock
        @IoDispatcher fun ioDispatcher(): CoroutineDispatcher
    }

    override suspend fun doWork(): Result {
        return try {
            val appContext = applicationContext
            val glanceIds = GlanceAppWidgetManager(appContext)
                .getGlanceIds(PrayerTimesWidget::class.java)
            if (glanceIds.isEmpty()) {
                cancelAllUpdates(appContext)
            } else {
                val policy = resolveTransitionWorkPolicy(tags)
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    WidgetWorkerEntryPoint::class.java,
                )
                updatePrayerTimesWidgets(
                    context = appContext,
                    ioDispatcher = entryPoint.ioDispatcher(),
                    rescheduleTransition = true,
                    transitionWorkPolicy = policy,
                )
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "prayer_times_widget_update_work"
        internal const val TRANSITION_WORK_NAME = "prayer_times_widget_transition_work"
        internal const val TRANSITION_WORK_TAG = "prayer_times_widget_transition_tag"
        internal const val TRANSITION_BUFFER_MS = 1_000L

        internal val PRESENCE_SYNC_WORK_POLICY: ExistingWorkPolicy = ExistingWorkPolicy.KEEP

        internal fun resolveTransitionWorkPolicy(tags: Set<String>): ExistingWorkPolicy {
            return if (tags.contains(TRANSITION_WORK_TAG)) {
                ExistingWorkPolicy.APPEND_OR_REPLACE
            } else {
                ExistingWorkPolicy.REPLACE
            }
        }

        fun enqueuePeriodicUpdate(context: Context) {
            val workRequest = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
                1, TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }

        fun cancelAllUpdates(context: Context) {
            val workManager = WorkManager.getInstance(context.applicationContext)
            workManager.cancelUniqueWork(WORK_NAME)
            workManager.cancelUniqueWork(TRANSITION_WORK_NAME)
        }

        internal fun hasPendingTransitionWork(workInfos: List<WorkInfo>): Boolean {
            return workInfos.any { info ->
                (info.state == WorkInfo.State.ENQUEUED) || (info.state == WorkInfo.State.RUNNING)
            }
        }

        suspend fun ensureTransitionScheduledIfMissing(
            context: Context,
            ioDispatcher: CoroutineDispatcher,
        ) {
            try {
                val appContext = context.applicationContext
                val workManager = WorkManager.getInstance(appContext)
                val infos = runInterruptible(ioDispatcher) {
                    workManager.getWorkInfosForUniqueWork(TRANSITION_WORK_NAME).get()
                }
                if (!hasPendingTransitionWork(infos)) {
                    syncScheduleWithWidgetPresence(appContext)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        suspend fun syncScheduleWithWidgetPresence(context: Context) {
            try {
                val appContext = context.applicationContext
                val glanceIds = GlanceAppWidgetManager(appContext)
                    .getGlanceIds(PrayerTimesWidget::class.java)
                if (glanceIds.isEmpty()) {
                    cancelAllUpdates(appContext)
                } else {
                    enqueuePeriodicUpdate(appContext)
                    scheduleNextTransitionUpdate(
                        context = appContext,
                        workPolicy = PRESENCE_SYNC_WORK_POLICY,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        private val transitionScheduleMutex = Mutex()

        suspend fun scheduleNextTransitionUpdate(
            context: Context,
            workPolicy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
        ) {
            transitionScheduleMutex.withLock {
                try {
                    val appContext = context.applicationContext
                    val glanceIds = GlanceAppWidgetManager(appContext)
                        .getGlanceIds(PrayerTimesWidget::class.java)
                    val workManager = WorkManager.getInstance(appContext)
                    if (glanceIds.isEmpty()) {
                        cancelAllUpdates(appContext)
                        return@withLock
                    }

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

                    val entryPoint = EntryPointAccessors.fromApplication(
                        appContext,
                        WidgetWorkerEntryPoint::class.java,
                    )
                    val now = entryPoint.clock().instant()
                    val userPreferences = entryPoint.dataStoreManager().userPreferencesFlow.first()
                    val savedCities = if (selectedCityIds.any { it != null }) {
                        entryPoint.savedCitiesRepository().observeSavedCities().first()
                    } else {
                        emptyList()
                    }
                    val prayerCalculator = entryPoint.prayerCalculator()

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
                    ) ?: return@withLock

                    val workRequest = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
                        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                        .addTag(TRANSITION_WORK_TAG)
                        .build()

                    workManager.enqueueUniqueWork(
                        TRANSITION_WORK_NAME,
                        workPolicy,
                        workRequest,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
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
