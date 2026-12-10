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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.components.openAppDetailsSettings
import com.kbseyam.prayertimes.core.ui.components.plus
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

@Composable
fun PrayerTimesRoute(
    viewModel: PrayerTimesViewModel,
    modifier: Modifier = Modifier,
    refreshShortcutTick: Int = 0,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current

    val currentLocale = remember(configuration) {
        configuration.locales[0]
    }

    LaunchedEffect(currentLocale) {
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
        countdownRemaining = viewModel.countdownRemaining,
        currentInstant = viewModel.currentInstant,
        refreshShortcutTick = refreshShortcutTick,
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
    countdownRemaining: StateFlow<Duration> = MutableStateFlow(Duration.ZERO),
    currentInstant: StateFlow<Instant> = MutableStateFlow(Instant.now()),
    refreshShortcutTick: Int = 0,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    uiState.userErrorMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            onClearError()
        }
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val permissionDeniedMessage = stringResource(R.string.location_error_permission_denied)
    val permissionDeniedSettingsMessage = stringResource(R.string.location_permission_denied_settings_message)
    val openSettingsLabel = stringResource(R.string.permission_open_settings)
    val settingsUnavailableMessage = stringResource(R.string.settings_screen_unavailable)

    val locationPermissionController = rememberLocationPermissionController(
        onPermissionGranted = onRefreshLocation,
        onPermissionDenied = { isPermanentlyDenied ->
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

    val handleRefreshLocationClick: () -> Unit = {
        locationPermissionController.requestLocationWithFlow()
    }

    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isExpanded) 24.dp else 16.dp
    val screenFocusRequester = remember { FocusRequester() }
    var lastHandledRefreshTick by rememberSaveable { mutableIntStateOf(refreshShortcutTick) }

    LaunchedEffect(Unit) {
        screenFocusRequester.requestFocus()
    }

    LaunchedEffect(refreshShortcutTick) {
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
            if (schedule != null) {
                val gridState = rememberLazyGridState()
                var cachedNextDayFajr by remember { mutableStateOf(schedule.nextDayFajr) }
                schedule.nextDayFajr?.let { cachedNextDayFajr = it }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(300.dp),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .consumeWindowInsets(innerPadding),
                    contentPadding = innerPadding + PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = 16.dp,
                        bottom = 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(
                        key = "header_location",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        LocationHeaderCard(
                            schedule = schedule,
                            isLoadingLocation = uiState.isLoadingLocation,
                            use24HourFormat = use24HourFormat,
                            currentInstant = currentInstant,
                            isCurrentDay = (schedule.date == uiState.cityToday),
                            onRefreshLocation = handleRefreshLocationClick,
                            onPreviousDay = onPreviousDay,
                            onNextDay = onNextDay,
                            onToday = onToday,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item(
                        key = "hero_next_prayer",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        AnimatedVisibility(
                            visible = schedule.nextPrayer != null,
                            enter = slideInVertically { -it / 3 } + fadeIn(),
                            exit = slideOutVertically { -it / 3 } + fadeOut() + shrinkVertically(),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(8.dp))
                                NextPrayerHeroCard(
                                    schedule = schedule,
                                    use24HourFormat = use24HourFormat,
                                    countdownRemaining = countdownRemaining,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    item(
                        key = "prayer_list_header_spacer",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(
                        items = schedule.prayers,
                        key = { it.type.name },
                        contentType = { "prayer_card" },
                    ) { item ->
                        PrayerCardItem(
                            prayerItem = item,
                            date = schedule.date,
                            use24HourFormat = use24HourFormat,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item(
                        key = "next_day_fajr",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = "next_day_fajr_card",
                    ) {
                        AnimatedVisibility(
                            visible = schedule.nextDayFajr != null,
                            enter = slideInVertically { it / 3 } + fadeIn() + expandVertically(),
                            exit = slideOutVertically { it / 3 } + fadeOut() + shrinkVertically(),
                        ) {
                            val nextDayFajr = schedule.nextDayFajr ?: cachedNextDayFajr
                            if (nextDayFajr != null) {
                                NextDayFajrCard(
                                    fajrItem = nextDayFajr,
                                    use24HourFormat = use24HourFormat,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                                )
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
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

private val previewCityDate = LocalDate.now(ZoneId.of("Asia/Riyadh"))

private val sampleSchedule = DailyPrayerSchedule(
    date = previewCityDate,
    hijrahDate = null,
    hijriDateFormatted = "14 Ramadan 1447 AH",
    locationData = LocationData(
        latitude = 21.4225,
        longitude = 39.8262,
        cityName = "Makkah",
        countryName = "Saudi Arabia",
        timeZoneId = "Asia/Riyadh",
    ),
    prayers = listOf(
        PrayerItem(type = PrayerType.FAJR, instant = Instant.now(), localTime = LocalTime.of(5, 0), isCurrent = false, isNext = false),
        PrayerItem(type = PrayerType.SUNRISE, instant = Instant.now(), localTime = LocalTime.of(6, 20), isCurrent = false, isNext = false),
        PrayerItem(type = PrayerType.DHUHR, instant = Instant.now(), localTime = LocalTime.of(12, 15), isCurrent = true, isNext = false),
        PrayerItem(type = PrayerType.ASR, instant = Instant.now(), localTime = LocalTime.of(15, 30), isCurrent = false, isNext = true),
        PrayerItem(type = PrayerType.MAGHRIB, instant = Instant.now(), localTime = LocalTime.of(18, 10), isCurrent = false, isNext = false),
        PrayerItem(type = PrayerType.ISHA, instant = Instant.now(), localTime = LocalTime.of(19, 40), isCurrent = false, isNext = false),
    ),
    currentPrayer = PrayerItem(type = PrayerType.DHUHR, instant = Instant.now(), localTime = LocalTime.of(12, 15), isCurrent = true, isNext = false),
    nextPrayer = PrayerItem(type = PrayerType.ASR, instant = Instant.now(), localTime = LocalTime.of(15, 30), isCurrent = false, isNext = true),
    timeRemainingToNext = Duration.ofMinutes(45),
    nextDayFajr = PrayerItem(type = PrayerType.FAJR, instant = Instant.now(), localTime = LocalTime.of(5, 1), isCurrent = false, isNext = false),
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
