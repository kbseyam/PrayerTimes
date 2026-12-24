package com.kbseyam.prayertimes.feature.settings.presentation.alarms.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveMorphingCircleSunnyBadge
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

    val containerColorState = animateColorAsState(
        targetValue = if (effectiveChecked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = colorAnimationSpec,
        label = "MasterContainerColorAnimation",
    )

    val contentColorState = animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            isEnabled -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = colorAnimationSpec,
        label = "MasterContentColorAnimation",
    )

    val descriptionColorState = animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            isEnabled -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = colorAnimationSpec,
        label = "MasterDescriptionColorAnimation",
    )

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

    ElevatedCard(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                toggleableState = ToggleableState(effectiveChecked)
            }
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle(!isEnabled)
            },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color.Transparent,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .drawBehind {
                    drawRect(containerColorState.value)
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = stringResource(R.string.alarm_settings_master_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = { contentColorState.value },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = stringResource(R.string.alarm_settings_master_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = { descriptionColorState.value },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Switch(
                checked = effectiveChecked,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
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
