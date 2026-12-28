package com.kbseyam.prayertimes.feature.settings.presentation.alarms.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveMorphingCircleSunnyBadge
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

@Composable
fun MasterNotificationCard(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    val effectiveChecked = isEnabled && enabled
    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()

    val iconContainerColorState = animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            isEnabled -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = colorAnimationSpec,
        label = "MasterIconContainerColorAnimation",
    )

    val iconContentColorState = animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            isEnabled -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = colorAnimationSpec,
        label = "MasterIconContentColorAnimation",
    )

    val badgeMorphProgressState = animateFloatAsState(
        targetValue = if (effectiveChecked) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "MasterIconBadgeMorph",
    )

    ExpressiveSegmentedListItem(
        checked = effectiveChecked,
        onCheckedChange = {
            val nextEnabled = !isEnabled
            haptic.performHapticFeedback(
                if (nextEnabled) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
            )
            onToggle(nextEnabled)
        },
        enabled = enabled,
        shapes = rememberExpressiveSegmentedShapes(index = 0, count = 1),
        colors = expressiveSegmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedSupportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        ),
        contentPadding = PaddingValues(16.dp),
        leadingContent = {
            ExpressiveMorphingCircleSunnyBadge(
                progress = { badgeMorphProgressState.value },
                color = { iconContainerColorState.value },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = rememberVectorPainter(Icons.Rounded.Notifications),
                    tint = { iconContentColorState.value },
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        supportingContent = {
            Text(
                text = stringResource(R.string.alarm_settings_master_desc),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Switch(
                checked = effectiveChecked,
                onCheckedChange = null,
                enabled = enabled,
                thumbContent = if (effectiveChecked) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
        modifier = modifier
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
            },
    ) {
        Text(
            text = stringResource(R.string.alarm_settings_master_title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "Master Notification Card Enabled Light", showBackground = true)
@Composable
private fun MasterNotificationCardEnabledPreview() {
    PrayerTimesTheme(darkTheme = false) {
        MasterNotificationCard(
            isEnabled = true,
            onToggle = {},
        )
    }
}

@Preview(name = "Master Notification Card Disabled Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun MasterNotificationCardDisabledPreview() {
    PrayerTimesTheme(darkTheme = true) {
        MasterNotificationCard(
            isEnabled = true,
            onToggle = {},
            enabled = false,
        )
    }
}
