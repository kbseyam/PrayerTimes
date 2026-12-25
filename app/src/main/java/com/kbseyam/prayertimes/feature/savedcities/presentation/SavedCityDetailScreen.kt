package com.kbseyam.prayertimes.feature.savedcities.presentation

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.ExpressiveMediumTopAppBar
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.SavedCityDetailPane
import com.kbseyam.prayertimes.feature.savedcities.presentation.components.sampleSavedCitySchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalDate

@Composable
fun SavedCityDetailRoute(
    cityId: Int,
    viewModel: SavedCitiesViewModel,
    showBackButton: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMonthlyTimes: (Int, LocalDate) -> Unit = { _, _ -> },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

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

    val citySchedule = remember(uiState.cities, cityId) {
        uiState.cities.firstOrNull { it.city.id == cityId }
    }
    var lastDisplayedSchedule by remember(cityId) { mutableStateOf(citySchedule) }
    SideEffect(citySchedule) {
        if (citySchedule != null) {
            lastDisplayedSchedule = citySchedule
        }
    }

    LaunchedEffect(uiState.isLoading, citySchedule) {
        if ((!uiState.isLoading) && (citySchedule == null)) {
            onNavigateBack()
        }
    }

    SavedCityDetailScreen(
        citySchedule = citySchedule ?: lastDisplayedSchedule,
        currentInstant = viewModel.currentInstant,
        showBackButton = showBackButton,
        onSetAsPrimaryCity = viewModel::onSetAsPrimaryCity,
        onRemoveCity = { city ->
            viewModel.onRemoveCity(city)
            onNavigateBack()
        },
        onPreviousDay = viewModel::onPreviousDay,
        onNextDay = viewModel::onNextDay,
        onToday = viewModel::onToday,
        onOpenMonthlyTimes = { schedule ->
            onOpenMonthlyTimes(schedule.city.id, schedule.schedule.date)
        },
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
fun SavedCityDetailScreen(
    citySchedule: SavedCitySchedule?,
    currentInstant: StateFlow<Instant>,
    showBackButton: Boolean,
    onSetAsPrimaryCity: (CityEntity) -> Unit,
    onRemoveCity: (CityEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onToday: () -> Unit = {},
    onOpenMonthlyTimes: (SavedCitySchedule) -> Unit = {},
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val screenFocusRequester = remember { FocusRequester() }

    SideEffect(showBackButton) {
        if (showBackButton) {
            screenFocusRequester.requestFocus()
        }
    }

    val titleText = citySchedule?.city?.getLocalizedName(activeLocale)
        ?: stringResource(R.string.saved_cities_detail_title)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(screenFocusRequester)
            .focusable()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = if (!showBackButton) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
        } else {
            WindowInsets.safeDrawing
        },
        topBar = {
            ExpressiveMediumTopAppBar(
                title = titleText,
                windowInsets = if (!showBackButton) {
                    TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.End)
                } else {
                    TopAppBarDefaults.windowInsets
                },
                navigationIcon = {
                    if (showBackButton) {
                        val backLabel = stringResource(R.string.saved_cities_detail_back)
                        AdaptivePlainTooltip(tooltipText = backLabel) {
                            FilledTonalIconButton(
                                onClick = onNavigateBack,
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = backLabel,
                                )
                            }
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            SavedCityDetailPane(
                citySchedule = citySchedule,
                use24HourFormat = use24HourFormat,
                currentInstant = currentInstant,
                onSetAsPrimary = { onSetAsPrimaryCity(it.city) },
                onRemove = { onRemoveCity(it.city) },
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onToday = onToday,
                onOpenMonthlyTimes = onOpenMonthlyTimes,
                contentPadding = innerPadding,
                maxContentWidth = 840.dp,
            )

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Preview(name = "Detail Screen - Compact", showBackground = true)
@Composable
private fun SavedCityDetailScreenCompactPreview() {
    PrayerTimesTheme {
        SavedCityDetailScreen(
            citySchedule = sampleSavedCitySchedule,
            currentInstant = MutableStateFlow(Instant.now()),
            showBackButton = true,
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Detail Screen - Multi-Pane Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedCityDetailScreenMultiPaneDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        SavedCityDetailScreen(
            citySchedule = sampleSavedCitySchedule,
            currentInstant = MutableStateFlow(Instant.now()),
            showBackButton = false,
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Arabic RTL - Compact", showBackground = true, locale = "ar")
@Composable
private fun SavedCityDetailScreenArabicRtlPreview() {
    PrayerTimesTheme(darkTheme = false) {
        SavedCityDetailScreen(
            citySchedule = sampleSavedCitySchedule,
            currentInstant = MutableStateFlow(Instant.now()),
            showBackButton = true,
            onSetAsPrimaryCity = {},
            onRemoveCity = {},
            onNavigateBack = {},
        )
    }
}
