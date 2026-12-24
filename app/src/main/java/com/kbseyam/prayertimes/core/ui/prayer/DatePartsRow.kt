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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import com.kbseyam.prayertimes.core.ui.components.rememberIsCountingDown
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.ChronoField
import java.util.Locale

@Composable
fun GregorianDatePartsRow(
    date: LocalDate,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    val countDown = rememberIsCountingDown(date)
    val tabularStyle = style.withTabularFigures()
    val dateBundle = remember(locale) { getDateFormatterBundle(locale) }
    val dayOfWeek = remember(date, locale) {
        date.dayOfWeek.getDisplayName(JavaTextStyle.FULL, locale)
    }
    val monthName = remember(date, locale) {
        date.month.getDisplayName(JavaTextStyle.FULL, locale)
    }
    val dayOfMonth = date.dayOfMonth
    val year = date.year
    val isMonthFirst = dateBundle.isMonthFirst

    val dayStr = remember(dayOfMonth, locale) { formatLocalizedNumber(dayOfMonth, locale) }
    val yearStr = remember(year, locale) { formatLocalizedNumber(year, locale) }
    val commaSeparator = stringResource(R.string.date_separator_comma)
    val spaceSeparator = stringResource(R.string.date_separator_space)
    val trailingSeparator = if (isMonthFirst) commaSeparator else spaceSeparator
    val accessibleDate = remember(
        dayOfWeek,
        monthName,
        dayStr,
        yearStr,
        isMonthFirst,
        commaSeparator,
        spaceSeparator,
        trailingSeparator,
    ) {
        if (isMonthFirst) {
            "$dayOfWeek$commaSeparator$monthName$spaceSeparator$dayStr$trailingSeparator$yearStr"
        } else {
            "$dayOfWeek$commaSeparator$dayStr$spaceSeparator$monthName$trailingSeparator$yearStr"
        }
    }

    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = accessibleDate
        },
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
            text = commaSeparator,
            style = style,
            color = color,
        )

        if (isMonthFirst) {
            AnimatedRollingText(
                text = monthName,
                style = style,
                color = color,
                countDown = countDown,
                label = "MonthAnimation",
            )

            Text(
                text = spaceSeparator,
                style = style,
                color = color,
            )

            NumberDigitRow(
                numberString = dayStr,
                style = tabularStyle,
                color = color,
                countDown = countDown,
            )
        } else {
            NumberDigitRow(
                numberString = dayStr,
                style = tabularStyle,
                color = color,
                countDown = countDown,
            )

            Text(
                text = spaceSeparator,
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
            text = trailingSeparator,
            style = style,
            color = color,
        )

        NumberDigitRow(
            numberString = yearStr,
            style = tabularStyle,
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
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    val hijrahDate = schedule.hijrahDate ?: return

    val countDown = rememberIsCountingDown(hijrahDate.toEpochDay())
    val tabularStyle = style.withTabularFigures()
    val dateBundle = remember(locale) { getDateFormatterBundle(locale) }
    val hijriDay = hijrahDate[ChronoField.DAY_OF_MONTH]
    val hijriMonth = remember(hijrahDate, dateBundle) {
        hijrahDate.format(dateBundle.hijriMonth)
    }
    val hijriYear = hijrahDate[ChronoField.YEAR]

    val dayStr = remember(hijriDay, locale) { formatLocalizedNumber(hijriDay, locale) }
    val yearStr = remember(hijriYear, locale) { formatLocalizedNumber(hijriYear, locale) }
    val spaceSeparator = stringResource(R.string.date_separator_space)
    val hijriSuffix = stringResource(R.string.hijri_suffix)
    val accessibleHijriDate = remember(dayStr, hijriMonth, yearStr, spaceSeparator, hijriSuffix) {
        "$dayStr$spaceSeparator$hijriMonth$spaceSeparator$yearStr$spaceSeparator$hijriSuffix"
    }

    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = accessibleHijriDate
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NumberDigitRow(
            numberString = dayStr,
            style = tabularStyle,
            color = color,
            countDown = countDown,
        )

        Text(
            text = spaceSeparator,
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
            text = spaceSeparator,
            style = style,
            color = color,
        )

        NumberDigitRow(
            numberString = yearStr,
            style = tabularStyle,
            color = color,
            countDown = countDown,
        )

        Text(
            text = spaceSeparator,
            style = style,
            color = color,
        )

        Text(
            text = hijriSuffix,
            style = style,
            color = color,
        )
    }
}
