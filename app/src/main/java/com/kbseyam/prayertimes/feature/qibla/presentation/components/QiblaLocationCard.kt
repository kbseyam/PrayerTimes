package com.kbseyam.prayertimes.feature.qibla.presentation.components

import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.ExpressiveLoadingIndicator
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
    val cityName = remember(locationData, activeLocale, context) {
        locationData.getLocalizedCityName(context)
    }
    val countryName = remember(locationData, activeLocale, context) {
        locationData.getLocalizedCountryName(context)
    }
    val locationText = stringResource(
        R.string.location_city_country_format,
        cityName,
        countryName,
    )

    val isLowAccuracy = (sensorAccuracy == CompassAccuracy.LOW) || (sensorAccuracy == CompassAccuracy.UNRELIABLE)
    val isSensorAvailable = sensorAccuracy != CompassAccuracy.UNAVAILABLE

    val colorEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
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

    ElevatedCard(
        modifier = modifier.semantics(mergeDescendants = true) {},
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = stringResource(R.string.location_icon_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedRollingText(
                        text = locationText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        overflow = TextOverflow.Ellipsis,
                        label = "QiblaLocationName",
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val refreshLabel = stringResource(R.string.refresh_location)
                val refreshTooltip = stringResource(
                    if (isDesktop) R.string.refresh_location_tooltip else R.string.refresh_location,
                )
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
                        if (isLoadingLocation) {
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

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.qibla_sensor_accuracy_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                val accuracyChip: @Composable () -> Unit = {
                    AssistChip(
                        onClick = onCalibrationClick,
                        enabled = isSensorAvailable,
                        label = {
                            Text(
                                text = stringResource(sensorAccuracy.toLabelResId()),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isLowAccuracy) {
                                    Icons.Rounded.WarningAmber
                                } else {
                                    Icons.Rounded.Sensors
                                },
                                contentDescription = null,
                                modifier = Modifier.size(AssistChipDefaults.IconSize),
                            )
                        },
                        shape = MaterialTheme.shapes.full,
                        border = null,
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = badgeContainerColor,
                            labelColor = badgeContentColor,
                            leadingIconContentColor = badgeContentColor,
                            disabledContainerColor = badgeContainerColor,
                            disabledLabelColor = badgeContentColor,
                            disabledLeadingIconContentColor = badgeContentColor,
                        ),
                        modifier = Modifier.pointerHoverIcon(
                            if (isSensorAvailable) PointerIcon.Hand else PointerIcon.Default,
                        ),
                    )
                }
                if (isSensorAvailable) {
                    AdaptivePlainTooltip(tooltipText = stringResource(R.string.qibla_calibrate_action)) {
                        accuracyChip()
                    }
                } else {
                    accuracyChip()
                }
            }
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
