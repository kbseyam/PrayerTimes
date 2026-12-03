package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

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
import java.time.LocalDate
import java.time.LocalTime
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
