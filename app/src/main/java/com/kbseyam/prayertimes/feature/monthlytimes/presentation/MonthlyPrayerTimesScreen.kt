package com.kbseyam.prayertimes.feature.monthlytimes.presentation

import android.content.res.Configuration
import android.text.BidiFormatter
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.ExpressiveConnectedButtonGroup
import com.kbseyam.prayertimes.core.ui.components.ExpressiveContainedLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressiveToggleButtonGroup
import com.kbseyam.prayertimes.core.ui.components.ExpressiveTopAppBar
import com.kbseyam.prayertimes.core.ui.components.FormFactorPreviews
import com.kbseyam.prayertimes.core.ui.components.defaultConnectedToggleButtonShapes
import com.kbseyam.prayertimes.core.ui.components.rememberCookie9SidedBadgeShape
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.HijriYearMonth
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyCalendarMode
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerDayRow
import com.kbseyam.prayertimes.feature.monthlytimes.domain.model.MonthlyPrayerTable
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.components.MonthYearPickerSheet
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.components.MonthlyPrayerTimesTable
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.components.MonthlyTableFormatters
import com.kbseyam.prayertimes.feature.monthlytimes.presentation.components.rememberMonthlyTableFormatters
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.util.Locale

private const val BIDI_ISOLATE_START = '\u2068'
private const val BIDI_ISOLATE_END = '\u2069'

