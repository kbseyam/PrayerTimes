package com.kbseyam.prayertimes.feature.prayertimes.presentation

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AdaptiveGrid
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.calculateAdaptiveColumnCount
import com.kbseyam.prayertimes.core.ui.components.ExpressiveContainedLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressivePullToRefreshBox
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.components.SwitchToGpsDialog
import com.kbseyam.prayertimes.core.ui.components.evaluateLocationPermissionStatus
import com.kbseyam.prayertimes.core.ui.components.findActivity
import com.kbseyam.prayertimes.core.ui.components.openAppDetailsSettings
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.components.rememberLocationPermissionController
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.LocationHeaderCard
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.NextDayFajrCard
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.NextPrayerHeroCard
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.PrayerCardItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

@Composable
fun PrayerTimesRoute(
    viewModel: PrayerTimesViewModel,
    modifier: Modifier = Modifier,
    refreshShortcutTick: Int = 0,
    onOpenMonthlyTimes: (LocalDate) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current

    val currentLocale = remember(configuration) {
        configuration.locales[0]
    }

    SideEffect(currentLocale, viewModel) {
        viewModel.onLanguageChanged(currentLocale)
    }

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
            viewModel.stopTicker()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    PrayerTimesScreen(
        uiState = uiState,
        onRefreshLocation = viewModel::onRefreshLocation,
        onClearError = viewModel::clearErrorMessage,
        onPreviousDay = viewModel::onPreviousDay,
        onNextDay = viewModel::onNextDay,
        onToday = viewModel::onToday,
        onLocationPermissionStatusChanged = viewModel::onLocationPermissionStatusChanged,
        countdownRemaining = viewModel.countdownRemaining,
        currentInstant = viewModel.currentInstant,
        refreshShortcutTick = refreshShortcutTick,
        activeLocale = currentLocale,
        onOpenMonthlyTimes = onOpenMonthlyTimes,
        modifier = modifier,
    )
}

