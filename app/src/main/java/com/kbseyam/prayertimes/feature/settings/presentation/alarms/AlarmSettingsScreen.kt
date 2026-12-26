package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmReceiver
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AdaptiveGrid
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.ExpressiveMediumTopAppBar
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.calculateAdaptiveColumnCount
import com.kbseyam.prayertimes.core.ui.components.evaluateNotificationPermissionStatus
import com.kbseyam.prayertimes.core.ui.components.findActivity
import com.kbseyam.prayertimes.core.ui.components.launchIntentSafely
import com.kbseyam.prayertimes.core.ui.components.openAppDetailsSettings
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberNotificationPermissionController
import com.kbseyam.prayertimes.core.ui.model.nameResId
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.AlarmActionCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.MasterNotificationCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.PrayerAlarmCard
import com.kbseyam.prayertimes.feature.settings.presentation.components.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun AlarmSettingsRoute(
    viewModel: AlarmSettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val refreshSystemPermissions: (PermissionStatus?) -> Unit = { statusOverride ->
        viewModel.onPermissionStateChanged(
            evaluateSystemAlarmPermissionState(
                context = context,
                activity = activity,
                statusOverride = statusOverride,
            ),
        )
    }

    LifecycleResumeEffect(Unit) {
        refreshSystemPermissions(null)
        onPauseOrDispose {}
    }

    AlarmSettingsScreen(
        uiState = uiState,
        onToggleMasterNotification = viewModel::onToggleMasterNotification,
        onTogglePrayerNotification = viewModel::onTogglePrayerNotification,
        onToggleJumuahNotification = viewModel::onToggleJumuahNotification,
        onNavigateBack = onNavigateBack,
        onRefreshPermissions = { refreshSystemPermissions(it) },
        showBackButton = showBackButton,
        modifier = modifier,
    )
}

