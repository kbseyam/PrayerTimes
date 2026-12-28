package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import android.content.Context
import android.text.BidiFormatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.ExpressiveCircularWavyProgressIndicator
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.core.ui.prayer.CityLocalTimeRow
import com.kbseyam.prayertimes.core.ui.prayer.DateNavigationButtonGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.util.Locale

private enum class LocationHeaderActionState {
    LOADING,
    USE_GPS,
    REFRESH,
}

@Composable
fun LocationHeaderCard(
    schedule: DailyPrayerSchedule,
    isLoadingLocation: Boolean,
    onRefreshLocation: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMonthlyTimes: () -> Unit = {},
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
                        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                        val bidiFormatter = remember(isRtl) { BidiFormatter.getInstance(isRtl) }
                        val cityName = remember(schedule.locationData, locale, context, bidiFormatter) {
                            bidiFormatter.unicodeWrap(schedule.locationData.getLocalizedCityName(context))
                        }
                        val countryName = remember(schedule.locationData, locale, context, bidiFormatter) {
                            bidiFormatter.unicodeWrap(schedule.locationData.getLocalizedCountryName(context))
                        }
                        val locationString = stringResource(
                            R.string.location_city_country_format,
                            cityName,
                            countryName,
                        )
                        AnimatedRollingText(
                            text = locationString,
                            style = MaterialTheme.typography.titleMediumEmphasized,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconSpacing = 4.dp,
                        iconContainerSize = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    GregorianDatePartsRow(date = schedule.date, locale = locale)
                    Spacer(modifier = Modifier.height(2.dp))
                    HijriDatePartsRow(schedule = schedule, locale = locale)
                }

                val isCustomLocation = schedule.locationData.isCustomLocation
                val actionLabel = stringResource(
                    if (isCustomLocation) {
                        R.string.switch_to_gps_dialog_confirm
                    } else {
                        R.string.refresh_location
                    },
                )
                val actionTooltip = stringResource(
                    when {
                        isDesktop && isCustomLocation -> R.string.use_gps_location_tooltip
                        isDesktop -> R.string.refresh_location_tooltip
                        isCustomLocation -> R.string.switch_to_gps_dialog_confirm
                        else -> R.string.refresh_location
                    },
                )
                val monthlyLabel = stringResource(R.string.monthly_times_open)
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val haptic = LocalHapticFeedback.current
                    AdaptivePlainTooltip(tooltipText = actionTooltip) {
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onRefreshLocation()
                            },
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
                            val actionState = when {
                                isLoadingLocation -> LocationHeaderActionState.LOADING
                                isCustomLocation -> LocationHeaderActionState.USE_GPS
                                else -> LocationHeaderActionState.REFRESH
                            }
                            AnimatedContent(
                                targetState = actionState,
                                transitionSpec = {
                                    fadeIn(floatEffectsSpec) togetherWith fadeOut(floatEffectsSpec)
                                },
                                label = "PrayerTimesLocationRefreshIcon",
                            ) { state ->
                                when (state) {
                                    LocationHeaderActionState.LOADING -> {
                                        val strokeWidthPx = with(LocalDensity.current) { 2.dp.toPx() }
                                        val loadingStroke = remember(strokeWidthPx) {
                                            Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                                        }
                                        ExpressiveCircularWavyProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = Color.Transparent,
                                            stroke = loadingStroke,
                                            trackStroke = loadingStroke,
                                            gapSize = 0.dp,
                                            amplitude = 0.6f,
                                            wavelength = 8.dp,
                                        )
                                    }
                                    LocationHeaderActionState.USE_GPS -> {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = actionLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    LocationHeaderActionState.REFRESH -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = actionLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    AdaptivePlainTooltip(tooltipText = monthlyLabel) {
                        FilledTonalIconButton(
                            onClick = onOpenMonthlyTimes,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = monthlyLabel,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

            DateNavigationButtonGroup(
                isToday = isCurrentDay,
                centerLabel = if (isCurrentDay) {
                    stringResource(R.string.today)
                } else {
                    stringResource(R.string.nav_today)
                },
                onPreviousDay = onPreviousDay,
                onToday = onToday,
                onNextDay = onNextDay,
            )
    }
}
