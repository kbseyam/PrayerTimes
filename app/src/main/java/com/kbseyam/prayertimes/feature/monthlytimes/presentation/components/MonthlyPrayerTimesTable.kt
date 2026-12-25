package com.kbseyam.prayertimes.feature.monthlytimes.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.model.nameResId
import com.kbseyam.prayertimes.core.ui.prayer.formatLocalTime
import com.kbseyam.prayertimes.core.ui.prayer.formatLocalizedNumber
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerDayRow
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerTable
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.ChronoField
import java.util.Locale

private val DateColumnWidth = 96.dp
private val MinPrayerColumnWidth12h = 78.dp
private val MinPrayerColumnWidth24h = 62.dp
private const val LTR_ISOLATE_START = '\u2066'
private const val LTR_ISOLATE_END = '\u2069'

private val OrderedPrayerColumns: List<PrayerType> = listOf(
    PrayerType.FAJR,
    PrayerType.SUNRISE,
    PrayerType.DHUHR,
    PrayerType.ASR,
    PrayerType.MAGHRIB,
    PrayerType.ISHA,
)

@Immutable
internal data class MonthlyTableFormatters(
    val shortWeekday: DateTimeFormatter,
    val shortGregorianDayMonth: DateTimeFormatter,
    val shortHijriDayMonth: DateTimeFormatter,
    val fullGregorianDate: DateTimeFormatter,
    val monthYearGregorian: DateTimeFormatter,
    val monthNameOnly: DateTimeFormatter,
    val hijriMonthYear: DateTimeFormatter,
    val hijriMonthOnly: DateTimeFormatter,
    val time24: DateTimeFormatter,
    val time12HourMinute: DateTimeFormatter,
    val timePeriod: DateTimeFormatter,
)

@Composable
internal fun rememberMonthlyTableFormatters(locale: Locale): MonthlyTableFormatters {
    return remember(locale) {
        val decimalStyle = DecimalStyle.of(locale)
        MonthlyTableFormatters(
            shortWeekday = DateTimeFormatter.ofPattern("EEE", locale).withDecimalStyle(decimalStyle),
            shortGregorianDayMonth = DateTimeFormatter.ofPattern("d MMM", locale).withDecimalStyle(decimalStyle),
            shortHijriDayMonth = DateTimeFormatter.ofPattern("d MMM", locale).withDecimalStyle(decimalStyle),
            fullGregorianDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale).withDecimalStyle(decimalStyle),
            monthYearGregorian = DateTimeFormatter.ofPattern("MMMM yyyy", locale).withDecimalStyle(decimalStyle),
            monthNameOnly = DateTimeFormatter.ofPattern("MMMM", locale).withDecimalStyle(decimalStyle),
            hijriMonthYear = DateTimeFormatter.ofPattern("MMMM yyyy", locale).withDecimalStyle(decimalStyle),
            hijriMonthOnly = DateTimeFormatter.ofPattern("MMMM", locale).withDecimalStyle(decimalStyle),
            time24 = DateTimeFormatter.ofPattern("HH:mm", locale).withDecimalStyle(decimalStyle),
            time12HourMinute = DateTimeFormatter.ofPattern("hh:mm", locale).withDecimalStyle(decimalStyle),
            timePeriod = DateTimeFormatter.ofPattern("a", locale).withDecimalStyle(decimalStyle),
        )
    }
}

