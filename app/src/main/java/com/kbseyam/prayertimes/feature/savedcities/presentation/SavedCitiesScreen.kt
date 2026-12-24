package com.kbseyam.prayertimes.feature.savedcities.presentation

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.ExpressiveContainedLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.prayer.formatLocalizedNumber
import com.kbseyam.prayertimes.core.ui.prayer.isolateLtr
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCitiesEmptyState
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCityCard
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.sampleSavedCitySchedule
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

@Composable
fun SavedCitiesRoute(
    viewModel: SavedCitiesViewModel,
    onAddCityClick: () -> Unit,
    onOpenCityDetail: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeDetailCityId: Int? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val editModeBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)

    NavigationBackHandler(
        state = editModeBackState,
        isBackEnabled = uiState.isEditMode && isResumed,
        onBackCompleted = viewModel::onToggleEditMode,
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.acquireTicker(lifecycleOwner)
                Lifecycle.Event.ON_STOP -> viewModel.releaseTicker(lifecycleOwner)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.releaseTicker(lifecycleOwner)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val editModeBackProgress = remember(editModeBackState) {
        {
            (editModeBackState.transitionState as? NavigationEventTransitionState.InProgress)
                ?.latestEvent?.progress ?: 0f
        }
    }

    SavedCitiesScreen(
        uiState = uiState,
        currentInstant = viewModel.currentInstant,
        editModeBackProgress = editModeBackProgress,
        activeDetailCityId = activeDetailCityId,
        onAddCityClick = onAddCityClick,
        onToggleEditMode = viewModel::onToggleEditMode,
        onPreviousDay = viewModel::onPreviousDay,
        onNextDay = viewModel::onNextDay,
        onToday = viewModel::onToday,
        onOpenCityDetail = { cityId ->
            viewModel.onSelectCityForDetail(cityId)
            onOpenCityDetail(cityId)
        },
        onSetAsPrimaryCity = viewModel::onSetAsPrimaryCity,
        onRemoveCity = viewModel::onRemoveCity,
        onMoveCityUp = viewModel::onMoveCityUp,
        onMoveCityDown = viewModel::onMoveCityDown,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SavedCitiesScreen(
    uiState: SavedCitiesUiState,
    currentInstant: StateFlow<Instant>,
    onAddCityClick: () -> Unit,
    onToggleEditMode: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onOpenCityDetail: (Int) -> Unit,
    onSetAsPrimaryCity: (CityEntity) -> Unit,
    onRemoveCity: (CityEntity) -> Unit,
    onMoveCityUp: (Int) -> Unit,
    onMoveCityDown: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeDetailCityId: Int? = null,
    editModeBackProgress: () -> Float = { 0f },
) {
    val context = LocalContext.current
    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    val isMediumOrExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isMultiPane = directive.maxHorizontalPartitions > 1
    val isDesktop = rememberIsDesktopEnvironment()
    val horizontalPadding = if (isMediumOrExpanded) 24.dp else 16.dp

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val gridState = rememberLazyGridState()
    val isFabExpanded by remember(gridState) {
        computedStateOf {
            gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 40
        }
    }

    val screenFocusRequester = remember { FocusRequester() }
    SideEffect(Unit) {
        screenFocusRequester.requestFocus()
    }

    val editModeScaleProvider = rememberEditModeBackScale(
        isEditMode = uiState.isEditMode,
        backProgressProvider = editModeBackProgress,
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(screenFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                    when {
                        event.isCtrlPressed && event.key == Key.N && !uiState.isLoading -> {
                            onAddCityClick()
                            true
                        }
                        event.key == Key.Escape && uiState.isEditMode -> {
                            onToggleEditMode()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = if (isMultiPane) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
        } else {
            WindowInsets.safeDrawing
        },
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.saved_cities_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                windowInsets = if (isMultiPane) {
                    TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Start)
                } else {
                    TopAppBarDefaults.windowInsets
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                actions = {
                    val actionEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    val actionSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                    AnimatedVisibility(
                        visible = uiState.cities.isNotEmpty(),
                        enter = fadeIn(animationSpec = actionEffectsSpec) +
                            scaleIn(initialScale = 0.85f, animationSpec = actionSpatialSpec),
                        exit = fadeOut(animationSpec = actionEffectsSpec) +
                            scaleOut(targetScale = 0.85f, animationSpec = actionSpatialSpec),
                    ) {
                        val actionLabel = stringResource(
                            if (uiState.isEditMode) {
                                R.string.saved_cities_done
                            } else {
                                R.string.saved_cities_edit
                            },
                        )
                        val tooltipText = if (isDesktop && uiState.isEditMode) {
                            stringResource(R.string.saved_cities_done_tooltip)
                        } else {
                            actionLabel
                        }
                        AdaptivePlainTooltip(tooltipText = tooltipText) {
                            FilledTonalIconToggleButton(
                                checked = uiState.isEditMode,
                                onCheckedChange = { onToggleEditMode() },
                                shapes = IconButtonDefaults.toggleableShapes(),
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                AnimatedContent(
                                    targetState = uiState.isEditMode,
                                    transitionSpec = {
                                        (fadeIn(animationSpec = actionEffectsSpec) +
                                            scaleIn(initialScale = 0.8f, animationSpec = actionSpatialSpec)) togetherWith
                                            (fadeOut(animationSpec = actionEffectsSpec) +
                                                scaleOut(targetScale = 0.8f, animationSpec = actionSpatialSpec))
                                    },
                                    label = "SavedCitiesEditToggleIcon",
                                ) { isEditing ->
                                    Icon(
                                        imageVector = if (isEditing) {
                                            Icons.Rounded.Check
                                        } else {
                                            Icons.Rounded.Edit
                                        },
                                        contentDescription = stringResource(
                                            if (isEditing) {
                                                R.string.saved_cities_done
                                            } else {
                                                R.string.saved_cities_edit
                                            },
                                        ),
                                    )
                                }
                            }
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            val fabEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val fabSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
            AnimatedVisibility(
                visible = !uiState.isLoading && uiState.cities.isNotEmpty(),
                enter = fadeIn(animationSpec = fabEffectsSpec) +
                    scaleIn(initialScale = 0.85f, animationSpec = fabSpatialSpec),
                exit = fadeOut(animationSpec = fabEffectsSpec) +
                    scaleOut(targetScale = 0.85f, animationSpec = fabSpatialSpec),
            ) {
                val addCityLabel = stringResource(R.string.saved_cities_add_city)
                val addCityTooltip = stringResource(
                    if (isDesktop) {
                        R.string.saved_cities_add_city_tooltip
                    } else {
                        R.string.saved_cities_add_city
                    },
                )
                val fabContent: @Composable () -> Unit = {
                    ExtendedFloatingActionButton(
                        onClick = onAddCityClick,
                        expanded = isFabExpanded,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                            )
                        },
                        text = {
                            Text(
                                text = addCityLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    )
                }
                if (isDesktop || !isFabExpanded) {
                    AdaptivePlainTooltip(
                        tooltipText = addCityTooltip,
                        content = fabContent,
                    )
                } else {
                    fabContent()
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveContainedLoadingIndicator()
                    }
                }

                uiState.cities.isEmpty() -> {
                    SavedCitiesEmptyState(
                        onAddCityClick = onAddCityClick,
                        contentPadding = innerPadding,
                        modifier = Modifier.consumeWindowInsets(innerPadding),
                    )
                }

                else -> {
                    SavedCitiesListContent(
                        uiState = uiState,
                        use24HourFormat = use24HourFormat,
                        currentInstant = currentInstant,
                        horizontalPadding = horizontalPadding,
                        gridState = gridState,
                        isMultiPane = isMultiPane,
                        activeDetailCityId = activeDetailCityId,
                        contentPadding = innerPadding,
                        itemScaleProvider = editModeScaleProvider,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        onToday = onToday,
                        onCardClick = { cityId ->
                            if (!uiState.isEditMode) {
                                onOpenCityDetail(cityId)
                            }
                        },
                        onSetAsPrimaryCity = onSetAsPrimaryCity,
                        onRemoveCity = onRemoveCity,
                        onMoveCityUp = onMoveCityUp,
                        onMoveCityDown = onMoveCityDown,
                    )
                }
            }

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun rememberEditModeBackScale(
    isEditMode: Boolean,
    backProgressProvider: () -> Float,
): () -> Float {
    val scaleAnimatable = remember { Animatable(1f) }
    val currentBackProgressProvider by rememberUpdatedState(backProgressProvider)
    val backSettleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(isEditMode) {
        snapshotFlow {
            if (isEditMode) currentBackProgressProvider().coerceIn(0f, 1f) else 0f
        }.collectLatest { progress ->
            val targetScale = 1f - (progress * 0.04f)
            if (progress > 0f) {
                scaleAnimatable.snapTo(targetScale)
            } else if (scaleAnimatable.value != 1f) {
                scaleAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = backSettleSpec,
                )
            }
        }
    }

    return remember(scaleAnimatable) {
        { scaleAnimatable.value }
    }
}

@Composable
private fun SavedCitiesListContent(
    uiState: SavedCitiesUiState,
    use24HourFormat: Boolean,
    currentInstant: StateFlow<Instant>,
    horizontalPadding: Dp,
    gridState: LazyGridState,
    isMultiPane: Boolean,
    activeDetailCityId: Int?,
    contentPadding: PaddingValues,
    itemScaleProvider: () -> Float,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onCardClick: (Int) -> Unit,
    onSetAsPrimaryCity: (CityEntity) -> Unit,
    onRemoveCity: (CityEntity) -> Unit,
    onMoveCityUp: (Int) -> Unit,
    onMoveCityDown: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowState = currentInstant.collectAsStateWithLifecycle()
    val nowProvider = remember(nowState) { { nowState.value } }
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val extraHorizontalPadding = if (isMultiPane) {
            0.dp
        } else {
            ((maxWidth - 840.dp) / 2).coerceAtLeast(0.dp)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(340.dp),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(contentPadding),
            contentPadding = contentPadding + PaddingValues(
                start = horizontalPadding + extraHorizontalPadding,
                end = if (isMultiPane) 0.dp else horizontalPadding + extraHorizontalPadding,
                top = 8.dp,
                bottom = 96.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item(
            key = "day_comparison_bar",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "day_bar",
        ) {
            DayComparisonBar(
                dayOffset = uiState.dayOffset,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onToday = onToday,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val scale = itemScaleProvider()
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }

        itemsIndexed(
            items = uiState.cities,
            key = { _, item -> item.city.id },
            contentType = { _, _ -> "saved_city_card" },
        ) { index, citySchedule ->
            SavedCityCard(
                citySchedule = citySchedule,
                use24HourFormat = use24HourFormat,
                isExpanded = false,
                isEditMode = uiState.isEditMode,
                canMoveUp = index > 0,
                canMoveDown = index < uiState.cities.lastIndex,
                nowProvider = nowProvider,
                onCardClick = { onCardClick(citySchedule.city.id) },
                onSetAsPrimary = { onSetAsPrimaryCity(citySchedule.city) },
                onRemove = { onRemoveCity(citySchedule.city) },
                onMoveUp = { onMoveCityUp(citySchedule.city.id) },
                onMoveDown = { onMoveCityDown(citySchedule.city.id) },
                activeLocale = activeLocale,
                haptic = haptic,
                isSelectedInPane = isMultiPane && (activeDetailCityId == citySchedule.city.id),
                showFullGrid = !isMultiPane,
                isToday = uiState.dayOffset == 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .graphicsLayer {
                        val scale = itemScaleProvider()
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
    }
}

@Composable
private fun DayComparisonBar(
    dayOffset: Long,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLocale = LocalConfiguration.current.locales[0]
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        val prevLabel = stringResource(R.string.nav_previous_day)
        val nextLabel = stringResource(R.string.nav_next_day)
        val todayLabel = stringResource(R.string.nav_today)
        val isToday = dayOffset == 0L
        val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
        val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
        val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
        val prevInteractionSource = remember { MutableInteractionSource() }
        val todayInteractionSource = remember { MutableInteractionSource() }
        val nextInteractionSource = remember { MutableInteractionSource() }
        val buttonLabel = if (isToday) {
            stringResource(R.string.today)
        } else {
            val offsetLabel = when {
                dayOffset == 1L -> stringResource(R.string.tomorrow)
                dayOffset == -1L -> stringResource(R.string.saved_cities_day_yesterday)
                dayOffset > 0L -> stringResource(
                    R.string.saved_cities_day_offset_ahead,
                    isolateLtr("+${formatLocalizedNumber(dayOffset, activeLocale)}"),
                )
                else -> stringResource(
                    R.string.saved_cities_day_offset_behind,
                    isolateLtr("-${formatLocalizedNumber(abs(dayOffset), activeLocale)}"),
                )
            }
            stringResource(
                R.string.saved_cities_bullet_format,
                offsetLabel,
                todayLabel,
            )
        }

        ButtonGroup(
            overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            customItem(
                buttonGroupContent = {
                    AdaptivePlainTooltip(
                        tooltipText = prevLabel,
                        modifier = Modifier.animateWidth(
                            interactionSource = prevInteractionSource,
                            compressionLimit = 8.dp,
                        ),
                    ) {
                        FilledTonalIconButton(
                            onClick = onPreviousDay,
                            shapes = IconButtonDefaults.shapes(
                                shape = leadingShapes.shape,
                                pressedShape = leadingShapes.pressedShape,
                            ),
                            interactionSource = prevInteractionSource,
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = prevLabel,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(prevLabel) },
                        onClick = {
                            menuState.dismiss()
                            onPreviousDay()
                        },
                    )
                },
            )

            customItem(
                buttonGroupContent = {
                    ToggleButton(
                        checked = isToday,
                        onCheckedChange = {
                            if (!isToday) {
                                onToday()
                            }
                        },
                        shapes = middleShapes,
                        interactionSource = todayInteractionSource,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = todayInteractionSource,
                                compressionLimit = 16.dp,
                            )
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { menuState ->
                    if (!isToday) {
                        DropdownMenuItem(
                            text = { Text(todayLabel) },
                            onClick = {
                                menuState.dismiss()
                                onToday()
                            },
                        )
                    }
                },
            )

            customItem(
                buttonGroupContent = {
                    AdaptivePlainTooltip(
                        tooltipText = nextLabel,
                        modifier = Modifier.animateWidth(
                            interactionSource = nextInteractionSource,
                            compressionLimit = 8.dp,
                        ),
                    ) {
                        FilledTonalIconButton(
                            onClick = onNextDay,
                            shapes = IconButtonDefaults.shapes(
                                shape = trailingShapes.shape,
                                pressedShape = trailingShapes.pressedShape,
                            ),
                            interactionSource = nextInteractionSource,
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = nextLabel,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(nextLabel) },
                        onClick = {
                            menuState.dismiss()
                            onNextDay()
                        },
                    )
                },
            )
        }
    }
}

private val previewTokyoCitySchedule = SavedCitySchedule(
    city = CityEntity(
        id = 1850147,
        nameAr = "طوكيو",
        nameEn = "Tokyo",
        searchAliases = "Tokyo",
        country = "JP",
        latitude = 35.6895,
        longitude = 139.6917,
        elevation = 40,
        timezone = "Asia/Tokyo",
        population = 8336599,
    ),
    schedule = DailyPrayerSchedule(
        date = LocalDate.of(2026, 12, 6),
        hijrahDate = null,
        locationData = LocationData(
            latitude = 35.6895,
            longitude = 139.6917,
            cityName = "Tokyo",
            countryName = "Japan",
            timeZoneId = "Asia/Tokyo",
            isCustomLocation = true,
            cityNameAr = "طوكيو",
            countryCode = "JP",
        ),
        prayers = listOf(
            PrayerItem(PrayerType.FAJR, Instant.now().plusSeconds(10800), LocalTime.of(5, 1), isNext = true, isCurrent = false),
            PrayerItem(PrayerType.SUNRISE, Instant.now().plusSeconds(14400), LocalTime.of(6, 36), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.DHUHR, Instant.now().plusSeconds(28800), LocalTime.of(11, 32), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.ASR, Instant.now().plusSeconds(36000), LocalTime.of(14, 10), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.MAGHRIB, Instant.now().plusSeconds(43200), LocalTime.of(16, 28), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.ISHA, Instant.now().plusSeconds(46800), LocalTime.of(17, 56), isNext = false, isCurrent = true),
        ),
        nextPrayer = PrayerItem(PrayerType.FAJR, Instant.now().plusSeconds(10800), LocalTime.of(5, 1), isNext = true, isCurrent = false),
        currentPrayer = PrayerItem(PrayerType.ISHA, Instant.now().plusSeconds(46800), LocalTime.of(17, 56), isNext = false, isCurrent = true),
        timeRemainingToNext = Duration.ofSeconds(10800),
        nextDayFajr = null,
    ),
    preset = CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.SHAFI),
    cityLocalDate = LocalDate.of(2026, 12, 6),
    dayDifferenceFromHome = 0L,
    timezoneOffsetDeltaSeconds = 21600,
)

@Preview(name = "Light Theme - Phone", showBackground = true)
@Composable
private fun SavedCitiesScreenLightPreview() {
    PrayerTimesTheme(darkTheme = false) {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule, previewTokyoCitySchedule),
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}

@Preview(name = "Dark Theme - Phone", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedCitiesScreenDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule, previewTokyoCitySchedule),
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}

@Preview(name = "Tablet - Expanded Multi-Pane", showBackground = true, device = "spec:width=1280dp,height=800dp")
@Composable
private fun SavedCitiesScreenTabletPreview() {
    PrayerTimesTheme {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule, previewTokyoCitySchedule),
                selectedCityId = sampleSavedCitySchedule.city.id,
                isLoading = false,
            ),
            activeDetailCityId = sampleSavedCitySchedule.city.id,
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun SavedCitiesScreenFontScalePreview() {
    PrayerTimesTheme {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule),
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}

@Preview(name = "Empty State", showBackground = true)
@Composable
private fun SavedCitiesScreenEmptyPreview() {
    PrayerTimesTheme {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(),
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}

@Preview(name = "Arabic RTL - Phone", showBackground = true, locale = "ar")
@Composable
private fun SavedCitiesScreenArabicRtlPreview() {
    PrayerTimesTheme(darkTheme = false) {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule, previewTokyoCitySchedule),
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onOpenCityDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}
