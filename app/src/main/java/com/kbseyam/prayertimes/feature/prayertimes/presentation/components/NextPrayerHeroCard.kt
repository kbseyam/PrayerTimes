package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import com.kbseyam.prayertimes.core.ui.prayer.formatTwoDigits
import com.kbseyam.prayertimes.core.ui.prayer.getCachedDecimalStyle
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerDisplayNameResId
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.util.Locale

private class ScheduleCacheHolder(
    var value: DailyPrayerSchedule,
)

@Composable
fun NextPrayerHeroCard(
    schedule: DailyPrayerSchedule,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    countdownRemaining: StateFlow<Duration> = MutableStateFlow(schedule.timeRemainingToNext ?: Duration.ZERO),
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    val cachedScheduleHolder = remember { ScheduleCacheHolder(schedule) }
    SideEffect(schedule) {
        if (schedule.nextPrayer != null) {
            cachedScheduleHolder.value = schedule
        }
    }
    val currentSchedule = if (schedule.nextPrayer != null) schedule else cachedScheduleHolder.value
    val nextPrayerItem = currentSchedule.nextPrayer ?: return

    val prayerNameResId = getPrayerDisplayNameResId(nextPrayerItem.type, currentSchedule.date)
    val nextLabelResId = if (nextPrayerItem.type.isActualPrayer) {
        R.string.next_prayer
    } else {
        R.string.next_time
    }

    ElevatedCard(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLargeIncreased,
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
            AnimatedRollingText(
                text = stringResource(prayerNameResId),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                overflow = TextOverflow.Ellipsis,
                label = "NextPrayerNameAnimation",
            )
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedTimeRow(
                localTime = nextPrayerItem.localTime,
                use24HourFormat = use24HourFormat,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                locale = locale,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = MaterialTheme.shapes.full,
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

                    CountdownDigitsDisplay(
                        countdownRemaining = countdownRemaining,
                        locale = locale,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownDigitsDisplay(
    countdownRemaining: StateFlow<Duration>,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val duration by countdownRemaining.collectAsStateWithLifecycle()
    val totalSec = if (duration.isNegative) 0L else duration.seconds
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60

    val zeroDigit = getCachedDecimalStyle(locale).zeroDigit

    val hoursStr = formatTwoDigits(hours, zeroDigit)
    val minutesStr = formatTwoDigits(minutes, zeroDigit)
    val secondsStr = formatTwoDigits(seconds, zeroDigit)

    val separatorStyle = MaterialTheme.typography.displaySmallEmphasized.withTabularFigures()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
        ) {
            NumberDigitRow(
                numberString = hoursStr,
                style = separatorStyle,
                countDown = true,
            )

            Text(
                text = stringResource(R.string.time_separator),
                style = separatorStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )

            NumberDigitRow(
                numberString = minutesStr,
                style = separatorStyle,
                countDown = true,
            )

            Text(
                text = stringResource(R.string.time_separator),
                style = separatorStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )

            NumberDigitRow(
                numberString = secondsStr,
                style = separatorStyle,
                countDown = true,
            )
        }
    }
}
