package com.kbseyam.prayertimes.feature.monthlytimes.presentation

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.ExpressiveContainedLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressiveTopAppBar
import com.kbseyam.prayertimes.core.ui.components.ExpressiveToggleButtonGroup
import com.kbseyam.prayertimes.core.ui.components.FormFactorPreviews
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.HijriYearMonth
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerDayRow
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerTable
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.components.MonthlyPrayerTimesTable
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.components.rememberMonthlyTableFormatters
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Locale

@Composable
fun MonthlyPrayerTimesRoute(
    viewModel: MonthlyPrayerTimesViewModel,
    onNavigateBack: () -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MonthlyPrayerTimesScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onCalendarModeSelected = viewModel::onCalendarModeSelected,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onCurrentMonth = viewModel::onCurrentMonth,
        onDaySelected = onDaySelected,
        onRetry = viewModel::onRetry,
        modifier = modifier,
    )
}

@Composable
fun MonthlyPrayerTimesScreen(
    uiState: MonthlyPrayerTimesUiState,
    onNavigateBack: () -> Unit,
    onCalendarModeSelected: (MonthlyCalendarMode) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCurrentMonth: () -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val use24HourFormat = remember(context) { DateFormat.is24HourFormat(context) }
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isMediumOrLarger = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val horizontalPadding = if (isMediumOrLarger) 24.dp else 16.dp
    val layoutDirection = LocalLayoutDirection.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            ExpressiveTopAppBar(
                title = stringResource(R.string.monthly_times_title),
                navigationIcon = {
                    val backLabel = stringResource(R.string.monthly_times_back)
                    AdaptivePlainTooltip(tooltipText = backLabel) {
                        FilledTonalIconButton(
                            onClick = onNavigateBack,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (uiState) {
                is MonthlyPrayerTimesUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveContainedLoadingIndicator()
                    }
                }

                is MonthlyPrayerTimesUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(uiState.messageResId),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (uiState.canRetry) {
                            Spacer(modifier = Modifier.height(16.dp))
                            FilledTonalButton(
                                onClick = onRetry,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Text(text = stringResource(R.string.monthly_times_retry))
                            }
                        }
                    }
                }

                is MonthlyPrayerTimesUiState.Content -> {
                    val table = uiState.table
                    val listState = rememberLazyListState()
                    val horizontalScrollState = rememberScrollState()
                    val todayIndex = remember(table.days) {
                        table.days.indexOfFirst { it.isToday }
                    }

                    LaunchedEffect(
                        table.calendarMode,
                        table.gregorianMonth,
                        table.hijriMonth,
                        uiState.scrollToTodayRequestId,
                        todayIndex,
                    ) {
                        if (todayIndex >= 0) {
                            listState.scrollToItem((todayIndex - 2).coerceAtLeast(0))
                        } else {
                            listState.scrollToItem(0)
                        }
                    }

                    val startInset = innerPadding.calculateStartPadding(layoutDirection)
                    val endInset = innerPadding.calculateEndPadding(layoutDirection)
                    val topInset = innerPadding.calculateTopPadding()
                    val bottomInset = innerPadding.calculateBottomPadding()

                    Column(
                        modifier = Modifier
                            .widthIn(max = 960.dp)
                            .fillMaxSize()
                            .consumeWindowInsets(innerPadding)
                            .padding(
                                start = startInset + horizontalPadding,
                                end = endInset + horizontalPadding,
                                top = topInset + 8.dp,
                                bottom = bottomInset + 16.dp,
                            ),
                    ) {
                        MonthlyHeaderCard(
                            table = table,
                            locale = activeLocale,
                            onCalendarModeSelected = onCalendarModeSelected,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            onCurrentMonth = onCurrentMonth,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        MonthlyPrayerTimesTable(
                            table = table,
                            use24HourFormat = use24HourFormat,
                            locale = activeLocale,
                            onDayClick = onDaySelected,
                            listState = listState,
                            horizontalScrollState = horizontalScrollState,
                            bottomContentPadding = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun MonthlyHeaderCard(
    table: MonthlyPrayerTable,
    locale: Locale,
    onCalendarModeSelected: (MonthlyCalendarMode) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCurrentMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val formatters = rememberMonthlyTableFormatters(locale)
    val cityName = remember(table.locationData, locale, context) {
        table.locationData.getLocalizedCityName(context)
    }
    val countryName = remember(table.locationData, locale, context) {
        table.locationData.getLocalizedCountryName(context)
    }
    val locationLine = stringResource(
        R.string.location_city_country_format,
        cityName,
        countryName,
    )
    val primaryMonthTitleRaw = remember(table, formatters) {
        when (table.calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> {
                formatters.monthYearGregorian.format(table.gregorianMonth.atDay(1))
            }
            MonthlyCalendarMode.HIJRI -> {
                formatters.hijriMonthYear.format(table.firstDayHijrah)
            }
        }
    }
    val primaryMonthTitle = if (table.calendarMode == MonthlyCalendarMode.HIJRI) {
        stringResource(R.string.hijri_date_suffix, primaryMonthTitleRaw)
    } else {
        primaryMonthTitleRaw
    }
    val secondaryMonthRangeRaw = remember(table, formatters) {
        when (table.calendarMode) {
            MonthlyCalendarMode.GREGORIAN -> {
                val startMonth = table.firstDayHijrah[ChronoField.MONTH_OF_YEAR]
                val endMonth = table.lastDayHijrah[ChronoField.MONTH_OF_YEAR]
                val startYear = table.firstDayHijrah[ChronoField.YEAR]
                val endYear = table.lastDayHijrah[ChronoField.YEAR]
                when {
                    startMonth == endMonth && startYear == endYear ->
                        formatters.hijriMonthYear.format(table.firstDayHijrah)
                    startYear == endYear ->
                        "${formatters.hijriMonthOnly.format(table.firstDayHijrah)} – ${formatters.hijriMonthYear.format(table.lastDayHijrah)}"
                    else ->
                        "${formatters.hijriMonthYear.format(table.firstDayHijrah)} – ${formatters.hijriMonthYear.format(table.lastDayHijrah)}"
                }
            }
            MonthlyCalendarMode.HIJRI -> {
                val firstGreg = table.days.first().gregorianDate
                val lastGreg = table.days.last().gregorianDate
                when {
                    firstGreg.month == lastGreg.month && firstGreg.year == lastGreg.year ->
                        formatters.monthYearGregorian.format(firstGreg)
                    firstGreg.year == lastGreg.year ->
                        "${formatters.monthNameOnly.format(firstGreg)} – ${formatters.monthYearGregorian.format(lastGreg)}"
                    else ->
                        "${formatters.monthYearGregorian.format(firstGreg)} – ${formatters.monthYearGregorian.format(lastGreg)}"
                }
            }
        }
    }
    val secondaryMonthRange = if (table.calendarMode == MonthlyCalendarMode.GREGORIAN) {
        stringResource(R.string.hijri_date_suffix, secondaryMonthRangeRaw)
    } else {
        secondaryMonthRangeRaw
    }
    val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = locationLine,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.saved_cities_method_format,
                            stringResource(table.calculationConfig.method.displayNameResId),
                            stringResource(table.calculationConfig.asrJuristic.displayNameResId),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedVisibility(
                    visible = !table.containsToday,
                    enter = fadeIn(effectsFloatSpec),
                    exit = fadeOut(effectsFloatSpec),
                ) {
                    TextButton(
                        onClick = onCurrentMonth,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.monthly_times_current_month),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }

            ExpressiveToggleButtonGroup(
                items = MonthlyCalendarMode.entries,
                selectedItem = table.calendarMode,
                onSelectItem = onCalendarModeSelected,
                itemLabel = { mode ->
                    stringResource(
                        when (mode) {
                            MonthlyCalendarMode.GREGORIAN -> R.string.monthly_times_calendar_gregorian
                            MonthlyCalendarMode.HIJRI -> R.string.monthly_times_calendar_hijri
                        },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) { _, label, isSelected, shapes, interactionSource, onSelect, itemModifier ->
                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { onSelect() },
                    shapes = shapes,
                    interactionSource = interactionSource,
                    modifier = itemModifier,
                ) {
                    Text(
                        text = label,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val prevLabel = stringResource(R.string.monthly_times_previous_month)
                val nextLabel = stringResource(R.string.monthly_times_next_month)
                AdaptivePlainTooltip(tooltipText = prevLabel) {
                    FilledTonalIconButton(
                        onClick = onPreviousMonth,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = prevLabel,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = primaryMonthTitle,
                        style = MaterialTheme.typography.titleMediumEmphasized.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = secondaryMonthRange,
                        style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                AdaptivePlainTooltip(tooltipText = nextLabel) {
                    FilledTonalIconButton(
                        onClick = onNextMonth,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = nextLabel,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

private fun sampleMonthlyTable(
    calendarMode: MonthlyCalendarMode = MonthlyCalendarMode.GREGORIAN,
): MonthlyPrayerTable {
    val yearMonth = YearMonth.of(2026, 12)
    val today = LocalDate.of(2026, 12, 25)
    val rows = (1..yearMonth.lengthOfMonth()).map { day ->
        val date = yearMonth.atDay(day)
        val hijrah = HijrahChronology.INSTANCE.date(date)
        MonthlyPrayerDayRow(
            gregorianDate = date,
            hijrahDate = hijrah,
            fajr = LocalTime.of(5, 22 + (day % 8)),
            sunrise = LocalTime.of(6, 48 + (day % 6)),
            dhuhr = LocalTime.of(12, 2 + (day % 5)),
            asr = LocalTime.of(15, 16 + (day % 6)),
            maghrib = LocalTime.of(17, 16 + (day % 7)),
            isha = LocalTime.of(18, 46 + (day % 7)),
            isToday = date == today,
            isFriday = date.dayOfWeek == DayOfWeek.FRIDAY,
        )
    }
    return MonthlyPrayerTable(
        calendarMode = calendarMode,
        gregorianMonth = yearMonth,
        hijriMonth = HijriYearMonth.from(rows.first().hijrahDate),
        firstDayHijrah = rows.first().hijrahDate,
        lastDayHijrah = rows.last().hijrahDate,
        locationData = LocationData(
            latitude = 21.4225,
            longitude = 39.8262,
            cityName = "Makkah",
            cityNameAr = "مكة المكرمة",
            countryName = "Saudi Arabia",
            countryCode = "SA",
            timeZoneId = "Asia/Riyadh",
        ),
        calculationConfig = CalculationConfig(),
        cityToday = today,
        days = rows,
    )
}

@FormFactorPreviews
@Composable
private fun MonthlyPrayerTimesScreenFormFactorsPreview() {
    PrayerTimesTheme {
        MonthlyPrayerTimesScreen(
            uiState = MonthlyPrayerTimesUiState.Content(table = sampleMonthlyTable()),
            onNavigateBack = {},
            onCalendarModeSelected = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onCurrentMonth = {},
            onDaySelected = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MonthlyPrayerTimesScreenDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        MonthlyPrayerTimesScreen(
            uiState = MonthlyPrayerTimesUiState.Content(
                table = sampleMonthlyTable(calendarMode = MonthlyCalendarMode.HIJRI),
            ),
            onNavigateBack = {},
            onCalendarModeSelected = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onCurrentMonth = {},
            onDaySelected = {},
            onRetry = {},
        )
    }
}

@Preview(name = "Arabic RTL", showBackground = true, locale = "ar")
@Composable
private fun MonthlyPrayerTimesScreenArabicRtlPreview() {
    PrayerTimesTheme(darkTheme = false) {
        MonthlyPrayerTimesScreen(
            uiState = MonthlyPrayerTimesUiState.Content(table = sampleMonthlyTable()),
            onNavigateBack = {},
            onCalendarModeSelected = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onCurrentMonth = {},
            onDaySelected = {},
            onRetry = {},
        )
    }
}