@Composable
fun MonthlyPrayerTimesTable(
    table: MonthlyPrayerTable,
    use24HourFormat: Boolean,
    locale: Locale,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    horizontalScrollState: ScrollState = rememberScrollState(),
    bottomContentPadding: Dp = 16.dp,
) {
    val formatters = rememberMonthlyTableFormatters(locale)
    val minPrayerColWidth = if (use24HourFormat) MinPrayerColumnWidth24h else MinPrayerColumnWidth12h
    val requiredWidth = DateColumnWidth + (minPrayerColWidth * OrderedPrayerColumns.size)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useHorizontalScroll = maxWidth < requiredWidth

            Column(modifier = Modifier.fillMaxWidth()) {
                MonthlyTableHeaderRow(
                    useHorizontalScroll = useHorizontalScroll,
                    prayerColumnWidth = minPrayerColWidth,
                    horizontalScrollState = horizontalScrollState,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                )

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(
                        items = table.days,
                        key = { _, row -> row.gregorianDate.toEpochDay() },
                        contentType = { _, _ -> "monthly_day_row" },
                    ) { index, row ->
                        MonthlyTableDayRow(
                            row = row,
                            index = index,
                            calendarMode = table.calendarMode,
                            use24HourFormat = use24HourFormat,
                            useHorizontalScroll = useHorizontalScroll,
                            prayerColumnWidth = minPrayerColWidth,
                            horizontalScrollState = horizontalScrollState,
                            locale = locale,
                            formatters = formatters,
                            onClick = { onDayClick(row.gregorianDate) },
                        )
                        if (index < table.days.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyTableHeaderRow(
    useHorizontalScroll: Boolean,
    prayerColumnWidth: Dp,
    horizontalScrollState: ScrollState,
) {
    val headerBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val headerTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(headerBg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(DateColumnWidth)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = stringResource(R.string.monthly_times_col_date),
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = headerTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        VerticalDivider(
            modifier = Modifier.fillMaxHeight(),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        val prayerRowModifier = if (useHorizontalScroll) {
            Modifier
                .weight(1f)
                .horizontalScroll(horizontalScrollState)
        } else {
            Modifier.weight(1f)
        }

        Row(
            modifier = prayerRowModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrderedPrayerColumns.forEach { prayerType ->
                val cellModifier = if (useHorizontalScroll) {
                    Modifier.width(prayerColumnWidth)
                } else {
                    Modifier.weight(1f)
                }
                Box(
                    modifier = cellModifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(prayerType.nameResId),
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = headerTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyTableDayRow(
    row: MonthlyPrayerDayRow,
    index: Int,
    calendarMode: MonthlyCalendarMode,
    use24HourFormat: Boolean,
    useHorizontalScroll: Boolean,
    prayerColumnWidth: Dp,
    horizontalScrollState: ScrollState,
    locale: Locale,
    formatters: MonthlyTableFormatters,
    onClick: () -> Unit,
) {
    val containerColor = when {
        row.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        row.isFriday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        index % 2 == 1 -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val primaryTextColor = when {
        row.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = when {
        row.isToday -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
        row.isFriday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val weekdayLabel = remember(row.gregorianDate, formatters) {
        formatters.shortWeekday.format(row.gregorianDate)
    }
    val primaryDayLabel = remember(row, calendarMode, locale) {
        val dayNumber = when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> row.gregorianDate.dayOfMonth
            MonthlyCalendarMode.HIJRI -> row.hijrahDate[ChronoField.DAY_OF_MONTH]
        }
        formatLocalizedNumber(dayNumber, locale = locale)
    }
    val secondaryDateLabel = remember(row, calendarMode, formatters) {
        when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> formatters.shortHijriDayMonth.format(row.hijrahDate)
            MonthlyCalendarMode.HIJRI -> formatters.shortGregorianDayMonth.format(row.gregorianDate)
        }
    }

    val fullDateDesc = remember(row.gregorianDate, formatters) {
        formatters.fullGregorianDate.format(row.gregorianDate)
    }
    val prayerSummaryPairs = OrderedPrayerColumns.map { type ->
        val name = stringResource(
            if (type == PrayerType.DHUHR && row.isFriday) {
                R.string.prayer_jumuah
            } else {
                type.nameResId
            },
        )
        val formattedTime = row.timeFor(type)?.let {
            "$LTR_ISOLATE_START${formatLocalTime(it, use24HourFormat, locale)}$LTR_ISOLATE_END"
        }.orEmpty()
        if (formattedTime.isNotEmpty()) "$name $formattedTime" else name
    }
    val summaryText = remember(prayerSummaryPairs) { prayerSummaryPairs.joinToString(separator = ", ") }
    val rowA11y = stringResource(
        if (row.isToday) R.string.monthly_times_row_a11y_today else R.string.monthly_times_row_a11y,
        fullDateDesc,
        summaryText,
    )

    val rowClickLabel = stringResource(R.string.monthly_times_row_click_label)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(containerColor)
            .clickable(
                role = Role.Button,
                onClickLabel = rowClickLabel,
                onClick = onClick,
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics(mergeDescendants = true) {
                contentDescription = rowA11y
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sticky Date Column
        Box(
            modifier = Modifier
                .width(DateColumnWidth)
                .fillMaxHeight(),
        ) {
            if (row.isToday) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = primaryDayLabel,
                        style = if (row.isToday || row.isFriday) {
                            MaterialTheme.typography.titleSmallEmphasized.withTabularFigures()
                        } else {
                            MaterialTheme.typography.titleSmall.withTabularFigures()
                        },
                        color = primaryTextColor,
                        maxLines = 1,
                    )
                    Text(
                        text = weekdayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = secondaryDateLabel,
                    style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                    color = if (row.isToday) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (row.isToday) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = stringResource(R.string.monthly_times_today_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
        }

        VerticalDivider(
            modifier = Modifier.fillMaxHeight(),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        )

        val prayerRowModifier = if (useHorizontalScroll) {
            Modifier
                .weight(1f)
                .horizontalScroll(horizontalScrollState)
        } else {
            Modifier.weight(1f)
        }

        Row(
            modifier = prayerRowModifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrderedPrayerColumns.forEach { prayerType ->
                val time = row.timeFor(prayerType)
                val cellModifier = if (useHorizontalScroll) {
                    Modifier.width(prayerColumnWidth)
                } else {
                    Modifier.weight(1f)
                }
                Box(
                    modifier = cellModifier.padding(horizontal = 3.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val isSunrise = prayerType == PrayerType.SUNRISE
                    val timeColor = when {
                        row.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        isSunrise -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> primaryTextColor
                    }
                    val periodColor = if (row.isToday) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val formattedCell: AnnotatedString = remember(
                        time,
                        use24HourFormat,
                        formatters,
                        periodColor,
                    ) {
                        formatTableTimeCell(
                            localTime = time,
                            use24HourFormat = use24HourFormat,
                            formatters = formatters,
                            periodColor = periodColor,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formattedCell,
                            style = if (row.isToday && !isSunrise) {
                                MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ).withTabularFigures()
                            } else {
                                MaterialTheme.typography.bodySmall.withTabularFigures()
                            },
                            color = timeColor,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private fun formatTableTimeCell(
    localTime: LocalTime?,
    use24HourFormat: Boolean,
    formatters: MonthlyTableFormatters,
    periodColor: androidx.compose.ui.graphics.Color,
): AnnotatedString {
    if (localTime == null) return AnnotatedString("—")
    return if (use24HourFormat) {
        AnnotatedString("$LTR_ISOLATE_START${formatters.time24.format(localTime)}$LTR_ISOLATE_END")
    } else {
        val hhmm = formatters.time12HourMinute.format(localTime)
        val period = formatters.timePeriod.format(localTime)
        buildAnnotatedString {
            append(LTR_ISOLATE_START)
            append(hhmm)
            append(LTR_ISOLATE_END)
            append(' ')
            withStyle(
                SpanStyle(
                    fontSize = 0.78.em,
                    color = periodColor,
                    fontWeight = FontWeight.Normal,
                ),
            ) {
                append(period)
            }
        }
    }
}
