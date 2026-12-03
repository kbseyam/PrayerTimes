package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.AnimatedDigit
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.util.Locale

@Composable
fun NextPrayerHeroCard(
    schedule: DailyPrayerSchedule,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    countdownRemaining: StateFlow<Duration> = MutableStateFlow(schedule.timeRemainingToNext ?: Duration.ZERO),
) {
    var cachedSchedule by remember { mutableStateOf(schedule) }
    if (schedule.nextPrayer != null) {
        cachedSchedule = schedule
    }
    val currentSchedule = if (schedule.nextPrayer != null) schedule else cachedSchedule
    val nextPrayerItem = currentSchedule.nextPrayer ?: return
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }

    val prayerNameResId = getPrayerDisplayNameResId(nextPrayerItem.type, currentSchedule.date)
    val nextLabelResId = if (nextPrayerItem.type.isActualPrayer) {
        R.string.next_prayer
    } else {
        R.string.next_time
    }
    val formattedNextTime = remember(nextPrayerItem.localTime, use24HourFormat, activeLocale) {
        formatLocalTime(nextPrayerItem.localTime, use24HourFormat, activeLocale)
    }

    ElevatedCard(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(nextLabelResId),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedContent(
                targetState = prayerNameResId,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + slideInVertically(animationSpec = tween(220)) { height -> height / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { height -> -height / 2 },
                        )
                },
                label = "NextPrayerNameAnimation",
            ) { resId ->
                Text(
                    text = stringResource(resId),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedContent(
                targetState = formattedNextTime,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + slideInVertically(animationSpec = tween(220)) { height -> height / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { height -> -height / 2 },
                        )
                },
                label = "NextPrayerTimeAnimation",
            ) { time ->
                Text(
                    text = time,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = stringResource(R.string.time_icon_desc),
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    CountdownDigitsDisplay(countdownRemaining = countdownRemaining)
                }
            }
        }
    }
}

@Composable
private fun CountdownDigitsDisplay(
    countdownRemaining: StateFlow<Duration>,
    modifier: Modifier = Modifier,
) {
    val duration by countdownRemaining.collectAsStateWithLifecycle()
    val totalSec = if (duration.isNegative) 0L else duration.seconds
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { configuration.locales[0] }

    val hoursStr = String.format(locale, "%02d", hours)
    val minutesStr = String.format(locale, "%02d", minutes)
    val secondsStr = String.format(locale, "%02d", seconds)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
        ) {
            NumberDigitRow(numberString = hoursStr)

            Text(
                text = stringResource(R.string.time_separator),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )

            NumberDigitRow(numberString = minutesStr)

            Text(
                text = stringResource(R.string.time_separator),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )

            NumberDigitRow(numberString = secondsStr)
        }
    }
}
