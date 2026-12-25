package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.prayer.AnimatedPrayerRelativeTimeStrip
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalTime
import java.util.Locale

@Composable
fun NextDayFajrCard(
    fajrItem: PrayerItem,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0],
    isExpanded: Boolean = false,
    isExpandable: Boolean = false,
    onToggleExpand: () -> Unit = {},
    currentInstant: StateFlow<Instant> = MutableStateFlow(fajrItem.instant),
) {
    val subtleContainerColor = lerp(
        start = MaterialTheme.colorScheme.background,
        stop = MaterialTheme.colorScheme.surfaceContainerLow,
        fraction = 0.45f,
    )
    val haptic = LocalHapticFeedback.current
    val shapes = rememberExpressiveSegmentedShapes(index = 0, count = 1)
    val colors = expressiveSegmentedColors(
        containerColor = subtleContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>(),
        label = "NextDayFajrChevronRotation",
    )
    val cardContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = getPrayerIcon(PrayerType.FAJR),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.prayer_fajr),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.tomorrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                AnimatedTimeRow(
                    localTime = fajrItem.localTime,
                    use24HourFormat = use24HourFormat,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    locale = locale,
                )

                if (isExpandable) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                rotationZ = chevronRotationState.value
                            },
                    )
                }
            }

            AnimatedPrayerRelativeTimeStrip(
                visible = isExpanded,
                targetInstant = fajrItem.instant,
                currentInstant = currentInstant,
                locale = locale,
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
        }
    }

    if (isExpandable) {
        val clickActionLabel = stringResource(
            if (isExpanded) R.string.prayer_card_collapse_action else R.string.prayer_card_expand_action,
        )
        ExpressiveSegmentedListItem(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpand()
            },
            shapes = shapes,
            colors = colors,
            contentPadding = PaddingValues(0.dp),
            modifier = modifier
                .pointerHoverIcon(PointerIcon.Hand)
                .semantics(mergeDescendants = true) {
                    onClick(label = clickActionLabel) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                        true
                    }
                },
            content = cardContent,
        )
    } else {
        ExpressiveSegmentedListItem(
            shapes = shapes,
            colors = colors,
            contentPadding = PaddingValues(0.dp),
            modifier = modifier.semantics(mergeDescendants = true) {},
            content = cardContent,
        )
    }
}

private val previewNextDayFajrItem = PrayerItem(
    type = PrayerType.FAJR,
    instant = Instant.now(),
    localTime = LocalTime.of(5, 1),
    isCurrent = false,
    isNext = false,
)

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun NextDayFajrCardPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NextDayFajrCard(
                fajrItem = previewNextDayFajrItem,
                use24HourFormat = false,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NextDayFajrCardPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NextDayFajrCard(
                fajrItem = previewNextDayFajrItem,
                use24HourFormat = false,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun NextDayFajrCardPreviewFontScaled() {
    PrayerTimesTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            NextDayFajrCard(
                fajrItem = previewNextDayFajrItem,
                use24HourFormat = true,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
