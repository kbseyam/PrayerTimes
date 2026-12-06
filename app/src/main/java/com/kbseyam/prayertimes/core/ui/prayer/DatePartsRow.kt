package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import com.kbseyam.prayertimes.core.ui.components.rememberIsCountingDown
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.ChronoField

@Composable
fun GregorianDatePartsRow(
    date: LocalDate,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val countDown = rememberIsCountingDown(date)

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { configuration.locales[0] }
    val dayOfWeek = remember(date, locale) {
        date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, locale)
    }
    val monthName = remember(date, locale) {
        date.month.getDisplayName(JavaTextStyle.FULL, locale)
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
            ?: formatted.indexOf(sampleDate.month.getDisplayName(JavaTextStyle.FULL, locale))
        val dayIdx = formatted.indexOf("25")
        (monthIdx < 0) || (dayIdx < 0) || (monthIdx < dayIdx)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedRollingText(
            text = dayOfWeek,
            style = style,
            color = color,
            countDown = countDown,
            label = "DayOfWeekAnimation",
        )

        Text(
            text = stringResource(R.string.date_separator_comma),
            style = style,
            color = color,
        )

        val dayStr = formatLocalizedNumber(dayOfMonth, locale)

        if (isMonthFirst) {
            AnimatedRollingText(
                text = monthName,
                style = style,
                color = color,
                countDown = countDown,
                label = "MonthAnimation",
            )

            Text(
                text = stringResource(R.string.date_separator_space),
                style = style,
                color = color,
            )

            NumberDigitRow(
                numberString = dayStr,
                style = style,
                color = color,
                countDown = countDown,
            )
        } else {
            NumberDigitRow(
                numberString = dayStr,
                style = style,
                color = color,
                countDown = countDown,
            )

            Text(
                text = stringResource(R.string.date_separator_space),
                style = style,
                color = color,
            )

            AnimatedRollingText(
                text = monthName,
                style = style,
                color = color,
                countDown = countDown,
                label = "MonthAnimation",
            )
        }

        Text(
            text = stringResource(if (isMonthFirst) R.string.date_separator_comma else R.string.date_separator_space),
            style = style,
            color = color,
        )

        val yearStr = formatLocalizedNumber(year, locale)
        NumberDigitRow(
            numberString = yearStr,
            style = style,
            color = color,
            countDown = countDown,
        )
    }
}

@Composable
fun HijriDatePartsRow(
    schedule: DailyPrayerSchedule,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val hijrahDate = schedule.hijrahDate
    if (hijrahDate == null) {
        AnimatedRollingText(
            text = schedule.hijriDateFormatted,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            label = "HijriDateFallbackAnimation",
            modifier = modifier,
        )
        return
    }

    val countDown = rememberIsCountingDown(hijrahDate.toEpochDay())

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { configuration.locales[0] }
    val hijriDay = hijrahDate[ChronoField.DAY_OF_MONTH]
    val hijriMonth = remember(hijrahDate, locale) {
        hijrahDate.format(
            DateTimeFormatter.ofPattern("MMMM", locale)
                .withDecimalStyle(DecimalStyle.of(locale)),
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
            style = style,
            color = color,
            countDown = countDown,
        )

        Text(
            text = stringResource(R.string.date_separator_space),
            style = style,
            color = color,
        )

        AnimatedRollingText(
            text = hijriMonth,
            style = style,
            color = color,
            countDown = countDown,
            label = "HijriMonthAnimation",
        )

        Text(
            text = stringResource(R.string.date_separator_space),
            style = style,
            color = color,
        )

        val yearStr = formatLocalizedNumber(hijriYear, locale)
        NumberDigitRow(
            numberString = yearStr,
            style = style,
            color = color,
            countDown = countDown,
        )

        Text(
            text = stringResource(R.string.date_separator_space),
            style = style,
            color = color,
        )

        Text(
            text = stringResource(R.string.hijri_suffix),
            style = style,
            color = color,
        )
    }
}
