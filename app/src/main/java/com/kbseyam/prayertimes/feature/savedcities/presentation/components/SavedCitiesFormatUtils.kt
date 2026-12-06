package com.kbseyam.prayertimes.feature.savedcities.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.kbseyam.prayertimes.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale
import kotlin.math.abs

@Composable
fun rememberFormattedOffsetDelta(offsetDeltaSeconds: Int): String {
    if (offsetDeltaSeconds == 0) {
        return stringResource(R.string.saved_cities_same_time)
    }
    val totalMinutes = abs(offsetDeltaSeconds) / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    val isAhead = offsetDeltaSeconds > 0

    return when {
        hours > 0 && minutes > 0 -> stringResource(
            if (isAhead) {
                R.string.saved_cities_offset_hours_minutes_ahead
            } else {
                R.string.saved_cities_offset_hours_minutes_behind
            },
            hours,
            minutes,
        )
        hours > 0 -> stringResource(
            if (isAhead) {
                R.string.saved_cities_offset_hours_ahead
            } else {
                R.string.saved_cities_offset_hours_behind
            },
            hours,
        )
        else -> stringResource(
            if (isAhead) {
                R.string.saved_cities_offset_minutes_ahead
            } else {
                R.string.saved_cities_offset_minutes_behind
            },
            minutes,
        )
    }
}

@Composable
fun rememberFormattedCompactDate(
    date: LocalDate,
    locale: Locale,
): String {
    return remember(date, locale) {
        DateTimeFormatter.ofPattern("EEE, MMM d", locale)
            .withDecimalStyle(DecimalStyle.of(locale))
            .format(date)
    }
}
