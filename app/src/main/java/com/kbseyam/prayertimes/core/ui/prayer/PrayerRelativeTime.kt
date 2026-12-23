package com.kbseyam.prayertimes.core.ui.prayer

import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.kbseyam.prayertimes.R
import java.time.Duration
import java.time.Instant
import java.util.Locale

private const val LTR_ISOLATE_START = '\u2066'
private const val POP_DIRECTIONAL_ISOLATE = '\u2069'

@PublishedApi
internal fun isolateLtr(value: String): String = "$LTR_ISOLATE_START$value$POP_DIRECTIONAL_ISOLATE"

sealed interface PrayerRelativeTime {
    data object Now : PrayerRelativeTime

    data class HoursMinutes(
        val isUpcoming: Boolean,
        val hours: Long,
        val minutes: Long,
    ) : PrayerRelativeTime

    data class Hours(
        val isUpcoming: Boolean,
        val hours: Long,
    ) : PrayerRelativeTime

    data class Minutes(
        val isUpcoming: Boolean,
        val minutes: Long,
    ) : PrayerRelativeTime

    data class Seconds(
        val isUpcoming: Boolean,
        val seconds: Long,
    ) : PrayerRelativeTime
}

fun resolvePrayerRelativeTime(
    targetInstant: Instant,
    now: Instant,
): PrayerRelativeTime {
    val delta = Duration.between(now, targetInstant)
    val totalSeconds = delta.abs().seconds
    if (totalSeconds == 0L) {
        return PrayerRelativeTime.Now
    }

    val isUpcoming = !delta.isNegative
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L

    return when {
        (hours > 0L) && (minutes > 0L) -> PrayerRelativeTime.HoursMinutes(
            isUpcoming = isUpcoming,
            hours = hours,
            minutes = minutes,
        )
        hours > 0L -> PrayerRelativeTime.Hours(
            isUpcoming = isUpcoming,
            hours = hours,
        )
        minutes > 0L -> PrayerRelativeTime.Minutes(
            isUpcoming = isUpcoming,
            minutes = minutes,
        )
        else -> PrayerRelativeTime.Seconds(
            isUpcoming = isUpcoming,
            seconds = totalSeconds,
        )
    }
}

@VisibleForTesting
inline fun formatPrayerRelativeTime(
    relativeTime: PrayerRelativeTime,
    locale: Locale,
    resolveString: (resId: Int, args: Array<out Any>) -> String,
): String {
    return when (relativeTime) {
        PrayerRelativeTime.Now -> resolveString(R.string.prayer_relative_now, emptyArray())
        is PrayerRelativeTime.HoursMinutes -> {
            val resId = if (relativeTime.isUpcoming) {
                R.string.prayer_relative_in_hours_minutes
            } else {
                R.string.prayer_relative_ago_hours_minutes
            }
            resolveString(
                resId,
                arrayOf(
                    isolateLtr(formatLocalizedNumber(relativeTime.hours, locale)),
                    isolateLtr(formatLocalizedNumber(relativeTime.minutes, locale)),
                ),
            )
        }
        is PrayerRelativeTime.Hours -> {
            val resId = if (relativeTime.isUpcoming) {
                R.string.prayer_relative_in_hours
            } else {
                R.string.prayer_relative_ago_hours
            }
            resolveString(
                resId,
                arrayOf(isolateLtr(formatLocalizedNumber(relativeTime.hours, locale))),
            )
        }
        is PrayerRelativeTime.Minutes -> {
            val resId = if (relativeTime.isUpcoming) {
                R.string.prayer_relative_in_minutes
            } else {
                R.string.prayer_relative_ago_minutes
            }
            resolveString(
                resId,
                arrayOf(isolateLtr(formatLocalizedNumber(relativeTime.minutes, locale))),
            )
        }
        is PrayerRelativeTime.Seconds -> {
            val resId = if (relativeTime.isUpcoming) {
                R.string.prayer_relative_in_seconds
            } else {
                R.string.prayer_relative_ago_seconds
            }
            resolveString(
                resId,
                arrayOf(isolateLtr(formatLocalizedNumber(relativeTime.seconds, locale))),
            )
        }
    }
}

@Composable
fun rememberFormattedPrayerRelativeTime(
    relativeTime: PrayerRelativeTime,
    locale: Locale,
): String {
    return when (relativeTime) {
        PrayerRelativeTime.Now -> stringResource(R.string.prayer_relative_now)
        is PrayerRelativeTime.HoursMinutes -> {
            val hoursText = remember(relativeTime.hours, locale) {
                isolateLtr(formatLocalizedNumber(relativeTime.hours, locale))
            }
            val minutesText = remember(relativeTime.minutes, locale) {
                isolateLtr(formatLocalizedNumber(relativeTime.minutes, locale))
            }
            stringResource(
                if (relativeTime.isUpcoming) {
                    R.string.prayer_relative_in_hours_minutes
                } else {
                    R.string.prayer_relative_ago_hours_minutes
                },
                hoursText,
                minutesText,
            )
        }
        is PrayerRelativeTime.Hours -> {
            val hoursText = remember(relativeTime.hours, locale) {
                isolateLtr(formatLocalizedNumber(relativeTime.hours, locale))
            }
            stringResource(
                if (relativeTime.isUpcoming) {
                    R.string.prayer_relative_in_hours
                } else {
                    R.string.prayer_relative_ago_hours
                },
                hoursText,
            )
        }
        is PrayerRelativeTime.Minutes -> {
            val minutesText = remember(relativeTime.minutes, locale) {
                isolateLtr(formatLocalizedNumber(relativeTime.minutes, locale))
            }
            stringResource(
                if (relativeTime.isUpcoming) {
                    R.string.prayer_relative_in_minutes
                } else {
                    R.string.prayer_relative_ago_minutes
                },
                minutesText,
            )
        }
        is PrayerRelativeTime.Seconds -> {
            val secondsText = remember(relativeTime.seconds, locale) {
                isolateLtr(formatLocalizedNumber(relativeTime.seconds, locale))
            }
            stringResource(
                if (relativeTime.isUpcoming) {
                    R.string.prayer_relative_in_seconds
                } else {
                    R.string.prayer_relative_ago_seconds
                },
                secondsText,
            )
        }
    }
}
