package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

fun getPrayerIcon(type: PrayerType): ImageVector {
    return when (type) {
        PrayerType.FAJR -> Icons.Rounded.WbTwilight
        PrayerType.SUNRISE -> Icons.Rounded.WbSunny
        PrayerType.DHUHR -> Icons.Rounded.LightMode
        PrayerType.ASR -> Icons.Rounded.WbSunny
        PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
        PrayerType.ISHA -> Icons.Rounded.Bedtime
    }
}

fun getPrayerDisplayNameResId(type: PrayerType, date: LocalDate): Int {
    return if ((type == PrayerType.DHUHR) && (date.dayOfWeek == DayOfWeek.FRIDAY)) {
        R.string.prayer_jumuah
    } else {
        type.nameResId
    }
}

fun resolveCityLocalDate(
    instant: Instant,
    timeZoneId: String,
    fallbackZoneId: ZoneId = ZoneId.systemDefault(),
): LocalDate {
    val zoneId = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(fallbackZoneId)
    return ZonedDateTime.ofInstant(instant, zoneId).toLocalDate()
}

fun resolveCityLocalTime(
    instant: Instant,
    timeZoneId: String,
    fallbackZoneId: ZoneId = ZoneId.systemDefault(),
): LocalTime {
    val zoneId = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(fallbackZoneId)
    return ZonedDateTime.ofInstant(instant, zoneId).toLocalTime()
}

fun formatLocalTime(
    localTime: LocalTime,
    use24HourFormat: Boolean,
    locale: Locale = Locale.getDefault(),
): String {
    val pattern = if (use24HourFormat) "HH:mm" else "hh:mm a"
    val formatter = DateTimeFormatter.ofPattern(pattern, locale)
        .withDecimalStyle(DecimalStyle.of(locale))
    return localTime.format(formatter)
}

fun formatLocalizedNumber(
    number: Int,
    locale: Locale = Locale.getDefault(),
    useGrouping: Boolean = false,
): String {
    return NumberFormat.getInstance(locale).apply {
        isGroupingUsed = useGrouping
    }.format(number)
}

fun formatTwoDigits(
    value: Long,
    locale: Locale = Locale.getDefault(),
): String {
    val zeroDigit = DecimalStyle.of(locale).zeroDigit
    val safeValue = value.coerceAtLeast(0L)
    val raw = if (safeValue < 10L) "0$safeValue" else safeValue.toString()
    if (zeroDigit == '0') return raw
    val offset = zeroDigit.code - '0'.code
    return buildString(raw.length) {
        for (ch in raw) {
            if (ch in '0'..'9') {
                append((ch.code + offset).toChar())
            } else {
                append(ch)
            }
        }
    }
}
