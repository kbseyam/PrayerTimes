package com.kbseyam.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class PrayerTimesWidgetConfigActivity : ComponentActivity() {

    @Inject
    lateinit var dataStoreManager: DataStoreManager

    @Inject
    lateinit var prayerCalculator: PrayerCalculator

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, resultIntent)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            closeAndRemoveFromStack()
            return
        }

        val initialUserPreferences = dataStoreManager.getInitialUserPreferences()
        val initialDarkTheme = initialUserPreferences.darkThemeConfig
        val initialIsDarkOverride = when (initialDarkTheme) {
            DarkThemeConfig.LIGHT -> false
            DarkThemeConfig.DARK -> true
            DarkThemeConfig.SYSTEM -> null
        }
        val initialDetectDarkMode: (android.content.res.Resources) -> Boolean = { resources ->
            initialIsDarkOverride
                ?: ((resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                detectDarkMode = initialDetectDarkMode,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                LIGHT_SCRIM,
                DARK_SCRIM,
                detectDarkMode = initialDetectDarkMode,
            ),
        )

        setContent {
            val userPreferences by dataStoreManager.userPreferencesFlow
                .collectAsStateWithLifecycle(initialValue = initialUserPreferences)

            val isDarkTheme = when (userPreferences.darkThemeConfig) {
                DarkThemeConfig.LIGHT -> false
                DarkThemeConfig.DARK -> true
                DarkThemeConfig.SYSTEM -> isSystemInDarkTheme()
            }

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT,
                    ) { isDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        LIGHT_SCRIM,
                        DARK_SCRIM,
                    ) { isDarkTheme },
                )
                onDispose {}
            }

            val previewSchedule by produceState<DailyPrayerSchedule?>(
                initialValue = null,
                key1 = userPreferences,
            ) {
                value = withContext(ioDispatcher) {
                    runCatching {
                        val zoneId = resolveLocationZoneId(userPreferences.locationData.timeZoneId)
                        prayerCalculator.calculateSchedule(
                            date = LocalDate.now(zoneId),
                            userPreferences = userPreferences,
                        )
                    }.getOrNull()
                }
            }

            var selectedMode by rememberSaveable { mutableStateOf(WidgetThemeMode.SYSTEM) }
            var hasLoadedInitialMode by rememberSaveable { mutableStateOf(false) }
            var widgetSizes by remember { mutableStateOf<List<DpSize>>(emptyList()) }
            var isSaving by remember { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(appWidgetId) {
                withContext(ioDispatcher) {
                    runCatching {
                        val manager = GlanceAppWidgetManager(this@PrayerTimesWidgetConfigActivity)
                        val glanceId = manager.getGlanceIdBy(appWidgetId)
                        val prefs: Preferences = getAppWidgetState(
                            context = this@PrayerTimesWidgetConfigActivity,
                            definition = PreferencesGlanceStateDefinition,
                            glanceId = glanceId,
                        )
                        val sizes = manager.getAppWidgetSizes(glanceId)
                        WidgetThemeState.readThemeMode(prefs) to sizes
                    }
                }.onSuccess { (existingMode, sizes) ->
                    if (!hasLoadedInitialMode) {
                        selectedMode = existingMode
                        hasLoadedInitialMode = true
                    }
                    widgetSizes = sizes
                }
            }

            BackHandler {
                if (!isSaving) {
                    setResult(RESULT_CANCELED, resultIntent)
                    closeAndRemoveFromStack()
                }
            }

            PrayerTimesTheme(darkTheme = isDarkTheme) {
                WidgetConfigScreen(
                    selectedMode = selectedMode,
                    widgetSizes = widgetSizes,
                    schedule = previewSchedule,
                    isSaving = isSaving,
                    snackbarHostState = snackbarHostState,
                    onSelectMode = { mode ->
                        if (!isSaving) {
                            selectedMode = mode
                            hasLoadedInitialMode = true
                        }
                    },
                    onSave = {
                        if (isSaving) return@WidgetConfigScreen
                        isSaving = true
                        val modeToSave = selectedMode
                        lifecycleScope.launch {
                            val saved = withContext(ioDispatcher + NonCancellable) {
                                runCatching {
                                    val manager = GlanceAppWidgetManager(this@PrayerTimesWidgetConfigActivity)
                                    val glanceId = manager.getGlanceIdBy(appWidgetId)
                                    updateAppWidgetState(
                                        context = this@PrayerTimesWidgetConfigActivity,
                                        glanceId = glanceId,
                                    ) { prefs ->
                                        prefs[WidgetThemeState.THEME_MODE_KEY] = modeToSave.name
                                    }
                                    PrayerTimesWidget().update(
                                        context = this@PrayerTimesWidgetConfigActivity,
                                        id = glanceId,
                                    )
                                }.isSuccess
                            }

                            if (saved) {
                                val okResult = Intent().putExtra(
                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                    appWidgetId,
                                )
                                setResult(RESULT_OK, okResult)
                                closeAndRemoveFromStack()
                            } else {
                                isSaving = false
                                snackbarHostState.showSnackbar(
                                    message = getString(R.string.widget_config_save_error),
                                )
                            }
                        }
                    },
                    onCancel = {
                        setResult(RESULT_CANCELED, resultIntent)
                        closeAndRemoveFromStack()
                    },
                )
            }
        }
    }

    private fun closeAndRemoveFromStack() {
        if (isTaskRoot) {
            finishAndRemoveTask()
        } else {
            finish()
        }
    }

    companion object {
        private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
