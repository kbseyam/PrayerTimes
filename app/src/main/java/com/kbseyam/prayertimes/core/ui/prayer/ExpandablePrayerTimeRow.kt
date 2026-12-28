package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.ExpressiveMorphingCircleSunnyBadge
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

@Composable
fun ExpandablePrayerTimeRow(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    locale: Locale,
    isExpanded: Boolean,
    isExpandable: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
    animateNameChanges: Boolean = false,
    relativeTimeStripContent: @Composable (
        textColor: Color,
        iconTint: Color,
        dividerColor: Color,
    ) -> Unit,
) {
    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialFloatSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    val targetContainerColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.secondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val containerColorState = animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerRowContainerColor",
    )

    val targetContentColor = if (prayerItem.isNext) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val contentColorState = animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerRowContentColor",
    )

    val targetIconContainerColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.primary
        prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconContainerColorState = animateColorAsState(
        targetValue = targetIconContainerColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerRowIconContainerColor",
    )

    val targetIconTintColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onPrimary
        prayerItem.isCurrent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val iconTintColorState = animateColorAsState(
        targetValue = targetIconTintColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerRowIconTintColor",
    )

    val nameText = stringResource(getPrayerDisplayNameResId(prayerItem.type, date))
    val haptic = LocalHapticFeedback.current
    val shapes = rememberExpressiveSegmentedShapes(
        index = segmentIndex,
        count = segmentCount,
    )
    val listItemColors = expressiveSegmentedColors(
        containerColor = Color.Transparent,
        contentColor = targetContentColor,
    )
    val badgeMorphProgressState = animateFloatAsState(
        targetValue = if (prayerItem.isNext) 1f else 0f,
        animationSpec = effectsFloatSpec,
        label = "PrayerRowBadgeMorphProgress",
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spatialFloatSpec,
        label = "PrayerRowChevronRotation",
    )

    val rowContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(containerColorState.value)
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveMorphingCircleSunnyBadge(
                    progress = { badgeMorphProgressState.value },
                    color = { iconContainerColorState.value },
                    modifier = Modifier.size(40.dp),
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
                    val nameStyle = if (prayerItem.isNext) {
                        MaterialTheme.typography.titleMediumEmphasized
                    } else {
                        MaterialTheme.typography.titleMedium
                    }
                    if (animateNameChanges) {
                        AnimatedRollingText(
                            text = nameText,
                            style = nameStyle,
                            colorProducer = { contentColorState.value },
                            overflow = TextOverflow.Ellipsis,
                            label = "PrayerNameAnimation",
                        )
                    } else {
                        Text(
                            text = nameText,
                            style = nameStyle,
                            color = contentColorState.value,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val statusType = when {
                        prayerItem.isNext -> 1
                        prayerItem.isCurrent -> 2
                        else -> 0
                    }
                    AnimatedContent(
                        targetState = statusType,
                        transitionSpec = {
                            (
                                fadeIn(animationSpec = effectsFloatSpec) +
                                    expandVertically(animationSpec = spatialSizeSpec)
                                )
                                .togetherWith(
                                    fadeOut(animationSpec = effectsFloatSpec) +
                                        shrinkVertically(animationSpec = spatialSizeSpec),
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
                    style = if (prayerItem.isNext) {
                        MaterialTheme.typography.titleLargeEmphasized
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    colorProducer = { contentColorState.value },
                    locale = locale,
                )

                if (isExpandable) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = rememberVectorPainter(Icons.Rounded.ExpandMore),
                        tint = { contentColorState.value.copy(alpha = 0.65f) },
                        contentDescription = null,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                rotationZ = chevronRotationState.value
                            },
                    )
                }
            }

            relativeTimeStripContent(
                if (prayerItem.isNext) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                when {
                    prayerItem.isNext -> MaterialTheme.colorScheme.primary
                    prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                if (prayerItem.isNext) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                },
            )
        }
    }

    if (isExpandable) {
        val clickActionLabel = stringResource(
            if (isExpanded) R.string.prayer_card_collapse_action else R.string.prayer_card_expand_action,
        )
        ExpressiveSegmentedListItem(
            onClick = {
                haptic.performHapticFeedback(
                    if (isExpanded) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                )
                onToggleExpand()
            },
            shapes = shapes,
            colors = listItemColors,
            contentPadding = PaddingValues(0.dp),
            modifier = modifier
                .pointerHoverIcon(PointerIcon.Hand)
                .semantics(mergeDescendants = true) {
                    onClick(label = clickActionLabel) {
                        haptic.performHapticFeedback(
                            if (isExpanded) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                        )
                        onToggleExpand()
                        true
                    }
                },
            content = rowContent,
        )
    } else {
        ExpressiveSegmentedListItem(
            shapes = shapes,
            colors = listItemColors,
            contentPadding = PaddingValues(0.dp),
            modifier = modifier.semantics(mergeDescendants = true) {},
            content = rowContent,
        )
    }
}

@Composable
fun ExpandablePrayerTimeRow(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    locale: Locale,
    isExpanded: Boolean,
    isExpandable: Boolean,
    onToggleExpand: () -> Unit,
    currentInstant: StateFlow<Instant>,
    modifier: Modifier = Modifier,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
    animateNameChanges: Boolean = false,
) {
    ExpandablePrayerTimeRow(
        prayerItem = prayerItem,
        date = date,
        use24HourFormat = use24HourFormat,
        locale = locale,
        isExpanded = isExpanded,
        isExpandable = isExpandable,
        onToggleExpand = onToggleExpand,
        modifier = modifier,
        segmentIndex = segmentIndex,
        segmentCount = segmentCount,
        animateNameChanges = animateNameChanges,
    ) { textColor, iconTint, dividerColor ->
        AnimatedPrayerRelativeTimeStrip(
            visible = isExpanded,
            targetInstant = prayerItem.instant,
            currentInstant = currentInstant,
            locale = locale,
            textColor = textColor,
            iconTint = iconTint,
            dividerColor = dividerColor,
        )
    }
}

@Composable
fun ExpandablePrayerTimeRow(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    locale: Locale,
    isExpanded: Boolean,
    isExpandable: Boolean,
    onToggleExpand: () -> Unit,
    nowProvider: () -> Instant,
    modifier: Modifier = Modifier,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
    animateNameChanges: Boolean = false,
) {
    ExpandablePrayerTimeRow(
        prayerItem = prayerItem,
        date = date,
        use24HourFormat = use24HourFormat,
        locale = locale,
        isExpanded = isExpanded,
        isExpandable = isExpandable,
        onToggleExpand = onToggleExpand,
        modifier = modifier,
        segmentIndex = segmentIndex,
        segmentCount = segmentCount,
        animateNameChanges = animateNameChanges,
    ) { textColor, iconTint, dividerColor ->
        AnimatedPrayerRelativeTimeStrip(
            visible = isExpanded,
            targetInstant = prayerItem.instant,
            nowProvider = nowProvider,
            locale = locale,
            textColor = textColor,
            iconTint = iconTint,
            dividerColor = dividerColor,
        )
    }
}
