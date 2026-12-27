package com.kbseyam.prayertimes.feature.citysearch.presentation

import android.content.res.Configuration
import android.text.BidiFormatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.ExpressiveAppBarWithSearch
import com.kbseyam.prayertimes.core.ui.components.ExpressiveContainedLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSearchInputField
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.TooltipIconButton
import com.kbseyam.prayertimes.core.ui.components.calculateAdaptiveColumnCount
import com.kbseyam.prayertimes.core.ui.components.expressiveAppBarWithSearchColors
import com.kbseyam.prayertimes.core.ui.components.expressiveSearchBarColors
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberCookie9SidedBadgeShape
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSearchBarState
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

@Composable
fun CitySearchRoute(
    viewModel: CitySearchViewModel,
    onNavigateBack: () -> Unit,
    onCitySelected: () -> Unit,
    modifier: Modifier = Modifier,
    onHasSearchQueryChanged: (Boolean) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnCitySelected by rememberUpdatedState(onCitySelected)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CitySearchEvent.CitySelected -> currentOnCitySelected()
            }
        }
    }

    CitySearchScreen(
        searchQueryFlow = viewModel.searchQuery,
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onClearSearch = viewModel::onClearSearch,
        onCityClick = { city -> viewModel.onSelectCity(city) },
        onNavigateBack = onNavigateBack,
        onHasSearchQueryChanged = onHasSearchQueryChanged,
        purpose = uiState.purpose,
        modifier = modifier,
    )
}

