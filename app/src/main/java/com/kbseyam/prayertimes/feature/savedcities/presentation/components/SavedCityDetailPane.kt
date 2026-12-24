package com.kbseyam.prayertimes.feature.savedcities.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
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
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AdaptiveGrid
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.calculateAdaptiveColumnCount
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.components.rememberSunnyBadgeShape
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.prayer.AnimatedPrayerRelativeTimeStrip
import com.kbseyam.prayertimes.core.ui.prayer.GregorianDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.HijriDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.formatTwoDigits
import com.kbseyam.prayertimes.core.ui.prayer.getCachedDecimalStyle
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerDisplayNameResId
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerIcon
import com.kbseyam.prayertimes.core.ui.prayer.resolveCityLocalTime
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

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
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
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
                            cityDisplayName,
                            countryDisplayName,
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

                DetailLiveClockRow(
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = !citySchedule.isPrimaryCity,
                        enter = fadeIn(animationSpec = effectsFloatSpec) +
                            expandHorizontally(animationSpec = spatialSizeSpec),
                        exit = fadeOut(animationSpec = effectsFloatSpec) +
                            shrinkHorizontally(animationSpec = spatialSizeSpec),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetAsPrimary(citySchedule)
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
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
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRemove(citySchedule)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.saved_cities_remove),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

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
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    DetailHeroCard(
                        nextPrayer = nextPrayer,
                        scheduleDate = schedule.date,
                        use24HourFormat = use24HourFormat,
                        nowProvider = nowProvider,
                        locale = activeLocale,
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
                rowGap = if (isSingleColumn) ExpressiveSegmentedListGap else 12.dp,
                columnGap = columnGap,
                modifier = Modifier.fillMaxWidth(),
            ) {
                schedule.prayers.forEachIndexed { index, prayerItem ->
                    key(prayerItem.type) {
                        DetailPrayerRow(
                            prayerItem = prayerItem,
                            date = schedule.date,
                            use24HourFormat = use24HourFormat,
                            locale = activeLocale,
                            segmentIndex = if (isSingleColumn) index else 0,
                            segmentCount = if (isSingleColumn) prayerCount else 1,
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

@Composable
private fun DetailLiveClockRow(
    timeZoneId: String,
    use24HourFormat: Boolean,
    nowProvider: () -> Instant,
    locale: Locale,
) {
    val localTime by remember(nowProvider, timeZoneId) {
        computedStateOf {
            resolveCityLocalTime(nowProvider(), timeZoneId).truncatedTo(ChronoUnit.MINUTES)
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = stringResource(R.string.city_local_time_icon_desc),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        AnimatedTimeRow(
            localTime = localTime,
            use24HourFormat = use24HourFormat,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            countDown = false,
            locale = locale,
        )
    }
}

@Composable
private fun DetailHeroCard(
    nextPrayer: PrayerItem,
    scheduleDate: LocalDate,
    use24HourFormat: Boolean,
    nowProvider: () -> Instant,
    locale: Locale,
) {
    val prayerName = stringResource(getPrayerDisplayNameResId(nextPrayer.type, scheduleDate))
    val nextLabelRes = if (nextPrayer.type.isActualPrayer) R.string.next_prayer else R.string.next_time

    ElevatedCard(
        shape = MaterialTheme.shapes.extraLargeIncreased,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(nextLabelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedRollingText(
                text = prayerName,
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedTimeRow(
                localTime = nextPrayer.localTime,
                use24HourFormat = use24HourFormat,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                locale = locale,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = MaterialTheme.shapes.full,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.time_icon_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DetailCountdownDigits(
                        targetInstant = nextPrayer.instant,
                        nowProvider = nowProvider,
                        locale = locale,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailCountdownDigits(
    targetInstant: Instant,
    nowProvider: () -> Instant,
    locale: Locale,
) {
    val now = nowProvider()
    val raw = Duration.between(now, targetInstant)
    val duration = if (raw.isNegative) Duration.ZERO else raw
    val totalSec = duration.seconds
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60

    val zeroDigit = getCachedDecimalStyle(locale).zeroDigit
    val digitStyle = MaterialTheme.typography.displaySmallEmphasized.withTabularFigures()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NumberDigitRow(
                numberString = formatTwoDigits(hours, zeroDigit),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
            Text(
                text = stringResource(R.string.time_separator),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            NumberDigitRow(
                numberString = formatTwoDigits(minutes, zeroDigit),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
            Text(
                text = stringResource(R.string.time_separator),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            NumberDigitRow(
                numberString = formatTwoDigits(seconds, zeroDigit),
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
        }
    }
}

@Composable
private fun DetailPrayerRow(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    locale: Locale,
    isExpanded: Boolean,
    isExpandable: Boolean,
    onToggleExpand: () -> Unit,
    nowProvider: () -> Instant,
    modifier: Modifier = Modifier,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
) {
    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val containerColorState = animateColorAsState(
        targetValue = when {
            prayerItem.isNext -> MaterialTheme.colorScheme.secondaryContainer
            prayerItem.isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = colorAnimationSpec,
        label = "DetailPrayerRowContainer",
    )
    val contentColor = if (prayerItem.isNext) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconContainerColorState = animateColorAsState(
        targetValue = when {
            prayerItem.isNext -> MaterialTheme.colorScheme.primary
            prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = colorAnimationSpec,
        label = "DetailPrayerIconContainer",
    )
    val iconTintColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onPrimary
        prayerItem.isCurrent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primary
    }

    val haptic = LocalHapticFeedback.current
    val nextBadgeShape = rememberSunnyBadgeShape()
    val iconBadgeShape = if (prayerItem.isNext) nextBadgeShape else CircleShape
    val shapes = rememberExpressiveSegmentedShapes(
        index = segmentIndex,
        count = segmentCount,
    )
    val listItemColors = expressiveSegmentedColors(
        containerColor = Color.Transparent,
        contentColor = contentColor,
    )

    val rowContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(containerColorState.value)
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(iconBadgeShape)
                        .drawBehind {
                            drawRect(iconContainerColorState.value)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = getPrayerIcon(prayerItem.type),
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(getPrayerDisplayNameResId(prayerItem.type, date)),
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (prayerItem.isNext) {
                        Text(
                            text = stringResource(
                                if (prayerItem.type.isActualPrayer) R.string.next_prayer else R.string.next_time,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (prayerItem.isCurrent) {
                        Text(
                            text = stringResource(R.string.current_prayer),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                AnimatedTimeRow(
                    localTime = prayerItem.localTime,
                    use24HourFormat = use24HourFormat,
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor,
                    locale = locale,
                )
            }

            AnimatedPrayerRelativeTimeStrip(
                visible = isExpanded,
                targetInstant = prayerItem.instant,
                nowProvider = nowProvider,
                locale = locale,
                textColor = if (prayerItem.isNext) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                iconTint = when {
                    prayerItem.isNext -> MaterialTheme.colorScheme.primary
                    prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                },
                dividerColor = if (prayerItem.isNext) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                },
            )
        }
    }

    if (isExpandable) {
        val clickActionLabel = stringResource(
            if (isExpanded) R.string.prayer_card_collapse_action else R.string.prayer_card_expand_action,
        )
        ExpressiveSegmentedListItem(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpand()
            },
            shapes = shapes,
            colors = listItemColors,
            contentPadding = PaddingValues(0.dp),
            modifier = modifier
                .pointerHoverIcon(PointerIcon.Hand)
                .semantics(mergeDescendants = true) {
                    onClick(label = clickActionLabel) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                        true
                    }
                },
            content = rowContent,
        )
    } else {
        ExpressiveSegmentedListItem(
            shapes = shapes,
            colors = listItemColors,
            contentPadding = PaddingValues(0.dp),
            modifier = modifier.semantics(mergeDescendants = true) {},
            content = rowContent,
        )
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
