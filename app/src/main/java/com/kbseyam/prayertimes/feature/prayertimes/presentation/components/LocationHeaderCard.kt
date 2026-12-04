package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.NumberDigitRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.ChronoUnit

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
) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = stringResource(R.string.location_icon_desc),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val context = LocalContext.current
                        val cityName = schedule.locationData.getLocalizedCityName(context)
                        val countryName = schedule.locationData.getLocalizedCountryName(context)
                        val locationString = stringResource(
                            R.string.location_city_country_format,
                            cityName,
                            countryName,
                        )
                        AnimatedContent(
                            targetState = locationString,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220, delayMillis = 90)) +
                                    slideInVertically(animationSpec = tween(220, delayMillis = 90)) { height -> height })
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(90)) +
                                            slideOutVertically(animationSpec = tween(90)) { height -> -height },
                                    )
                            },
                            label = "LocationTextAnimation",
                            modifier = Modifier.weight(1f),
                        ) { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    CityLocalTimeRow(
                        timeZoneId = schedule.locationData.timeZoneId,
                        use24HourFormat = use24HourFormat,
                        currentInstant = currentInstant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    GregorianDatePartsRow(date = schedule.date)
                    Spacer(modifier = Modifier.height(2.dp))
                    HijriDatePartsRow(schedule = schedule)
                }

                IconButton(
                    onClick = onRefreshLocation,
                    enabled = !isLoadingLocation,
                ) {
                    if (isLoadingLocation) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.refresh_location),
                            tint = MaterialTheme.colorScheme.primary,
                        )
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
                IconButton(
                    onClick = onPreviousDay,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.nav_previous_day),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                AnimatedContent(
                    targetState = isCurrentDay,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.85f))
                            .togetherWith(fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.85f))
                    },
                    label = "TodayButtonAnimation",
                ) { isToday ->
                    if (!isToday) {
                        FilledTonalButton(
                            onClick = onToday,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.nav_today),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.today),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.nav_next_day),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CityLocalTimeRow(
    timeZoneId: String,
    use24HourFormat: Boolean,
    currentInstant: StateFlow<Instant>,
    modifier: Modifier = Modifier,
) {
    val now by currentInstant.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val cityLocalTime = remember(now, timeZoneId) {
        resolveCityLocalTime(now, timeZoneId).truncatedTo(ChronoUnit.MINUTES)
    }

    val timeStyle = MaterialTheme.typography.titleSmall
    val tabularTimeStyle = remember(timeStyle) {
        timeStyle.copy(fontFeatureSettings = "tnum")
    }
    val timeContentColor = lerp(
        start = MaterialTheme.colorScheme.onSurfaceVariant,
        stop = MaterialTheme.colorScheme.onSurface,
        fraction = 0.55f,
    )

    val hoursPattern = if (use24HourFormat) "HH" else "hh"
    val hoursStr = remember(cityLocalTime, hoursPattern, activeLocale) {
        DateTimeFormatter.ofPattern(hoursPattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
            .format(cityLocalTime)
    }
    val minutesStr = remember(cityLocalTime, activeLocale) {
        DateTimeFormatter.ofPattern("mm", activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
            .format(cityLocalTime)
    }
    val periodStr = remember(cityLocalTime, use24HourFormat, activeLocale) {
        if (use24HourFormat) {
            ""
        } else {
            DateTimeFormatter.ofPattern("a", activeLocale)
                .withDecimalStyle(DecimalStyle.of(activeLocale))
                .format(cityLocalTime)
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = stringResource(R.string.city_local_time_icon_desc),
                tint = timeContentColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberDigitRow(
                    numberString = hoursStr,
                    style = tabularTimeStyle,
                    color = timeContentColor,
                )
                Text(
                    text = stringResource(R.string.time_separator),
                    style = tabularTimeStyle,
                    color = timeContentColor,
                )
                NumberDigitRow(
                    numberString = minutesStr,
                    style = tabularTimeStyle,
                    color = timeContentColor,
                )
            }
        }
        if (periodStr.isNotEmpty()) {
            Spacer(modifier = Modifier.width(4.dp))
            AnimatedContent(
                targetState = periodStr,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(180)) + slideInVertically(animationSpec = tween(180)) { height -> height / 3 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { height -> -height / 3 },
                        )
                },
                label = "CityLocalTimePeriodAnimation",
            ) { period ->
                Text(
                    text = period,
                    style = tabularTimeStyle,
                    color = timeContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
