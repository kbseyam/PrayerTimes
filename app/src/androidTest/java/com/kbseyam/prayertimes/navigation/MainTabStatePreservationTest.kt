package com.kbseyam.prayertimes.navigation

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.SupportingPaneSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberSupportingPaneSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import org.junit.Assert.assertEquals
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
                val destinations = listOf(
                    TopLevelDestination.PRAYER_TIMES,
                    TopLevelDestination.QIBLA,
                    TopLevelDestination.SETTINGS,
                )
                val topLevelRoutes = remember {
                    destinations.mapTo(linkedSetOf()) { it.route }
                }
                val navigationState = rememberNavigationState(
                    startRoute = PrayerTimesDestination,
                    topLevelRoutes = topLevelRoutes,
                )
                val navigator = remember(navigationState) { Navigator(navigationState) }

                val entryProvider = remember(navigator) {
                    entryProvider<NavKey> {
                        entry<PrayerTimesDestination> {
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
                        entry<QiblaDestination> {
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
                        entry<SettingsDestination> {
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

                val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
                val layoutType = if (navigationState.currentRoute in topLevelRoutes) {
                    NavigationSuiteScaffoldDefaults.navigationSuiteType(windowAdaptiveInfo)
                } else {
                    NavigationSuiteType.None
                }

                NavigationSuiteScaffold(
                    layoutType = layoutType,
                    navigationSuiteItems = {
                        destinations.forEach { destination ->
                            val isSelected = destination.route == navigationState.topLevelRoute
                            item(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        navigator.navigate(destination.route)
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
                    NavDisplay(
                        entries = navigationState.toEntries(entryProvider),
                        onBack = { navigator.goBack() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Switch to Settings tab and scroll down to the Appearance/Theme card at the bottom
        composeRule.onNodeWithText(context.getString(R.string.nav_settings))
            .performClick()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .performScrollToIndex(9)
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

    @Test
    fun editModeBackHandler_respectsResumedStateAcrossChildRouteAndTabBack() {
        lateinit var navigationState: NavigationState
        lateinit var navigator: Navigator
        var isEditMode = false

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                val destinations = listOf(
                    TopLevelDestination.PRAYER_TIMES,
                    TopLevelDestination.SAVED_CITIES,
                )
                val topLevelRoutes = remember {
                    destinations.mapTo(linkedSetOf()) { it.route }
                }
                navigationState = rememberNavigationState(
                    startRoute = PrayerTimesDestination,
                    topLevelRoutes = topLevelRoutes,
                )
                navigator = remember(navigationState) { Navigator(navigationState) }
                var editModeState by remember { mutableStateOf(true) }
                isEditMode = editModeState

                val entryProvider = remember(navigator) {
                    entryProvider<NavKey> {
                        entry<PrayerTimesDestination> {
                            Text("PrayerTimes")
                        }
                        entry<SavedCitiesDestination> {
                            val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow
                                .collectAsStateWithLifecycle()
                            val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
                            val backState = rememberNavigationEventState(
                                currentInfo = NavigationEventInfo.None,
                            )
                            NavigationBackHandler(
                                state = backState,
                                isBackEnabled = editModeState && isResumed,
                                onBackCompleted = { editModeState = false },
                            )
                            Text(if (editModeState) "SavedCitiesEdit" else "SavedCitiesBrowse")
                        }
                        entry<CitySearchDestination> {
                            Text("CitySearch")
                        }
                    }
                }

                NavDisplay(
                    entries = navigationState.toEntries(entryProvider),
                    onBack = { navigator.goBack() },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeRule.runOnIdle {
            navigator.navigate(SavedCitiesDestination)
            navigator.navigate(CitySearchDestination(CitySearchPurpose.ADD_SAVED_CITY))
        }
        composeRule.onNodeWithText("CitySearch").assertIsDisplayed()

        // Pressing back on child route pops CitySearch without disabling parent edit mode
        Espresso.pressBack()
        composeRule.onNodeWithText("SavedCitiesEdit").assertIsDisplayed()
        assertEquals(SavedCitiesDestination, navigationState.currentRoute)
        assertEquals(true, isEditMode)

        // Pressing back when SavedCities is resumed exits edit mode first
        Espresso.pressBack()
        composeRule.onNodeWithText("SavedCitiesBrowse").assertIsDisplayed()
        assertEquals(SavedCitiesDestination, navigationState.currentRoute)
        assertEquals(false, isEditMode)

        // Next back press returns to start route
        Espresso.pressBack()
        composeRule.onNodeWithText("PrayerTimes").assertIsDisplayed()
        assertEquals(PrayerTimesDestination, navigationState.currentRoute)
    }

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Test
    fun switchingBetweenListDetailAndSupportingPaneScenes_doesNotReuseSeekableTransitionState() {
        lateinit var navigationState: NavigationState
        lateinit var navigator: Navigator

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                val topLevelRoutes = remember {
                    linkedSetOf<NavKey>(
                        PrayerTimesDestination,
                        SavedCitiesDestination,
                        SettingsDestination,
                    )
                }
                navigationState = rememberNavigationState(
                    startRoute = PrayerTimesDestination,
                    topLevelRoutes = topLevelRoutes,
                )
                navigator = remember(navigationState) { Navigator(navigationState) }

                val multiPaneDirective = remember {
                    PaneScaffoldDirective(
                        maxHorizontalPartitions = 2,
                        horizontalPartitionSpacerSize = 24.dp,
                        maxVerticalPartitions = 1,
                        verticalPartitionSpacerSize = 0.dp,
                        defaultPanePreferredWidth = 360.dp,
                        excludedBounds = emptyList(),
                    )
                }
                val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
                    directive = multiPaneDirective,
                )
                val supportingPaneStrategy = rememberSupportingPaneSceneStrategy<NavKey>(
                    backNavigationBehavior = BackNavigationBehavior.PopUntilCurrentDestinationChange,
                    directive = multiPaneDirective,
                )

                val entryProvider = remember(navigator) {
                    entryProvider<NavKey> {
                        entry<PrayerTimesDestination> {
                            Text("PrayerTimesRoot")
                        }
                        entry<SavedCitiesDestination>(
                            metadata = ListDetailSceneStrategy.listPane(
                                sceneKey = "saved_cities_list_detail",
                                detailPlaceholder = { Text("SavedCitiesPlaceholder") },
                            ),
                        ) {
                            Text("SavedCitiesList")
                        }
                        entry<SettingsDestination>(
                            metadata = SupportingPaneSceneStrategy.mainPane(
                                sceneKey = "settings_supporting_pane",
                            ),
                        ) {
                            Text("SettingsMain")
                        }
                    }
                }

                NavDisplay(
                    entries = navigationState.toEntries(entryProvider),
                    onBack = { navigator.goBack() },
                    sceneStrategies = listOf(listDetailStrategy, supportingPaneStrategy),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeRule.onNodeWithText("PrayerTimesRoot").assertIsDisplayed()

        composeRule.runOnIdle { navigator.navigate(SettingsDestination) }
        composeRule.onNodeWithText("SettingsMain").assertIsDisplayed()

        composeRule.runOnIdle { navigator.navigate(SavedCitiesDestination) }
        composeRule.onNodeWithText("SavedCitiesList").assertIsDisplayed()
        composeRule.onNodeWithText("SavedCitiesPlaceholder").assertIsDisplayed()

        composeRule.runOnIdle { navigator.navigate(SettingsDestination) }
        composeRule.onNodeWithText("SettingsMain").assertIsDisplayed()

        composeRule.runOnIdle { navigator.navigate(SavedCitiesDestination) }
        composeRule.onNodeWithText("SavedCitiesList").assertIsDisplayed()
    }
}
