package com.kbseyam.prayertimes.navigation

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesScreen
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesUiState
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import com.kbseyam.prayertimes.feature.qibla.presentation.QiblaScreen
import com.kbseyam.prayertimes.feature.qibla.presentation.QiblaUiState
import com.kbseyam.prayertimes.feature.settings.presentation.SettingsScreen
import com.kbseyam.prayertimes.feature.settings.presentation.SettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class MainTabStatePreservationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val today = LocalDate.of(2026, 12, 6)

    private val sampleSchedule = DailyPrayerSchedule(
        date = today,
        hijrahDate = null,
        hijriDateFormatted = "25 Jumada Al-Akhirah 1448 AH",
        locationData = LocationData.MAKKAH_DEFAULT,
        prayers = listOf(
            PrayerItem(PrayerType.FAJR, Instant.now(), LocalTime.of(5, 0), isCurrent = false, isNext = false),
            PrayerItem(PrayerType.SUNRISE, Instant.now(), LocalTime.of(6, 20), isCurrent = false, isNext = false),
            PrayerItem(PrayerType.DHUHR, Instant.now(), LocalTime.of(12, 15), isCurrent = true, isNext = false),
            PrayerItem(PrayerType.ASR, Instant.now(), LocalTime.of(15, 30), isCurrent = false, isNext = true),
            PrayerItem(PrayerType.MAGHRIB, Instant.now(), LocalTime.of(18, 10), isCurrent = false, isNext = false),
            PrayerItem(PrayerType.ISHA, Instant.now(), LocalTime.of(19, 40), isCurrent = false, isNext = false),
        ),
        currentPrayer = PrayerItem(PrayerType.DHUHR, Instant.now(), LocalTime.of(12, 15), isCurrent = true, isNext = false),
        nextPrayer = PrayerItem(PrayerType.ASR, Instant.now(), LocalTime.of(15, 30), isCurrent = false, isNext = true),
        timeRemainingToNext = Duration.ofMinutes(45),
        nextDayFajr = null,
    )

    @Test
    fun switchingBetweenTabs_preservesScrollPositionAcrossRestoredDestinations() {
        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                val tabNavController = rememberNavController()
                val backStackEntry by tabNavController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination

                NavigationSuiteScaffold(
                    navigationSuiteItems = {
                        listOf(
                            TopLevelDestination.PRAYER_TIMES to PrayerTimesDestination,
                            TopLevelDestination.QIBLA to QiblaDestination,
                            TopLevelDestination.SETTINGS to SettingsDestination,
                        ).forEach { entry ->
                            val destination = entry.first
                            val route = entry.second
                            val isSelected = when (destination) {
                                TopLevelDestination.PRAYER_TIMES -> currentDestination?.hasRoute<PrayerTimesDestination>() == true
                                TopLevelDestination.QIBLA -> currentDestination?.hasRoute<QiblaDestination>() == true
                                TopLevelDestination.SETTINGS -> currentDestination?.hasRoute<SettingsDestination>() == true
                                TopLevelDestination.SAVED_CITIES -> false
                            }
                            item(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        tabNavController.navigate(route) {
                                            popUpTo(tabNavController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) destination.selectedIcon else destination.icon,
                                        contentDescription = stringResource(destination.contentDescriptionId),
                                    )
                                },
                                label = { Text(stringResource(destination.titleTextId)) },
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    NavHost(
                        navController = tabNavController,
                        startDestination = PrayerTimesDestination,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable<PrayerTimesDestination> {
                            PrayerTimesScreen(
                                uiState = PrayerTimesUiState(
                                    schedule = sampleSchedule,
                                    selectedDate = today,
                                    cityToday = today,
                                ),
                                onRefreshLocation = {},
                                onClearError = {},
                            )
                        }
                        composable<QiblaDestination> {
                            QiblaScreen(
                                uiState = QiblaUiState(
                                    locationData = LocationData.MAKKAH_DEFAULT,
                                    qiblaInfo = QiblaInfo(0.0, 3.2f, isAtKaaba = true),
                                    sensorAccuracy = CompassAccuracy.HIGH,
                                    hasCompassSensor = true,
                                ),
                                azimuthDegrees = MutableStateFlow(0f),
                                onRefreshLocation = {},
                                onClearError = {},
                            )
                        }
                        composable<SettingsDestination> {
                            SettingsScreen(
                                uiState = SettingsUiState(
                                    selectedMethod = CalculationMethod.UMM_AL_QURA,
                                    selectedMadhab = AsrJuristic.SHAFI,
                                    selectedHighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
                                    hijriOffsetDays = 0,
                                    isCustomLocation = false,
                                    darkThemeConfig = DarkThemeConfig.SYSTEM,
                                    locationData = LocationData.MAKKAH_DEFAULT,
                                    isPresetMatched = true,
                                ),
                                onSelectCalculationMethod = {},
                                onSelectMadhab = {},
                                onSelectHighLatitudeRule = {},
                                onUpdateHijriOffset = {},
                                onToggleLocationMode = {},
                                onSelectDarkTheme = {},
                                onAutoConfigureForCountry = {},
                                onNavigateToAlarmSettings = {},
                                onNavigateToCitySearch = {},
                            )
                        }
                    }
                }
            }
        }

        // Switch to Settings tab and scroll down to the Appearance/Theme card at the bottom
        composeRule.onNodeWithText(context.getString(R.string.nav_settings))
            .performClick()
        composeRule.onNode(hasScrollAction()).performScrollToIndex(9)
        composeRule.onNodeWithText(context.getString(R.string.settings_theme_label), useUnmergedTree = true)
            .assertIsDisplayed()

        // Switch to Qibla tab, then back to Settings tab
        composeRule.onNodeWithText(context.getString(R.string.nav_qibla))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.nav_qibla))
            .assertIsSelected()
        composeRule.onNodeWithText(context.getString(R.string.nav_settings))
            .assertIsNotSelected()

        composeRule.onNodeWithText(context.getString(R.string.nav_settings))
            .performClick()

        // Theme card remains scrolled into view (scroll state restored)
        composeRule.onNodeWithText(context.getString(R.string.settings_theme_label), useUnmergedTree = true)
            .assertIsDisplayed()
    }
}
