package com.kbseyam.prayertimes.feature.settings.presentation

import android.Manifest
import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.location.hasLocationPermission
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.ui.components.LocationPermissionDialog
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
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

    SettingsScreen(
        uiState = uiState,
        onSelectCalculationMethod = viewModel::onSelectCalculationMethod,
        onSelectMadhab = viewModel::onSelectMadhab,
        onSelectHighLatitudeRule = viewModel::onSelectHighLatitudeRule,
        onUpdateHijriOffset = viewModel::onUpdateHijriOffset,
        onToggleLocationMode = viewModel::onToggleLocationMode,
        onSelectDarkTheme = viewModel::onSelectDarkTheme,
        onAutoConfigureForCountry = viewModel::onAutoConfigureForCountry,
        onNavigateToAlarmSettings = onNavigateToAlarmSettings,
        onNavigateToCitySearch = onNavigateToCitySearch,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val windowAdaptiveInfo = currentWindowAdaptiveInfo()
    val isExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isExpanded) 24.dp else 16.dp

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
            onToggleLocationMode(false)
        } else {
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION) ||
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION)
            } ?: false
            isPermanentlyDenied = !shouldShowRationale
            showPermissionDialog = true
        }
    }

    val handleToggleLocationMode: (Boolean) -> Unit = { isCustom ->
        if (isCustom) {
            if (uiState.savedManualCity != null) {
                onToggleLocationMode(true)
            } else {
                onNavigateToCitySearch()
            }
        } else {
            if (hasLocationPermission(context)) {
                onToggleLocationMode(false)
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
                    )
                )
            },
            onDismiss = {
                showPermissionDialog = false
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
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
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    ),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    top = 16.dp,
                    end = horizontalPadding,
                    bottom = 80.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "auto_configure_card", contentType = "preset") {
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
                        AutoConfigurationCard(
                            countryName = uiState.locationData.getLocalizedCountryName(context),
                            recommendedPreset = uiState.recommendedPreset,
                            isPresetMatched = uiState.isPresetMatched,
                            onAutoConfigure = onAutoConfigureForCountry,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "section_alarms", contentType = "header") {
                    SectionHeader(
                        icon = Icons.Default.Notifications,
                        title = stringResource(R.string.settings_alarms_title),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "alarms_navigation_card", contentType = "alarms") {
                    AlarmSettingsNavigationCard(
                        onClick = onNavigateToAlarmSettings,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "section_calculation", contentType = "header") {
                    SectionHeader(
                        icon = Icons.Default.Tune,
                        title = stringResource(R.string.settings_section_calculation),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "calculation_method_card", contentType = "calculation") {
                    CalculationMethodDropdown(
                        selectedMethod = uiState.selectedMethod,
                        onSelectMethod = onSelectCalculationMethod,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "madhab_card", contentType = "calculation") {
                    MadhabSelectionCard(
                        selectedMadhab = uiState.selectedMadhab,
                        onSelectMadhab = onSelectMadhab,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "high_latitude_card", contentType = "calculation") {
                    HighLatitudeRuleDropdown(
                        selectedRule = uiState.selectedHighLatitudeRule,
                        onSelectRule = onSelectHighLatitudeRule,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "section_hijri", contentType = "header") {
                    SectionHeader(
                        icon = Icons.Default.CalendarMonth,
                        title = stringResource(R.string.settings_section_hijri),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "hijri_offset_card", contentType = "hijri") {
                    HijriOffsetCard(
                        currentOffset = uiState.hijriOffsetDays,
                        onUpdateOffset = onUpdateHijriOffset,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "section_location", contentType = "header") {
                    SectionHeader(
                        icon = Icons.Default.LocationOn,
                        title = stringResource(R.string.settings_section_location),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "location_mode_card", contentType = "location") {
                    LocationModeCard(
                        locationData = uiState.locationData,
                        savedManualCity = uiState.savedManualCity,
                        isCustomLocation = uiState.isCustomLocation,
                        isFetchingGps = uiState.isFetchingGpsLocation,
                        onToggleLocationMode = handleToggleLocationMode,
                        onSelectManualCityClick = onNavigateToCitySearch,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "section_appearance", contentType = "header") {
                    SectionHeader(
                        icon = Icons.Default.Contrast,
                        title = stringResource(R.string.settings_section_appearance),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "theme_card", contentType = "appearance") {
                    ThemeSelectionCard(
                        selectedTheme = uiState.darkThemeConfig,
                        onSelectTheme = onSelectDarkTheme,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
