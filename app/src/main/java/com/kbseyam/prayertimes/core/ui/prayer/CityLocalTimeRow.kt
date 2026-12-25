package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.AnimatedTimeRow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun CityLocalTimeRow(
    timeZoneId: String,
    use24HourFormat: Boolean,
    currentInstant: StateFlow<Instant>,
    locale: Locale,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleSmall,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showIcon: Boolean = true,
    iconSpacing: Dp = 6.dp,
    iconContainerSize: Dp = 16.dp,
) {
    val nowState = currentInstant.collectAsStateWithLifecycle()
    val cityLocalTime by remember(nowState, timeZoneId) {
        computedStateOf {
            resolveCityLocalTime(nowState.value, timeZoneId).truncatedTo(ChronoUnit.MINUTES)
        }
    }

    CityLocalTimeRowContent(
        localTime = cityLocalTime,
        use24HourFormat = use24HourFormat,
        locale = locale,
        style = style,
        color = color,
        showIcon = showIcon,
        iconSpacing = iconSpacing,
        iconContainerSize = iconContainerSize,
        modifier = modifier,
    )
}

@Composable
fun CityLocalTimeRow(
    timeZoneId: String,
    use24HourFormat: Boolean,
    nowProvider: () -> Instant,
    locale: Locale,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleSmall,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showIcon: Boolean = true,
    iconSpacing: Dp = 6.dp,
    iconContainerSize: Dp = 16.dp,
) {
    val cityLocalTime by remember(nowProvider, timeZoneId) {
        computedStateOf {
            resolveCityLocalTime(nowProvider(), timeZoneId).truncatedTo(ChronoUnit.MINUTES)
        }
    }

    CityLocalTimeRowContent(
        localTime = cityLocalTime,
        use24HourFormat = use24HourFormat,
        locale = locale,
        style = style,
        color = color,
        showIcon = showIcon,
        iconSpacing = iconSpacing,
        iconContainerSize = iconContainerSize,
        modifier = modifier,
    )
}

@Composable
private fun CityLocalTimeRowContent(
    localTime: java.time.LocalTime,
    use24HourFormat: Boolean,
    locale: Locale,
    style: TextStyle,
    color: Color,
    showIcon: Boolean,
    iconSpacing: Dp,
    iconContainerSize: Dp,
    modifier: Modifier = Modifier,
) {
    if (!showIcon) {
        AnimatedTimeRow(
            localTime = localTime,
            use24HourFormat = use24HourFormat,
            style = style,
            color = color,
            countDown = false,
            locale = locale,
            modifier = modifier,
        )
        return
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(iconContainerSize),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = stringResource(R.string.city_local_time_icon_desc),
                tint = color,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(iconSpacing))
        AnimatedTimeRow(
            localTime = localTime,
            use24HourFormat = use24HourFormat,
            style = style,
            color = color,
            countDown = false,
            locale = locale,
        )
    }
}
