package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.prayer.AnimatedPrayerRelativeTimeStrip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

@Composable
fun PrayerCardItem(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0],
    isExpanded: Boolean = false,
    isExpandable: Boolean = false,
    onToggleExpand: () -> Unit = {},
    currentInstant: StateFlow<Instant> = MutableStateFlow(prayerItem.instant),
) {
    val targetContainerColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.secondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val containerColorState = animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "PrayerCardContainerColor",
    )

    val targetContentColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onSecondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface
    }
    val contentColorState = animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "PrayerCardContentColor",
    )

    val targetIconContainerColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.primary
        prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconContainerColorState = animateColorAsState(
        targetValue = targetIconContainerColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PrayerIconContainerColor",
    )

    val targetIconTintColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onPrimary
        prayerItem.isCurrent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val iconTintColorState = animateColorAsState(
        targetValue = targetIconTintColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PrayerIconTintColor",
    )

    val nameResId = getPrayerDisplayNameResId(prayerItem.type, date)
    val haptic = LocalHapticFeedback.current
    val clickActionLabel = stringResource(
        if (isExpanded) R.string.prayer_card_collapse_action else R.string.prayer_card_expand_action,
    )
    val interactionModifier = if (isExpandable) {
        Modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                onClickLabel = clickActionLabel,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpand()
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .drawBehind {
                drawRect(containerColorState.value)
            }
            .then(interactionModifier)
            .semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            drawRect(iconContainerColorState.value)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = rememberVectorPainter(getPrayerIcon(prayerItem.type)),
                        tint = { iconTintColorState.value },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedRollingText(
                        text = stringResource(nameResId),
                        style = MaterialTheme.typography.titleMedium,
                        colorProducer = { contentColorState.value },
                        overflow = TextOverflow.Ellipsis,
                        label = "PrayerNameAnimation",
                    )

                    val statusType = when {
                        prayerItem.isNext -> 1
                        prayerItem.isCurrent -> 2
                        else -> 0
                    }
                    AnimatedContent(
                        targetState = statusType,
                        transitionSpec = {
                            (
                                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                                    expandVertically(
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    )
                                )
                                .togetherWith(
                                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
                                        shrinkVertically(
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        ),
                                )
                        },
                        label = "PrayerStatusBadgeAnimation",
                    ) { status ->
                        when (status) {
                            1 -> {
                                Column {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(
                                            if (prayerItem.type.isActualPrayer) {
                                                R.string.next_prayer
                                            } else {
                                                R.string.next_time
                                            },
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            2 -> {
                                Column {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.current_prayer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                AnimatedTimeRow(
                    localTime = prayerItem.localTime,
                    use24HourFormat = use24HourFormat,
                    style = MaterialTheme.typography.titleLarge,
                    colorProducer = { contentColorState.value },
                    locale = locale,
                )
            }

            AnimatedPrayerRelativeTimeStrip(
                visible = isExpanded,
                targetInstant = prayerItem.instant,
                currentInstant = currentInstant,
                locale = locale,
                textColor = if (prayerItem.isNext) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                iconTint = when {
                    prayerItem.isNext -> MaterialTheme.colorScheme.primary
                    prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                dividerColor = if (prayerItem.isNext) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                },
            )
        }
    }
}
