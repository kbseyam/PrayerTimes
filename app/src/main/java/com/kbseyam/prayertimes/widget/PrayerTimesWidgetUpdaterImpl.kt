package com.kbseyam.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

internal object WidgetCompositionTracker {
    private const val DEFAULT_AWAIT_TIMEOUT_MS = 1_500L
    private const val POST_COMPOSITION_PUBLISH_GRACE_MS = 120L

    private val composedRevisions = MutableStateFlow<Map<Int, Long>>(emptyMap())

    fun markComposed(appWidgetId: Int, revision: Long) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        composedRevisions.update { current ->
            val existing = current[appWidgetId]
            if ((existing != null) && (existing >= revision)) {
                current
            } else {
                current + (appWidgetId to revision)
            }
        }
    }

    suspend fun awaitRevision(
        appWidgetId: Int,
        targetRevision: Long,
        timeoutMs: Long = DEFAULT_AWAIT_TIMEOUT_MS,
        postPublishDelayMs: Long = POST_COMPOSITION_PUBLISH_GRACE_MS,
    ): Boolean {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return false
        val reached = withTimeoutOrNull(timeoutMs.milliseconds) {
            composedRevisions.first { revisions ->
                (revisions[appWidgetId] ?: Long.MIN_VALUE) >= targetRevision
            }
            true
        } ?: false
        if (reached && (postPublishDelayMs > 0L)) {
            delay(postPublishDelayMs.milliseconds)
        }
        return reached
    }

    fun clear(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        composedRevisions.update { current -> current - appWidgetId }
    }
}

private const val SESSION_WORK_PREFIX = "appWidget-"
private const val INITIAL_COMPOSE_AWAIT_TIMEOUT_MS = 900L
private const val RETRY_COMPOSE_AWAIT_TIMEOUT_MS = 1_500L
private const val PUBLISH_GRACE_MS = 120L

internal fun sessionUniqueWorkName(appWidgetId: Int): String = "$SESSION_WORK_PREFIX$appWidgetId"

internal fun shouldCancelStalledSessionWork(workInfos: List<WorkInfo>): Boolean {
    val hasRunning = workInfos.any { it.state == WorkInfo.State.RUNNING }
    val hasEnqueued = workInfos.any { it.state == WorkInfo.State.ENQUEUED }
    return !hasRunning && hasEnqueued
}

