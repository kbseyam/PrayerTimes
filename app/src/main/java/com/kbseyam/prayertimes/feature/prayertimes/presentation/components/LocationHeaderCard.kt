package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import com.kbseyam.prayertimes.core.ui.components.ExpressiveLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun LocationHeaderCard(
    schedule: DailyPrayerSchedule,
    isLoadingLocation: Boolean,
    onRefreshLocation: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
    use24HourFormat: Boolean = false,
    currentInstant: StateFlow<Instant> = MutableStateFlow(Instant.now()),
    isCurrentDay: Boolean = (schedule.date == resolveCityLocalDate(Instant.now(), schedule.locationData.timeZoneId)),
    isDesktop: Boolean = rememberIsDesktopEnvironment(),
    context: Context = LocalContext.current,
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    val floatEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = stringResource(R.string.location_icon_desc),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val cityName = remember(schedule.locationData, locale, context) {
                            schedule.locationData.getLocalizedCityName(context)
                        }
                        val countryName = remember(schedule.locationData, locale, context) {
                            schedule.locationData.getLocalizedCountryName(context)
                        }
                        val locationString = stringResource(
                            R.string.location_city_country_format,
                            cityName,
                            countryName,
                        )
                        AnimatedRollingText(
                            text = locationString,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            overflow = TextOverflow.Ellipsis,
                            label = "LocationTextAnimation",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    CityLocalTimeRow(
                        timeZoneId = schedule.locationData.timeZoneId,
                        use24HourFormat = use24HourFormat,
                        currentInstant = currentInstant,
                        locale = locale,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    GregorianDatePartsRow(date = schedule.date, locale = locale)
                    Spacer(modifier = Modifier.height(2.dp))
                    HijriDatePartsRow(schedule = schedule, locale = locale)
                }

                val refreshLabel = stringResource(R.string.refresh_location)
                val refreshTooltip = stringResource(
                    if (isDesktop) R.string.refresh_location_tooltip else R.string.refresh_location,
                )
                Spacer(modifier = Modifier.width(8.dp))
                AdaptivePlainTooltip(tooltipText = refreshTooltip) {
                    FilledTonalIconButton(
                        onClick = onRefreshLocation,
                        enabled = !isLoadingLocation,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.pointerHoverIcon(
                            if (isLoadingLocation) {
                                PointerIcon(android.view.PointerIcon.TYPE_WAIT)
                            } else {
                                PointerIcon.Hand
                            },
                        ),
                    ) {
                        AnimatedContent(
                            targetState = isLoadingLocation,
                            transitionSpec = {
                                fadeIn(floatEffectsSpec) togetherWith fadeOut(floatEffectsSpec)
                            },
                            label = "PrayerTimesLocationRefreshIcon",
                        ) { loading ->
                            if (loading) {
                                ExpressiveLoadingIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = refreshLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

            val previousDayLabel = stringResource(R.string.nav_previous_day)
            val nextDayLabel = stringResource(R.string.nav_next_day)
            val todayLabel = stringResource(R.string.nav_today)
            val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
            val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
            val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
            val prevInteractionSource = remember { MutableInteractionSource() }
            val todayInteractionSource = remember { MutableInteractionSource() }
            val nextInteractionSource = remember { MutableInteractionSource() }

            ButtonGroup(
                overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        AdaptivePlainTooltip(
                            tooltipText = previousDayLabel,
                            modifier = Modifier.animateWidth(
                                interactionSource = prevInteractionSource,
                                compressionLimit = 8.dp,
                            ),
                        ) {
                            FilledTonalIconButton(
                                onClick = onPreviousDay,
                                shapes = IconButtonDefaults.shapes(
                                    shape = leadingShapes.shape,
                                    pressedShape = leadingShapes.pressedShape,
                                ),
                                interactionSource = prevInteractionSource,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = previousDayLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(previousDayLabel) },
                            onClick = {
                                menuState.dismiss()
                                onPreviousDay()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        ToggleButton(
                            checked = isCurrentDay,
                            onCheckedChange = {
                                if (!isCurrentDay) {
                                    onToday()
                                }
                            },
                            shapes = middleShapes,
                            interactionSource = todayInteractionSource,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(
                                    interactionSource = todayInteractionSource,
                                    compressionLimit = 16.dp,
                                )
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isCurrentDay) stringResource(R.string.today) else todayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { menuState ->
                        if (!isCurrentDay) {
                            DropdownMenuItem(
                                text = { Text(todayLabel) },
                                onClick = {
                                    menuState.dismiss()
                                    onToday()
                                },
                            )
                        }
                    },
                )

                customItem(
                    buttonGroupContent = {
                        AdaptivePlainTooltip(
                            tooltipText = nextDayLabel,
                            modifier = Modifier.animateWidth(
                                interactionSource = nextInteractionSource,
                                compressionLimit = 8.dp,
                            ),
                        ) {
                            FilledTonalIconButton(
                                onClick = onNextDay,
                                shapes = IconButtonDefaults.shapes(
                                    shape = trailingShapes.shape,
                                    pressedShape = trailingShapes.pressedShape,
                                ),
                                interactionSource = nextInteractionSource,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = nextDayLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(nextDayLabel) },
                            onClick = {
                                menuState.dismiss()
                                onNextDay()
                            },
                        )
                    },
                )
            }
    }
}

@Composable
private fun CityLocalTimeRow(
    timeZoneId: String,
    use24HourFormat: Boolean,
    currentInstant: StateFlow<Instant>,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val nowState = currentInstant.collectAsStateWithLifecycle()
    val cityLocalTime by remember(nowState, timeZoneId) {
        computedStateOf {
            resolveCityLocalTime(nowState.value, timeZoneId).truncatedTo(ChronoUnit.MINUTES)
        }
    }

    val timeContentColor = lerp(
        start = MaterialTheme.colorScheme.onSurfaceVariant,
        stop = MaterialTheme.colorScheme.onSurface,
        fraction = 0.55f,
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = stringResource(R.string.city_local_time_icon_desc),
                tint = timeContentColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        AnimatedTimeRow(
            localTime = cityLocalTime,
            use24HourFormat = use24HourFormat,
            style = MaterialTheme.typography.titleSmall,
            color = timeContentColor,
            countDown = false,
            locale = locale,
        )
    }
}
