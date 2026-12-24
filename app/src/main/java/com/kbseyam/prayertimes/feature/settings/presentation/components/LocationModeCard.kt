package com.kbseyam.prayertimes.feature.settings.presentation.components

import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.ui.components.ExpressiveLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.TooltipIconButton
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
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

            val gpsLabel = stringResource(R.string.settings_location_mode_gps)
            val customLabel = stringResource(R.string.settings_location_mode_custom)
            val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
            val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
            val gpsInteractionSource = remember { MutableInteractionSource() }
            val customInteractionSource = remember { MutableInteractionSource() }

            ButtonGroup(
                overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        ToggleButton(
                            checked = !isCustomLocation,
                            onCheckedChange = {
                                if (isCustomLocation) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLocationMode(false)
                                }
                            },
                            shapes = leadingShapes,
                            interactionSource = gpsInteractionSource,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(
                                    interactionSource = gpsInteractionSource,
                                    compressionLimit = 8.dp,
                                )
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            if (isFetchingGps) {
                                ExpressiveLoadingIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = if (!isCustomLocation) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = gpsLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(gpsLabel) },
                            onClick = {
                                if (isCustomLocation) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLocationMode(false)
                                }
                                menuState.dismiss()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        ToggleButton(
                            checked = isCustomLocation,
                            onCheckedChange = {
                                if (!isCustomLocation) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLocationMode(true)
                                }
                            },
                            shapes = trailingShapes,
                            interactionSource = customInteractionSource,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(
                                    interactionSource = customInteractionSource,
                                    compressionLimit = 8.dp,
                                )
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationCity,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = customLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(customLabel) },
                            onClick = {
                                if (!isCustomLocation) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLocationMode(true)
                                }
                                menuState.dismiss()
                            },
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val manualCityName = remember(savedManualCity, activeLocale) {
                savedManualCity?.getLocalizedCityName(activeLocale)
            }
            val manualCountryName = remember(savedManualCity, activeLocale) {
                savedManualCity?.getLocalizedCountryName(activeLocale)
            }
            val manualCityText = if (manualCityName != null) {
                if (!manualCountryName.isNullOrBlank()) {
                    stringResource(R.string.location_city_country_format, manualCityName, manualCountryName)
                } else {
                    manualCityName
                }
            } else {
                stringResource(R.string.settings_select_city)
            }

            ExpressiveSegmentedListItem(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectManualCityClick()
                },
                enabled = isCustomLocation,
                shapes = rememberExpressiveSegmentedShapes(index = 0, count = 1),
                colors = expressiveSegmentedColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    trailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    disabledLeadingContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.settings_manual_city_desc),
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .pointerHoverIcon(if (isCustomLocation) PointerIcon.Hand else PointerIcon.Default)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                    },
            ) {
                Text(
                    text = manualCityText,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val spatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
            AnimatedVisibility(
                visible = !locationErrorMessage.isNullOrBlank(),
                enter = fadeIn(animationSpec = effectsFloatSpec) +
                    expandVertically(animationSpec = spatialSizeSpec),
                exit = fadeOut(animationSpec = effectsFloatSpec) +
                    shrinkVertically(animationSpec = spatialSizeSpec),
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
