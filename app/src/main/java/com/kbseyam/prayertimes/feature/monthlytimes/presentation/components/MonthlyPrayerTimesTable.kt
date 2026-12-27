package com.kbseyam.prayertimes.feature.monthlytimes.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.ChronoField
import java.util.Locale

private val DateColumnWidth = 98.dp
private val MinPrayerColumnWidth12h = 78.dp
private val MinPrayerColumnWidth24h = 62.dp
private val TodayHighlightShape = RoundedCornerShape(10.dp)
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
internal fun MonthlyPrayerTimesTable(
    table: MonthlyPrayerTable,
    use24HourFormat: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
    formatters: MonthlyTableFormatters = rememberMonthlyTableFormatters(locale),
    listState: LazyListState = rememberLazyListState(),
    horizontalScrollState: ScrollState = rememberScrollState(),
    bottomContentPadding: Dp = 16.dp,
) {
    val minPrayerColWidth = if (use24HourFormat) MinPrayerColumnWidth24h else MinPrayerColumnWidth12h
    val requiredWidth = DateColumnWidth + (minPrayerColWidth * OrderedPrayerColumns.size)

    val prayerNames = OrderedPrayerColumns.associateWith { type -> stringResource(type.nameResId) }
    val jumuahName = stringResource(R.string.prayer_jumuah)
    val todayBadgeText = stringResource(R.string.monthly_times_today_badge)
    val rowA11yTemplate = stringResource(R.string.monthly_times_row_a11y)
    val rowA11yTodayTemplate = stringResource(R.string.monthly_times_row_a11y_today)
    val dateHeaderLabel = stringResource(R.string.monthly_times_col_date)
    val tableSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val headerDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val rowDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = tableSurfaceColor,
        tonalElevation = 1.dp,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useHorizontalScroll = maxWidth < requiredWidth

            Column(modifier = Modifier.fillMaxWidth()) {
                MonthlyTableHeaderRow(
                    dateHeaderLabel = dateHeaderLabel,
                    prayerNames = prayerNames,
                    useHorizontalScroll = useHorizontalScroll,
                    prayerColumnWidth = minPrayerColWidth,
                    horizontalScrollState = horizontalScrollState,
                    columnDividerColor = headerDividerColor,
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                )

                if (useHorizontalScroll) {
                    MonthlyTableScrollIndicator(
                        scrollState = horizontalScrollState,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(
                        items = table.days,
                        key = { _, dayRow -> dayRow.gregorianDate.toEpochDay() },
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
                            prayerNames = prayerNames,
                            jumuahName = jumuahName,
                            todayBadgeText = todayBadgeText,
                            rowA11yTemplate = rowA11yTemplate,
                            rowA11yTodayTemplate = rowA11yTodayTemplate,
                            columnDividerColor = rowDividerColor,
                            tableSurfaceColor = tableSurfaceColor,
                        )
                        if (index < table.days.lastIndex) {
                            HorizontalDivider(color = rowDividerColor)
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.horizontalScrollEdgeFades(
    scrollState: ScrollState,
    fadeColor: Color,
    fadeWidth: Dp = 20.dp,
): Modifier = drawWithContent {
    drawContent()
    val maxScroll = scrollState.maxValue
    if (maxScroll <= 0) return@drawWithContent

    val fadePx = fadeWidth.toPx().coerceAtMost(size.width / 2f)
    val scrollValue = scrollState.value
    val isLtr = layoutDirection == LayoutDirection.Ltr

    if (scrollValue > 0) {
        val strength = (scrollValue / fadePx).coerceIn(0f, 1f)
        val edgeColor = fadeColor.copy(alpha = fadeColor.alpha * strength)
        val startX = if (isLtr) 0f else size.width - fadePx
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (isLtr) listOf(edgeColor, Color.Transparent) else listOf(Color.Transparent, edgeColor),
                startX = startX,
                endX = startX + fadePx,
            ),
            topLeft = Offset(startX, 0f),
            size = Size(fadePx, size.height),
        )
    }
    if (scrollValue < maxScroll) {
        val strength = ((maxScroll - scrollValue) / fadePx).coerceIn(0f, 1f)
        val edgeColor = fadeColor.copy(alpha = fadeColor.alpha * strength)
        val endX = if (isLtr) size.width - fadePx else 0f
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (isLtr) listOf(Color.Transparent, edgeColor) else listOf(edgeColor, Color.Transparent),
                startX = endX,
                endX = endX + fadePx,
            ),
            topLeft = Offset(endX, 0f),
            size = Size(fadePx, size.height),
        )
    }
}

@Composable
private fun MonthlyTableScrollIndicator(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val barBg = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)

    Row(
        modifier = modifier
            .background(barBg)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.width(DateColumnWidth))
        Spacer(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .height(3.dp)
                .drawBehind {
                    val maxScroll = scrollState.maxValue.toFloat()
                    if (maxScroll <= 0f) return@drawBehind
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = radius,
                    )
                    val viewport = scrollState.viewportSize.toFloat().coerceAtLeast(1f)
                    val thumbFraction = (viewport / (viewport + maxScroll)).coerceIn(0.18f, 1f)
                    val thumbWidth = size.width * thumbFraction
                    val scrollFraction = (scrollState.value / maxScroll).coerceIn(0f, 1f)
                    val maxOffset = size.width - thumbWidth
                    val thumbX = if (layoutDirection == LayoutDirection.Ltr) {
                        maxOffset * scrollFraction
                    } else {
                        maxOffset * (1f - scrollFraction)
                    }
                    drawRoundRect(
                        color = thumbColor,
                        topLeft = Offset(thumbX, 0f),
                        size = Size(thumbWidth, size.height),
                        cornerRadius = radius,
                    )
                },
        )
    }
}

