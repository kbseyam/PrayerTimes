package com.kbseyam.prayertimes.feature.savedcities.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.prayer.formatCompactDate
import com.kbseyam.prayertimes.core.ui.prayer.formatLocalizedNumber
import com.kbseyam.prayertimes.core.ui.prayer.isolateLtr
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

@Composable
fun rememberFormattedOffsetDelta(
    offsetDeltaSeconds: Int,
    locale: Locale = LocalConfiguration.current.locales[0],
): String {
    if (offsetDeltaSeconds == 0) {
        return stringResource(R.string.saved_cities_same_time)
    }
    val totalMinutes = abs(offsetDeltaSeconds) / 60
    val hours = (totalMinutes / 60).toLong()
    val minutes = (totalMinutes % 60).toLong()
    val isAhead = offsetDeltaSeconds > 0
    val sign = if (isAhead) "+" else "-"

    return when {
        hours > 0 && minutes > 0 -> {
            val signedHours = remember(sign, hours, locale) {
                isolateLtr("$sign${formatLocalizedNumber(hours, locale)}")
            }
            val formattedMinutes = remember(minutes, locale) {
                isolateLtr(formatLocalizedNumber(minutes, locale))
            }
            stringResource(
                if (isAhead) {
                    R.string.saved_cities_offset_hours_minutes_ahead
                } else {
                    R.string.saved_cities_offset_hours_minutes_behind
                },
                signedHours,
                formattedMinutes,
            )
        }
        hours > 0 -> {
            val signedHours = remember(sign, hours, locale) {
                isolateLtr("$sign${formatLocalizedNumber(hours, locale)}")
            }
            stringResource(
                if (isAhead) {
                    R.string.saved_cities_offset_hours_ahead
                } else {
                    R.string.saved_cities_offset_hours_behind
                },
                signedHours,
            )
        }
        else -> {
            val signedMinutes = remember(sign, minutes, locale) {
                isolateLtr("$sign${formatLocalizedNumber(minutes, locale)}")
            }
            stringResource(
                if (isAhead) {
                    R.string.saved_cities_offset_minutes_ahead
                } else {
                    R.string.saved_cities_offset_minutes_behind
                },
                signedMinutes,
            )
        }
    }
}

@Composable
fun rememberFormattedCompactDate(
    date: LocalDate,
    locale: Locale,
): String {
    return remember(date, locale) {
        formatCompactDate(date, locale)
    }
}
