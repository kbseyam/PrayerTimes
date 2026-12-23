package com.kbseyam.prayertimes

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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.navigation.ActiveShortcutContext
import com.kbseyam.prayertimes.navigation.PrayerTimesNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var dataStoreManager: DataStoreManager

    private var shouldResetToPrayerTimes by mutableStateOf(value = false)
    private var activeShortcutContext by mutableStateOf(ActiveShortcutContext())
    var activeWidgetType by mutableStateOf<String?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val initialDarkTheme = dataStoreManager.getInitialUserPreferences().darkThemeConfig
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

        if (savedInstanceState == null) {
            handleWidgetIntent(intent)
        } else {
            shouldResetToPrayerTimes = savedInstanceState.getBoolean(
                KEY_SHOULD_RESET_TO_PRAYER_TIMES,
                false,
            )
            activeWidgetType = parseWidgetType(intent?.getStringExtra(EXTRA_WIDGET_TYPE))
        }

        setContent {
            val darkThemeConfig by remember {
                dataStoreManager.userPreferencesFlow
                    .map { it.darkThemeConfig }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = initialDarkTheme)

            val isDarkTheme = when (darkThemeConfig) {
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

            PrayerTimesTheme(darkTheme = isDarkTheme) {
                PrayerTimesNavHost(
                    shouldResetToPrayerTimes = shouldResetToPrayerTimes,
                    onResetToPrayerTimesHandled = { shouldResetToPrayerTimes = false },
                    onShortcutContextChanged = { activeShortcutContext = it },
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

        val contextState = activeShortcutContext
        if (contextState.showTopLevelNavigation) {
            val navigationShortcuts = listOf(
                KeyboardShortcutInfo(
                    getString(R.string.nav_prayer_times),
                    KeyEvent.KEYCODE_1,
                    KeyEvent.META_CTRL_ON,
                ),
                KeyboardShortcutInfo(
                    getString(R.string.nav_saved_cities),
                    KeyEvent.KEYCODE_2,
                    KeyEvent.META_CTRL_ON,
                ),
                KeyboardShortcutInfo(
                    getString(R.string.nav_qibla),
                    KeyEvent.KEYCODE_3,
                    KeyEvent.META_CTRL_ON,
                ),
                KeyboardShortcutInfo(
                    getString(R.string.nav_settings),
                    KeyEvent.KEYCODE_4,
                    KeyEvent.META_CTRL_ON,
                ),
            )
            data?.add(
                KeyboardShortcutGroup(
                    getString(R.string.shortcut_group_navigation),
                    navigationShortcuts,
                ),
            )
        }

        val actionShortcuts = buildList {
            if (contextState.canRefreshLocation) {
                add(
                    KeyboardShortcutInfo(
                        getString(R.string.shortcut_refresh_location),
                        KeyEvent.KEYCODE_R,
                        KeyEvent.META_CTRL_ON,
                    ),
                )
                add(
                    KeyboardShortcutInfo(
                        getString(R.string.shortcut_refresh_location),
                        KeyEvent.KEYCODE_F5,
                        0,
                    ),
                )
            }
            if (contextState.canAddCity) {
                add(
                    KeyboardShortcutInfo(
                        getString(R.string.shortcut_add_city),
                        KeyEvent.KEYCODE_N,
                        KeyEvent.META_CTRL_ON,
                    ),
                )
            }
            if (contextState.canFocusSearch) {
                add(
                    KeyboardShortcutInfo(
                        getString(R.string.shortcut_focus_search),
                        KeyEvent.KEYCODE_F,
                        KeyEvent.META_CTRL_ON,
                    ),
                )
            }
            if (contextState.canDismissMode) {
                add(
                    KeyboardShortcutInfo(
                        getString(R.string.shortcut_dismiss_mode),
                        KeyEvent.KEYCODE_ESCAPE,
                        0,
                    ),
                )
            }
        }
        if (actionShortcuts.isNotEmpty()) {
            data?.add(
                KeyboardShortcutGroup(
                    getString(R.string.shortcut_group_actions),
                    actionShortcuts,
                ),
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOULD_RESET_TO_PRAYER_TIMES, shouldResetToPrayerTimes)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == ACTION_SHOW_PRAYER_TIMES ||
            action == ACTION_SHOW_PRAYER_TIMES_HORIZONTAL ||
            action == ACTION_SHOW_PRAYER_TIMES_VERTICAL
        ) {
            shouldResetToPrayerTimes = true
            activeWidgetType = parseWidgetType(intent.getStringExtra(EXTRA_WIDGET_TYPE))
        }
    }

    companion object {
        const val ACTION_SHOW_PRAYER_TIMES = "com.kbseyam.prayertimes.ACTION_SHOW_PRAYER_TIMES"
        const val ACTION_SHOW_PRAYER_TIMES_HORIZONTAL = "com.kbseyam.prayertimes.ACTION_SHOW_PRAYER_TIMES.HORIZONTAL"
        const val ACTION_SHOW_PRAYER_TIMES_VERTICAL = "com.kbseyam.prayertimes.ACTION_SHOW_PRAYER_TIMES.VERTICAL"
        const val EXTRA_WIDGET_TYPE = "com.kbseyam.prayertimes.EXTRA_WIDGET_TYPE"
        const val WIDGET_TYPE_HORIZONTAL = "horizontal"
        const val WIDGET_TYPE_VERTICAL = "vertical"

        private const val KEY_SHOULD_RESET_TO_PRAYER_TIMES = "should_reset_to_prayer_times"

        private const val LIGHT_SCRIM = 0xe6FFFFFF.toInt()
        private const val DARK_SCRIM = 0x801b1b1b.toInt()

        internal fun parseWidgetType(rawType: String?): String? {
            return when (rawType) {
                WIDGET_TYPE_HORIZONTAL,
                WIDGET_TYPE_VERTICAL,
                -> rawType
                else -> null
            }
        }
    }
}
