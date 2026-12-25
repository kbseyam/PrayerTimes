package com.kbseyam.prayertimes.feature.widgetconfig.presentation

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.widget.getActiveWidgetLocale
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class PrayerTimesWidgetConfigActivity : ComponentActivity() {

    @Inject
    lateinit var dataStoreManager: DataStoreManager

    private val viewModel: WidgetConfigViewModel by viewModels()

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
        window.isNavigationBarContrastEnforced = false

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val userPreferences = uiState.userPreferences
            val snackbarHostState = remember { SnackbarHostState() }

            val isDarkTheme = when (userPreferences.darkThemeConfig) {
                DarkThemeConfig.LIGHT -> false
                DarkThemeConfig.DARK -> true
                DarkThemeConfig.SYSTEM -> isSystemInDarkTheme()
            }

            SideEffect(isDarkTheme) {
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
                window.isNavigationBarContrastEnforced = false
            }

            LaunchedEffect(appWidgetId, viewModel) {
                viewModel.loadInitialConfig(appWidgetId)
            }

            LaunchedEffect(viewModel) {
                viewModel.events.collect { event ->
                    when (event) {
                        is WidgetConfigEvent.SaveSucceeded -> {
                            val okResult = Intent().putExtra(
                                AppWidgetManager.EXTRA_APPWIDGET_ID,
                                event.appWidgetId,
                            )
                            setResult(RESULT_OK, okResult)
                            closeAndRemoveFromStack()
                        }
                        WidgetConfigEvent.SaveFailed -> {
                            snackbarHostState.showSnackbar(
                                message = getString(R.string.widget_config_save_error),
                            )
                        }
                    }
                }
            }

            val configuration = LocalConfiguration.current
            val activeLocale = remember(configuration) {
                getActiveWidgetLocale(this@PrayerTimesWidgetConfigActivity)
            }
            val primaryLocationName = remember(userPreferences, activeLocale) {
                userPreferences.userLocation.getLocalizedCityName(
                    context = this@PrayerTimesWidgetConfigActivity,
                    locale = activeLocale,
                )
            }
            val cityOptions = remember(uiState.savedCities, activeLocale) {
                uiState.savedCities.map { entity ->
                    WidgetCityOption(
                        id = entity.id,
                        name = entity.getLocalizedName(activeLocale),
                        countryName = entity.getLocalizedCountryName(activeLocale),
                    )
                }.toImmutableList()
            }

            val snackbarScope = rememberCoroutineScope()
            val savingBackBlockState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
            NavigationBackHandler(
                state = savingBackBlockState,
                isBackEnabled = uiState.isSaving,
                onBackCompleted = {
                    snackbarScope.launch {
                        snackbarHostState.showSnackbar(
                            message = getString(R.string.widget_config_saving_in_progress),
                        )
                    }
                },
            )
            val savingBackProgress = remember(savingBackBlockState) {
                {
                    (savingBackBlockState.transitionState as? NavigationEventTransitionState.InProgress)
                        ?.latestEvent?.progress ?: 0f
                }
            }

            PrayerTimesTheme(darkTheme = isDarkTheme) {
                WidgetConfigScreen(
                    selectedMode = uiState.selectedMode,
                    onSelectMode = viewModel::onSelectMode,
                    showCityName = uiState.showCityName,
                    onToggleShowCityName = viewModel::onToggleShowCityName,
                    showRefreshButton = uiState.showRefreshButton,
                    onToggleShowRefreshButton = viewModel::onToggleShowRefreshButton,
                    primaryLocationName = primaryLocationName,
                    savedCities = cityOptions,
                    selectedCityId = uiState.selectedCityId,
                    onSelectCity = viewModel::onSelectCity,
                    onSave = { viewModel.saveConfig(appWidgetId) },
                    onCancel = {
                        if (uiState.isSaving) return@WidgetConfigScreen
                        setResult(RESULT_CANCELED, resultIntent)
                        closeAndRemoveFromStack()
                    },
                    widgetSizes = uiState.widgetSizes,
                    schedule = uiState.previewSchedule,
                    isSaving = uiState.isSaving,
                    isSaveEnabled = uiState.isSaveEnabled,
                    savingBackProgress = savingBackProgress,
                    snackbarHostState = snackbarHostState,
                )
            }
        }
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>?,
        menu: Menu?,
        deviceId: Int,
    ) {
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
        val currentState = viewModel.uiState.value
        if (currentState.isSaving) return

        val actionShortcuts = buildList {
            if (currentState.isSaveEnabled) {
                add(
                    KeyboardShortcutInfo(
                        getString(R.string.shortcut_save_widget),
                        KeyEvent.KEYCODE_S,
                        KeyEvent.META_CTRL_ON,
                    ),
                )
            }
            add(
                KeyboardShortcutInfo(
                    getString(R.string.shortcut_cancel_widget),
                    KeyEvent.KEYCODE_ESCAPE,
                    0,
                ),
            )
        }
        data?.add(
            KeyboardShortcutGroup(
                getString(R.string.shortcut_group_actions),
                actionShortcuts,
            ),
        )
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