@Composable
fun PrayerTimesScreen(
    uiState: PrayerTimesUiState,
    onRefreshLocation: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onToday: () -> Unit = {},
    onLocationPermissionStatusChanged: (PermissionStatus) -> Unit = {},
    countdownRemaining: StateFlow<Duration> = MutableStateFlow(Duration.ZERO),
    currentInstant: StateFlow<Instant> = MutableStateFlow(Instant.now()),
    refreshShortcutTick: Int = 0,
    activeLocale: Locale = LocalConfiguration.current.locales[0],
    onOpenMonthlyTimes: (LocalDate) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val resolvedErrorMessage = uiState.userErrorMessage?.takeIf { it.isNotBlank() }
        ?: uiState.userErrorResId?.let { stringResource(it) }
    resolvedErrorMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            onClearError()
        }
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val permissionDeniedMessage = stringResource(R.string.location_error_permission_denied)
    val permissionDeniedSettingsMessage = stringResource(R.string.location_permission_denied_settings_message)
    val openSettingsLabel = stringResource(R.string.permission_open_settings)
    val settingsUnavailableMessage = stringResource(R.string.settings_screen_unavailable)

    LifecycleResumeEffect(Unit) {
        onLocationPermissionStatusChanged(
            evaluateLocationPermissionStatus(context = context, activity = activity),
        )
        onPauseOrDispose {}
    }

    val locationPermissionController = rememberLocationPermissionController(
        onPermissionGranted = {
            onLocationPermissionStatusChanged(PermissionStatus.GRANTED)
            onRefreshLocation()
        },
        onPermissionDenied = { isPermanentlyDenied ->
            onLocationPermissionStatusChanged(
                if (isPermanentlyDenied) PermissionStatus.PERMANENTLY_DENIED else PermissionStatus.DENIED,
            )
            coroutineScope.launch {
                if (isPermanentlyDenied) {
                    val result = snackbarHostState.showSnackbar(
                        message = permissionDeniedSettingsMessage,
                        actionLabel = openSettingsLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if ((result == SnackbarResult.ActionPerformed) && !openAppDetailsSettings(context)) {
                        snackbarHostState.showSnackbar(settingsUnavailableMessage)
                    }
                } else {
                    snackbarHostState.showSnackbar(permissionDeniedMessage)
                }
            }
        },
    )

    val isCustomLocation = uiState.schedule?.locationData?.isCustomLocation == true
    var showSwitchToGpsDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isCustomLocation) {
        if (!isCustomLocation) {
            showSwitchToGpsDialog = false
        }
    }

    if (showSwitchToGpsDialog && isCustomLocation) {
        SwitchToGpsDialog(
            onConfirm = {
                showSwitchToGpsDialog = false
                locationPermissionController.requestLocationWithFlow()
            },
            onDismiss = { showSwitchToGpsDialog = false },
        )
    }

    val handleRefreshLocationClick: () -> Unit = {
        if (isCustomLocation) {
            showSwitchToGpsDialog = true
        } else {
            locationPermissionController.requestLocationWithFlow()
        }
    }

    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isMediumOrLarger = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isDesktop = rememberIsDesktopEnvironment()
    val horizontalPadding = if (isMediumOrLarger) 24.dp else 16.dp
    val screenFocusRequester = remember { FocusRequester() }
    var lastHandledRefreshTick by rememberSaveable { mutableIntStateOf(refreshShortcutTick) }

    SideEffect(Unit) {
        screenFocusRequester.requestFocus()
    }

    SideEffect(refreshShortcutTick) {
        if (refreshShortcutTick != lastHandledRefreshTick) {
            lastHandledRefreshTick = refreshShortcutTick
            if (!uiState.isLoadingLocation) {
                handleRefreshLocationClick()
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(screenFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val isRefreshShortcut = (event.type == KeyEventType.KeyDown) &&
                    (event.nativeKeyEvent.repeatCount == 0) &&
                    (
                        (event.isCtrlPressed && event.key == Key.R) ||
                            (event.key == Key.F5)
                        )
                if (isRefreshShortcut && !uiState.isLoadingLocation) {
                    handleRefreshLocationClick()
                    true
                } else {
                    false
                }
            },
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val schedule = uiState.schedule
            val isToday = (schedule != null) && (schedule.date == uiState.cityToday)
            var expandedAccordionKey by rememberSaveable { mutableStateOf<PrayerAccordionKey?>(null) }

            LaunchedEffect(isToday) {
                if (!isToday) {
                    expandedAccordionKey = null
                }
            }

            if (schedule != null) {
                val scrollState = rememberScrollState()
                val cachedNextDayFajrHolder = remember { NextDayFajrCacheHolder(schedule.nextDayFajr) }
                SideEffect(schedule.nextDayFajr) {
                    schedule.nextDayFajr?.let { cachedNextDayFajrHolder.value = it }
                }
                val spatialOffsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
                val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

                ExpressivePullToRefreshBox(
                    isRefreshing = uiState.isLoadingLocation,
                    enabled = !isCustomLocation,
                    onRefresh = {
                        if (!uiState.isLoadingLocation && !isCustomLocation) {
                            handleRefreshLocationClick()
                        }
                    },
                    indicatorTopPadding = innerPadding.calculateTopPadding(),
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .padding(
                                    innerPadding + PaddingValues(
                                        start = horizontalPadding,
                                        end = horizontalPadding,
                                        top = 16.dp,
                                        bottom = 16.dp,
                                    ),
                                ),
                        ) {
                        LocationHeaderCard(
                            schedule = schedule,
                            isLoadingLocation = uiState.isLoadingLocation,
                            use24HourFormat = use24HourFormat,
                            currentInstant = currentInstant,
                            isCurrentDay = isToday,
                            isDesktop = isDesktop,
                            context = context,
                            locale = activeLocale,
                            onRefreshLocation = handleRefreshLocationClick,
                            onPreviousDay = onPreviousDay,
                            onNextDay = onNextDay,
                            onToday = onToday,
                            onOpenMonthlyTimes = { onOpenMonthlyTimes(schedule.date) },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        AnimatedVisibility(
                            visible = schedule.nextPrayer != null,
                            enter = slideInVertically(animationSpec = spatialOffsetSpec) { -it / 3 } +
                                fadeIn(animationSpec = effectsFloatSpec),
                            exit = slideOutVertically(animationSpec = spatialOffsetSpec) { -it / 3 } +
                                fadeOut(animationSpec = effectsFloatSpec) +
                                shrinkVertically(animationSpec = spatialSizeSpec),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(16.dp))
                                NextPrayerHeroCard(
                                    schedule = schedule,
                                    use24HourFormat = use24HourFormat,
                                    countdownRemaining = countdownRemaining,
                                    currentInstant = currentInstant,
                                    locale = activeLocale,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val minCellWidth = 300.dp
                        val columnGap = 12.dp
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columnCount = calculateAdaptiveColumnCount(
                                availableWidth = maxWidth,
                                minCellWidth = minCellWidth,
                                columnGap = columnGap,
                            )
                            val isSingleColumn = columnCount == 1
                            val prayerCount = schedule.prayers.size

                            AdaptiveGrid(
                                minCellWidth = minCellWidth,
                                rowGap = ExpressiveSegmentedListGap,
                                columnGap = columnGap,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                schedule.prayers.forEachIndexed { index, item ->
                                    val itemColumn = index % columnCount
                                    val segmentIndex = if (isSingleColumn) index else index / columnCount
                                    val segmentCount = if (isSingleColumn) {
                                        prayerCount
                                    } else {
                                        (prayerCount - itemColumn + columnCount - 1) / columnCount
                                    }
                                    key(item.type) {
                                        val itemKey = item.type.toAccordionKey()
                                        PrayerCardItem(
                                            prayerItem = item,
                                            date = schedule.date,
                                            use24HourFormat = use24HourFormat,
                                            locale = activeLocale,
                                            segmentIndex = segmentIndex,
                                            segmentCount = segmentCount,
                                            isExpanded = isToday && (expandedAccordionKey == itemKey),
                                            isExpandable = isToday,
                                            onToggleExpand = {
                                                expandedAccordionKey = if (expandedAccordionKey == itemKey) {
                                                    null
                                                } else {
                                                    itemKey
                                                }
                                            },
                                            currentInstant = currentInstant,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = schedule.nextDayFajr != null,
                            enter = slideInVertically(animationSpec = spatialOffsetSpec) { it / 3 } +
                                fadeIn(animationSpec = effectsFloatSpec) +
                                expandVertically(animationSpec = spatialSizeSpec),
                            exit = slideOutVertically(animationSpec = spatialOffsetSpec) { it / 3 } +
                                fadeOut(animationSpec = effectsFloatSpec) +
                                shrinkVertically(animationSpec = spatialSizeSpec),
                        ) {
                            val nextDayFajr = schedule.nextDayFajr ?: cachedNextDayFajrHolder.value
                            if (nextDayFajr != null) {
                                NextDayFajrCard(
                                    fajrItem = nextDayFajr,
                                    use24HourFormat = use24HourFormat,
                                    locale = activeLocale,
                                    isExpanded = isToday && (expandedAccordionKey == PrayerAccordionKey.NEXT_DAY_FAJR),
                                    isExpandable = isToday,
                                    onToggleExpand = {
                                        expandedAccordionKey = if (expandedAccordionKey == PrayerAccordionKey.NEXT_DAY_FAJR) {
                                            null
                                        } else {
                                            PrayerAccordionKey.NEXT_DAY_FAJR
                                        }
                                    },
                                    currentInstant = currentInstant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                )
                                }
                            }
                        }
                    }
                }
            } else {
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

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

private class NextDayFajrCacheHolder(
    var value: PrayerItem?,
)

private enum class PrayerAccordionKey {
    FAJR,
    SUNRISE,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA,
    NEXT_DAY_FAJR,
}

private fun PrayerType.toAccordionKey(): PrayerAccordionKey = when (this) {
    PrayerType.FAJR -> PrayerAccordionKey.FAJR
    PrayerType.SUNRISE -> PrayerAccordionKey.SUNRISE
    PrayerType.DHUHR -> PrayerAccordionKey.DHUHR
    PrayerType.ASR -> PrayerAccordionKey.ASR
    PrayerType.MAGHRIB -> PrayerAccordionKey.MAGHRIB
    PrayerType.ISHA -> PrayerAccordionKey.ISHA
}

private val previewCityDate = LocalDate.now(ZoneId.of("Asia/Riyadh"))

private val previewNow = Instant.now()

private val sampleSchedule = DailyPrayerSchedule(
    date = previewCityDate,
    hijrahDate = null,
    locationData = LocationData(
        latitude = 21.4225,
        longitude = 39.8262,
        cityName = "Makkah",
        countryName = "Saudi Arabia",
        timeZoneId = "Asia/Riyadh",
    ),
    prayers = listOf(
        PrayerItem(type = PrayerType.FAJR, instant = previewNow.minusSeconds(26100), localTime = LocalTime.of(5, 0), isCurrent = false, isNext = false),
        PrayerItem(type = PrayerType.SUNRISE, instant = previewNow.minusSeconds(21300), localTime = LocalTime.of(6, 20), isCurrent = false, isNext = false),
        PrayerItem(type = PrayerType.DHUHR, instant = previewNow.minusSeconds(3600), localTime = LocalTime.of(12, 15), isCurrent = true, isNext = false),
        PrayerItem(type = PrayerType.ASR, instant = previewNow.plusSeconds(2700), localTime = LocalTime.of(15, 30), isCurrent = false, isNext = true),
        PrayerItem(type = PrayerType.MAGHRIB, instant = previewNow.plusSeconds(12300), localTime = LocalTime.of(18, 10), isCurrent = false, isNext = false),
        PrayerItem(type = PrayerType.ISHA, instant = previewNow.plusSeconds(17700), localTime = LocalTime.of(19, 40), isCurrent = false, isNext = false),
    ),
    currentPrayer = PrayerItem(type = PrayerType.DHUHR, instant = previewNow.minusSeconds(3600), localTime = LocalTime.of(12, 15), isCurrent = true, isNext = false),
    nextPrayer = PrayerItem(type = PrayerType.ASR, instant = previewNow.plusSeconds(2700), localTime = LocalTime.of(15, 30), isCurrent = false, isNext = true),
    timeRemainingToNext = Duration.ofMinutes(45),
    nextDayFajr = PrayerItem(type = PrayerType.FAJR, instant = previewNow.plusSeconds(60300), localTime = LocalTime.of(5, 1), isCurrent = false, isNext = false),
)

@Preview(name = "Light Theme - Phone", showBackground = true)
@Composable
private fun PrayerTimesScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = sampleSchedule,
                selectedDate = previewCityDate,
                cityToday = previewCityDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Dark Theme - Phone", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PrayerTimesScreenPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = sampleSchedule,
                selectedDate = previewCityDate,
                cityToday = previewCityDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Tablet - Expanded Width", showBackground = true, device = "spec:width=1280dp,height=800dp")
@Composable
private fun PrayerTimesScreenPreviewTablet() {
    PrayerTimesTheme {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = sampleSchedule,
                selectedDate = previewCityDate,
                cityToday = previewCityDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun PrayerTimesScreenPreviewFontScaled() {
    PrayerTimesTheme {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = sampleSchedule,
                selectedDate = previewCityDate,
                cityToday = previewCityDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Other Day - No Hero Countdown", showBackground = true)
@Composable
private fun PrayerTimesScreenPreviewOtherDay() {
    PrayerTimesTheme {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = sampleSchedule.copy(
                    date = previewCityDate.plusDays(1),
                    nextPrayer = null,
                    currentPrayer = null,
                    timeRemainingToNext = null,
                    nextDayFajr = null,
                ),
                selectedDate = previewCityDate.plusDays(1),
                cityToday = previewCityDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Arabic RTL - Phone", showBackground = true, locale = "ar")
@Composable
private fun PrayerTimesScreenPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        PrayerTimesScreen(
            uiState = PrayerTimesUiState(
                schedule = sampleSchedule,
                selectedDate = previewCityDate,
                cityToday = previewCityDate,
            ),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}
