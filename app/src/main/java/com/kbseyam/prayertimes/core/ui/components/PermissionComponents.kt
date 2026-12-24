package com.kbseyam.prayertimes.core.ui.components

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.location.hasLocationPermission
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

fun launchIntentSafely(context: Context, intent: Intent): Boolean {
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

fun openAppDetailsSettings(context: Context): Boolean {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
    )
    return launchIntentSafely(context, intent)
}

internal data class PermissionDenialResolution(
    val isPermanentlyDenied: Boolean,
    val nextHasAttemptedWithoutRationale: Boolean,
)

internal fun resolvePermissionDenial(
    shouldShowRationaleBeforeLaunch: Boolean,
    shouldShowRationaleAfterLaunch: Boolean,
    hasAttemptedWithoutRationaleInSession: Boolean,
): PermissionDenialResolution {
    return when {
        shouldShowRationaleAfterLaunch -> PermissionDenialResolution(
            isPermanentlyDenied = false,
            nextHasAttemptedWithoutRationale = false,
        )
        shouldShowRationaleBeforeLaunch -> PermissionDenialResolution(
            isPermanentlyDenied = true,
            nextHasAttemptedWithoutRationale = true,
        )
        hasAttemptedWithoutRationaleInSession -> PermissionDenialResolution(
            isPermanentlyDenied = true,
            nextHasAttemptedWithoutRationale = true,
        )
        else -> PermissionDenialResolution(
            isPermanentlyDenied = false,
            nextHasAttemptedWithoutRationale = true,
        )
    }
}

private fun shouldShowLocationRationale(activity: Activity?): Boolean {
    return (activity != null) && (
        ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) || ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        )
    )
}

fun evaluateLocationPermissionStatus(
    context: Context,
    activity: Activity?,
    hasAttemptedWithoutRationale: Boolean = false,
): PermissionStatus {
    return when {
        hasLocationPermission(context) -> PermissionStatus.GRANTED
        shouldShowLocationRationale(activity) -> PermissionStatus.DENIED
        hasAttemptedWithoutRationale -> PermissionStatus.PERMANENTLY_DENIED
        else -> PermissionStatus.DENIED
    }
}

fun evaluateNotificationPermissionStatus(
    context: Context,
    activity: Activity?,
    hasAttemptedWithoutRationale: Boolean = false,
): PermissionStatus {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return PermissionStatus.GRANTED
    }
    val isGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
    val shouldShowRationale = (activity != null) &&
        ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    return when {
        isGranted -> PermissionStatus.GRANTED
        shouldShowRationale -> PermissionStatus.DENIED
        hasAttemptedWithoutRationale -> PermissionStatus.PERMANENTLY_DENIED
        else -> PermissionStatus.DENIED
    }
}

@Stable
class LocationPermissionController internal constructor(
    val requestLocationWithFlow: () -> Unit,
)

