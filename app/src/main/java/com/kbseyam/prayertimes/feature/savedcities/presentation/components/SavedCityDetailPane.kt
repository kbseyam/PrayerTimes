package com.kbseyam.prayertimes.feature.savedcities.presentation.components

import android.content.res.Configuration
import android.text.BidiFormatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AdaptiveGrid
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.calculateAdaptiveColumnCount
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberCookie9SidedBadgeShape
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.prayer.CityLocalTimeRow
import com.kbseyam.prayertimes.core.ui.prayer.DateNavigationButtonGroup
import com.kbseyam.prayertimes.core.ui.prayer.ExpandablePrayerTimeRow
import com.kbseyam.prayertimes.core.ui.prayer.GregorianDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.HijriDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.PrayerCountdownHeroCard
import com.kbseyam.prayertimes.core.ui.prayer.resolvePrayerWindowStart
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.Instant

@Composable
fun SavedCityDetailPlaceholder(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues? = null,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
) {
    val insetModifier = if (contentPadding != null) {
        Modifier
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
    } else {
        Modifier.windowInsetsPadding(windowInsets)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(insetModifier)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val badgeShape = rememberCookie9SidedBadgeShape()
            Surface(
                shape = badgeShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(80.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.saved_cities_select_detail_prompt),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SavedCityDetailPane(
    citySchedule: SavedCitySchedule?,
    use24HourFormat: Boolean,
    currentInstant: StateFlow<Instant>,
    onSetAsPrimary: (SavedCitySchedule) -> Unit,
    onRemove: (SavedCitySchedule) -> Unit,
    modifier: Modifier = Modifier,
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onToday: () -> Unit = {},
    onOpenMonthlyTimes: (SavedCitySchedule) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    itemScaleProvider: () -> Float = { 1f },
    maxContentWidth: Dp = Dp.Unspecified,
) {
    if (citySchedule == null) {
        SavedCityDetailPlaceholder(
            modifier = modifier,
            contentPadding = contentPadding,
        )
        return
    }

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    val isMediumOrExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isMultiPane = directive.maxHorizontalPartitions > 1
    val horizontalPadding = if (isMediumOrExpanded) 24.dp else 16.dp

    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val haptic = LocalHapticFeedback.current
    val nowState = currentInstant.collectAsStateWithLifecycle()
    val nowProvider = remember(nowState) { { nowState.value } }
    val schedule = citySchedule.schedule
    val city = citySchedule.city
    val isToday = schedule.date == citySchedule.cityLocalDate
    var expandedPrayerType by rememberSaveable(city.id) { mutableStateOf<PrayerType?>(null) }
    LaunchedEffect(isToday) {
        if (!isToday) {
            expandedPrayerType = null
        }
    }
    val offsetLabel = rememberFormattedOffsetDelta(citySchedule.timezoneOffsetDeltaSeconds)
    val scrollState = rememberScrollState()
    val cityDisplayName = remember(city, activeLocale) { city.getLocalizedName(activeLocale) }
    val countryDisplayName = remember(city, activeLocale) { city.getLocalizedCountryName(activeLocale) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val bidiFormatter = remember(isRtl) { BidiFormatter.getInstance(isRtl) }
    val wrappedCityDisplayName = remember(bidiFormatter, cityDisplayName) {
        bidiFormatter.unicodeWrap(cityDisplayName)
    }
    val wrappedCountryDisplayName = remember(bidiFormatter, countryDisplayName) {
        bidiFormatter.unicodeWrap(countryDisplayName)
    }

    val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    Box(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(contentPadding)
            .verticalScroll(scrollState),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (maxContentWidth != Dp.Unspecified) {
                        Modifier.widthIn(max = maxContentWidth)
                    } else {
                        Modifier
                    },
                )
                .padding(
                    contentPadding + PaddingValues(
                        start = if (isMultiPane) 0.dp else horizontalPadding,
                        end = horizontalPadding,
                        top = 16.dp,
                        bottom = 16.dp,
                    ),
                ),
        ) {
        ElevatedCard(
            modifier = Modifier.graphicsLayer {
                val scale = itemScaleProvider()
                scaleX = scale
                scaleY = scale
            },
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            R.string.location_city_country_format,
                            wrappedCityDisplayName,
                            wrappedCountryDisplayName,
                        ),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.full,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = offsetLabel,
                            style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                CityLocalTimeRow(
                    timeZoneId = city.timezone,
                    use24HourFormat = use24HourFormat,
                    nowProvider = nowProvider,
                    locale = activeLocale,
                )

                Spacer(modifier = Modifier.height(4.dp))
                GregorianDatePartsRow(
                    date = schedule.date,
                    locale = activeLocale,
                )
                Spacer(modifier = Modifier.height(2.dp))
                HijriDatePartsRow(
                    schedule = schedule,
                    locale = activeLocale,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(
                        R.string.saved_cities_method_format,
                        stringResource(citySchedule.preset.method.displayNameResId),
                        stringResource(citySchedule.preset.madhab.displayNameResId),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = !citySchedule.isPrimaryCity,
                        enter = fadeIn(animationSpec = effectsFloatSpec) +
                            expandHorizontally(
                                animationSpec = spatialSizeSpec,
                                expandFrom = Alignment.Start,
                            ),
                        exit = fadeOut(animationSpec = effectsFloatSpec) +
                            shrinkHorizontally(
                                animationSpec = spatialSizeSpec,
                                shrinkTowards = Alignment.Start,
                            ),
                    ) {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetAsPrimary(citySchedule)
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.saved_cities_set_primary),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenMonthlyTimes(citySchedule)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.monthly_times_open_short),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRemove(citySchedule)
                        },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.saved_cities_remove),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        DateNavigationButtonGroup(
            isToday = isToday,
            centerLabel = if (isToday) {
                stringResource(R.string.today)
            } else {
                stringResource(R.string.nav_today)
            },
            onPreviousDay = onPreviousDay,
            onToday = onToday,
            onNextDay = onNextDay,
            modifier = Modifier.graphicsLayer {
                val scale = itemScaleProvider()
                scaleX = scale
                scaleY = scale
            },
        )

        val nextPrayer = schedule.nextPrayer
        AnimatedVisibility(
            visible = nextPrayer != null,
            modifier = Modifier.graphicsLayer {
                val scale = itemScaleProvider()
                scaleX = scale
                scaleY = scale
            },
            enter = fadeIn(animationSpec = effectsFloatSpec) +
                expandVertically(animationSpec = spatialSizeSpec),
            exit = fadeOut(animationSpec = effectsFloatSpec) +
                shrinkVertically(animationSpec = spatialSizeSpec),
        ) {
            if (nextPrayer != null) {
                val windowStartInstant = remember(schedule, nextPrayer) {
                    resolvePrayerWindowStart(schedule = schedule, nextPrayer = nextPrayer)
                }
                val countdownRemainingProvider = remember(nextPrayer.instant, nowProvider) {
                    {
                        val raw = Duration.between(nowProvider(), nextPrayer.instant)
                        if (raw.isNegative) Duration.ZERO else raw
                    }
                }
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    PrayerCountdownHeroCard(
                        nextPrayer = nextPrayer,
                        scheduleDate = schedule.date,
                        use24HourFormat = use24HourFormat,
                        countdownRemainingProvider = countdownRemainingProvider,
                        windowStartInstant = windowStartInstant,
                        nowProvider = nowProvider,
                        locale = activeLocale,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val minCellWidth = 280.dp
        val columnGap = 12.dp
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columnCount = calculateAdaptiveColumnCount(
                availableWidth = maxWidth,
                minCellWidth = minCellWidth,
                columnGap = columnGap,
            )
            val isSingleColumn = columnCount == 1
            val prayerCount = schedule.prayers.size

            AdaptiveGrid(
                minCellWidth = minCellWidth,
                rowGap = ExpressiveSegmentedListGap,
                columnGap = columnGap,
                modifier = Modifier.fillMaxWidth(),
            ) {
                schedule.prayers.forEachIndexed { index, prayerItem ->
                    val itemColumn = index % columnCount
                    val segmentIndex = if (isSingleColumn) index else index / columnCount
                    val segmentCount = if (isSingleColumn) {
                        prayerCount
                    } else {
                        (prayerCount - itemColumn + columnCount - 1) / columnCount
                    }
                    key(prayerItem.type) {
                        ExpandablePrayerTimeRow(
                            prayerItem = prayerItem,
                            date = schedule.date,
                            use24HourFormat = use24HourFormat,
                            locale = activeLocale,
                            segmentIndex = segmentIndex,
                            segmentCount = segmentCount,
                            isExpanded = isToday && (expandedPrayerType == prayerItem.type),
                            isExpandable = isToday,
                            onToggleExpand = {
                                expandedPrayerType = if (expandedPrayerType == prayerItem.type) {
                                    null
                                } else {
                                    prayerItem.type
                                }
                            },
                            nowProvider = nowProvider,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val scale = itemScaleProvider()
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                    }
                }
            }
        }
        }
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun SavedCityDetailPaneLightPreview() {
    PrayerTimesTheme(darkTheme = false) {
        Surface {
            SavedCityDetailPane(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = false,
                currentInstant = MutableStateFlow(Instant.now()),
                onSetAsPrimary = {},
                onRemove = {},
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedCityDetailPaneDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        Surface {
            SavedCityDetailPane(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = true,
                currentInstant = MutableStateFlow(Instant.now()),
                onSetAsPrimary = {},
                onRemove = {},
            )
        }
    }
}

@Preview(name = "Arabic RTL", showBackground = true, locale = "ar")
@Composable
private fun SavedCityDetailPaneArabicRtlPreview() {
    PrayerTimesTheme(darkTheme = false) {
        Surface {
            SavedCityDetailPane(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = false,
                currentInstant = MutableStateFlow(Instant.now()),
                onSetAsPrimary = {},
                onRemove = {},
            )
        }
    }
}
