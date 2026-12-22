package com.kbseyam.prayertimes.feature.settings.presentation

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.ui.components.AdaptiveGrid
import com.kbseyam.prayertimes.core.ui.components.evaluateLocationPermissionStatus
import com.kbseyam.prayertimes.core.ui.components.findActivity
import com.kbseyam.prayertimes.core.ui.components.openAppDetailsSettings
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberLocationPermissionController
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import kotlinx.coroutines.launch
import com.kbseyam.prayertimes.feature.settings.presentation.components.AlarmSettingsNavigationCard
import com.kbseyam.prayertimes.feature.settings.presentation.components.AutoConfigurationCard
import com.kbseyam.prayertimes.feature.settings.presentation.components.CalculationMethodDropdown
import com.kbseyam.prayertimes.feature.settings.presentation.components.HighLatitudeRuleDropdown
import com.kbseyam.prayertimes.feature.settings.presentation.components.HijriOffsetCard
import com.kbseyam.prayertimes.feature.settings.presentation.components.LocationModeCard
import com.kbseyam.prayertimes.feature.settings.presentation.components.MadhabSelectionCard
import com.kbseyam.prayertimes.feature.settings.presentation.components.SectionHeader
import com.kbseyam.prayertimes.feature.settings.presentation.components.ThemeSelectionCard

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onNavigateToAlarmSettings: () -> Unit,
    onNavigateToCitySearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val fallbackLocationError = stringResource(R.string.location_error_failed)

    SettingsScreen(
        uiState = uiState,
        onSelectCalculationMethod = viewModel::onSelectCalculationMethod,
        onSelectMadhab = viewModel::onSelectMadhab,
        onSelectHighLatitudeRule = viewModel::onSelectHighLatitudeRule,
        onUpdateHijriOffset = viewModel::onUpdateHijriOffset,
        onToggleLocationMode = { isCustom ->
            viewModel.onToggleLocationMode(
                isCustomLocation = isCustom,
                fallbackErrorMessage = fallbackLocationError,
            )
        },
        onShowLocationError = viewModel::onShowLocationError,
        onClearLocationError = viewModel::onClearLocationError,
        onLocationPermissionStatusChanged = viewModel::onLocationPermissionStatusChanged,
        onSelectDarkTheme = viewModel::onSelectDarkTheme,
        onAutoConfigureForCountry = viewModel::onAutoConfigureForCountry,
        onNavigateToAlarmSettings = onNavigateToAlarmSettings,
        onNavigateToCitySearch = onNavigateToCitySearch,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onSelectCalculationMethod: (CalculationMethod) -> Unit,
    onSelectMadhab: (AsrJuristic) -> Unit,
    onSelectHighLatitudeRule: (HighLatitudeRule) -> Unit,
    onUpdateHijriOffset: (Int) -> Unit,
    onToggleLocationMode: (Boolean) -> Unit,
    onSelectDarkTheme: (DarkThemeConfig) -> Unit,
    onAutoConfigureForCountry: () -> Unit,
    onNavigateToAlarmSettings: () -> Unit,
    onNavigateToCitySearch: () -> Unit,
    modifier: Modifier = Modifier,
    onShowLocationError: (String) -> Unit = {},
    onClearLocationError: () -> Unit = {},
    onLocationPermissionStatusChanged: (PermissionStatus) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    val isMultiPane = directive.maxHorizontalPartitions > 1
    val isExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isExpanded) 24.dp else 16.dp

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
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
            onToggleLocationMode(false)
        },
        onPermissionDenied = { isPermanentlyDenied ->
            onLocationPermissionStatusChanged(
                if (isPermanentlyDenied) PermissionStatus.PERMANENTLY_DENIED else PermissionStatus.DENIED,
            )
            if (isPermanentlyDenied) {
                onClearLocationError()
                coroutineScope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = permissionDeniedSettingsMessage,
                        actionLabel = openSettingsLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if ((result == SnackbarResult.ActionPerformed) && !openAppDetailsSettings(context)) {
                        snackbarHostState.showSnackbar(settingsUnavailableMessage)
                    }
                }
            } else {
                onShowLocationError(permissionDeniedMessage)
            }
        },
    )

    val handleToggleLocationMode: (Boolean) -> Unit = { isCustom ->
        if (isCustom) {
            if (uiState.savedManualCity != null) {
                onToggleLocationMode(true)
            } else {
                onNavigateToCitySearch()
            }
        } else {
            locationPermissionController.requestLocationWithFlow()
        }
    }

    val screenFocusRequester = remember { FocusRequester() }
    SideEffect(Unit) {
        screenFocusRequester.requestFocus()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(screenFocusRequester)
            .focusable()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = if (isMultiPane) {
            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
        } else {
            WindowInsets.safeDrawing
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                windowInsets = if (isMultiPane) {
                    TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Start)
                } else {
                    TopAppBarDefaults.windowInsets
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(
                        innerPadding + PaddingValues(
                            start = horizontalPadding,
                            top = 16.dp,
                            end = horizontalPadding,
                            bottom = 80.dp,
                        ),
                    ),
            ) {
                AnimatedVisibility(
                    visible = !uiState.isPresetMatched,
                    enter = fadeIn(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                    exit = fadeOut(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                ) {
                    val countryName = remember(uiState.locationData, activeLocale, context) {
                        uiState.locationData.getLocalizedCountryName(context)
                    }
                    Column {
                        AutoConfigurationCard(
                            countryName = countryName,
                            recommendedPreset = uiState.recommendedPreset,
                            isPresetMatched = uiState.isPresetMatched,
                            onAutoConfigure = onAutoConfigureForCountry,
                            haptic = haptic,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                SectionHeader(
                    icon = Icons.Default.Notifications,
                    title = stringResource(R.string.settings_alarms_title),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                AlarmSettingsNavigationCard(
                    onClick = onNavigateToAlarmSettings,
                    haptic = haptic,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                SectionHeader(
                    icon = Icons.Default.Tune,
                    title = stringResource(R.string.settings_section_calculation),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                AdaptiveGrid(
                    minCellWidth = 340.dp,
                    rowGap = 16.dp,
                    columnGap = 16.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CalculationMethodDropdown(
                        selectedMethod = uiState.selectedMethod,
                        onSelectMethod = onSelectCalculationMethod,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MadhabSelectionCard(
                        selectedMadhab = uiState.selectedMadhab,
                        onSelectMadhab = onSelectMadhab,
                        haptic = haptic,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HighLatitudeRuleDropdown(
                        selectedRule = uiState.selectedHighLatitudeRule,
                        onSelectRule = onSelectHighLatitudeRule,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                SectionHeader(
                    icon = Icons.Default.CalendarMonth,
                    title = stringResource(R.string.settings_section_hijri),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                HijriOffsetCard(
                    currentOffset = uiState.hijriOffsetDays,
                    onUpdateOffset = onUpdateHijriOffset,
                    haptic = haptic,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                SectionHeader(
                    icon = Icons.Default.LocationOn,
                    title = stringResource(R.string.settings_section_location),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                LocationModeCard(
                    locationData = uiState.locationData,
                    savedManualCity = uiState.savedManualCity,
                    isCustomLocation = uiState.isCustomLocation,
                    isFetchingGps = uiState.isFetchingGpsLocation,
                    onToggleLocationMode = handleToggleLocationMode,
                    onSelectManualCityClick = onNavigateToCitySearch,
                    locationErrorMessage = uiState.locationErrorMessage?.takeIf { it.isNotBlank() }
                        ?: uiState.locationErrorResId?.let { stringResource(it) },
                    onDismissLocationError = onClearLocationError,
                    haptic = haptic,
                    context = context,
                    activeLocale = activeLocale,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                SectionHeader(
                    icon = Icons.Default.Contrast,
                    title = stringResource(R.string.settings_section_appearance),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                ThemeSelectionCard(
                    selectedTheme = uiState.darkThemeConfig,
                    onSelectTheme = onSelectDarkTheme,
                    haptic = haptic,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private val sampleSettingsUiState = SettingsUiState(
    selectedMethod = CalculationMethod.UMM_AL_QURA,
    selectedMadhab = AsrJuristic.SHAFI,
    selectedHighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
    hijriOffsetDays = 0,
    isCustomLocation = false,
    darkThemeConfig = DarkThemeConfig.SYSTEM,
    locationData = LocationData(21.4225, 39.8262, "Makkah", "Saudi Arabia", "Asia/Riyadh"),
    isPresetMatched = true,
)

@Preview(name = "Light Theme - Phone", showBackground = true)
@Composable
private fun SettingsScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        SettingsScreen(
            uiState = sampleSettingsUiState,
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

@Preview(name = "Dark Theme - Phone", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        SettingsScreen(
            uiState = sampleSettingsUiState,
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

@Preview(name = "Tablet - Expanded Width", showBackground = true, device = "spec:width=1280dp,height=800dp")
@Composable
private fun SettingsScreenPreviewTablet() {
    PrayerTimesTheme {
        SettingsScreen(
            uiState = sampleSettingsUiState,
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

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun SettingsScreenPreviewFontScaled() {
    PrayerTimesTheme {
        SettingsScreen(
            uiState = sampleSettingsUiState,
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
