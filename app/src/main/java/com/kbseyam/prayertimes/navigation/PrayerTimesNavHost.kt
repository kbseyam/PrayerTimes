package com.kbseyam.prayertimes.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.core.ui.components.CountryPresetDialog
import com.kbseyam.prayertimes.feature.citysearch.presentation.CitySearchRoute
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesRoute
import com.kbseyam.prayertimes.feature.qibla.presentation.QiblaRoute
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCitiesRoute
import com.kbseyam.prayertimes.feature.settings.presentation.SettingsRoute
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.AlarmSettingsRoute

@Composable
fun PrayerTimesNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    resetToPrayerTimesTrigger: Int = 0,
) {
    LaunchedEffect(resetToPrayerTimesTrigger) {
        if (resetToPrayerTimesTrigger > 0) {
            navController.popBackStack(MainDestination, inclusive = false)
        }
    }

    NavHost(
        navController = navController,
        startDestination = MainDestination,
        modifier = modifier.fillMaxSize(),
    ) {
        composable<MainDestination> {
            MainScreen(
                resetToPrayerTimesTrigger = resetToPrayerTimesTrigger,
                onNavigateToAlarmSettings = {
                    navController.navigate(AlarmSettingsDestination) {
                        launchSingleTop = true
                    }
                },
                onNavigateToCitySearch = { purpose ->
                    navController.navigate(CitySearchDestination(purpose = purpose)) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<AlarmSettingsDestination> {
            AlarmSettingsRoute(
                viewModel = hiltViewModel(),
                onNavigateBack = {
                    navController.popBackStack()
                },
            )
        }
        composable<CitySearchDestination> { backStackEntry ->
            val route = backStackEntry.toRoute<CitySearchDestination>()
            CitySearchRoute(
                viewModel = hiltViewModel(),
                onNavigateBack = {
                    navController.popBackStack()
                },
                onCitySelected = {
                    navController.popBackStack()
                },
                purpose = route.purpose,
            )
        }
    }
}

@Composable
fun MainScreen(
    onNavigateToAlarmSettings: () -> Unit,
    onNavigateToCitySearch: (CitySearchPurpose) -> Unit,
    modifier: Modifier = Modifier,
    resetToPrayerTimesTrigger: Int = 0,
    mainViewModel: MainViewModel = hiltViewModel(),
    tabNavController: NavHostController = rememberNavController(),
) {
    val context = LocalContext.current
    val presetPromptState by mainViewModel.presetPromptState.collectAsStateWithLifecycle()
    var lastHandledResetTrigger by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(resetToPrayerTimesTrigger) {
        if (resetToPrayerTimesTrigger > lastHandledResetTrigger) {
            lastHandledResetTrigger = resetToPrayerTimesTrigger
            tabNavController.navigate(PrayerTimesDestination) {
                popUpTo(tabNavController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    presetPromptState?.let { prompt ->
        CountryPresetDialog(
            countryName = prompt.locationData.getLocalizedCountryName(context),
            recommendedPreset = prompt.recommendedPreset,
            onApply = mainViewModel::onApplyRecommendedPreset,
            onDismiss = mainViewModel::onDismissPresetPrompt,
        )
    }

    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val isSelected = currentDestination.isTopLevelDestination(destination)
                item(
                    selected = isSelected,
                    onClick = {
                        if (!isSelected) {
                            tabNavController.navigate(destination.toRoute()) {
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
                    label = {
                        Text(
                            text = stringResource(destination.titleTextId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        NavHost(
            navController = tabNavController,
            startDestination = PrayerTimesDestination,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable<PrayerTimesDestination> {
                PrayerTimesRoute(
                    viewModel = hiltViewModel(),
                )
            }
            composable<SavedCitiesDestination> {
                SavedCitiesRoute(
                    viewModel = hiltViewModel(),
                    onAddCityClick = {
                        onNavigateToCitySearch(CitySearchPurpose.ADD_SAVED_CITY)
                    },
                )
            }
            composable<QiblaDestination> {
                QiblaRoute(
                    viewModel = hiltViewModel(),
                )
            }
            composable<SettingsDestination> {
                SettingsRoute(
                    viewModel = hiltViewModel(),
                    onNavigateToAlarmSettings = onNavigateToAlarmSettings,
                    onNavigateToCitySearch = {
                        onNavigateToCitySearch(CitySearchPurpose.SELECT_PRIMARY_CITY)
                    },
                )
            }
        }
    }
}

private fun TopLevelDestination.toRoute(): Any = when (this) {
    TopLevelDestination.PRAYER_TIMES -> PrayerTimesDestination
    TopLevelDestination.SAVED_CITIES -> SavedCitiesDestination
    TopLevelDestination.QIBLA -> QiblaDestination
    TopLevelDestination.SETTINGS -> SettingsDestination
}

private fun NavDestination?.isTopLevelDestination(destination: TopLevelDestination): Boolean {
    return when (destination) {
        TopLevelDestination.PRAYER_TIMES -> this?.hasRoute<PrayerTimesDestination>() == true
        TopLevelDestination.SAVED_CITIES -> this?.hasRoute<SavedCitiesDestination>() == true
        TopLevelDestination.QIBLA -> this?.hasRoute<QiblaDestination>() == true
        TopLevelDestination.SETTINGS -> this?.hasRoute<SettingsDestination>() == true
    }
}
