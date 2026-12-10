package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.alarm.PrayerAlarmReceiver
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.TooltipIconButton
import com.kbseyam.prayertimes.core.ui.components.launchIntentSafely
import com.kbseyam.prayertimes.core.ui.components.openAppDetailsSettings
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberNotificationPermissionController
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.BatteryOptimizationCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.ExactAlarmPermissionCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.MasterNotificationCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.NotificationChannelBlockedCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.NotificationPermissionCard
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.components.PrayerAlarmCard
import kotlinx.coroutines.launch

@Composable
fun AlarmSettingsRoute(
    viewModel: AlarmSettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose {}
    }

    AlarmSettingsScreen(
        uiState = uiState,
        onToggleMasterNotification = viewModel::onToggleMasterNotification,
        onTogglePrayerNotification = viewModel::onTogglePrayerNotification,
        onNavigateBack = onNavigateBack,
        onRefreshPermissions = viewModel::refreshPermissions,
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
    onRefreshPermissions: () -> Unit = {},
    showBackButton: Boolean = true,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val horizontalPadding = if (isExpanded) 24.dp else 16.dp

    val context = LocalContext.current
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
        onPermissionGranted = onRefreshPermissions,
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
            onRefreshPermissions()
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
    LaunchedEffect(showBackButton) {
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
            MediumTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.alarm_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                windowInsets = if (!showBackButton) {
                    TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.End)
                } else {
                    TopAppBarDefaults.windowInsets
                },
                navigationIcon = {
                    if (showBackButton) {
                        val backLabel = stringResource(R.string.alarm_settings_back)
                        TooltipIconButton(
                            tooltipText = backLabel,
                            onClick = onNavigateBack,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val gridState = rememberLazyGridState()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                state = gridState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .consumeWindowInsets(innerPadding)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                contentPadding = innerPadding + PaddingValues(
                    start = horizontalPadding,
                    top = 16.dp,
                    end = horizontalPadding,
                    bottom = 80.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!uiState.hasNotificationPermission) {
                    item(
                        key = "notification_permission_card",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = "permission_card",
                    ) {
                        NotificationPermissionCard(
                            onRequestPermission = handleRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(
                    key = "master_notification_switch",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "master_card",
                ) {
                    MasterNotificationCard(
                        isEnabled = uiState.isMasterNotificationEnabled,
                        onToggle = onToggleMasterNotification,
                        enabled = uiState.hasNotificationPermission,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (uiState.hasNotificationPermission) {
                    if (uiState.isNotificationChannelBlocked) {
                        item(
                            key = "notification_channel_blocked_card",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "permission_card",
                        ) {
                            NotificationChannelBlockedCard(
                                onOpenChannelSettings = {
                                    if (!openNotificationChannelSettings(context = context)) {
                                        showSettingsUnavailableSnackbar()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (!uiState.canScheduleExactAlarms) {
                        item(
                            key = "exact_alarm_permission_card",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "permission_card",
                        ) {
                            ExactAlarmPermissionCard(
                                onRequestPermission = {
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
                        }
                    }

                    if (!uiState.isIgnoringBatteryOptimizations) {
                        item(
                            key = "battery_optimization_card",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = "permission_card",
                        ) {
                            BatteryOptimizationCard(
                                onRequestDisableOptimization = {
                                    val batterySettingsIntent = Intent(
                                        Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                                    )
                                    if (!launchIntentSafely(context, batterySettingsIntent) &&
                                        !openAppDetailsSettings(context)
                                    ) {
                                        showSettingsUnavailableSnackbar()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                item(
                    key = "section_prayers_header",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "header",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.alarm_settings_prayers_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                items(
                    items = PrayerType.entries,
                    key = { it.name },
                    contentType = { "prayer_alarm_card" },
                ) { prayerType ->
                    val isPrayerEnabled = uiState.isPrayerEnabled(prayerType)
                    PrayerAlarmCard(
                        prayerType = prayerType,
                        isPrayerEnabled = isPrayerEnabled,
                        isMasterEnabled = uiState.isMasterNotificationEnabled && uiState.hasNotificationPermission,
                        onToggle = { enabled ->
                            onTogglePrayerNotification(prayerType, enabled)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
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

private val sampleAlarmSettingsUiState = AlarmSettingsUiState(
    isMasterNotificationEnabled = true,
    disabledPrayerNotifications = setOf(PrayerType.SUNRISE),
    hasNotificationPermission = true,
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
                hasNotificationPermission = false,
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