private suspend fun cancelSessionWorkIfNeeded(
    context: Context,
    appWidgetId: Int,
    ioDispatcher: CoroutineDispatcher,
    forceCancel: Boolean = false,
) {
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
    val workName = sessionUniqueWorkName(appWidgetId)
    val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
        ?: return
    val shouldCancel = forceCancel || try {
        val infos = runInterruptible(ioDispatcher) {
            workManager.getWorkInfosForUniqueWork(workName).get()
        }
        shouldCancelStalledSessionWork(infos)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
    if (shouldCancel) {
        try {
            runInterruptible(ioDispatcher) {
                workManager.cancelUniqueWork(workName).result.get()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}

@Singleton
class PrayerTimesWidgetUpdaterImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PrayerTimesWidgetUpdater {

    private val applicationScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    override suspend fun loadWidgetConfig(appWidgetId: Int): WidgetConfigSnapshot? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        return runCatching {
            val manager = GlanceAppWidgetManager(context)
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            val prefs: Preferences = getAppWidgetState(
                context = context,
                definition = PreferencesGlanceStateDefinition,
                glanceId = glanceId,
            )
            val sizes = manager.getAppWidgetSizes(glanceId)
            WidgetConfigSnapshot(
                mode = WidgetThemeState.readThemeMode(prefs),
                cityId = WidgetThemeState.readSelectedCityId(prefs),
                showCityName = WidgetThemeState.readShowCityName(prefs),
                showRefreshButton = WidgetThemeState.readShowRefreshButton(prefs),
                sizes = sizes,
                isConfigured = WidgetThemeState.isConfigured(prefs),
            )
        }.getOrNull()
    }

    override suspend fun updateWidget() {
        val job = applicationScope.launch {
            updatePrayerTimesWidgets(
                context = context,
                ioDispatcher = ioDispatcher,
                rescheduleTransition = true,
                awaitTransitionScheduling = false,
                transitionScheduleScope = applicationScope,
            )
        }
        job.join()
    }

    override suspend fun updateWidgetConfig(
        appWidgetId: Int,
        mode: WidgetThemeMode,
        cityId: Int?,
        showCityName: Boolean,
        showRefreshButton: Boolean,
    ): Result<Unit> {
        return applicationScope.async {
            var targetRevision = 0L
            val result = widgetUpdateMutex.withLock {
                try {
                    val manager = GlanceAppWidgetManager(context)
                    val glanceId = manager.getGlanceIdBy(appWidgetId)
                    updateAppWidgetState(
                        context = context,
                        glanceId = glanceId,
                    ) { prefs ->
                        prefs[WidgetThemeState.THEME_MODE_KEY] = mode.name
                        if (cityId != null) {
                            prefs[WidgetThemeState.CITY_ID_KEY] = cityId
                        } else {
                            prefs.remove(WidgetThemeState.CITY_ID_KEY)
                        }
                        prefs[WidgetThemeState.SHOW_CITY_NAME_KEY] = showCityName
                        prefs[WidgetThemeState.SHOW_REFRESH_BUTTON_KEY] = showRefreshButton
                        val nextRevision = (prefs[WidgetThemeState.REVISION_KEY] ?: 0L) + 1L
                        prefs[WidgetThemeState.REVISION_KEY] = nextRevision
                        targetRevision = nextRevision
                    }
                    cancelSessionWorkIfNeeded(
                        context = context,
                        appWidgetId = appWidgetId,
                        ioDispatcher = ioDispatcher,
                    )
                    PrayerTimesWidget().update(
                        context = context,
                        id = glanceId,
                    )
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            if (result.isSuccess) {
                if (targetRevision > 0L) {
                    val composed = WidgetCompositionTracker.awaitRevision(
                        appWidgetId = appWidgetId,
                        targetRevision = targetRevision,
                        timeoutMs = INITIAL_COMPOSE_AWAIT_TIMEOUT_MS,
                        postPublishDelayMs = PUBLISH_GRACE_MS,
                    )
                    if (!composed) {
                        widgetUpdateMutex.withLock {
                            try {
                                cancelSessionWorkIfNeeded(
                                    context = context,
                                    appWidgetId = appWidgetId,
                                    ioDispatcher = ioDispatcher,
                                    forceCancel = true,
                                )
                                val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                                PrayerTimesWidget().update(
                                    context = context,
                                    id = glanceId,
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                        WidgetCompositionTracker.awaitRevision(
                            appWidgetId = appWidgetId,
                            targetRevision = targetRevision,
                            timeoutMs = RETRY_COMPOSE_AWAIT_TIMEOUT_MS,
                            postPublishDelayMs = PUBLISH_GRACE_MS,
                        )
                    }
                }
                applicationScope.launch {
                    WidgetUpdateWorker.scheduleNextTransitionUpdate(context)
                }
            }
            result
        }.await()
    }
}

private val widgetUpdateMutex = Mutex()

suspend fun updatePrayerTimesWidgets(
    context: Context,
    ioDispatcher: CoroutineDispatcher,
    rescheduleTransition: Boolean = true,
    transitionWorkPolicy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    awaitTransitionScheduling: Boolean = true,
    transitionScheduleScope: CoroutineScope? = null,
) {
    val hasWidgets = widgetUpdateMutex.withLock {
        try {
            val widget = PrayerTimesWidget()
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(PrayerTimesWidget::class.java)
            if (glanceIds.isEmpty()) {
                false
            } else {
                coroutineScope {
                    glanceIds.map { glanceId ->
                        async {
                            val appWidgetId = runCatching {
                                manager.getAppWidgetId(glanceId)
                            }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
                            updateAppWidgetState(context, glanceId) { prefs ->
                                prefs[WidgetThemeState.REVISION_KEY] =
                                    (prefs[WidgetThemeState.REVISION_KEY] ?: 0L) + 1L
                            }
                            cancelSessionWorkIfNeeded(
                                context = context,
                                appWidgetId = appWidgetId,
                                ioDispatcher = ioDispatcher,
                            )
                            widget.update(context, glanceId)
                        }
                    }.awaitAll()
                }
                true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    if (rescheduleTransition && hasWidgets) {
        if (!awaitTransitionScheduling && (transitionScheduleScope != null)) {
            transitionScheduleScope.launch {
                WidgetUpdateWorker.scheduleNextTransitionUpdate(
                    context = context,
                    workPolicy = transitionWorkPolicy,
                )
            }
        } else {
            WidgetUpdateWorker.scheduleNextTransitionUpdate(
                context = context,
                workPolicy = transitionWorkPolicy,
            )
        }
    }
}
