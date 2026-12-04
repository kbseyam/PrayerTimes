package com.kbseyam.prayertimes.feature.prayertimes.presentation

import android.Manifest
import android.app.Activity
import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.core.location.hasLocationPermission
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.LocationPermissionDialog
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.LocationHeaderCard
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.NextDayFajrCard
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.NextPrayerHeroCard
import com.kbseyam.prayertimes.feature.prayertimes.presentation.components.PrayerCardItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun PrayerTimesRoute(
    viewModel: PrayerTimesViewModel,
    modifier: Modifier = Modifier,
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
) {
    val snackbarHostState = remember { SnackbarHostState() }

    uiState.userErrorMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            onClearError()
        }
    }

    val context = LocalContext.current
    val activity = context as? Activity
    var showPermissionDialog by remember { mutableStateOf(false) }
    var isPermanentlyDenied by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                (permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        if (granted) {
            onRefreshLocation()
        } else {
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION) ||
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
            } ?: false
            isPermanentlyDenied = !shouldShowRationale
            showPermissionDialog = true
        }
    }

    val handleRefreshLocationClick: () -> Unit = {
        if (hasLocationPermission(context)) {
            onRefreshLocation()
        } else {
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION) ||
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
            } ?: false

            if (shouldShowRationale) {
                isPermanentlyDenied = false
                showPermissionDialog = true
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            }
        }
    }

    if (showPermissionDialog) {
        LocationPermissionDialog(
            isPermanentlyDenied = isPermanentlyDenied,
            onConfirm = {
                showPermissionDialog = false
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            },
            onDismiss = {
                showPermissionDialog = false
            },
        )
    }

    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isExpanded) 24.dp else 16.dp

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val schedule = uiState.schedule
            if (schedule != null) {
                var cachedNextDayFajr by remember { mutableStateOf(schedule.nextDayFajr) }
                schedule.nextDayFajr?.let { cachedNextDayFajr = it }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = 16.dp,
                        bottom = 96.dp,
                    ),
                ) {
                    item(key = "header_location") {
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

                    item(key = "hero_next_prayer") {
                        AnimatedVisibility(
                            visible = schedule.nextPrayer != null,
                            enter = slideInVertically { -it / 3 } + fadeIn(),
                            exit = slideOutVertically { -it / 3 } + fadeOut() + shrinkVertically(),
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(16.dp))
                                NextPrayerHeroCard(
                                    schedule = schedule,
                                    use24HourFormat = use24HourFormat,
                                    countdownRemaining = countdownRemaining,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    item(key = "prayer_list_header_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        )
                    }

                    item(key = "next_day_fajr", contentType = "next_day_fajr_card") {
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
                                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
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
