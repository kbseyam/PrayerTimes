package com.kbseyam.prayertimes.feature.qibla.presentation.components

import android.content.Context
import android.content.res.Configuration
import android.text.BidiFormatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.ExpressiveCircularWavyProgressIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import java.util.Locale

@Composable
fun QiblaLocationCard(
    locationData: LocationData,
    sensorAccuracy: CompassAccuracy,
    isLoadingLocation: Boolean,
    onRefreshLocation: () -> Unit,
    onCalibrationClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeLocale: Locale = LocalConfiguration.current.locales[0],
    isDesktop: Boolean = rememberIsDesktopEnvironment(),
    context: Context = LocalContext.current,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val bidiFormatter = remember(isRtl) { BidiFormatter.getInstance(isRtl) }
    val cityName = remember(locationData, activeLocale, context, bidiFormatter) {
        bidiFormatter.unicodeWrap(locationData.getLocalizedCityName(context))
    }
    val countryName = remember(locationData, activeLocale, context, bidiFormatter) {
        bidiFormatter.unicodeWrap(locationData.getLocalizedCountryName(context))
    }
    val locationText = stringResource(
        R.string.location_city_country_format,
        cityName,
        countryName,
    )

    val isLowAccuracy = (sensorAccuracy == CompassAccuracy.LOW) || (sensorAccuracy == CompassAccuracy.UNRELIABLE)
    val isSensorAvailable = sensorAccuracy != CompassAccuracy.UNAVAILABLE

    val colorEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val floatEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val badgeContainerColor by animateColorAsState(
        targetValue = when (sensorAccuracy) {
            CompassAccuracy.HIGH, CompassAccuracy.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
            CompassAccuracy.LOW, CompassAccuracy.UNRELIABLE -> MaterialTheme.colorScheme.errorContainer
            CompassAccuracy.UNAVAILABLE -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = colorEffectsSpec,
        label = "AccuracyBadgeContainerColor",
    )
    val badgeContentColor by animateColorAsState(
        targetValue = when (sensorAccuracy) {
            CompassAccuracy.HIGH, CompassAccuracy.MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
            CompassAccuracy.LOW, CompassAccuracy.UNRELIABLE -> MaterialTheme.colorScheme.onErrorContainer
            CompassAccuracy.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = colorEffectsSpec,
        label = "AccuracyBadgeContentColor",
    )
    val rowColors = expressiveSegmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ExpressiveSegmentedListGap),
    ) {
        ExpressiveSegmentedListItem(
            shapes = rememberExpressiveSegmentedShapes(index = 0, count = 2),
            colors = rowColors,
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            leadingContent = {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingContent = {
                val refreshLabel = stringResource(R.string.refresh_location)
                val refreshTooltip = stringResource(
                    if (isDesktop) R.string.refresh_location_tooltip else R.string.refresh_location,
                )
                val haptic = LocalHapticFeedback.current
                AdaptivePlainTooltip(tooltipText = refreshTooltip) {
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
                        AnimatedContent(
                            targetState = isLoadingLocation,
                            transitionSpec = {
                                fadeIn(floatEffectsSpec) togetherWith fadeOut(floatEffectsSpec)
                            },
                            label = "QiblaLocationRefreshIcon",
                        ) { loading ->
                            if (loading) {
                                val strokeWidthPx = with(LocalDensity.current) { 2.dp.toPx() }
                                val loadingStroke = remember(strokeWidthPx) {
                                    Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                                }
                                ExpressiveCircularWavyProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = LocalContentColor.current,
                                    trackColor = Color.Transparent,
                                    stroke = loadingStroke,
                                    trackStroke = loadingStroke,
                                    gapSize = 0.dp,
                                    amplitude = 0.6f,
                                    wavelength = 8.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = refreshLabel,
                                )
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            AnimatedRollingText(
                text = locationText,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                overflow = TextOverflow.Ellipsis,
                label = "QiblaLocationName",
            )
        }

        ExpressiveSegmentedListItem(
            shapes = rememberExpressiveSegmentedShapes(index = 1, count = 2),
            colors = rowColors,
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            trailingContent = {
                val accuracyIcon = if (isLowAccuracy) {
                    Icons.Rounded.WarningAmber
                } else {
                    Icons.Rounded.Sensors
                }
                val accuracyLabel = stringResource(sensorAccuracy.toLabelResId())
                if (isSensorAvailable) {
                    AdaptivePlainTooltip(tooltipText = stringResource(R.string.qibla_calibrate_action)) {
                        Button(
                            onClick = onCalibrationClick,
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = badgeContainerColor,
                                contentColor = badgeContentColor,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 1.dp, minHeight = 32.dp)
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = accuracyIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AnimatedRollingText(
                                text = accuracyLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeContentColor,
                                overflow = TextOverflow.Ellipsis,
                                label = "QiblaAccuracyLabelAnimation",
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.full,
                        color = badgeContainerColor,
                        contentColor = badgeContentColor,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = accuracyIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = accuracyLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.qibla_sensor_accuracy_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "Light Theme - High Accuracy", showBackground = true)
@Composable
private fun QiblaLocationCardLightPreview() {
    PrayerTimesTheme {
        Surface {
            QiblaLocationCard(
                locationData = LocationData.MAKKAH_DEFAULT.copy(
                    cityName = "Riyadh",
                    cityNameAr = "الرياض",
                    latitude = 24.7136,
                    longitude = 46.6753,
                ),
                sensorAccuracy = CompassAccuracy.HIGH,
                isLoadingLocation = false,
                onRefreshLocation = {},
                onCalibrationClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme - Low Accuracy", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QiblaLocationCardDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        Surface {
            QiblaLocationCard(
                locationData = LocationData.MAKKAH_DEFAULT,
                sensorAccuracy = CompassAccuracy.LOW,
                isLoadingLocation = true,
                onRefreshLocation = {},
                onCalibrationClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x - Unavailable", showBackground = true, fontScale = 1.5f)
@Composable
private fun QiblaLocationCardFontScalePreview() {
    PrayerTimesTheme {
        Surface {
            QiblaLocationCard(
                locationData = LocationData.MAKKAH_DEFAULT,
                sensorAccuracy = CompassAccuracy.UNAVAILABLE,
                isLoadingLocation = false,
                onRefreshLocation = {},
                onCalibrationClick = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
