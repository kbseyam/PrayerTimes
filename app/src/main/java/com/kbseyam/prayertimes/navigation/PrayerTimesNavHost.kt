package com.kbseyam.prayertimes.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.SupportingPaneSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberSupportingPaneSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.core.ui.components.CountryPresetDialog
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.feature.citysearch.presentation.CitySearchRoute
import com.kbseyam.prayertimes.feature.citysearch.presentation.CitySearchViewModel
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.MonthlyPrayerTimesRoute
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.MonthlyPrayerTimesViewModel
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesRoute
import com.kbseyam.prayertimes.feature.prayertimes.presentation.PrayerTimesViewModel
import com.kbseyam.prayertimes.feature.qibla.presentation.QiblaRoute
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCitiesRoute
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCitiesViewModel
import com.kbseyam.prayertimes.feature.savedcities.presentation.SavedCityDetailRoute
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCityDetailPlaceholder
import com.kbseyam.prayertimes.feature.settings.presentation.SettingsRoute
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.AlarmSettingsRoute
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val TAB_ORDINAL_METADATA_KEY = "tab_ordinal"
private const val SAVED_CITIES_SCENE_KEY = "saved_cities_list_detail"
private const val SETTINGS_SCENE_KEY = "settings_supporting_pane"

private val TOP_LEVEL_ROUTES: Set<NavKey> = TopLevelDestination.entries
    .mapTo(linkedSetOf()) { it.route }

@Immutable
private data class SavedCitiesNavFlags(
    val isEditMode: Boolean,
    val isLoading: Boolean,
)

