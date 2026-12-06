package com.kbseyam.prayertimes.feature.savedcities.presentation

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldValue
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCitiesEmptyState
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCityCard
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCityDetailPane
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.sampleSavedCitySchedule
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun SavedCitiesRoute(
    viewModel: SavedCitiesViewModel,
    onAddCityClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startTicker()
                Lifecycle.Event.ON_STOP -> viewModel.stopTicker()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    SavedCitiesScreen(
        uiState = uiState,
        currentInstant = viewModel.currentInstant,
        onAddCityClick = onAddCityClick,
        onToggleEditMode = viewModel::onToggleEditMode,
        onPreviousDay = viewModel::onPreviousDay,
        onNextDay = viewModel::onNextDay,
        onToday = viewModel::onToday,
        onToggleExpandCity = viewModel::onToggleExpandCity,
        onSelectCityForDetail = viewModel::onSelectCityForDetail,
        onSetAsPrimaryCity = viewModel::onSetAsPrimaryCity,
        onRemoveCity = viewModel::onRemoveCity,
        onMoveCityUp = viewModel::onMoveCityUp,
        onMoveCityDown = viewModel::onMoveCityDown,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SavedCitiesScreen(
    uiState: SavedCitiesUiState,
    currentInstant: StateFlow<Instant>,
    onAddCityClick: () -> Unit,
    onToggleEditMode: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onToggleExpandCity: (Int) -> Unit,
    onSelectCityForDetail: (Int) -> Unit,
    onSetAsPrimaryCity: (CityEntity) -> Unit,
    onRemoveCity: (CityEntity) -> Unit,
    onMoveCityUp: (Int) -> Unit,
    onMoveCityDown: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isMediumOrExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isExpandedMultiPane = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val horizontalPadding = if (isMediumOrExpanded) 24.dp else 16.dp

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val listState = rememberLazyListState()
    val isFabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.saved_cities_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    AnimatedVisibility(
                        visible = uiState.cities.isNotEmpty(),
                        enter = fadeIn() + scaleIn(initialScale = 0.85f),
                        exit = fadeOut() + scaleOut(targetScale = 0.85f),
                    ) {
                        IconButton(onClick = onToggleEditMode) {
                            Icon(
                                imageVector = if (uiState.isEditMode) {
                                    Icons.Rounded.Check
                                } else {
                                    Icons.Rounded.Edit
                                },
                                contentDescription = stringResource(
                                    if (uiState.isEditMode) {
                                        R.string.saved_cities_done
                                    } else {
                                        R.string.saved_cities_edit
                                    },
                                ),
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !uiState.isLoading && uiState.cities.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f),
            ) {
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
                            text = stringResource(R.string.saved_cities_add_city),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                uiState.cities.isEmpty() -> {
                    SavedCitiesEmptyState(onAddCityClick = onAddCityClick)
                }

                isExpandedMultiPane -> {
                    val directive = calculatePaneScaffoldDirective(windowAdaptiveInfo)
                    val scaffoldValue = ThreePaneScaffoldValue(
                        primary = PaneAdaptedValue.Expanded,
                        secondary = PaneAdaptedValue.Expanded,
                        tertiary = PaneAdaptedValue.Hidden,
                    )

                    ListDetailPaneScaffold(
                        directive = directive,
                        value = scaffoldValue,
                        listPane = {
                            AnimatedPane {
                                SavedCitiesListContent(
                                    uiState = uiState,
                                    use24HourFormat = use24HourFormat,
                                    currentInstant = currentInstant,
                                    horizontalPadding = horizontalPadding,
                                    listState = listState,
                                    isMultiPane = true,
                                    onPreviousDay = onPreviousDay,
                                    onNextDay = onNextDay,
                                    onToday = onToday,
                                    onCardClick = onSelectCityForDetail,
                                    onSetAsPrimaryCity = onSetAsPrimaryCity,
                                    onRemoveCity = onRemoveCity,
                                    onMoveCityUp = onMoveCityUp,
                                    onMoveCityDown = onMoveCityDown,
                                )
                            }
                        },
                        detailPane = {
                            AnimatedPane {
                                SavedCityDetailPane(
                                    citySchedule = uiState.selectedCity,
                                    use24HourFormat = use24HourFormat,
                                    currentInstant = currentInstant,
                                    onSetAsPrimary = { onSetAsPrimaryCity(it.city) },
                                    onRemove = { onRemoveCity(it.city) },
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    SavedCitiesListContent(
                        uiState = uiState,
                        use24HourFormat = use24HourFormat,
                        currentInstant = currentInstant,
                        horizontalPadding = horizontalPadding,
                        listState = listState,
                        isMultiPane = false,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        onToday = onToday,
                        onCardClick = onToggleExpandCity,
                        onSetAsPrimaryCity = onSetAsPrimaryCity,
                        onRemoveCity = onRemoveCity,
                        onMoveCityUp = onMoveCityUp,
                        onMoveCityDown = onMoveCityDown,
                        modifier = Modifier.widthIn(max = 840.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedCitiesListContent(
    uiState: SavedCitiesUiState,
    use24HourFormat: Boolean,
    currentInstant: StateFlow<Instant>,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    listState: androidx.compose.foundation.lazy.LazyListState,
    isMultiPane: Boolean,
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
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = if (isMultiPane) 16.dp else horizontalPadding,
            top = 8.dp,
            bottom = 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "day_comparison_bar", contentType = "day_bar") {
            DayComparisonBar(
                dayOffset = uiState.dayOffset,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onToday = onToday,
                modifier = Modifier.fillMaxWidth(),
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
                isExpanded = !isMultiPane && (uiState.expandedCityId == citySchedule.city.id),
                isEditMode = uiState.isEditMode,
                canMoveUp = index > 0,
                canMoveDown = index < uiState.cities.lastIndex,
                currentInstant = currentInstant,
                onCardClick = { onCardClick(citySchedule.city.id) },
                onSetAsPrimary = { onSetAsPrimaryCity(citySchedule.city) },
                onRemove = { onRemoveCity(citySchedule.city) },
                onMoveUp = { onMoveCityUp(citySchedule.city.id) },
                onMoveDown = { onMoveCityDown(citySchedule.city.id) },
                isSelectedInPane = isMultiPane && (uiState.selectedCity?.city?.id == citySchedule.city.id),
                showFullGrid = !isMultiPane,
                isToday = uiState.dayOffset == 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
            )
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
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPreviousDay) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.nav_previous_day),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            AnimatedContent(
                targetState = dayOffset,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.9f))
                        .togetherWith(fadeOut() + scaleOut(targetScale = 0.9f))
                },
                label = "DayOffsetComparisonLabel",
            ) { offset ->
                if (offset == 0L) {
                    Text(
                        text = stringResource(R.string.today),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    val label = when {
                        offset == 1L -> stringResource(R.string.tomorrow)
                        offset == -1L -> stringResource(R.string.saved_cities_day_yesterday)
                        offset > 0L -> stringResource(R.string.saved_cities_day_offset_ahead, offset.toInt())
                        else -> stringResource(R.string.saved_cities_day_offset_behind, offset.toInt())
                    }
                    FilledTonalButton(
                        onClick = onToday,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                R.string.saved_cities_bullet_format,
                                label,
                                stringResource(R.string.nav_today),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(onClick = onNextDay) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.nav_next_day),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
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
        hijriDateFormatted = "25 Jumada Al-Akhirah 1448 AH",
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
    PrayerTimesTheme(darkTheme = false, dynamicColor = false) {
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
            onToggleExpandCity = {},
            onSelectCityForDetail = {},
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
    PrayerTimesTheme(darkTheme = true, dynamicColor = false) {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule, previewTokyoCitySchedule),
                expandedCityId = sampleSavedCitySchedule.city.id,
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onToggleExpandCity = {},
            onSelectCityForDetail = {},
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
    PrayerTimesTheme(dynamicColor = false) {
        SavedCitiesScreen(
            uiState = SavedCitiesUiState(
                cities = persistentListOf(sampleSavedCitySchedule, previewTokyoCitySchedule),
                selectedCityId = sampleSavedCitySchedule.city.id,
                isLoading = false,
            ),
            currentInstant = MutableStateFlow(Instant.now()),
            onAddCityClick = {},
            onToggleEditMode = {},
            onPreviousDay = {},
            onNextDay = {},
            onToday = {},
            onToggleExpandCity = {},
            onSelectCityForDetail = {},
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
    PrayerTimesTheme(dynamicColor = false) {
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
            onToggleExpandCity = {},
            onSelectCityForDetail = {},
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
    PrayerTimesTheme(dynamicColor = false) {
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
            onToggleExpandCity = {},
            onSelectCityForDetail = {},
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onMoveCityUp = {},
            onMoveCityDown = {},
        )
    }
}
