package com.kbseyam.prayertimes

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.settings.domain.usecase.GetUserSettingsUseCase
import com.kbseyam.prayertimes.navigation.PrayerTimesNavHost
import com.kbseyam.prayertimes.widget.updatePrayerTimesWidgets
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var dataStoreManager: DataStoreManager

    @Inject
    lateinit var getUserSettingsUseCase: GetUserSettingsUseCase

    private var resetToPrayerTimesTrigger by mutableIntStateOf(0)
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

        handleWidgetIntent(intent)

        lifecycleScope.launch(Dispatchers.Default) {
            updatePrayerTimesWidgets(applicationContext)
        }

        setContent {
            val darkThemeConfig by remember {
                getUserSettingsUseCase()
                    .map { it.darkThemeConfig }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = initialDarkTheme)

            val isDarkTheme = when (darkThemeConfig) {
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

            PrayerTimesTheme(darkTheme = isDarkTheme) {
                PrayerTimesNavHost(
                    resetToPrayerTimesTrigger = resetToPrayerTimesTrigger,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.action?.startsWith(ACTION_SHOW_PRAYER_TIMES) == true) {
            resetToPrayerTimesTrigger++
            activeWidgetType = intent.getStringExtra(EXTRA_WIDGET_TYPE)
        }
    }

    companion object {
        const val ACTION_SHOW_PRAYER_TIMES = "com.kbseyam.prayertimes.ACTION_SHOW_PRAYER_TIMES"
        const val EXTRA_WIDGET_TYPE = "com.kbseyam.prayertimes.EXTRA_WIDGET_TYPE"
        const val WIDGET_TYPE_HORIZONTAL = "horizontal"
        const val WIDGET_TYPE_VERTICAL = "vertical"

        private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
