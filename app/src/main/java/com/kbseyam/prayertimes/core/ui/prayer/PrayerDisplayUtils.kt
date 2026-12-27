package com.kbseyam.prayertimes.core.ui.prayer

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.model.nameResId
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.ChronoField
import java.util.Locale

private const val FORMATTER_CACHE_LIMIT = 8

internal data class TimeFormatterBundle(
    val hours24: DateTimeFormatter,
    val hours12: DateTimeFormatter,
    val minutes: DateTimeFormatter,
    val period: DateTimeFormatter,
    val full24: DateTimeFormatter,
    val full12: DateTimeFormatter,
) {
    fun formatParts(localTime: LocalTime, use24HourFormat: Boolean): FormattedTimeParts {
        val hoursFormatter = if (use24HourFormat) hours24 else hours12
        val fullFormatter = if (use24HourFormat) full24 else full12
        return FormattedTimeParts(
            hours = hoursFormatter.format(localTime),
            minutes = minutes.format(localTime),
            period = if (use24HourFormat) "" else period.format(localTime),
            accessible = fullFormatter.format(localTime),
        )
    }
}

internal data class FormattedTimeParts(
    val hours: String,
    val minutes: String,
    val period: String,
    val accessible: String,
)

internal data class DateFormatterBundle(
    val hijriMonth: DateTimeFormatter,
    val hijriFull: DateTimeFormatter,
    val compactDate: DateTimeFormatter,
    val isMonthFirst: Boolean,
)

private val timeFormatterCache = object : LinkedHashMap<String, TimeFormatterBundle>(
    FORMATTER_CACHE_LIMIT,
    0.75f,
    true,
) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TimeFormatterBundle>?): Boolean =
        size > FORMATTER_CACHE_LIMIT
}

private val dateFormatterCache = object : LinkedHashMap<String, DateFormatterBundle>(
    FORMATTER_CACHE_LIMIT,
    0.75f,
    true,
) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DateFormatterBundle>?): Boolean =
        size > FORMATTER_CACHE_LIMIT
}

private val decimalStyleCache = object : LinkedHashMap<String, DecimalStyle>(
    FORMATTER_CACHE_LIMIT,
    0.75f,
    true,
) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DecimalStyle>?): Boolean =
        size > FORMATTER_CACHE_LIMIT
}

private val numberFormatThreadLocal = ThreadLocal.withInitial {
    HashMap<String, NumberFormat>(4)
}

internal fun getTimeFormatterBundle(locale: Locale): TimeFormatterBundle {
    val key = locale.toLanguageTag()
    synchronized(timeFormatterCache) {
        timeFormatterCache[key]?.let { return it }
    }
    val decimalStyle = DecimalStyle.of(locale)
    val created = TimeFormatterBundle(
        hours24 = DateTimeFormatter.ofPattern("HH", locale).withDecimalStyle(decimalStyle),
        hours12 = DateTimeFormatter.ofPattern("hh", locale).withDecimalStyle(decimalStyle),
        minutes = DateTimeFormatter.ofPattern("mm", locale).withDecimalStyle(decimalStyle),
        period = DateTimeFormatter.ofPattern("a", locale).withDecimalStyle(decimalStyle),
        full24 = DateTimeFormatter.ofPattern("HH:mm", locale).withDecimalStyle(decimalStyle),
        full12 = DateTimeFormatter.ofPattern("hh:mm a", locale).withDecimalStyle(decimalStyle),
    )
    synchronized(timeFormatterCache) {
        return timeFormatterCache.getOrPut(key) { created }
    }
}

