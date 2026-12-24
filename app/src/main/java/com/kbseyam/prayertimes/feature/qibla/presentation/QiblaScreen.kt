package com.kbseyam.prayertimes.feature.qibla.presentation

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.components.evaluateLocationPermissionStatus
import com.kbseyam.prayertimes.core.ui.components.findActivity
import com.kbseyam.prayertimes.core.ui.components.openAppDetailsSettings
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.components.rememberLocationPermissionController
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import com.kbseyam.prayertimes.feature.qibla.presentation.components.CalibrationBottomSheet
import com.kbseyam.prayertimes.feature.qibla.presentation.components.QiblaCompassDial
import com.kbseyam.prayertimes.feature.qibla.presentation.components.QiblaLocationCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun QiblaRoute(
    viewModel: QiblaViewModel,
    modifier: Modifier = Modifier,
    refreshShortcutTick: Int = 0,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startCompass()
                Lifecycle.Event.ON_STOP -> viewModel.stopCompass()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.stopCompass()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    QiblaScreen(
        uiState = uiState,
        azimuthDegrees = viewModel.azimuthDegrees,
        onRefreshLocation = viewModel::onRefreshLocation,
        onClearError = viewModel::clearErrorMessage,
        onLocationPermissionStatusChanged = viewModel::onLocationPermissionStatusChanged,
        refreshShortcutTick = refreshShortcutTick,
        onModalVisibilityChanged = onModalVisibilityChanged,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun QiblaScreen(
    uiState: QiblaUiState,
    azimuthDegrees: StateFlow<Float>,
    onRefreshLocation: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
    onLocationPermissionStatusChanged: (PermissionStatus) -> Unit = {},
    refreshShortcutTick: Int = 0,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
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
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val isDesktop = rememberIsDesktopEnvironment()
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

    val handleRefreshLocationClick: () -> Unit = {
        locationPermissionController.requestLocationWithFlow()
    }

    var showCalibrationSheet by rememberSaveable { mutableStateOf(value = false) }
    val currentOnModalVisibilityChanged by rememberUpdatedState(onModalVisibilityChanged)

    SideEffect(showCalibrationSheet) {
        currentOnModalVisibilityChanged(showCalibrationSheet)
    }

    DisposableEffect(Unit) {
        onDispose {
            currentOnModalVisibilityChanged(false)
        }
    }

    if (showCalibrationSheet) {
        CalibrationBottomSheet(
            onDismiss = { showCalibrationSheet = false },
        )
    }

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    val isMediumOrExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isExpandedTwoPane = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val horizontalPadding = if (isMediumOrExpanded) 24.dp else 16.dp
    val twoPaneSpacing = directive.horizontalPartitionSpacerSize.coerceAtLeast(24.dp)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val scrollState = rememberScrollState()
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

    val showLowAccuracyBanner = (uiState.hasCompassSensor && !uiState.qiblaInfo.isAtKaaba) &&
        ((uiState.sensorAccuracy == CompassAccuracy.LOW) || (uiState.sensorAccuracy == CompassAccuracy.UNRELIABLE))

    val onCalibrationClick: () -> Unit = {
        if (uiState.hasCompassSensor) {
            showCalibrationSheet = true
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
            }
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.qibla_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                actions = {
                    if (uiState.hasCompassSensor) {
                        val calibrateLabel = stringResource(R.string.qibla_calibrate_action)
                        AdaptivePlainTooltip(tooltipText = calibrateLabel) {
                            FilledTonalIconButton(
                                onClick = onCalibrationClick,
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CompassCalibration,
                                    contentDescription = calibrateLabel,
                                    tint = MaterialTheme.colorScheme.primary,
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
            val contentInsetPadding = innerPadding + PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 16.dp,
                bottom = 16.dp,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(scrollState),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (isExpandedTwoPane) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxWidth()
                            .padding(contentInsetPadding),
                        horizontalArrangement = Arrangement.spacedBy(twoPaneSpacing),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        QiblaCompassDial(
                            qiblaInfo = uiState.qiblaInfo,
                            hasCompassSensor = uiState.hasCompassSensor,
                            azimuthDegrees = azimuthDegrees,
                            modifier = Modifier.weight(1.05f),
                        )

                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            QiblaLocationCard(
                                locationData = uiState.locationData,
                                sensorAccuracy = uiState.sensorAccuracy,
                                isLoadingLocation = uiState.isLoadingLocation,
                                onRefreshLocation = handleRefreshLocationClick,
                                onCalibrationClick = onCalibrationClick,
                                activeLocale = activeLocale,
                                isDesktop = isDesktop,
                                context = context,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            LowAccuracyBanner(
                                visible = showLowAccuracyBanner,
                                onGuideClick = onCalibrationClick,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(contentInsetPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        QiblaLocationCard(
                            locationData = uiState.locationData,
                            sensorAccuracy = uiState.sensorAccuracy,
                            isLoadingLocation = uiState.isLoadingLocation,
                            onRefreshLocation = handleRefreshLocationClick,
                            onCalibrationClick = onCalibrationClick,
                            activeLocale = activeLocale,
                            isDesktop = isDesktop,
                            context = context,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        LowAccuracyBanner(
                            visible = showLowAccuracyBanner,
                            onGuideClick = onCalibrationClick,
                            modifier = Modifier.padding(top = 12.dp),
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        QiblaCompassDial(
                            qiblaInfo = uiState.qiblaInfo,
                            hasCompassSensor = uiState.hasCompassSensor,
                            azimuthDegrees = azimuthDegrees,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun LowAccuracyBanner(
    visible: Boolean,
    onGuideClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = spatialSizeSpec) + fadeIn(animationSpec = effectsFloatSpec),
        exit = shrinkVertically(animationSpec = spatialSizeSpec) + fadeOut(animationSpec = effectsFloatSpec),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.qibla_low_accuracy_banner),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onGuideClick,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Text(
                        text = stringResource(R.string.qibla_calibrate_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private val previewLocation = LocationData(
    latitude = 24.7136,
    longitude = 46.6753,
    cityName = "Riyadh",
    countryName = "Saudi Arabia",
    timeZoneId = "Asia/Riyadh",
    cityNameAr = "الرياض",
    countryCode = "SA",
    elevation = 612,
)

private val previewInfo = QiblaInfo(
    bearingDegrees = 244.6,
    declinationDegrees = 3.4f,
    isAtKaaba = false,
)

@Preview(name = "Light Theme - Phone", showBackground = true)
@Composable
private fun QiblaScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        QiblaScreen(
            uiState = QiblaUiState(
                locationData = previewLocation,
                qiblaInfo = previewInfo,
                sensorAccuracy = CompassAccuracy.HIGH,
                hasCompassSensor = true,
            ),
            azimuthDegrees = MutableStateFlow(228.0f),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Dark Theme - Aligned", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QiblaScreenPreviewDarkAligned() {
    PrayerTimesTheme(darkTheme = true) {
        QiblaScreen(
            uiState = QiblaUiState(
                locationData = previewLocation,
                qiblaInfo = previewInfo,
                sensorAccuracy = CompassAccuracy.HIGH,
                hasCompassSensor = true,
            ),
            azimuthDegrees = MutableStateFlow(244.5f),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Tablet - Expanded Width", showBackground = true, device = "spec:width=1280dp,height=800dp")
@Composable
private fun QiblaScreenPreviewTablet() {
    PrayerTimesTheme {
        QiblaScreen(
            uiState = QiblaUiState(
                locationData = previewLocation,
                qiblaInfo = previewInfo,
                sensorAccuracy = CompassAccuracy.LOW,
                hasCompassSensor = true,
            ),
            azimuthDegrees = MutableStateFlow(210.0f),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun QiblaScreenPreviewFontScaled() {
    PrayerTimesTheme {
        QiblaScreen(
            uiState = QiblaUiState(
                locationData = previewLocation,
                qiblaInfo = previewInfo,
                sensorAccuracy = CompassAccuracy.MEDIUM,
                hasCompassSensor = true,
            ),
            azimuthDegrees = MutableStateFlow(180.0f),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}

@Preview(name = "Arabic RTL - Phone", showBackground = true, locale = "ar")
@Composable
private fun QiblaScreenPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        QiblaScreen(
            uiState = QiblaUiState(
                locationData = previewLocation,
                qiblaInfo = previewInfo,
                sensorAccuracy = CompassAccuracy.HIGH,
                hasCompassSensor = true,
            ),
            azimuthDegrees = MutableStateFlow(228.0f),
            onRefreshLocation = {},
            onClearError = {},
        )
    }
}
