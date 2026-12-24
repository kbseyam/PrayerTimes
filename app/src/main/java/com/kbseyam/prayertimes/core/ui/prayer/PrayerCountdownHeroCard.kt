package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.ExpressiveLinearWavyProgressIndicator
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

fun resolvePrayerWindowStart(
    schedule: DailyPrayerSchedule,
    nextPrayer: PrayerItem,
): Instant? = schedule.currentPrayer?.instant?.takeIf {
    it.isBefore(nextPrayer.instant)
} ?: schedule.prayers.lastOrNull {
    it.instant.isBefore(nextPrayer.instant)
}?.instant

@Composable
fun PrayerCountdownHeroCard(
    nextPrayer: PrayerItem,
    scheduleDate: LocalDate,
    use24HourFormat: Boolean,
    countdownRemainingProvider: () -> Duration,
    modifier: Modifier = Modifier,
    windowStartInstant: Instant? = null,
    nowProvider: (() -> Instant)? = null,
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    val prayerNameResId = getPrayerDisplayNameResId(nextPrayer.type, scheduleDate)
    val nextLabelResId = if (nextPrayer.type.isActualPrayer) {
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
                localTime = nextPrayer.localTime,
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
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.time_icon_desc),
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    HeroCountdownDigits(
                        countdownRemainingProvider = countdownRemainingProvider,
                        locale = locale,
                    )
                }
            }

            if (windowStartInstant != null && nowProvider != null) {
                HeroPrayerWindowProgressBar(
                    startInstant = windowStartInstant,
                    endInstant = nextPrayer.instant,
                    nowProvider = nowProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroPrayerWindowProgressBar(
    startInstant: Instant,
    endInstant: Instant,
    nowProvider: () -> Instant,
    modifier: Modifier = Modifier,
) {
    val totalMs = Duration.between(startInstant, endInstant).toMillis()
    if (totalMs <= 0L) return

    ExpressiveLinearWavyProgressIndicator(
        progress = {
            val elapsedMs = Duration.between(startInstant, nowProvider()).toMillis()
            (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        },
        modifier = modifier,
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
    )
}

@Composable
private fun HeroCountdownDigits(
    countdownRemainingProvider: () -> Duration,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val duration = countdownRemainingProvider()
    val totalSec = if (duration.isNegative) 0L else duration.seconds
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60

    val zeroDigit = getCachedDecimalStyle(locale).zeroDigit
    val digitStyle = MaterialTheme.typography.displaySmallEmphasized.withTabularFigures()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier,
        ) {
            NumberDigitRow(
                numberString = formatTwoDigits(hours, zeroDigit),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
            Text(
                text = stringResource(R.string.time_separator),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            NumberDigitRow(
                numberString = formatTwoDigits(minutes, zeroDigit),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
            Text(
                text = stringResource(R.string.time_separator),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            NumberDigitRow(
                numberString = formatTwoDigits(seconds, zeroDigit),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
        }
    }
}