@Immutable
data class ActiveShortcutContext(
    val showTopLevelNavigation: Boolean = true,
    val canRefreshLocation: Boolean = false,
    val canAddCity: Boolean = false,
    val canFocusSearch: Boolean = false,
    val canDismissMode: Boolean = false,
)

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun PrayerTimesNavHost(
    modifier: Modifier = Modifier,
    shouldResetToPrayerTimes: Boolean = false,
    onResetToPrayerTimesHandled: () -> Unit = {},
    onShortcutContextChanged: (ActiveShortcutContext) -> Unit = {},
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val presetPromptState by mainViewModel.presetPromptState.collectAsStateWithLifecycle()
    val prayerTimesViewModel: PrayerTimesViewModel = hiltViewModel()
    val savedCitiesViewModel: SavedCitiesViewModel = hiltViewModel()
    val savedCitiesFlags by remember(savedCitiesViewModel) {
        savedCitiesViewModel.uiState
            .map { SavedCitiesNavFlags(isEditMode = it.isEditMode, isLoading = it.isLoading) }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(
        initialValue = SavedCitiesNavFlags(isEditMode = false, isLoading = true),
    )
    var refreshShortcutTick by rememberSaveable { mutableIntStateOf(0) }
    var hasCitySearchQuery by rememberSaveable { mutableStateOf(value = false) }
    var isQiblaModalOpen by rememberSaveable { mutableStateOf(value = false) }

    val navigationState = rememberNavigationState(
        startRoute = PrayerTimesDestination,
        topLevelRoutes = TOP_LEVEL_ROUTES,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    LaunchedEffect(shouldResetToPrayerTimes) {
        if (shouldResetToPrayerTimes) {
            navigator.resetToStart()
            onResetToPrayerTimesHandled()
        }
    }

    presetPromptState?.let { prompt ->
        val configuration = LocalConfiguration.current
        val activeLocale = remember(configuration) { configuration.locales[0] }
        val countryName = remember(prompt.locationData, activeLocale, context) {
            prompt.locationData.getLocalizedCountryName(context)
        }
        CountryPresetDialog(
            countryName = countryName,
            recommendedPreset = prompt.recommendedPreset,
            onApply = mainViewModel::onApplyRecommendedPreset,
            onDismiss = mainViewModel::onDismissPresetPrompt,
        )
    }

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    val isExpandedMultiPane = directive.maxHorizontalPartitions > 1
    val listDetailSceneStrategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val supportingPaneSceneStrategy = rememberSupportingPaneSceneStrategy<NavKey>(
        backNavigationBehavior = BackNavigationBehavior.PopUntilCurrentDestinationChange,
        directive = directive,
    )

    val entryProvider = remember(navigator, isExpandedMultiPane, prayerTimesViewModel, savedCitiesViewModel) {
        entryProvider {
            entry<PrayerTimesDestination>(
                metadata = tabOrderMetadata(TopLevelDestination.PRAYER_TIMES),
            ) {
                PrayerTimesRoute(
                    viewModel = prayerTimesViewModel,
                    refreshShortcutTick = refreshShortcutTick,
                    onOpenMonthlyTimes = { date ->
                        if (navigator.state.currentRoute == PrayerTimesDestination) {
                            navigator.navigate(
                                MonthlyPrayerTimesDestination(
                                    cityId = null,
                                    initialDateIso = date.toString(),
                                ),
                            )
                        }
                    },
                )
            }
            entry<SavedCitiesDestination>(
                metadata = tabOrderMetadata(TopLevelDestination.SAVED_CITIES) +
                    ListDetailSceneStrategy.listPane(
                        sceneKey = SAVED_CITIES_SCENE_KEY,
                        detailPlaceholder = {
                            SavedCityDetailPlaceholder(
                                windowInsets = if (isExpandedMultiPane) {
                                    WindowInsets.safeDrawing.only(
                                        WindowInsetsSides.Vertical + WindowInsetsSides.End,
                                    )
                                } else {
                                    WindowInsets.safeDrawing
                                },
                            )
                        },
                    ),
            ) {
                val activeDetailCityId = (navigationState.currentRoute as? SavedCityDetailDestination)?.cityId
                SavedCitiesRoute(
                    viewModel = savedCitiesViewModel,
                    activeDetailCityId = activeDetailCityId,
                    onAddCityClick = dropUnlessResumed {
                        navigator.navigate(CitySearchDestination(purpose = CitySearchPurpose.ADD_SAVED_CITY))
                    },
                    onOpenCityDetail = { cityId ->
                        navigator.openSavedCityDetail(cityId)
                    },
                )
            }
            entry<SavedCityDetailDestination>(
                metadata = ListDetailSceneStrategy.detailPane(
                    sceneKey = SAVED_CITIES_SCENE_KEY,
                ),
            ) { key ->
                SavedCityDetailRoute(
                    cityId = key.cityId,
                    viewModel = savedCitiesViewModel,
                    showBackButton = !isExpandedMultiPane,
                    onNavigateBack = {
                        if (navigator.state.currentRoute == key) {
                            navigator.goBack()
                        }
                    },
                    onOpenMonthlyTimes = { cityId, date ->
                        if (navigator.state.currentRoute == key) {
                            navigator.navigate(
                                MonthlyPrayerTimesDestination(
                                    cityId = cityId,
                                    initialDateIso = date.toString(),
                                ),
                            )
                        }
                    },
                )
            }
            entry<QiblaDestination>(
                metadata = tabOrderMetadata(TopLevelDestination.QIBLA),
            ) {
                QiblaRoute(
                    viewModel = hiltViewModel(),
                    refreshShortcutTick = refreshShortcutTick,
                    onModalVisibilityChanged = { isQiblaModalOpen = it },
                )
            }
            entry<SettingsDestination>(
                metadata = tabOrderMetadata(TopLevelDestination.SETTINGS) +
                    SupportingPaneSceneStrategy.mainPane(
                        sceneKey = SETTINGS_SCENE_KEY,
                    ),
            ) {
                SettingsRoute(
                    viewModel = hiltViewModel(),
                    onNavigateToAlarmSettings = dropUnlessResumed {
                        navigator.navigate(AlarmSettingsDestination)
                    },
                    onNavigateToCitySearch = dropUnlessResumed {
                        navigator.navigate(CitySearchDestination(purpose = CitySearchPurpose.SELECT_PRIMARY_CITY))
                    },
                )
            }
            entry<AlarmSettingsDestination>(
                metadata = SupportingPaneSceneStrategy.supportingPane(
                    sceneKey = SETTINGS_SCENE_KEY,
                ),
            ) {
                AlarmSettingsRoute(
                    viewModel = hiltViewModel(),
                    showBackButton = !isExpandedMultiPane,
                    onNavigateBack = dropUnlessResumed {
                        navigator.goBack()
                    },
                )
            }
            entry<CitySearchDestination> { key ->
                val viewModel = hiltViewModel<CitySearchViewModel, CitySearchViewModel.Factory>(
                    creationCallback = { factory -> factory.create(key.purpose) },
                )
                CitySearchRoute(
                    viewModel = viewModel,
                    onNavigateBack = dropUnlessResumed {
                        navigator.goBack()
                    },
                    onCitySelected = {
                        if (navigationState.currentRoute is CitySearchDestination) {
                            navigator.goBack()
                        }
                    },
                    onHasSearchQueryChanged = { hasCitySearchQuery = it },
                )
            }
            entry<MonthlyPrayerTimesDestination> { key ->
                val viewModel = hiltViewModel<MonthlyPrayerTimesViewModel, MonthlyPrayerTimesViewModel.Factory>(
                    creationCallback = { factory ->
                        factory.create(
                            cityId = key.cityId,
                            initialDateIso = key.initialDateIso,
                        )
                    },
                )
                MonthlyPrayerTimesRoute(
                    viewModel = viewModel,
                    onNavigateBack = {
                        if (navigator.state.currentRoute == key) {
                            navigator.goBack()
                        }
                    },
                    onDaySelected = { selectedDate ->
                        if (navigator.state.currentRoute == key) {
                            if (key.cityId == null) {
                                prayerTimesViewModel.onSelectDate(selectedDate)
                            } else {
                                savedCitiesViewModel.onSelectDateForCity(key.cityId, selectedDate)
                            }
                            navigator.goBack()
                        }
                    },
                )
            }
        }
    }

    val isTopLevelScreen = navigationState.currentRoute in TOP_LEVEL_ROUTES
    val isMultiPaneDetailOrSupporting = isExpandedMultiPane && (
        (navigationState.currentRoute is SavedCityDetailDestination) ||
            (navigationState.currentRoute is AlarmSettingsDestination)
        )
    val shouldShowNavBar = isTopLevelScreen || isMultiPaneDetailOrSupporting
    val isOnSavedCitiesScreen = (navigationState.currentRoute == SavedCitiesDestination) ||
        (isExpandedMultiPane && (navigationState.currentRoute is SavedCityDetailDestination))
    val canRefreshLocation = (navigationState.currentRoute == PrayerTimesDestination) ||
        (navigationState.currentRoute == QiblaDestination)
    val canFocusSearch = navigationState.currentRoute is CitySearchDestination
    val isModalOpen = (presetPromptState != null) || isQiblaModalOpen
    val canDismissMode = isModalOpen ||
        (isOnSavedCitiesScreen && savedCitiesFlags.isEditMode) ||
        (canFocusSearch && hasCitySearchQuery)
    val shortcutContext = ActiveShortcutContext(
        showTopLevelNavigation = shouldShowNavBar && !isModalOpen,
        canRefreshLocation = canRefreshLocation && !isModalOpen,
        canAddCity = isOnSavedCitiesScreen && !savedCitiesFlags.isLoading && !isModalOpen,
        canFocusSearch = canFocusSearch && !isModalOpen,
        canDismissMode = canDismissMode,
    )
    SideEffect(shortcutContext, onShortcutContextChanged) {
        onShortcutContextChanged(shortcutContext)
    }

    val layoutType = NavigationSuiteScaffoldDefaults.navigationSuiteType(windowAdaptiveInfo)
    val navigationSuiteScaffoldState = rememberNavigationSuiteScaffoldState(
        initialValue = if (shouldShowNavBar) {
            NavigationSuiteScaffoldValue.Visible
        } else {
            NavigationSuiteScaffoldValue.Hidden
        },
    )

    LaunchedEffect(shouldShowNavBar) {
        if (shouldShowNavBar) {
            navigationSuiteScaffoldState.show()
        } else {
            navigationSuiteScaffoldState.hide()
        }
    }

    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val predictiveSpatialSpec = remember {
        spring<IntOffset>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }
    val predictiveEffectsSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }
    val directionSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    NavigationSuiteScaffold(
        layoutType = layoutType,
        state = navigationSuiteScaffoldState,
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val isSelected = destination.route == navigationState.topLevelRoute
                item(
                    selected = isSelected,
                    onClick = {
                        navigator.navigate(destination.route)
                    },
                    icon = {
                        Icon(
                            imageVector = if (isSelected) destination.selectedIcon else destination.icon,
                            contentDescription = null,
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(destination.titleTextId),
                            style = if (isSelected) {
                                MaterialTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                )
            }
        },
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                    when {
                        event.isCtrlPressed -> {
                            val targetDestination = if (shouldShowNavBar) {
                                when (event.key) {
                                    Key.One -> TopLevelDestination.PRAYER_TIMES
                                    Key.Two -> TopLevelDestination.SAVED_CITIES
                                    Key.Three -> TopLevelDestination.QIBLA
                                    Key.Four -> TopLevelDestination.SETTINGS
                                    else -> null
                                }
                            } else {
                                null
                            }
                            when {
                                targetDestination != null -> {
                                    navigator.navigate(targetDestination.route)
                                    true
                                }
                                canRefreshLocation && event.key == Key.R -> {
                                    refreshShortcutTick++
                                    true
                                }
                                isOnSavedCitiesScreen && event.key == Key.N &&
                                    !savedCitiesFlags.isLoading -> {
                                    navigator.navigate(
                                        CitySearchDestination(purpose = CitySearchPurpose.ADD_SAVED_CITY),
                                    )
                                    true
                                }
                                else -> false
                            }
                        }
                        canRefreshLocation && event.key == Key.F5 -> {
                            refreshShortcutTick++
                            true
                        }
                        isOnSavedCitiesScreen && event.key == Key.Escape &&
                            savedCitiesFlags.isEditMode -> {
                            savedCitiesViewModel.onToggleEditMode()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
    ) {
        NavDisplay(
            entries = navigationState.toEntries(entryProvider),
            onBack = { navigator.goBack() },
            sceneStrategies = listOf(listDetailSceneStrategy, supportingPaneSceneStrategy),
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                resolveNavigationTransition(
                    initialScene = initialState,
                    targetScene = targetState,
                    isPop = false,
                    directionSign = directionSign,
                    spatialSpec = spatialSpec,
                    effectsSpec = effectsSpec,
                )
            },
            popTransitionSpec = {
                resolveNavigationTransition(
                    initialScene = initialState,
                    targetScene = targetState,
                    isPop = true,
                    directionSign = directionSign,
                    spatialSpec = spatialSpec,
                    effectsSpec = effectsSpec,
                )
            },
            predictivePopTransitionSpec = { swipeEdge ->
                val popDirection = when (swipeEdge) {
                    NavigationEvent.EDGE_LEFT -> 1
                    NavigationEvent.EDGE_RIGHT -> -1
                    else -> directionSign
                }
                horizontalSlideTransform(
                    enterOffsetDirection = -popDirection,
                    exitOffsetDirection = popDirection,
                    spatialSpec = predictiveSpatialSpec,
                    effectsSpec = predictiveEffectsSpec,
                )
            },
        )
    }
}

private fun tabOrderMetadata(destination: TopLevelDestination): Map<String, Any> =
    mapOf(TAB_ORDINAL_METADATA_KEY to destination.ordinal)

private fun directTabOrdinal(scene: Scene<NavKey>): Int? =
    scene.entries.lastOrNull()?.metadata?.get(TAB_ORDINAL_METADATA_KEY) as? Int

private fun owningTabOrdinal(scene: Scene<NavKey>): Int? =
    directTabOrdinal(scene)
        ?: scene.previousEntries.asReversed().firstNotNullOfOrNull {
            it.metadata[TAB_ORDINAL_METADATA_KEY] as? Int
        }

private fun resolveNavigationTransition(
    initialScene: Scene<NavKey>,
    targetScene: Scene<NavKey>,
    isPop: Boolean,
    directionSign: Int,
    spatialSpec: FiniteAnimationSpec<IntOffset>,
    effectsSpec: FiniteAnimationSpec<Float>,
): ContentTransform {
    val initialOrdinal = directTabOrdinal(initialScene)
    val targetOrdinal = directTabOrdinal(targetScene)
    val owningInitialOrdinal = owningTabOrdinal(initialScene)

    return if ((initialOrdinal != null) && (targetOrdinal != null)) {
        val slideDirection = if (targetOrdinal >= initialOrdinal) directionSign else -directionSign
        horizontalSlideTransform(
            enterOffsetDirection = slideDirection,
            exitOffsetDirection = -slideDirection,
            spatialSpec = spatialSpec,
            effectsSpec = effectsSpec,
        )
    } else if ((owningInitialOrdinal != null) && (targetOrdinal != null) && (owningInitialOrdinal != targetOrdinal)) {
        val slideDirection = if (targetOrdinal >= owningInitialOrdinal) directionSign else -directionSign
        horizontalSlideTransform(
            enterOffsetDirection = slideDirection,
            exitOffsetDirection = -slideDirection,
            spatialSpec = spatialSpec,
            effectsSpec = effectsSpec,
        )
    } else if (isPop) {
        horizontalSlideTransform(
            enterOffsetDirection = -directionSign,
            exitOffsetDirection = directionSign,
            spatialSpec = spatialSpec,
            effectsSpec = effectsSpec,
        )
    } else {
        horizontalSlideTransform(
            enterOffsetDirection = directionSign,
            exitOffsetDirection = -directionSign,
            spatialSpec = spatialSpec,
            effectsSpec = effectsSpec,
        )
    }
}

private fun horizontalSlideTransform(
    enterOffsetDirection: Int,
    exitOffsetDirection: Int,
    spatialSpec: FiniteAnimationSpec<IntOffset>,
    effectsSpec: FiniteAnimationSpec<Float>,
    exitFraction: Int = 4,
): ContentTransform =
    (slideInHorizontally(animationSpec = spatialSpec) { enterOffsetDirection * (it / 4) } +
        fadeIn(animationSpec = effectsSpec)) togetherWith
        (slideOutHorizontally(animationSpec = spatialSpec) { exitOffsetDirection * (it / exitFraction) } +
            fadeOut(animationSpec = effectsSpec))