private fun Modifier.endColumnDivider(color: Color): Modifier = drawBehind {
    val strokePx = 1.dp.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) {
        size.width - strokePx / 2f
    } else {
        strokePx / 2f
    }
    drawLine(
        color = color,
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = strokePx,
    )
}

@Composable
private fun MonthlyTableHeaderRow(
    dateHeaderLabel: String,
    prayerNames: Map<PrayerType, String>,
    useHorizontalScroll: Boolean,
    prayerColumnWidth: Dp,
    horizontalScrollState: ScrollState,
    columnDividerColor: Color,
) {
    val headerBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val headerTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .background(headerBg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(DateColumnWidth)
                .endColumnDivider(columnDividerColor)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = dateHeaderLabel,
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = headerTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = if (useHorizontalScroll) {
                Modifier
                    .weight(1f)
                    .horizontalScrollEdgeFades(
                        scrollState = horizontalScrollState,
                        fadeColor = headerBg,
                    )
            } else {
                Modifier.weight(1f)
            },
        ) {
            Row(
                modifier = if (useHorizontalScroll) {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScrollState)
                } else {
                    Modifier.fillMaxWidth()
                },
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
                            text = prayerNames[prayerType].orEmpty(),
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
    prayerNames: Map<PrayerType, String>,
    jumuahName: String,
    todayBadgeText: String,
    rowA11yTemplate: String,
    rowA11yTodayTemplate: String,
    columnDividerColor: Color,
    tableSurfaceColor: Color,
) {
    val containerColor = when {
        row.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        row.isFriday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        (index % 2 == 1) -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
        else -> tableSurfaceColor
    }
    val fadeColor = containerColor.compositeOver(tableSurfaceColor)
    val primaryTextColor = if (row.isToday) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = when {
        row.isToday -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        row.isFriday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val weekdayLabel = remember(row.gregorianDate, formatters) {
        formatters.shortWeekday.format(row.gregorianDate)
    }
    val primaryDayLabel = remember(row.gregorianDate, row.hijrahDate, calendarMode, locale) {
        val dayNumber = when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> row.gregorianDate.dayOfMonth
            MonthlyCalendarMode.HIJRI -> row.hijrahDate[ChronoField.DAY_OF_MONTH]
        }
        formatLocalizedNumber(dayNumber, locale = locale)
    }
    val secondaryDateLabel = remember(row.gregorianDate, row.hijrahDate, calendarMode, formatters) {
        when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> formatters.shortHijriDayMonth.format(row.hijrahDate)
            MonthlyCalendarMode.HIJRI -> formatters.shortGregorianDayMonth.format(row.gregorianDate)
        }
    }

    val rowA11y = remember(
        row,
        use24HourFormat,
        locale,
        formatters,
        prayerNames,
        jumuahName,
        rowA11yTemplate,
        rowA11yTodayTemplate,
    ) {
        val fullDateDesc = formatters.fullGregorianDate.format(row.gregorianDate)
        val summaryText = OrderedPrayerColumns.joinToString(separator = ", ") { type ->
            val name = if (type == PrayerType.DHUHR && row.isFriday) {
                jumuahName
            } else {
                prayerNames[type].orEmpty()
            }
            val formattedTime = row.timeFor(type)?.let {
                "$LTR_ISOLATE_START${formatLocalTime(it, use24HourFormat, locale)}$LTR_ISOLATE_END"
            }.orEmpty()
            if (formattedTime.isNotEmpty()) "$name $formattedTime" else name
        }
        String.format(
            locale,
            if (row.isToday) rowA11yTodayTemplate else rowA11yTemplate,
            fullDateDesc,
            summaryText,
        )
    }

    val rowModifier = if (row.isToday) {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .clip(TodayHighlightShape)
            .background(containerColor)
    } else {
        Modifier
            .fillMaxWidth()
            .background(containerColor)
    }

    Row(
        modifier = rowModifier
            .heightIn(min = if (row.isToday) 68.dp else 54.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = rowA11y
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sticky Date Column
        Column(
            modifier = Modifier
                .width(if (row.isToday) DateColumnWidth - 4.dp else DateColumnWidth)
                .endColumnDivider(columnDividerColor)
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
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
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.isToday) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        text = todayBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
        }

        Box(
            modifier = if (useHorizontalScroll) {
                Modifier
                    .weight(1f)
                    .horizontalScrollEdgeFades(
                        scrollState = horizontalScrollState,
                        fadeColor = fadeColor,
                    )
            } else {
                Modifier.weight(1f)
            },
        ) {
            Row(
                modifier = if (useHorizontalScroll) {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizontalScrollState)
                } else {
                    Modifier.fillMaxWidth()
                },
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
                        Text(
                            text = formattedCell,
                            style = if (row.isToday && !isSunrise) {
                                MaterialTheme.typography.bodySmallEmphasized.withTabularFigures()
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
    periodColor: Color,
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