internal fun getDateFormatterBundle(locale: Locale): DateFormatterBundle {
    val key = locale.toLanguageTag()
    synchronized(dateFormatterCache) {
        dateFormatterCache[key]?.let { return it }
    }
    val decimalStyle = DecimalStyle.of(locale)
    val hijriMonth = DateTimeFormatter.ofPattern("MMMM", locale)
        .withDecimalStyle(decimalStyle)
    val hijriFull = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
        .withDecimalStyle(decimalStyle)
    val compactDate = DateTimeFormatter.ofPattern("EEE, MMM d", locale)
        .withDecimalStyle(decimalStyle)
    val sampleDate = LocalDate.of(2026, 11, 25)
    val formatted = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
        .withLocale(locale)
        .withDecimalStyle(decimalStyle)
        .format(sampleDate)
    val monthIdx = formatted.indexOf("November").takeIf { it >= 0 }
        ?: formatted.indexOf(sampleDate.month.getDisplayName(JavaTextStyle.FULL, locale))
    val localizedDay = formatTwoDigits(sampleDate.dayOfMonth.toLong(), decimalStyle.zeroDigit)
    val dayIdx = formatted.indexOf(localizedDay).takeIf { it >= 0 }
        ?: formatted.indexOf("25")
    val isMonthFirst = (monthIdx < 0) || (dayIdx < 0) || (monthIdx < dayIdx)
    val created = DateFormatterBundle(
        hijriMonth = hijriMonth,
        hijriFull = hijriFull,
        compactDate = compactDate,
        isMonthFirst = isMonthFirst,
    )
    synchronized(dateFormatterCache) {
        return dateFormatterCache.getOrPut(key) { created }
    }
}

internal fun getCachedDecimalStyle(locale: Locale): DecimalStyle {
    val key = locale.toLanguageTag()
    synchronized(decimalStyleCache) {
        return decimalStyleCache.getOrPut(key) { DecimalStyle.of(locale) }
    }
}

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
    val bundle = getTimeFormatterBundle(locale)
    val formatter = if (use24HourFormat) bundle.full24 else bundle.full12
    return localTime.format(formatter)
}

fun formatCompactDate(
    date: LocalDate,
    locale: Locale = Locale.getDefault(),
): String = getDateFormatterBundle(locale).compactDate.format(date)

fun formatLocalizedNumber(
    number: Int,
    locale: Locale = Locale.getDefault(),
    useGrouping: Boolean = false,
): String = formatLocalizedNumber(
    number = number.toLong(),
    locale = locale,
    useGrouping = useGrouping,
)

fun formatLocalizedNumber(
    number: Long,
    locale: Locale = Locale.getDefault(),
    useGrouping: Boolean = false,
): String {
    val map = numberFormatThreadLocal.get() ?: HashMap<String, NumberFormat>(4).also {
        numberFormatThreadLocal.set(it)
    }
    if (map.size > FORMATTER_CACHE_LIMIT) {
        map.clear()
    }
    val key = "${locale.toLanguageTag()}|$useGrouping"
    val formatter = map.getOrPut(key) {
        NumberFormat.getInstance(locale).apply {
            isGroupingUsed = useGrouping
        }
    }
    return formatter.format(number)
}

fun formatTwoDigits(
    value: Long,
    locale: Locale = Locale.getDefault(),
): String = formatTwoDigits(
    value = value,
    zeroDigit = getCachedDecimalStyle(locale).zeroDigit,
)

fun formatTwoDigits(
    value: Long,
    zeroDigit: Char,
): String {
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

fun formatHijriDate(
    context: Context,
    hijrahDate: HijrahDate?,
    locale: Locale = context.resources.configuration.locales[0],
): String {
    if (hijrahDate == null) return ""
    val currentLocale = context.resources.configuration.locales.takeIf { !it.isEmpty }?.get(0)
    val localizedContext = if (currentLocale?.toLanguageTag() == locale.toLanguageTag()) {
        context
    } else {
        val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
        context.createConfigurationContext(config)
    }
    return try {
        val formatter = getDateFormatterBundle(locale).hijriFull
        localizedContext.getString(R.string.hijri_date_suffix, formatter.format(hijrahDate))
    } catch (_: Exception) {
        val day = hijrahDate[ChronoField.DAY_OF_MONTH]
        val year = hijrahDate[ChronoField.YEAR]
        localizedContext.getString(R.string.hijri_date_fallback, day, year)
    }
}
