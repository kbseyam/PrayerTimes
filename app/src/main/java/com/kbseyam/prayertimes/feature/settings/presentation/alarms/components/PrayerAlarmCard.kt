package com.kbseyam.prayertimes.feature.settings.presentation.alarms.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.model.nameResId
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerIcon

@Composable
fun PrayerAlarmCard(
    prayerType: PrayerType,
    isPrayerEnabled: Boolean,
    isMasterEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes titleResId: Int = prayerType.nameResId,
    haptic: HapticFeedback = LocalHapticFeedback.current,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
) {
    val effectiveEnabled = isPrayerEnabled && isMasterEnabled
    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()

    val targetContainerColor = if (effectiveEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val containerColorState = animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerAlarmContainerColor",
    )

    val iconTintState = animateColorAsState(
        targetValue = if (effectiveEnabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        },
        animationSpec = colorAnimationSpec,
        label = "PrayerAlarmIconTint",
    )

    val iconCircleColorState = animateColorAsState(
        targetValue = if (effectiveEnabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = colorAnimationSpec,
        label = "PrayerAlarmIconCircleColor",
    )

    val contentColor = if (isMasterEnabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    }

    val statusColorState = animateColorAsState(
        targetValue = if (effectiveEnabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        },
        animationSpec = colorAnimationSpec,
        label = "PrayerAlarmStatusColorAnimation",
    )

    ExpressiveSegmentedListItem(
        checked = isPrayerEnabled,
        onCheckedChange = { checked ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggle(checked)
        },
        enabled = isMasterEnabled,
        shapes = rememberExpressiveSegmentedShapes(
            index = segmentIndex,
            count = segmentCount,
        ),
        colors = expressiveSegmentedColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = contentColor,
            selectedContainerColor = Color.Transparent,
            selectedContentColor = contentColor,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .pointerHoverIcon(if (isMasterEnabled) PointerIcon.Hand else PointerIcon.Default)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(containerColorState.value)
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.full)
                    .drawBehind {
                        drawRect(iconCircleColorState.value)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = rememberVectorPainter(getPrayerIcon(prayerType)),
                    tint = { iconTintState.value },
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleResId),
                    style = if (effectiveEnabled) {
                        MaterialTheme.typography.titleMediumEmphasized
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = stringResource(R.string.alarm_settings_reminder_prefix),
                        style = MaterialTheme.typography.bodySmall,
                        color = { statusColorState.value },
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    AnimatedRollingText(
                        text = stringResource(
                            if (effectiveEnabled) {
                                R.string.alarm_settings_status_active
                            } else {
                                R.string.alarm_settings_status_muted
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        colorProducer = { statusColorState.value },
                        overflow = TextOverflow.Ellipsis,
                        label = "PrayerAlarmStatusWordAnimation",
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Switch(
                checked = isPrayerEnabled,
                onCheckedChange = null,
                enabled = isMasterEnabled,
            )
        }
    }
}
