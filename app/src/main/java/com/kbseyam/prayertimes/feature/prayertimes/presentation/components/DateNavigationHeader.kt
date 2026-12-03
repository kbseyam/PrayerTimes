package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoField

@Composable
fun GregorianDatePartsRow(
    date: LocalDate,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { configuration.locales[0] }
    val dayOfWeek = remember(date, locale) {
        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    }
    val monthName = remember(date, locale) {
        date.month.getDisplayName(TextStyle.FULL, locale)
    }
    val dayOfMonth = date.dayOfMonth
    val year = date.year

    val isMonthFirst = remember(locale) {
        val sampleDate = LocalDate.of(2026, 11, 25)
        val formatted = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
            .withLocale(locale)
            .withDecimalStyle(DecimalStyle.of(locale))
            .format(sampleDate)
        val monthIdx = formatted.indexOf("November").takeIf { it >= 0 }
            ?: formatted.indexOf(sampleDate.month.getDisplayName(TextStyle.FULL, locale))
        val dayIdx = formatted.indexOf("25")
        (monthIdx < 0) || (dayIdx < 0) || (monthIdx < dayIdx)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = dayOfWeek,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220, delayMillis = 60)) + slideInVertically(animationSpec = tween(220, delayMillis = 60)) { height -> height })
                    .togetherWith(
                        fadeOut(animationSpec = tween(90)) + slideOutVertically(animationSpec = tween(90)) { height -> -height },
                    )
            },
            label = "DayOfWeekAnimation",
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = stringResource(R.string.date_separator_comma),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val dayStr = formatLocalizedNumber(dayOfMonth, locale)

        if (isMonthFirst) {
            AnimatedContent(
                targetState = monthName,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220, delayMillis = 60)) + slideInVertically(animationSpec = tween(220, delayMillis = 60)) { height -> height })
                        .togetherWith(
                            fadeOut(animationSpec = tween(90)) + slideOutVertically(animationSpec = tween(90)) { height -> -height },
                        )
                },
                label = "MonthAnimation",
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.date_separator_space),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NumberDigitRow(
                numberString = dayStr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            NumberDigitRow(
                numberString = dayStr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = stringResource(R.string.date_separator_space),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AnimatedContent(
                targetState = monthName,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220, delayMillis = 60)) + slideInVertically(animationSpec = tween(220, delayMillis = 60)) { height -> height })
                        .togetherWith(
                            fadeOut(animationSpec = tween(90)) + slideOutVertically(animationSpec = tween(90)) { height -> -height },
                        )
                },
                label = "MonthAnimation",
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(
            text = stringResource(if (isMonthFirst) R.string.date_separator_comma else R.string.date_separator_space),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val yearStr = formatLocalizedNumber(year, locale)
        NumberDigitRow(
            numberString = yearStr,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun HijriDatePartsRow(
    schedule: DailyPrayerSchedule,
    modifier: Modifier = Modifier,
) {
    val hijrahDate = schedule.hijrahDate
    if (hijrahDate == null) {
        AnimatedContent(
            targetState = schedule.hijriDateFormatted,
            label = "HijriDateFallbackAnimation",
            modifier = modifier,
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { configuration.locales[0] }
    val hijriDay = hijrahDate[ChronoField.DAY_OF_MONTH]
    val hijriMonth = remember(hijrahDate, locale) {
        hijrahDate.format(
            DateTimeFormatter.ofPattern("MMMM", locale)
                .withDecimalStyle(DecimalStyle.of(locale))
        )
    }
    val hijriYear = hijrahDate[ChronoField.YEAR]

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dayStr = formatLocalizedNumber(hijriDay, locale)
        NumberDigitRow(
            numberString = dayStr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )

        Text(
            text = stringResource(R.string.date_separator_space),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )

        AnimatedContent(
            targetState = hijriMonth,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220, delayMillis = 60)) + slideInVertically(animationSpec = tween(220, delayMillis = 60)) { height -> height })
                    .togetherWith(
                        fadeOut(animationSpec = tween(90)) + slideOutVertically(animationSpec = tween(90)) { height -> -height },
                    )
            },
            label = "HijriMonthAnimation",
        ) { month ->
            Text(
                text = month,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Text(
            text = stringResource(R.string.date_separator_space),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )

        val yearStr = formatLocalizedNumber(hijriYear, locale)
        NumberDigitRow(
            numberString = yearStr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )

        Text(
            text = stringResource(R.string.date_separator_space),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )

        Text(
            text = stringResource(R.string.hijri_suffix),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
