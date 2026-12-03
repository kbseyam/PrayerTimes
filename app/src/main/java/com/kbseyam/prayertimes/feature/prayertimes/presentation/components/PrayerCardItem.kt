package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerItem
import java.time.LocalDate

@Composable
fun PrayerCardItem(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
) {
    val targetContainerColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.secondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val containerColor by animateColorAsState(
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
    val contentColor by animateColorAsState(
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
    val iconContainerColor by animateColorAsState(
        targetValue = targetIconContainerColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PrayerIconContainerColor",
    )

    val targetIconTintColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onPrimary
        prayerItem.isCurrent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primary
    }
    val iconTintColor by animateColorAsState(
        targetValue = targetIconTintColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PrayerIconTintColor",
    )

    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }

    val nameResId = getPrayerDisplayNameResId(prayerItem.type, date)
    val formattedTime = remember(prayerItem.localTime, use24HourFormat, activeLocale) {
        formatLocalTime(prayerItem.localTime, use24HourFormat, activeLocale)
    }

    Card(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = iconContainerColor,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = getPrayerIcon(prayerItem.type),
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = nameResId,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(180)) + slideInVertically(animationSpec = tween(180)) { height -> height / 2 })
                            .togetherWith(
                                fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { height -> -height / 2 },
                            )
                    },
                    label = "PrayerNameAnimation",
                ) { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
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
                        (fadeIn(animationSpec = tween(180)) + expandVertically())
                            .togetherWith(fadeOut(animationSpec = tween(120)) + shrinkVertically())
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

            AnimatedContent(
                targetState = formattedTime,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(180)) + slideInVertically(animationSpec = tween(180)) { height -> height / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { height -> -height / 2 },
                        )
                },
                label = "PrayerTimeFormattedAnimation",
            ) { timeText ->
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
