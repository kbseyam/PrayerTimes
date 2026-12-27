package com.kbseyam.prayertimes.feature.savedcities.presentation.components

import android.content.res.Configuration
import android.text.BidiFormatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.ExpressiveConnectedButtonGroup
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import com.kbseyam.prayertimes.core.ui.components.defaultConnectedToggleButtonShapes
import com.kbseyam.prayertimes.core.ui.components.rememberSunnyBadgeShape
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.prayer.CityLocalTimeRow
import com.kbseyam.prayertimes.core.ui.prayer.HijriDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.formatTwoDigits
import com.kbseyam.prayertimes.core.ui.prayer.getCachedDecimalStyle
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerDisplayNameResId
import com.kbseyam.prayertimes.core.ui.prayer.getPrayerIcon
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@Composable
fun SavedCityCard(
    citySchedule: SavedCitySchedule,
    use24HourFormat: Boolean,
    isExpanded: Boolean,
    isEditMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    nowProvider: () -> Instant,
    onCardClick: () -> Unit,
    onSetAsPrimary: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier,
    activeLocale: Locale = LocalConfiguration.current.locales[0],
    haptic: HapticFeedback = LocalHapticFeedback.current,
    isSelectedInPane: Boolean = false,
    showFullGrid: Boolean = true,
    isToday: Boolean = true,
    isExpandableInline: Boolean = false,
) {
    val city = citySchedule.city
    val schedule = citySchedule.schedule

    val localizedCityName = remember(city, activeLocale) {
        city.getLocalizedName(activeLocale)
    }
    val localizedCountryName = remember(city.country, activeLocale) {
        city.getLocalizedCountryName(activeLocale)
    }
    val offsetLabel = rememberFormattedOffsetDelta(citySchedule.timezoneOffsetDeltaSeconds)
    val compactDate = rememberFormattedCompactDate(schedule.date, activeLocale)
    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()

    val containerColorState = animateColorAsState(
        targetValue = if (isSelectedInPane) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = colorAnimationSpec,
        label = "SavedCityCardContainer",
    )

    val dayPhaseIcon = remember(schedule.currentPrayer?.type, schedule.nextPrayer?.type) {
        when (schedule.currentPrayer?.type) {
            PrayerType.ISHA, PrayerType.MAGHRIB -> Icons.Rounded.DarkMode
            PrayerType.FAJR -> Icons.Rounded.WbTwilight
            else -> if (schedule.nextPrayer?.type == PrayerType.FAJR) {
                Icons.Rounded.DarkMode
            } else {
                Icons.Rounded.WbSunny
            }
        }
    }

    val sunnyBadgeShape = rememberSunnyBadgeShape()
    val dayPhaseShape = if (dayPhaseIcon == Icons.Rounded.WbSunny) sunnyBadgeShape else MaterialTheme.shapes.full
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val bidiFormatter = remember(isRtl) { BidiFormatter.getInstance(isRtl) }
    val wrappedCountryName = remember(bidiFormatter, localizedCountryName) {
        bidiFormatter.unicodeWrap(localizedCountryName)
    }
    val wrappedCompactDate = remember(bidiFormatter, compactDate) {
        bidiFormatter.unicodeWrap(compactDate)
    }

    val cardColors = CardDefaults.elevatedCardColors(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    val cardContent: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .drawBehind {
                    drawRect(containerColorState.value)
                }
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = dayPhaseShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = dayPhaseIcon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = localizedCityName,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.full,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                text = offsetLabel,
                                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.saved_cities_bullet_format,
                                wrappedCountryName,
                                wrappedCompactDate,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        AnimatedVisibility(
                            visible = isToday && (citySchedule.dayDifferenceFromHome != 0L),
                            enter = fadeIn(animationSpec = effectsFloatSpec) +
                                expandHorizontally(animationSpec = spatialSizeSpec),
                            exit = fadeOut(animationSpec = effectsFloatSpec) +
                                shrinkHorizontally(animationSpec = spatialSizeSpec),
                        ) {
                            val dayBadgeRes = if (citySchedule.dayDifferenceFromHome < 0L) {
                                R.string.saved_cities_day_yesterday
                            } else {
                                R.string.saved_cities_day_tomorrow
                            }
                            Row {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(dayBadgeRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    CityLocalTimeRow(
                        timeZoneId = city.timezone,
                        use24HourFormat = use24HourFormat,
                        nowProvider = nowProvider,
                        locale = activeLocale,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        showIcon = false,
                    )
                    if (!isEditMode && showFullGrid) {
                        if (isExpandableInline) {
                            val expandRotation = animateFloatAsState(
                                targetValue = if (isExpanded) 180f else 0f,
                                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                label = "SavedCityExpandRotation",
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = stringResource(
                                    if (isExpanded) R.string.saved_cities_collapse else R.string.saved_cities_expand,
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = expandRotation.value },
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isEditMode,
                enter = fadeIn(animationSpec = effectsFloatSpec) +
                    expandVertically(animationSpec = spatialSizeSpec),
                exit = fadeOut(animationSpec = effectsFloatSpec) +
                    shrinkVertically(animationSpec = spatialSizeSpec),
            ) {
                val moveUpLabel = stringResource(R.string.saved_cities_move_up)
                val moveDownLabel = stringResource(R.string.saved_cities_move_down)
                val removeLabel = stringResource(R.string.saved_cities_remove)
                val leadingShapes = defaultConnectedToggleButtonShapes(index = 0, count = 3)
                val middleShapes = defaultConnectedToggleButtonShapes(index = 1, count = 3)
                val trailingShapes = defaultConnectedToggleButtonShapes(index = 2, count = 3)
                val moveUpInteraction = remember { MutableInteractionSource() }
                val moveDownInteraction = remember { MutableInteractionSource() }
                val removeInteraction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    ExpressiveConnectedButtonGroup {
                        customItem(
                            buttonGroupContent = {
                                AdaptivePlainTooltip(
                                    tooltipText = moveUpLabel,
                                    modifier = Modifier.animateWidth(
                                        interactionSource = moveUpInteraction,
                                        compressionLimit = 8.dp,
                                    ),
                                ) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMoveUp()
                                        },
                                        enabled = canMoveUp,
                                        shapes = IconButtonDefaults.shapes(
                                            shape = leadingShapes.shape,
                                            pressedShape = leadingShapes.pressedShape,
                                        ),
                                        interactionSource = moveUpInteraction,
                                        modifier = Modifier.pointerHoverIcon(
                                            if (canMoveUp) PointerIcon.Hand else PointerIcon.Default,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = moveUpLabel,
                                        )
                                    }
                                }
                            },
                            menuContent = { menuState ->
                                DropdownMenuItem(
                                    text = { Text(moveUpLabel) },
                                    enabled = canMoveUp,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveUp()
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                        customItem(
                            buttonGroupContent = {
                                AdaptivePlainTooltip(
                                    tooltipText = moveDownLabel,
                                    modifier = Modifier.animateWidth(
                                        interactionSource = moveDownInteraction,
                                        compressionLimit = 8.dp,
                                    ),
                                ) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMoveDown()
                                        },
                                        enabled = canMoveDown,
                                        shapes = IconButtonDefaults.shapes(
                                            shape = middleShapes.shape,
                                            pressedShape = middleShapes.pressedShape,
                                        ),
                                        interactionSource = moveDownInteraction,
                                        modifier = Modifier.pointerHoverIcon(
                                            if (canMoveDown) PointerIcon.Hand else PointerIcon.Default,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = moveDownLabel,
                                        )
                                    }
                                }
                            },
                            menuContent = { menuState ->
                                DropdownMenuItem(
                                    text = { Text(moveDownLabel) },
                                    enabled = canMoveDown,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveDown()
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                        customItem(
                            buttonGroupContent = {
                                AdaptivePlainTooltip(
                                    tooltipText = removeLabel,
                                    modifier = Modifier.animateWidth(
                                        interactionSource = removeInteraction,
                                        compressionLimit = 8.dp,
                                    ),
                                ) {
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onRemove()
                                        },
                                        shapes = IconButtonDefaults.shapes(
                                            shape = trailingShapes.shape,
                                            pressedShape = trailingShapes.pressedShape,
                                        ),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                        ),
                                        interactionSource = removeInteraction,
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = removeLabel,
                                        )
                                    }
                                }
                            },
                            menuContent = { menuState ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = removeLabel,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRemove()
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                    }
                }
            }

            val nextPrayer = schedule.nextPrayer
            AnimatedVisibility(
                visible = nextPrayer != null,
                enter = fadeIn(animationSpec = effectsFloatSpec) +
                    expandVertically(animationSpec = spatialSizeSpec),
                exit = fadeOut(animationSpec = effectsFloatSpec) +
                    shrinkVertically(animationSpec = spatialSizeSpec),
            ) {
                if (nextPrayer != null) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        CityNextPrayerStrip(
                            nextPrayer = nextPrayer,
                            scheduleDate = schedule.date,
                            use24HourFormat = use24HourFormat,
                            nowProvider = nowProvider,
                            activeLocale = activeLocale,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (showFullGrid && schedule.prayers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                PrayerMiniGrid(
                    prayers = schedule.prayers,
                    scheduleDate = schedule.date,
                    use24HourFormat = use24HourFormat,
                    locale = activeLocale,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedVisibility(
                visible = isExpanded && !isEditMode && showFullGrid,
                enter = fadeIn(animationSpec = effectsFloatSpec) +
                    expandVertically(animationSpec = spatialSizeSpec),
                exit = fadeOut(animationSpec = effectsFloatSpec) +
                    shrinkVertically(animationSpec = spatialSizeSpec),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    HijriDatePartsRow(
                        schedule = schedule,
                        locale = activeLocale,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.saved_cities_method_format,
                            stringResource(citySchedule.preset.method.displayNameResId),
                            stringResource(citySchedule.preset.madhab.displayNameResId),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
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
                                        onSetAsPrimary()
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
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRemove()
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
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
        }
    }

    if (isEditMode) {
        ElevatedCard(
            modifier = modifier,
            shape = MaterialTheme.shapes.large,
            colors = cardColors,
            content = cardContent,
        )
    } else {
        ElevatedCard(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCardClick()
            },
            modifier = modifier.pointerHoverIcon(PointerIcon.Hand),
            shape = MaterialTheme.shapes.large,
            colors = cardColors,
            content = cardContent,
        )
    }
}

@Composable
private fun CityNextPrayerStrip(
    nextPrayer: PrayerItem,
    scheduleDate: LocalDate,
    use24HourFormat: Boolean,
    nowProvider: () -> Instant,
    activeLocale: Locale,
    modifier: Modifier = Modifier,
) {
    val prayerName = stringResource(getPrayerDisplayNameResId(nextPrayer.type, scheduleDate))
    val labelRes = if (nextPrayer.type.isActualPrayer) R.string.next_prayer else R.string.next_time

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = getPrayerIcon(nextPrayer.type),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedRollingText(
                        text = prayerName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.saved_cities_bullet_separator),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    AnimatedTimeRow(
                        localTime = nextPrayer.localTime,
                        use24HourFormat = use24HourFormat,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        locale = activeLocale,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = MaterialTheme.shapes.full,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.time_icon_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    CityCompactCountdown(
                        targetInstant = nextPrayer.instant,
                        nowProvider = nowProvider,
                        locale = activeLocale,
                    )
                }
            }
        }
    }
}

@Composable
private fun CityCompactCountdown(
    targetInstant: Instant,
    nowProvider: () -> Instant,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val now = nowProvider()
    val raw = Duration.between(now, targetInstant)
    val duration = if (raw.isNegative) Duration.ZERO else raw
    val totalSec = duration.seconds
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60

    val zeroDigit = getCachedDecimalStyle(locale).zeroDigit
    val hoursStr = formatTwoDigits(hours, zeroDigit)
    val minutesStr = formatTwoDigits(minutes, zeroDigit)
    val secondsStr = formatTwoDigits(seconds, zeroDigit)
    val digitStyle = MaterialTheme.typography.labelLarge.withTabularFigures()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberDigitRow(
                numberString = hoursStr,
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
                numberString = minutesStr,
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
                numberString = secondsStr,
                style = digitStyle,
                color = MaterialTheme.colorScheme.onSurface,
                countDown = true,
            )
        }
    }
}

@Composable
private fun PrayerMiniGrid(
    prayers: List<PrayerItem>,
    scheduleDate: LocalDate,
    use24HourFormat: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    if (prayers.isEmpty()) return

    Grid(
        config = {
            val maxWidthDp = if (constraints.hasBoundedWidth) {
                constraints.maxWidth.toDp()
            } else {
                360.dp
            }
            val minCellWidth = if (fontScale > 1.2f) 136.dp else 96.dp
            val rawCols = (maxWidthDp / minCellWidth).toInt().coerceIn(2, prayers.size.coerceAtLeast(2))
            val cols = when {
                (prayers.size >= 6) && (rawCols >= 6) -> 6
                (prayers.size >= 3) && (rawCols >= 3) -> 3
                else -> 2
            }
            val rows = (prayers.size + cols - 1) / cols
            val gapDp = 8.dp
            val cellWidth = ((maxWidthDp - (gapDp * (cols - 1))) / cols).coerceAtLeast(0.dp)
            repeat(cols) { column(cellWidth) }
            repeat(rows) { row(GridTrackSize.Auto) }
            gap(gapDp)
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        prayers.forEach { item ->
            PrayerMiniTile(
                prayerItem = item,
                scheduleDate = scheduleDate,
                use24HourFormat = use24HourFormat,
                locale = locale,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PrayerMiniTile(
    prayerItem: PrayerItem,
    scheduleDate: LocalDate,
    use24HourFormat: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val targetContainerColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.secondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val containerColorState = animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerMiniTileContainer",
    )

    val targetContentColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onSecondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface
    }
    val contentColorState = animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = colorAnimationSpec,
        label = "PrayerMiniTileContent",
    )

    val labelColor = when {
        prayerItem.isNext -> MaterialTheme.colorScheme.onSecondaryContainer
        prayerItem.isCurrent -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val nextBorderColor = MaterialTheme.colorScheme.primary
    val tileShape = MaterialTheme.shapes.medium
    val isNext = prayerItem.isNext

    Column(
        modifier = modifier
            .clip(tileShape)
            .drawWithCache {
                if (isNext) {
                    val strokePx = 1.dp.toPx()
                    val halfStroke = strokePx / 2f
                    val baseRadius = tileShape.topStart.toPx(size, this)
                    val radiusPx = (baseRadius - halfStroke).coerceAtLeast(0f)
                    val borderTopLeft = Offset(halfStroke, halfStroke)
                    val borderSize = Size(size.width - strokePx, size.height - strokePx)
                    val borderCornerRadius = CornerRadius(radiusPx, radiusPx)
                    val borderStroke = Stroke(width = strokePx)
                    onDrawBehind {
                        drawRect(containerColorState.value)
                        drawRoundRect(
                            color = nextBorderColor,
                            topLeft = borderTopLeft,
                            size = borderSize,
                            cornerRadius = borderCornerRadius,
                            style = borderStroke,
                        )
                    }
                } else {
                    onDrawBehind {
                        drawRect(containerColorState.value)
                    }
                }
            }
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(getPrayerDisplayNameResId(prayerItem.type, scheduleDate)),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        AnimatedTimeRow(
            localTime = prayerItem.localTime,
            use24HourFormat = use24HourFormat,
            style = MaterialTheme.typography.titleSmall,
            countDown = false,
            colorProducer = { contentColorState.value },
            locale = locale,
        )
    }
}

internal val sampleSavedCitySchedule = SavedCitySchedule(
    city = CityEntity(
        id = 2643743,
        nameAr = "لندن",
        nameEn = "London",
        searchAliases = "London",
        country = "GB",
        latitude = 51.5085,
        longitude = -0.1257,
        elevation = 25,
        timezone = "Europe/London",
        population = 8961989,
    ),
    schedule = DailyPrayerSchedule(
        date = LocalDate.of(2026, 12, 5),
        hijrahDate = null,
        locationData = LocationData(
            latitude = 51.5085,
            longitude = -0.1257,
            cityName = "London",
            countryName = "United Kingdom",
            timeZoneId = "Europe/London",
            isCustomLocation = true,
            cityNameAr = "لندن",
            countryCode = "GB",
        ),
        prayers = listOf(
            PrayerItem(PrayerType.FAJR, Instant.now().plusSeconds(3600), LocalTime.of(5, 58), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.SUNRISE, Instant.now().plusSeconds(7200), LocalTime.of(7, 50), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.DHUHR, Instant.now().plusSeconds(14400), LocalTime.of(11, 51), isNext = false, isCurrent = true),
            PrayerItem(PrayerType.ASR, Instant.now().plusSeconds(5420), LocalTime.of(13, 39), isNext = true, isCurrent = false),
            PrayerItem(PrayerType.MAGHRIB, Instant.now().plusSeconds(21600), LocalTime.of(15, 53), isNext = false, isCurrent = false),
            PrayerItem(PrayerType.ISHA, Instant.now().plusSeconds(25200), LocalTime.of(17, 36), isNext = false, isCurrent = false),
        ),
        nextPrayer = PrayerItem(PrayerType.ASR, Instant.now().plusSeconds(5420), LocalTime.of(13, 39), isNext = true, isCurrent = false),
        currentPrayer = PrayerItem(PrayerType.DHUHR, Instant.now().plusSeconds(14400), LocalTime.of(11, 51), isNext = false, isCurrent = true),
        timeRemainingToNext = Duration.ofSeconds(5420),
        nextDayFajr = null,
    ),
    preset = CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.SHAFI),
    cityLocalDate = LocalDate.of(2026, 12, 5),
    dayDifferenceFromHome = -1L,
    timezoneOffsetDeltaSeconds = -10800,
)

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun SavedCityCardLightPreview() {
    PrayerTimesTheme(darkTheme = false) {
        Surface(modifier = Modifier.padding(16.dp)) {
            SavedCityCard(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = false,
                isExpanded = false,
                isEditMode = false,
                canMoveUp = false,
                canMoveDown = true,
                nowProvider = Instant::now,
                onCardClick = {},
                onSetAsPrimary = {},
                onRemove = {},
                onMoveUp = {},
                onMoveDown = {},
            )
        }
    }
}

@Preview(name = "Dark Theme - Expanded", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SavedCityCardDarkExpandedPreview() {
    PrayerTimesTheme(darkTheme = true) {
        Surface(modifier = Modifier.padding(16.dp)) {
            SavedCityCard(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = true,
                isExpanded = true,
                isEditMode = false,
                canMoveUp = true,
                canMoveDown = true,
                nowProvider = Instant::now,
                onCardClick = {},
                onSetAsPrimary = {},
                onRemove = {},
                onMoveUp = {},
                onMoveDown = {},
            )
        }
    }
}

@Preview(name = "Edit Mode", showBackground = true)
@Composable
private fun SavedCityCardEditModePreview() {
    PrayerTimesTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            SavedCityCard(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = false,
                isExpanded = false,
                isEditMode = true,
                canMoveUp = true,
                canMoveDown = false,
                nowProvider = Instant::now,
                onCardClick = {},
                onSetAsPrimary = {},
                onRemove = {},
                onMoveUp = {},
                onMoveDown = {},
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun SavedCityCardFontScalePreview() {
    PrayerTimesTheme {
        Surface(modifier = Modifier.padding(16.dp)) {
            SavedCityCard(
                citySchedule = sampleSavedCitySchedule,
                use24HourFormat = false,
                isExpanded = true,
                isEditMode = false,
                canMoveUp = false,
                canMoveDown = false,
                nowProvider = Instant::now,
                onCardClick = {},
                onSetAsPrimary = {},
                onRemove = {},
                onMoveUp = {},
                onMoveDown = {},
            )
        }
    }
}
