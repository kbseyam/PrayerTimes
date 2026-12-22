package com.kbseyam.prayertimes.feature.settings.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.ui.components.TooltipIconButton
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCountryName
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import java.util.Locale

@Composable
fun LocationModeCard(
    locationData: LocationData,
    savedManualCity: SavedManualCity?,
    isCustomLocation: Boolean,
    isFetchingGps: Boolean,
    onToggleLocationMode: (Boolean) -> Unit,
    onSelectManualCityClick: () -> Unit,
    modifier: Modifier = Modifier,
    locationErrorMessage: String? = null,
    onDismissLocationError: () -> Unit = {},
    haptic: HapticFeedback = LocalHapticFeedback.current,
    context: Context = LocalContext.current,
    activeLocale: Locale = LocalConfiguration.current.locales[0],
) {

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_location_mode_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_location_mode_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val currentCityName = remember(locationData, activeLocale, context) {
                locationData.getLocalizedCityName(context)
            }
            val currentCountryName = remember(locationData, activeLocale, context) {
                locationData.getLocalizedCountryName(context)
            }
            Text(
                text = stringResource(
                    R.string.settings_current_location,
                    currentCityName,
                    currentCountryName,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(role = Role.RadioButton) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLocationMode(false)
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = !isCustomLocation,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLocationMode(false)
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_location_mode_gps),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isFetchingGps) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(role = Role.RadioButton) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLocationMode(true)
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = isCustomLocation,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLocationMode(true)
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_location_mode_custom),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val manualCityText = if (savedManualCity != null) {
                val cityName = remember(savedManualCity, activeLocale) {
                    savedManualCity.getLocalizedCityName(activeLocale)
                }
                val countryName = remember(savedManualCity, activeLocale) {
                    savedManualCity.getLocalizedCountryName(activeLocale)
                }
                if (countryName.isNotBlank()) {
                    stringResource(R.string.location_city_country_format, cityName, countryName)
                } else {
                    cityName
                }
            } else {
                stringResource(R.string.settings_select_city)
            }

            val selectorContainerColorState = animateColorAsState(
                targetValue = if (isCustomLocation) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "LocationModeSelectorContainerColor",
            )
            val selectorContentColor = if (isCustomLocation) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .drawBehind {
                        drawRect(selectorContainerColorState.value)
                    }
                    .pointerHoverIcon(if (isCustomLocation) PointerIcon.Hand else PointerIcon.Default)
                    .clickable(
                        enabled = isCustomLocation,
                        role = Role.Button,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectManualCityClick()
                    }
                    .semantics(mergeDescendants = true) {},
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.settings_manual_city_desc),
                        tint = selectorContentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = manualCityText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = selectorContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = selectorContentColor,
                    )
                }
            }

            AnimatedVisibility(
                visible = !locationErrorMessage.isNullOrBlank(),
                enter = fadeIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
                exit = fadeOut(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = locationErrorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        val dismissLabel = stringResource(R.string.settings_location_error_dismiss)
                        TooltipIconButton(
                            tooltipText = dismissLabel,
                            onClick = onDismissLocationError,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = dismissLabel,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "LocationModeCard - GPS", showBackground = true)
@Composable
private fun LocationModeCardGpsPreview() {
    PrayerTimesTheme {
        LocationModeCard(
            locationData = LocationData.MAKKAH_DEFAULT,
            savedManualCity = null,
            isCustomLocation = false,
            isFetchingGps = false,
            onToggleLocationMode = {},
            onSelectManualCityClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "LocationModeCard - Manual Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LocationModeCardManualDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        LocationModeCard(
            locationData = LocationData.MAKKAH_DEFAULT,
            savedManualCity = SavedManualCity(
                cityId = 108410,
                cityNameAr = "الرياض",
                cityNameEn = "Riyadh",
                countryCode = "SA",
                latitude = 24.68773,
                longitude = 46.72185,
                elevation = 612,
                timeZoneId = "Asia/Riyadh",
            ),
            isCustomLocation = true,
            isFetchingGps = false,
            onToggleLocationMode = {},
            onSelectManualCityClick = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "LocationModeCard - Error", showBackground = true)
@Composable
private fun LocationModeCardErrorPreview() {
    PrayerTimesTheme {
        LocationModeCard(
            locationData = LocationData.MAKKAH_DEFAULT,
            savedManualCity = null,
            isCustomLocation = false,
            isFetchingGps = false,
            onToggleLocationMode = {},
            onSelectManualCityClick = {},
            locationErrorMessage = "Could not retrieve current location",
            onDismissLocationError = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
