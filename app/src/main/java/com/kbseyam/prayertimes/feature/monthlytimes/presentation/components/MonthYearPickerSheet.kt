package com.kbseyam.prayertimes.feature.monthlytimes.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveScrollField
import com.kbseyam.prayertimes.core.ui.components.expressiveScrollFieldColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveScrollFieldState
import com.kbseyam.prayertimes.core.ui.prayer.formatLocalizedNumber
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.HijriYearMonth
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarBounds
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.ChronoField
import java.util.Locale

private const val MONTHS_IN_YEAR = 12

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthYearPickerSheet(
    calendarMode: MonthlyCalendarMode,
    currentGregorianMonth: YearMonth,
    currentHijriMonth: HijriYearMonth,
    locale: Locale,
    onDismiss: () -> Unit,
    onGregorianSelected: (YearMonth) -> Unit,
    onHijriSelected: (HijriYearMonth) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val decimalStyle = remember(locale) { DecimalStyle.of(locale) }
    val monthFormatter = remember(locale, decimalStyle) {
        DateTimeFormatter.ofPattern("MMMM", locale).withDecimalStyle(decimalStyle)
    }

    val yearRange = remember(calendarMode) {
        when (calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> {
                MonthlyCalendarBounds.MIN_GREGORIAN_YEAR..MonthlyCalendarBounds.MAX_GREGORIAN_YEAR
            }
            MonthlyCalendarMode.HIJRI -> MonthlyCalendarBounds.hijriYearRange()
        }
    }
    val years = remember(yearRange) { yearRange.toList() }

    val monthLabels = remember(calendarMode, currentHijriMonth.year, monthFormatter) {
        (1..MONTHS_IN_YEAR).map { month ->
            when (calendarMode) {
                MonthlyCalendarMode.GREGORIAN -> monthFormatter.format(LocalDate.of(2026, month, 1))
                MonthlyCalendarMode.HIJRI -> {
                    val safeYear = currentHijriMonth.year.coerceIn(
                        HijrahChronology.INSTANCE.range(ChronoField.YEAR).minimum.toInt(),
                        HijrahChronology.INSTANCE.range(ChronoField.YEAR).maximum.toInt(),
                    )
                    monthFormatter.format(HijrahChronology.INSTANCE.date(safeYear, month, 1))
                }
            }
        }
    }

    val initialMonthIndex = when (calendarMode) {
        MonthlyCalendarMode.GREGORIAN -> (currentGregorianMonth.monthValue - 1).coerceIn(0, 11)
        MonthlyCalendarMode.HIJRI -> (currentHijriMonth.month - 1).coerceIn(0, 11)
    }
    val initialYearValue = when (calendarMode) {
        MonthlyCalendarMode.GREGORIAN -> currentGregorianMonth.year
        MonthlyCalendarMode.HIJRI -> currentHijriMonth.year
    }
    val initialYearIndex = (initialYearValue - yearRange.first).coerceIn(0, years.lastIndex)

    val monthState = rememberExpressiveScrollFieldState(
        itemCount = monthLabels.size,
        initialIndex = initialMonthIndex,
    )
    val yearState = rememberExpressiveScrollFieldState(
        itemCount = years.size,
        initialIndex = initialYearIndex,
    )

    val minYearText = remember(yearRange.first, locale) {
        formatLocalizedNumber(yearRange.first, locale)
    }
    val maxYearText = remember(yearRange.last, locale) {
        formatLocalizedNumber(yearRange.last, locale)
    }
    val selectedMonthLabel = monthLabels[monthState.selectedOption.coerceIn(0, monthLabels.lastIndex)]
    val monthA11y = stringResource(R.string.monthly_times_picker_month_a11y, selectedMonthLabel)
    val yearA11y = stringResource(R.string.monthly_times_picker_year_a11y, minYearText, maxYearText)
    val fieldColors = expressiveScrollFieldColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        selectedContentColor = MaterialTheme.colorScheme.primary,
    )
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<androidx.compose.ui.graphics.Color>()
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(
                modifier = Modifier.pointerHoverIcon(
                    PointerIcon(android.view.PointerIcon.TYPE_GRAB),
                ),
            ) {
                BottomSheetDefaults.DragHandle()
            }
        },
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.monthly_times_picker_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1.35f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.monthly_times_picker_month_label),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ExpressiveScrollField(
                            state = monthState,
                            contentDescription = monthA11y,
                            colors = fieldColors,
                            fieldAccessibilityDescription = { index ->
                                monthLabels[index.coerceIn(0, monthLabels.lastIndex)]
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        ) { index, selected, _ ->
                            val textColor by animateColorAsState(
                                targetValue = if (selected) fieldColors.selectedContentColor else fieldColors.contentColor,
                                animationSpec = effectsSpec,
                                label = "picker_month_color",
                            )
                            Text(
                                text = monthLabels[index.coerceIn(0, monthLabels.lastIndex)],
                                style = if (selected) {
                                    MaterialTheme.typography.titleMediumEmphasized
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.monthly_times_picker_year_label),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ExpressiveScrollField(
                            state = yearState,
                            contentDescription = yearA11y,
                            colors = fieldColors,
                            fieldAccessibilityDescription = { index ->
                                formatLocalizedNumber(years[index.coerceIn(0, years.lastIndex)], locale)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        ) { index, selected, _ ->
                            val textColor by animateColorAsState(
                                targetValue = if (selected) fieldColors.selectedContentColor else fieldColors.contentColor,
                                animationSpec = effectsSpec,
                                label = "picker_year_color",
                            )
                            val yearText = remember(index, years, locale) {
                                formatLocalizedNumber(years[index.coerceIn(0, years.lastIndex)], locale)
                            }
                            Text(
                                text = yearText,
                                style = if (selected) {
                                    MaterialTheme.typography.titleLargeEmphasized.withTabularFigures()
                                } else {
                                    MaterialTheme.typography.bodyLarge.withTabularFigures()
                                },
                                color = textColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Text(text = stringResource(R.string.monthly_times_picker_cancel))
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            val chosenMonth = monthState.targetOption.coerceIn(0, 11) + 1
                            val chosenYear = years[yearState.targetOption.coerceIn(0, years.lastIndex)]
                            when (calendarMode) {
                                MonthlyCalendarMode.GREGORIAN -> {
                                    onGregorianSelected(YearMonth.of(chosenYear, chosenMonth))
                                }
                                MonthlyCalendarMode.HIJRI -> {
                                    onHijriSelected(HijriYearMonth(year = chosenYear, month = chosenMonth))
                                }
                            }
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Text(text = stringResource(R.string.monthly_times_picker_apply))
                    }
                }
            }
        }
    }
}