@Composable
fun MonthlyPrayerTimesRoute(
    viewModel: MonthlyPrayerTimesViewModel,
    onNavigateBack: () -> Unit,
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
        onGregorianMonthSelected = viewModel::onGregorianMonthSelected,
        onHijriMonthSelected = viewModel::onHijriMonthSelected,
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
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onGregorianMonthSelected: (YearMonth) -> Unit = {},
    onHijriMonthSelected: (HijriYearMonth) -> Unit = {},
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val use24HourFormat = remember(context, configuration) { DateFormat.is24HourFormat(context) }
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isMediumOrLarger = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isCompactHeight = !windowAdaptiveInfo.windowSizeClass.isHeightAtLeastBreakpoint(
        WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND,
    )
    val horizontalPadding = if (isMediumOrLarger) 24.dp else 16.dp
    val layoutDirection = LocalLayoutDirection.current

    val compactSubtitle = if (isCompactHeight && uiState is MonthlyPrayerTimesUiState.Content) {
        val location = uiState.table.locationData
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val cityName = remember(location, activeLocale, context, isRtl) {
            BidiFormatter.getInstance(isRtl).unicodeWrap(location.getLocalizedCityName(context))
        }
        val countryName = remember(location, activeLocale, context, isRtl) {
            BidiFormatter.getInstance(isRtl).unicodeWrap(location.getLocalizedCountryName(context))
        }
        stringResource(R.string.location_city_country_format, cityName, countryName)
    } else {
        null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            ExpressiveTopAppBar(
                title = stringResource(R.string.monthly_times_title),
                subtitle = compactSubtitle,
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
                    val badgeShape = rememberCookie9SidedBadgeShape()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = badgeShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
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
                    val formatters = rememberMonthlyTableFormatters(activeLocale)
                    val listState = rememberLazyListState()
                    val horizontalScrollState = rememberScrollState()
                    var showMonthPicker by rememberSaveable { mutableStateOf(false) }

                    val todayIndex = remember(table.days) {
                        table.days.indexOfFirst { it.isToday }
                    }
                    val isTodayVisible by remember(listState, todayIndex) {
                        derivedStateOf {
                            if (todayIndex < 0) return@derivedStateOf false
                            val visibleItems = listState.layoutInfo.visibleItemsInfo
                            if (visibleItems.isEmpty()) return@derivedStateOf true
                            visibleItems.any { it.index == todayIndex }
                        }
                    }
                    val showJumpToToday = !table.containsToday || !isTodayVisible

                    val currentMonthKey = remember(
                        table.calendarMode,
                        table.gregorianMonth,
                        table.hijriMonth,
                    ) {
                        "${table.calendarMode.name}|${table.gregorianMonth}|${table.hijriMonth.year}-${table.hijriMonth.month}"
                    }
                    val currentScrollKey = remember(currentMonthKey, uiState.scrollToTodayRequestId) {
                        "$currentMonthKey|${uiState.scrollToTodayRequestId}"
                    }
                    var lastScrolledKey by rememberSaveable { mutableStateOf<String?>(null) }
                    var lastScrolledMonthKey by rememberSaveable { mutableStateOf<String?>(null) }

                    LaunchedEffect(currentScrollKey, todayIndex) {
                        if (lastScrolledKey != currentScrollKey) {
                            val isSameMonthJump = lastScrolledMonthKey == currentMonthKey
                            lastScrolledKey = currentScrollKey
                            lastScrolledMonthKey = currentMonthKey
                            val targetIndex = (todayIndex - 2).coerceAtLeast(0)
                            if (todayIndex >= 0) {
                                if (isSameMonthJump) {
                                    listState.animateScrollToItem(targetIndex)
                                } else {
                                    listState.scrollToItem(targetIndex)
                                }
                            } else {
                                listState.scrollToItem(0)
                            }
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
                                top = topInset + if (isCompactHeight) 4.dp else 8.dp,
                            ),
                    ) {
                        MonthlyHeaderCard(
                            table = table,
                            locale = activeLocale,
                            formatters = formatters,
                            isCompactHeight = isCompactHeight,
                            showJumpToToday = showJumpToToday,
                            onCalendarModeSelected = onCalendarModeSelected,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            onCurrentMonth = onCurrentMonth,
                            onOpenMonthPicker = { showMonthPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

                        MonthlyPrayerTimesTable(
                            table = table,
                            use24HourFormat = use24HourFormat,
                            locale = activeLocale,
                            formatters = formatters,
                            listState = listState,
                            horizontalScrollState = horizontalScrollState,
                            bottomContentPadding = bottomInset + if (isCompactHeight) 8.dp else 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    if (showMonthPicker) {
                        MonthYearPickerSheet(
                            calendarMode = table.calendarMode,
                            currentGregorianMonth = table.gregorianMonth,
                            currentHijriMonth = table.hijriMonth,
                            locale = activeLocale,
                            onDismiss = { showMonthPicker = false },
                            onGregorianSelected = onGregorianMonthSelected,
                            onHijriSelected = onHijriMonthSelected,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyHeaderCard(
    table: MonthlyPrayerTable,
    locale: Locale,
    formatters: MonthlyTableFormatters,
    isCompactHeight: Boolean,
    showJumpToToday: Boolean,
    onCalendarModeSelected: (MonthlyCalendarMode) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCurrentMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val cityName = remember(table.locationData, locale, context, isRtl) {
        BidiFormatter.getInstance(isRtl).unicodeWrap(table.locationData.getLocalizedCityName(context))
    }
    val countryName = remember(table.locationData, locale, context, isRtl) {
        BidiFormatter.getInstance(isRtl).unicodeWrap(table.locationData.getLocalizedCountryName(context))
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
                        isolateRange(
                            formatters.hijriMonthOnly.format(table.firstDayHijrah),
                            formatters.hijriMonthYear.format(table.lastDayHijrah),
                        )
                    else ->
                        isolateRange(
                            formatters.hijriMonthYear.format(table.firstDayHijrah),
                            formatters.hijriMonthYear.format(table.lastDayHijrah),
                        )
                }
            }
            MonthlyCalendarMode.HIJRI -> {
                val firstGreg = table.days.first().gregorianDate
                val lastGreg = table.days.last().gregorianDate
                when {
                    firstGreg.month == lastGreg.month && firstGreg.year == lastGreg.year ->
                        formatters.monthYearGregorian.format(firstGreg)
                    firstGreg.year == lastGreg.year ->
                        isolateRange(
                            formatters.monthNameOnly.format(firstGreg),
                            formatters.monthYearGregorian.format(lastGreg),
                        )
                    else ->
                        isolateRange(
                            formatters.monthYearGregorian.format(firstGreg),
                            formatters.monthYearGregorian.format(lastGreg),
                        )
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
        if (isCompactHeight) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                    modifier = Modifier
                        .weight(0.9f)
                        .selectableGroup(),
                ) { _, label, isSelected, shapes, interactionSource, onSelect, itemModifier ->
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelect() },
                        shapes = shapes,
                        interactionSource = interactionSource,
                        modifier = itemModifier.semantics {
                            role = Role.RadioButton
                        },
                    ) {
                        Text(
                            text = label,
                            style = if (isSelected) {
                                MaterialTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                MonthNavigationRow(
                    primaryMonthTitle = primaryMonthTitle,
                    secondaryMonthRange = secondaryMonthRange,
                    canGoPrevious = table.canGoPreviousMonth,
                    canGoNext = table.canGoNextMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onOpenMonthPicker = onOpenMonthPicker,
                    modifier = Modifier.weight(1.3f),
                )

                AnimatedVisibility(
                    visible = showJumpToToday,
                    enter = fadeIn(effectsFloatSpec),
                    exit = fadeOut(effectsFloatSpec),
                ) {
                    val todayActionLabel = stringResource(R.string.monthly_times_go_to_today)
                    AdaptivePlainTooltip(tooltipText = todayActionLabel) {
                        FilledTonalIconButton(
                            onClick = onCurrentMonth,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = todayActionLabel,
                            )
                        }
                    }
                }
            }
        } else {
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
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = locationLine,
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = stringResource(table.calculationConfig.method.displayNameResId),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(table.calculationConfig.asrJuristic.displayNameResId),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AnimatedVisibility(
                        visible = showJumpToToday,
                        enter = fadeIn(effectsFloatSpec),
                        exit = fadeOut(effectsFloatSpec),
                    ) {
                        val todayActionLabel = stringResource(R.string.monthly_times_go_to_today)
                        FilledTonalButton(
                            onClick = onCurrentMonth,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .semantics {
                                    onClick(label = todayActionLabel, action = null)
                                },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.monthly_times_current_month),
                                style = MaterialTheme.typography.labelMediumEmphasized,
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                ) { _, label, isSelected, shapes, interactionSource, onSelect, itemModifier ->
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelect() },
                        shapes = shapes,
                        interactionSource = interactionSource,
                        modifier = itemModifier.semantics {
                            role = Role.RadioButton
                        },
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

                MonthNavigationRow(
                    primaryMonthTitle = primaryMonthTitle,
                    secondaryMonthRange = secondaryMonthRange,
                    canGoPrevious = table.canGoPreviousMonth,
                    canGoNext = table.canGoNextMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onOpenMonthPicker = onOpenMonthPicker,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MonthNavigationRow(
    primaryMonthTitle: String,
    secondaryMonthRange: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prevLabel = stringResource(R.string.monthly_times_previous_month)
    val nextLabel = stringResource(R.string.monthly_times_next_month)
    val pickMonthHint = stringResource(R.string.monthly_times_pick_month_hint)
    val disabledIconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val leadingShapes = defaultConnectedToggleButtonShapes(index = 0, count = 3)
    val middleShapes = defaultConnectedToggleButtonShapes(index = 1, count = 3)
    val trailingShapes = defaultConnectedToggleButtonShapes(index = 2, count = 3)
    val prevInteractionSource = remember { MutableInteractionSource() }
    val pickerInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }

    ExpressiveConnectedButtonGroup(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        customItem(
            buttonGroupContent = {
                AdaptivePlainTooltip(
                    tooltipText = prevLabel,
                    modifier = Modifier.animateWidth(
                        interactionSource = prevInteractionSource,
                        compressionLimit = 8.dp,
                    ),
                ) {
                    FilledTonalIconButton(
                        onClick = onPreviousMonth,
                        enabled = canGoPrevious,
                        shapes = IconButtonDefaults.shapes(
                            shape = leadingShapes.shape,
                            pressedShape = leadingShapes.pressedShape,
                        ),
                        interactionSource = prevInteractionSource,
                        modifier = if (canGoPrevious) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = prevLabel,
                            tint = if (canGoPrevious) MaterialTheme.colorScheme.primary else disabledIconTint,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(prevLabel) },
                    enabled = canGoPrevious,
                    onClick = {
                        menuState.dismiss()
                        onPreviousMonth()
                    },
                )
            },
        )

        customItem(
            buttonGroupContent = {
                Button(
                    onClick = onOpenMonthPicker,
                    shapes = ButtonDefaults.shapes(
                        shape = middleShapes.shape,
                        pressedShape = middleShapes.pressedShape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    interactionSource = pickerInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .animateWidth(
                            interactionSource = pickerInteractionSource,
                            compressionLimit = 12.dp,
                        )
                        .semantics {
                            onClick(label = pickMonthHint, action = null)
                        }
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            AnimatedRollingText(
                                text = primaryMonthTitle,
                                style = MaterialTheme.typography.titleMediumEmphasized.withTabularFigures(),
                                color = MaterialTheme.colorScheme.onSurface,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                label = "MonthlyPrimaryTitleAnimation",
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        AnimatedRollingText(
                            text = secondaryMonthRange,
                            style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            label = "MonthlySecondaryRangeAnimation",
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(pickMonthHint) },
                    onClick = {
                        menuState.dismiss()
                        onOpenMonthPicker()
                    },
                )
            },
        )

        customItem(
            buttonGroupContent = {
                AdaptivePlainTooltip(
                    tooltipText = nextLabel,
                    modifier = Modifier.animateWidth(
                        interactionSource = nextInteractionSource,
                        compressionLimit = 8.dp,
                    ),
                ) {
                    FilledTonalIconButton(
                        onClick = onNextMonth,
                        enabled = canGoNext,
                        shapes = IconButtonDefaults.shapes(
                            shape = trailingShapes.shape,
                            pressedShape = trailingShapes.pressedShape,
                        ),
                        interactionSource = nextInteractionSource,
                        modifier = if (canGoNext) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = nextLabel,
                            tint = if (canGoNext) MaterialTheme.colorScheme.primary else disabledIconTint,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(nextLabel) },
                    enabled = canGoNext,
                    onClick = {
                        menuState.dismiss()
                        onNextMonth()
                    },
                )
            },
        )
    }
}

private fun isolateRange(start: String, end: String): String =
    "$BIDI_ISOLATE_START$start$BIDI_ISOLATE_END – $BIDI_ISOLATE_START$end$BIDI_ISOLATE_END"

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
            onRetry = {},
        )
    }
}

@Preview(name = "Error State", showBackground = true)
@Composable
private fun MonthlyPrayerTimesScreenErrorPreview() {
    PrayerTimesTheme {
        MonthlyPrayerTimesScreen(
            uiState = MonthlyPrayerTimesUiState.Error(
                messageResId = R.string.monthly_times_error_load,
                canRetry = true,
            ),
            onNavigateBack = {},
            onCalendarModeSelected = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onCurrentMonth = {},
            onRetry = {},
        )
    }
}