@Composable
fun rememberLocationPermissionController(
    onPermissionGranted: () -> Unit,
    onPermissionDenied: (isPermanentlyDenied: Boolean) -> Unit,
): LocationPermissionController {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val currentOnGranted by rememberUpdatedState(onPermissionGranted)
    val currentOnDenied by rememberUpdatedState(onPermissionDenied)
    var showRationaleDialog by rememberSaveable { mutableStateOf(value = false) }
    var rationaleBeforeLaunch by rememberSaveable { mutableStateOf(value = false) }
    var hasAttemptedWithoutRationale by rememberSaveable { mutableStateOf(value = false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        if (granted || hasLocationPermission(context)) {
            rationaleBeforeLaunch = false
            hasAttemptedWithoutRationale = false
            currentOnGranted()
        } else {
            val shouldShowRationaleAfter = shouldShowLocationRationale(activity)
            val (isPermanentlyDenied, nextHasAttemptedWithoutRationale) = resolvePermissionDenial(
                shouldShowRationaleBeforeLaunch = rationaleBeforeLaunch,
                shouldShowRationaleAfterLaunch = shouldShowRationaleAfter,
                hasAttemptedWithoutRationaleInSession = hasAttemptedWithoutRationale,
            )
            hasAttemptedWithoutRationale = nextHasAttemptedWithoutRationale
            currentOnDenied(isPermanentlyDenied)
        }
    }

    val launchSystemRequest: () -> Unit = {
        rationaleBeforeLaunch = shouldShowLocationRationale(activity)
        launcher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    if (showRationaleDialog) {
        PermissionRationaleDialog(
            title = stringResource(R.string.location_permission_rationale_title),
            description = stringResource(R.string.location_permission_rationale_desc),
            confirmLabel = stringResource(R.string.location_permission_rationale_confirm),
            dismissLabel = stringResource(R.string.location_permission_rationale_dismiss),
            icon = Icons.Rounded.LocationOn,
            onConfirm = {
                showRationaleDialog = false
                launchSystemRequest()
            },
            onDismiss = {
                showRationaleDialog = false
            },
        )
    }

    return remember(context, activity, launcher) {
        LocationPermissionController {
            if (hasLocationPermission(context)) {
                rationaleBeforeLaunch = false
                hasAttemptedWithoutRationale = false
                currentOnGranted()
            } else if (shouldShowLocationRationale(activity)) {
                showRationaleDialog = true
            } else {
                launchSystemRequest()
            }
        }
    }
}

@Stable
class NotificationPermissionController internal constructor(
    val requestNotificationWithFlow: () -> Unit,
)

@Composable
fun rememberNotificationPermissionController(
    onPermissionGranted: () -> Unit,
    onPermissionDenied: (isPermanentlyDenied: Boolean) -> Unit,
    onAlreadyGrantedOrUnavailable: () -> Unit,
): NotificationPermissionController {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val currentOnGranted by rememberUpdatedState(onPermissionGranted)
    val currentOnDenied by rememberUpdatedState(onPermissionDenied)
    val currentOnAlreadyGranted by rememberUpdatedState(onAlreadyGrantedOrUnavailable)
    var showRationaleDialog by rememberSaveable { mutableStateOf(value = false) }
    var rationaleBeforeLaunch by rememberSaveable { mutableStateOf(value = false) }
    var hasAttemptedWithoutRationale by rememberSaveable { mutableStateOf(value = false) }

    val shouldShowNotificationRationale: () -> Boolean = {
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) &&
            (activity != null) &&
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS,
            )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            rationaleBeforeLaunch = false
            hasAttemptedWithoutRationale = false
            currentOnGranted()
        } else {
            val shouldShowRationaleAfter = shouldShowNotificationRationale()
            val (isPermanentlyDenied, nextHasAttemptedWithoutRationale) = resolvePermissionDenial(
                shouldShowRationaleBeforeLaunch = rationaleBeforeLaunch,
                shouldShowRationaleAfterLaunch = shouldShowRationaleAfter,
                hasAttemptedWithoutRationaleInSession = hasAttemptedWithoutRationale,
            )
            hasAttemptedWithoutRationale = nextHasAttemptedWithoutRationale
            currentOnDenied(isPermanentlyDenied)
        }
    }

    val launchSystemRequest: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            rationaleBeforeLaunch = shouldShowNotificationRationale()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (showRationaleDialog) {
        PermissionRationaleDialog(
            title = stringResource(R.string.notification_permission_rationale_title),
            description = stringResource(R.string.notification_permission_rationale_desc),
            confirmLabel = stringResource(R.string.notification_permission_rationale_confirm),
            dismissLabel = stringResource(R.string.notification_permission_rationale_dismiss),
            icon = Icons.Rounded.Notifications,
            onConfirm = {
                showRationaleDialog = false
                launchSystemRequest()
            },
            onDismiss = {
                showRationaleDialog = false
            },
        )
    }

    return remember(context, activity, launcher) {
        NotificationPermissionController {
            val needsRuntimeRequest = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) &&
                (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED)

            if (!needsRuntimeRequest) {
                rationaleBeforeLaunch = false
                hasAttemptedWithoutRationale = false
                currentOnAlreadyGranted()
            } else if (shouldShowNotificationRationale()) {
                showRationaleDialog = true
            } else {
                launchSystemRequest()
            }
        }
    }
}

@Composable
fun PermissionRationaleDialog(
    title: String,
    description: String,
    confirmLabel: String,
    dismissLabel: String,
    icon: ImageVector,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = rememberCookie9SidedBadgeShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onConfirm()
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = dismissLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier,
    )
}

@Preview(name = "Permission Rationale Dialog Light", showBackground = true)
@Composable
private fun PermissionRationaleDialogPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        PermissionRationaleDialog(
            title = stringResource(R.string.location_permission_rationale_title),
            description = stringResource(R.string.location_permission_rationale_desc),
            confirmLabel = stringResource(R.string.location_permission_rationale_confirm),
            dismissLabel = stringResource(R.string.location_permission_rationale_dismiss),
            icon = Icons.Rounded.LocationOn,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Permission Rationale Dialog Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionRationaleDialogPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        PermissionRationaleDialog(
            title = stringResource(R.string.location_permission_rationale_title),
            description = stringResource(R.string.location_permission_rationale_desc),
            confirmLabel = stringResource(R.string.location_permission_rationale_confirm),
            dismissLabel = stringResource(R.string.location_permission_rationale_dismiss),
            icon = Icons.Rounded.LocationOn,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Permission Rationale Dialog Arabic RTL", locale = "ar", showBackground = true)
@Composable
private fun PermissionRationaleDialogPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        PermissionRationaleDialog(
            title = stringResource(R.string.location_permission_rationale_title),
            description = stringResource(R.string.location_permission_rationale_desc),
            confirmLabel = stringResource(R.string.location_permission_rationale_confirm),
            dismissLabel = stringResource(R.string.location_permission_rationale_dismiss),
            icon = Icons.Rounded.LocationOn,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