@Composable
fun AlarmSettingsScreen(
    uiState: AlarmSettingsUiState,
    onToggleMasterNotification: (Boolean) -> Unit,
    onTogglePrayerNotification: (PrayerType, Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleJumuahNotification: (Boolean) -> Unit = {},
    onRefreshPermissions: (PermissionStatus?) -> Unit = {},
    showBackButton: Boolean = true,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isMediumOrLarger = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isMediumOrLarger) 24.dp else 16.dp

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val deniedSettingsMessage = stringResource(R.string.notification_permission_denied_settings_message)
    val openSettingsLabel = stringResource(R.string.permission_open_settings)
    val settingsUnavailableMessage = stringResource(R.string.settings_screen_unavailable)

    val showSettingsUnavailableSnackbar: () -> Unit = {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(settingsUnavailableMessage)
        }
    }

    val notificationPermissionController = rememberNotificationPermissionController(
        onPermissionGranted = { onRefreshPermissions(PermissionStatus.GRANTED) },
        onPermissionDenied = { isPermanentlyDenied ->
            coroutineScope.launch {
                if (isPermanentlyDenied) {
                    val result = snackbarHostState.showSnackbar(
                        message = deniedSettingsMessage,
                        actionLabel = openSettingsLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if ((result == SnackbarResult.ActionPerformed) && !openAppNotificationSettings(context)) {
                        snackbarHostState.showSnackbar(settingsUnavailableMessage)
                    }
                } else {
                    snackbarHostState.showSnackbar(deniedSettingsMessage)
                }
            }
            onRefreshPermissions(
                if (isPermanentlyDenied) PermissionStatus.PERMANENTLY_DENIED else PermissionStatus.DENIED,
            )
        },
        onAlreadyGrantedOrUnavailable = {
            if (!openAppNotificationSettings(context)) {
                showSettingsUnavailableSnackbar()
            }
        },
    )

    val handleRequestNotificationPermission: () -> Unit = {
        notificationPermissionController.requestNotificationWithFlow()
    }

    val screenFocusRequester = remember { FocusRequester() }
    SideEffect(showBackButton) {
        if (showBackButton) {
            screenFocusRequester.requestFocus()
        }
    }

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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ExpressiveMediumTopAppBar(
                title = stringResource(R.string.alarm_settings_title),
                windowInsets = if (!showBackButton) {
                    TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.End)
                } else {
                    TopAppBarDefaults.windowInsets
                },
                navigationIcon = {
                    if (showBackButton) {
                        val backLabel = stringResource(R.string.alarm_settings_back)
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
        val scrollState = rememberScrollState()
        val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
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
                            top = 16.dp,
                            end = horizontalPadding,
                            bottom = 16.dp,
                        ),
                    ),
            ) {
                AnimatedVisibility(
                    visible = !uiState.hasNotificationPermission,
                    enter = fadeIn(animationSpec = effectsFloatSpec) +
                        expandVertically(animationSpec = spatialSizeSpec),
                    exit = fadeOut(animationSpec = effectsFloatSpec) +
                        shrinkVertically(animationSpec = spatialSizeSpec),
                ) {
                    val shouldOpenNotificationSettings =
                        (uiState.notificationPermissionStatus == PermissionStatus.PERMANENTLY_DENIED) ||
                            !uiState.areSystemNotificationsEnabled
                    Column {
                        AlarmActionCard(
                            icon = Icons.Rounded.NotificationsOff,
                            title = stringResource(R.string.notification_permission_title),
                            description = stringResource(R.string.notification_permission_desc),
                            buttonLabel = stringResource(
                                if (shouldOpenNotificationSettings) {
                                    R.string.permission_open_settings
                                } else {
                                    R.string.notification_permission_button
                                },
                            ),
                            onActionClick = {
                                if (shouldOpenNotificationSettings) {
                                    if (!openAppNotificationSettings(context)) {
                                        showSettingsUnavailableSnackbar()
                                    }
                                } else {
                                    handleRequestNotificationPermission()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                MasterNotificationCard(
                    isEnabled = uiState.isMasterNotificationEnabled,
                    onToggle = onToggleMasterNotification,
                    enabled = uiState.hasNotificationPermission,
                    haptic = haptic,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = uiState.hasNotificationPermission &&
                        uiState.isMasterNotificationEnabled &&
                        uiState.isNotificationChannelBlocked,
                    enter = fadeIn(animationSpec = effectsFloatSpec) +
                        expandVertically(animationSpec = spatialSizeSpec),
                    exit = fadeOut(animationSpec = effectsFloatSpec) +
                        shrinkVertically(animationSpec = spatialSizeSpec),
                ) {
                    Column {
                        AlarmActionCard(
                            icon = Icons.Rounded.NotificationsPaused,
                            title = stringResource(R.string.notification_channel_blocked_title),
                            description = stringResource(R.string.notification_channel_blocked_desc),
                            buttonLabel = stringResource(R.string.notification_channel_blocked_button),
                            onActionClick = {
                                if (!openNotificationChannelSettings(context = context)) {
                                    showSettingsUnavailableSnackbar()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                AnimatedVisibility(
                    visible = uiState.hasNotificationPermission &&
                        uiState.isMasterNotificationEnabled &&
                        !uiState.canScheduleExactAlarms,
                    enter = fadeIn(animationSpec = effectsFloatSpec) +
                        expandVertically(animationSpec = spatialSizeSpec),
                    exit = fadeOut(animationSpec = effectsFloatSpec) +
                        shrinkVertically(animationSpec = spatialSizeSpec),
                ) {
                    Column {
                        AlarmActionCard(
                            icon = Icons.Rounded.Warning,
                            title = stringResource(R.string.exact_alarm_permission_title),
                            description = stringResource(R.string.exact_alarm_permission_desc),
                            buttonLabel = stringResource(R.string.exact_alarm_permission_button),
                            onActionClick = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    "package:${context.packageName}".toUri(),
                                )
                                if (!launchIntentSafely(context, intent) && !openAppDetailsSettings(context)) {
                                    showSettingsUnavailableSnackbar()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                AnimatedVisibility(
                    visible = uiState.hasNotificationPermission &&
                        uiState.isMasterNotificationEnabled &&
                        !uiState.isIgnoringBatteryOptimizations,
                    enter = fadeIn(animationSpec = effectsFloatSpec) +
                        expandVertically(animationSpec = spatialSizeSpec),
                    exit = fadeOut(animationSpec = effectsFloatSpec) +
                        shrinkVertically(animationSpec = spatialSizeSpec),
                ) {
                    Column {
                        AlarmActionCard(
                            icon = Icons.Rounded.BatteryAlert,
                            title = stringResource(R.string.battery_optimization_title),
                            description = stringResource(R.string.battery_optimization_desc),
                            buttonLabel = stringResource(R.string.battery_optimization_button),
                            onActionClick = {
                                val batterySettingsIntent = Intent(
                                    Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                                )
                                if (!launchIntentSafely(context, batterySettingsIntent) &&
                                    !openAppDetailsSettings(context)
                                ) {
                                    showSettingsUnavailableSnackbar()
                                }
                            },
                            isErrorTone = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                SectionHeader(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.alarm_settings_prayers_section),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))

                val minCellWidth = 300.dp
                val columnGap = 12.dp
                val totalAlarmItems = PrayerType.entries.size + 1
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columnCount = calculateAdaptiveColumnCount(
                        availableWidth = maxWidth,
                        minCellWidth = minCellWidth,
                        columnGap = columnGap,
                    )
                    val isSingleColumn = columnCount == 1
                    var currentIndex = 0

                    AdaptiveGrid(
                        minCellWidth = minCellWidth,
                        rowGap = ExpressiveSegmentedListGap,
                        columnGap = columnGap,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PrayerType.entries.forEach { prayerType ->
                            val itemIndex = currentIndex++
                            val itemColumn = itemIndex % columnCount
                            val itemSegmentIndex = if (isSingleColumn) itemIndex else itemIndex / columnCount
                            val itemSegmentCount = if (isSingleColumn) {
                                totalAlarmItems
                            } else {
                                (totalAlarmItems - itemColumn + columnCount - 1) / columnCount
                            }
                            key(prayerType) {
                                val isPrayerEnabled = uiState.isPrayerEnabled(prayerType)
                                val titleResId = if (prayerType == PrayerType.DHUHR) {
                                    R.string.alarm_prayer_dhuhr_days
                                } else {
                                    prayerType.nameResId
                                }
                                PrayerAlarmCard(
                                    prayerType = prayerType,
                                    isPrayerEnabled = isPrayerEnabled,
                                    isMasterEnabled = uiState.isMasterNotificationEnabled,
                                    hasNotificationPermission = uiState.hasNotificationPermission,
                                    onToggle = { enabled ->
                                        onTogglePrayerNotification(prayerType, enabled)
                                    },
                                    titleResId = titleResId,
                                    haptic = haptic,
                                    segmentIndex = itemSegmentIndex,
                                    segmentCount = itemSegmentCount,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (prayerType == PrayerType.DHUHR) {
                                val jumuahIndex = currentIndex++
                                val jumuahColumn = jumuahIndex % columnCount
                                val jumuahSegmentIndex = if (isSingleColumn) jumuahIndex else jumuahIndex / columnCount
                                val jumuahSegmentCount = if (isSingleColumn) {
                                    totalAlarmItems
                                } else {
                                    (totalAlarmItems - jumuahColumn + columnCount - 1) / columnCount
                                }
                                key("jumuah") {
                                    PrayerAlarmCard(
                                        prayerType = PrayerType.DHUHR,
                                        isPrayerEnabled = uiState.isJumuahNotificationEnabled,
                                        isMasterEnabled = uiState.isMasterNotificationEnabled,
                                        hasNotificationPermission = uiState.hasNotificationPermission,
                                        onToggle = onToggleJumuahNotification,
                                        titleResId = R.string.alarm_prayer_jumuah_days,
                                        haptic = haptic,
                                        segmentIndex = jumuahSegmentIndex,
                                        segmentCount = jumuahSegmentCount,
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

private fun openAppNotificationSettings(context: Context): Boolean {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    return launchIntentSafely(context, intent) || openAppDetailsSettings(context)
}

private fun openNotificationChannelSettings(context: Context): Boolean {
    val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        putExtra(Settings.EXTRA_CHANNEL_ID, PrayerAlarmReceiver.CHANNEL_ID)
    }
    return launchIntentSafely(context, intent) || openAppNotificationSettings(context)
}

internal fun isChannelImportanceBlocked(importance: Int): Boolean {
    return importance == NotificationManager.IMPORTANCE_NONE
}

private fun evaluateSystemAlarmPermissionState(
    context: Context,
    activity: android.app.Activity?,
    statusOverride: PermissionStatus?,
): SystemAlarmPermissionState {
    val permissionStatus = statusOverride ?: evaluateNotificationPermissionStatus(
        context = context,
        activity = activity,
    )
    val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val notificationManager = context.getSystemService(NotificationManager::class.java)
    val channelBlocked = notificationManager
        ?.getNotificationChannel(PrayerAlarmReceiver.CHANNEL_ID)
        ?.let { isChannelImportanceBlocked(it.importance) }
        ?: false
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    return SystemAlarmPermissionState(
        notificationPermissionStatus = permissionStatus,
        areSystemNotificationsEnabled = notificationsEnabled,
        isNotificationChannelBlocked = channelBlocked,
        isIgnoringBatteryOptimizations = ignoringBattery,
    )
}

private val sampleAlarmSettingsUiState = AlarmSettingsUiState(
    isMasterNotificationEnabled = true,
    disabledPrayerNotifications = setOf(PrayerType.SUNRISE),
    notificationPermissionStatus = PermissionStatus.GRANTED,
    isLoading = false,
)

@Preview(name = "Alarm Settings Light", showBackground = true)
@Composable
private fun AlarmSettingsScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        AlarmSettingsScreen(
            uiState = sampleAlarmSettingsUiState,
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Alarm Settings Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun AlarmSettingsScreenPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        AlarmSettingsScreen(
            uiState = sampleAlarmSettingsUiState,
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Alarm Settings Missing Notification Permission", showBackground = true)
@Composable
private fun AlarmSettingsScreenMissingPermissionPreview() {
    PrayerTimesTheme(darkTheme = false) {
        AlarmSettingsScreen(
            uiState = sampleAlarmSettingsUiState.copy(
                notificationPermissionStatus = PermissionStatus.DENIED,
                canScheduleExactAlarms = false,
                isIgnoringBatteryOptimizations = false,
            ),
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Alarm Settings Tablet Expanded", device = "spec:width=1280dp,height=800dp,dpi=240", showBackground = true)
@Composable
private fun AlarmSettingsScreenPreviewTablet() {
    PrayerTimesTheme {
        AlarmSettingsScreen(
            uiState = sampleAlarmSettingsUiState,
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Alarm Settings Font Scale 1.5x", fontScale = 1.5f, showBackground = true)
@Composable
private fun AlarmSettingsScreenPreviewFontScaled() {
    PrayerTimesTheme {
        AlarmSettingsScreen(
            uiState = sampleAlarmSettingsUiState,
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Alarm Settings Arabic RTL", locale = "ar", showBackground = true)
@Composable
private fun AlarmSettingsScreenPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        AlarmSettingsScreen(
            uiState = sampleAlarmSettingsUiState,
            onToggleMasterNotification = {},
            onTogglePrayerNotification = { _, _ -> },
            onNavigateBack = {},
        )
    }
}