@Composable
fun CitySearchScreen(
    searchQuery: String,
    uiState: CitySearchUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCityClick: (CityEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onHasSearchQueryChanged: (Boolean) -> Unit = {},
    purpose: CitySearchPurpose = uiState.purpose,
) {
    val searchQueryFlow = remember { MutableStateFlow(searchQuery) }
    SideEffect(searchQuery) {
        searchQueryFlow.value = searchQuery
    }

    CitySearchScreen(
        searchQueryFlow = searchQueryFlow,
        uiState = uiState,
        onSearchQueryChange = onSearchQueryChange,
        onClearSearch = onClearSearch,
        onCityClick = onCityClick,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        onHasSearchQueryChanged = onHasSearchQueryChanged,
        purpose = purpose,
    )
}

@Composable
fun CitySearchScreen(
    searchQueryFlow: StateFlow<String>,
    uiState: CitySearchUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCityClick: (CityEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onHasSearchQueryChanged: (Boolean) -> Unit = {},
    purpose: CitySearchPurpose = uiState.purpose,
) {
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isMediumOrLarger = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isMediumOrLarger) 24.dp else 16.dp
    val gridState = rememberLazyGridState()
    val isScrolled by remember(gridState) {
        computedStateOf { gridState.canScrollBackward }
    }

    val configuration = LocalConfiguration.current
    val activeLocale: Locale = remember(configuration) {
        configuration.locales[0]
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val isDesktop = rememberIsDesktopEnvironment()
    val currentOnHasSearchQueryChanged by rememberUpdatedState(onHasSearchQueryChanged)

    DisposableEffect(Unit) {
        onDispose {
            currentOnHasSearchQueryChanged(false)
        }
    }

    SideEffect(Unit) {
        focusRequester.requestFocus()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                    when {
                        event.isCtrlPressed && event.key == Key.F -> {
                            focusRequester.requestFocus()
                            true
                        }
                        event.key == Key.Escape && searchQueryFlow.value.isNotEmpty() -> {
                            onClearSearch()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CitySearchTopBar(
                searchQueryFlow = searchQueryFlow,
                onSearchQueryChange = onSearchQueryChange,
                onClearSearch = onClearSearch,
                onNavigateBack = onNavigateBack,
                onHasSearchQueryChanged = currentOnHasSearchQueryChanged,
                purpose = purpose,
                focusRequester = focusRequester,
                isDesktop = isDesktop,
                isScrolled = isScrolled,
                horizontalPadding = horizontalPadding,
                onSearchAction = { keyboardController?.hide() },
            )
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

                uiState.localCities.isEmpty() && uiState.cities.isEmpty() -> {
                    CitySearchEmptyState(
                        debouncedQuery = uiState.debouncedQuery,
                        searchQueryFlow = searchQueryFlow,
                        horizontalPadding = horizontalPadding,
                        innerPadding = innerPadding,
                    )
                }

                else -> {
                    val minCellWidth = 300.dp
                    val columnGap = 8.dp
                    val layoutDirection = LocalLayoutDirection.current
                    val insetStart = innerPadding.calculateStartPadding(layoutDirection)
                    val insetEnd = innerPadding.calculateEndPadding(layoutDirection)
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val extraHorizontalPadding = ((maxWidth - insetStart - insetEnd - 840.dp) / 2)
                            .coerceAtLeast(0.dp)
                        val contentWidth = (maxWidth - insetStart - insetEnd -
                            ((horizontalPadding + extraHorizontalPadding) * 2))
                            .coerceAtLeast(0.dp)
                        val columnCount = calculateAdaptiveColumnCount(
                            availableWidth = contentWidth,
                            minCellWidth = minCellWidth,
                            columnGap = columnGap,
                        )
                        val isSingleColumn = columnCount == 1

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columnCount),
                            state = gridState,
                            modifier = Modifier
                                .fillMaxSize()
                                .consumeWindowInsets(innerPadding),
                            contentPadding = innerPadding + PaddingValues(
                                start = horizontalPadding + extraHorizontalPadding,
                                end = horizontalPadding + extraHorizontalPadding,
                                top = 12.dp,
                                bottom = 16.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(columnGap),
                            verticalArrangement = Arrangement.spacedBy(ExpressiveSegmentedListGap),
                        ) {
                            val showLocalSection = !uiState.isSearchMode && uiState.localCities.isNotEmpty()
                            if (showLocalSection) {
                                item(
                                    key = "city_local_header",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = "header",
                                ) {
                                    Text(
                                        text = stringResource(R.string.city_search_local_header),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(
                                                start = 4.dp,
                                                end = 4.dp,
                                                top = 4.dp,
                                                bottom = if (isSingleColumn) 6.dp else 4.dp,
                                            )
                                            .semantics { heading() },
                                    )
                                }

                                itemsIndexed(
                                    items = uiState.localCities,
                                    key = { _, city -> "local_${city.id}" },
                                    contentType = { _, _ -> "city_item" },
                                ) { index, city ->
                                    val isAlreadyAdded = (purpose == CitySearchPurpose.ADD_SAVED_CITY) &&
                                        uiState.savedCityIds.contains(city.id)
                                    val isSelected = if (purpose == CitySearchPurpose.ADD_SAVED_CITY) {
                                        isAlreadyAdded
                                    } else {
                                        city.id == uiState.savedManualCityId
                                    }
                                    val col = index % columnCount
                                    val segmentIndex = index / columnCount
                                    val segmentCount = (uiState.localCities.size - col + columnCount - 1) / columnCount
                                    CityResultItem(
                                        city = city,
                                        activeLocale = activeLocale,
                                        isSelected = isSelected,
                                        enabled = !isAlreadyAdded,
                                        isAlreadyAdded = isAlreadyAdded,
                                        segmentIndex = segmentIndex,
                                        segmentCount = segmentCount,
                                        onClick = {
                                            if (!isAlreadyAdded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                keyboardController?.hide()
                                                onCityClick(city)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            if (uiState.cities.isNotEmpty()) {
                                item(
                                    key = "city_results_header",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = "header",
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (uiState.isSearchMode) {
                                                R.string.city_search_results_header
                                            } else {
                                                R.string.city_search_popular_header
                                            },
                                        ),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(
                                                start = 4.dp,
                                                end = 4.dp,
                                                top = if (showLocalSection) 14.dp else 4.dp,
                                                bottom = if (isSingleColumn) 6.dp else 4.dp,
                                            )
                                            .semantics { heading() },
                                    )
                                }

                                itemsIndexed(
                                    items = uiState.cities,
                                    key = { _, city -> city.id },
                                    contentType = { _, _ -> "city_item" },
                                ) { index, city ->
                                    val isAlreadyAdded = (purpose == CitySearchPurpose.ADD_SAVED_CITY) &&
                                        uiState.savedCityIds.contains(city.id)
                                    val isSelected = if (purpose == CitySearchPurpose.ADD_SAVED_CITY) {
                                        isAlreadyAdded
                                    } else {
                                        city.id == uiState.savedManualCityId
                                    }
                                    val col = index % columnCount
                                    val segmentIndex = index / columnCount
                                    val segmentCount = (uiState.cities.size - col + columnCount - 1) / columnCount
                                    CityResultItem(
                                        city = city,
                                        activeLocale = activeLocale,
                                        isSelected = isSelected,
                                        enabled = !isAlreadyAdded,
                                        isAlreadyAdded = isAlreadyAdded,
                                        segmentIndex = segmentIndex,
                                        segmentCount = segmentCount,
                                        onClick = {
                                            if (!isAlreadyAdded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                keyboardController?.hide()
                                                onCityClick(city)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CitySearchEmptyState(
    debouncedQuery: String,
    searchQueryFlow: StateFlow<String>,
    horizontalPadding: Dp,
    innerPadding: PaddingValues,
) {
    val liveQuery by searchQueryFlow.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(innerPadding)
            .padding(horizontal = horizontalPadding, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = rememberCookie9SidedBadgeShape(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.SearchOff,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val wrappedQuery = remember(debouncedQuery, liveQuery, isRtl) {
            BidiFormatter.getInstance(isRtl).unicodeWrap(debouncedQuery.ifBlank { liveQuery })
        }
        Text(
            text = stringResource(
                R.string.city_search_empty,
                wrappedQuery,
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CitySearchTopBar(
    searchQueryFlow: StateFlow<String>,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onNavigateBack: () -> Unit,
    onHasSearchQueryChanged: (Boolean) -> Unit,
    purpose: CitySearchPurpose,
    focusRequester: FocusRequester,
    isDesktop: Boolean,
    isScrolled: Boolean,
    horizontalPadding: Dp,
    onSearchAction: () -> Unit,
) {
    val searchQueryState = searchQueryFlow.collectAsStateWithLifecycle()
    val textFieldState = rememberTextFieldState(initialText = searchQueryState.value)
    val searchBarState = rememberExpressiveSearchBarState(initialExpanded = true)
    val currentOnSearchQueryChange by rememberUpdatedState(onSearchQueryChange)
    val hasSearchQuery by remember {
        computedStateOf { textFieldState.text.isNotEmpty() }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { query ->
                if (query != searchQueryState.value) {
                    currentOnSearchQueryChange(query)
                }
            }
    }

    LaunchedEffect(searchQueryState.value) {
        if (textFieldState.text.toString() != searchQueryState.value) {
            textFieldState.setTextAndPlaceCursorAtEnd(searchQueryState.value)
        }
    }

    SideEffect(hasSearchQuery) {
        onHasSearchQueryChanged(hasSearchQuery)
    }

    val purposeDescription = stringResource(
        if (purpose == CitySearchPurpose.ADD_SAVED_CITY) {
            R.string.city_search_add_label
        } else {
            R.string.city_search_label
        },
    )
    val appBarColors = expressiveAppBarWithSearchColors(
        appBarContainerColor = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        searchBarColors = expressiveSearchBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    )

    ExpressiveAppBarWithSearch(
        colors = appBarColors,
        contentPadding = PaddingValues(
            start = (horizontalPadding - 12.dp).coerceAtLeast(0.dp),
            end = (horizontalPadding - 8.dp).coerceAtLeast(0.dp),
        ),
        windowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        navigationIcon = {
            val backLabel = stringResource(R.string.city_search_back)
            AdaptivePlainTooltip(tooltipText = backLabel) {
                FilledTonalIconButton(
                    onClick = onNavigateBack,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backLabel,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        inputField = {
            ExpressiveSearchInputField(
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                onSearch = { onSearchAction() },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .semantics {
                        contentDescription = purposeDescription
                    },
                placeholder = {
                    Text(
                        text = stringResource(R.string.city_search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                    val spatialFloatSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                    AnimatedVisibility(
                        visible = hasSearchQuery,
                        enter = fadeIn(animationSpec = effectsFloatSpec) +
                            scaleIn(initialScale = 0.85f, animationSpec = spatialFloatSpec),
                        exit = fadeOut(animationSpec = effectsFloatSpec) +
                            scaleOut(targetScale = 0.85f, animationSpec = spatialFloatSpec),
                    ) {
                        val clearLabel = stringResource(R.string.city_search_clear)
                        val clearTooltip = stringResource(
                            if (isDesktop) R.string.city_search_clear_tooltip else R.string.city_search_clear,
                        )
                        TooltipIconButton(
                            tooltipText = clearTooltip,
                            onClick = {
                                textFieldState.clearText()
                                onClearSearch()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = clearLabel,
                            )
                        }
                    }
                },
                colors = appBarColors.searchBarColors.inputFieldColors,
            )
        },
    )
}

@Composable
private fun CityResultItem(
    city: CityEntity,
    activeLocale: Locale,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAlreadyAdded: Boolean = false,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
) {
    val localizedCityName = remember(city, activeLocale) {
        city.getLocalizedName(activeLocale)
    }
    val localizedCountryName = remember(city.country, activeLocale) {
        city.getLocalizedCountryName(activeLocale)
    }

    ExpressiveSegmentedListItem(
        selected = isSelected && !isAlreadyAdded,
        enabled = enabled,
        onClick = onClick,
        shapes = rememberExpressiveSegmentedShapes(
            index = segmentIndex,
            count = segmentCount,
        ),
        colors = expressiveSegmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            leadingContentColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        leadingContent = {
            Icon(
                imageVector = Icons.Rounded.LocationCity,
                contentDescription = null,
            )
        },
        supportingContent = {
            Text(
                text = localizedCountryName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = when {
            isAlreadyAdded -> {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.city_search_added),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            isSelected -> {
                {
                    val badgeShape = rememberCookie9SidedBadgeShape()
                    Surface(
                        shape = badgeShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.selected_icon_desc),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            else -> null
        },
        modifier = modifier
            .then(
                if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier,
            )
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = localizedCityName,
            style = MaterialTheme.typography.titleMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val sampleCities = persistentListOf(
    CityEntity(
        id = 104515,
        nameAr = "مكة المكرمة",
        nameEn = "Makkah",
        searchAliases = "Makkah Mecca مكه المكرمه",
        country = "SA",
        latitude = 21.42664,
        longitude = 39.82563,
        elevation = 333,
        timezone = "Asia/Riyadh",
        population = 1578722,
    ),
    CityEntity(
        id = 108410,
        nameAr = "الرياض",
        nameEn = "Riyadh",
        searchAliases = "Riyadh الرياض",
        country = "SA",
        latitude = 24.68773,
        longitude = 46.72185,
        elevation = 612,
        timezone = "Asia/Riyadh",
        population = 4205961,
    ),
    CityEntity(
        id = 360630,
        nameAr = "القاهرة",
        nameEn = "Cairo",
        searchAliases = "Cairo القاهره",
        country = "EG",
        latitude = 30.06263,
        longitude = 31.24967,
        elevation = 23,
        timezone = "Africa/Cairo",
        population = 7734614,
    ),
)

@Preview(name = "Light Theme - Phone", showBackground = true)
@Composable
private fun CitySearchScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        CitySearchScreen(
            searchQuery = "",
            uiState = CitySearchUiState(
                localCities = persistentListOf(sampleCities[0], sampleCities[1]),
                cities = persistentListOf(sampleCities[2]),
                isSearchMode = false,
                savedManualCityId = 104515,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onClearSearch = {},
            onCityClick = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Dark Theme - Phone", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CitySearchScreenPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        CitySearchScreen(
            searchQuery = "Riy",
            uiState = CitySearchUiState(
                cities = persistentListOf(sampleCities[1]),
                isSearchMode = true,
                debouncedQuery = "Riy",
                savedManualCityId = 104515,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onClearSearch = {},
            onCityClick = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Tablet - Expanded Width", showBackground = true, device = "spec:width=1280dp,height=800dp")
@Composable
private fun CitySearchScreenPreviewTablet() {
    PrayerTimesTheme {
        CitySearchScreen(
            searchQuery = "",
            uiState = CitySearchUiState(
                cities = sampleCities,
                isSearchMode = false,
                savedManualCityId = 108410,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onClearSearch = {},
            onCityClick = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun CitySearchScreenPreviewFontScaled() {
    PrayerTimesTheme {
        CitySearchScreen(
            searchQuery = "",
            uiState = CitySearchUiState(
                cities = sampleCities,
                isSearchMode = false,
                savedManualCityId = 104515,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onClearSearch = {},
            onCityClick = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Arabic RTL - Phone", showBackground = true, locale = "ar")
@Composable
private fun CitySearchScreenPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        CitySearchScreen(
            searchQuery = "",
            uiState = CitySearchUiState(
                localCities = persistentListOf(sampleCities[0], sampleCities[1]),
                cities = persistentListOf(sampleCities[2]),
                isSearchMode = false,
                savedManualCityId = 104515,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onClearSearch = {},
            onCityClick = {},
            onNavigateBack = {},
        )
    }
}
