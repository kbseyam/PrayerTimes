package com.kbseyam.prayertimes.core.ui.prayer

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.util.Locale

@Composable
private fun rememberPrayerRelativeTimeEnterTransition(): EnterTransition {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    return remember(spatialSpec, effectsSpec) {
        fadeIn(animationSpec = effectsSpec) +
            expandVertically(
                animationSpec = spatialSpec,
                expandFrom = Alignment.Top,
            )
    }
}

@Composable
private fun rememberPrayerRelativeTimeExitTransition(): ExitTransition {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    return remember(spatialSpec, effectsSpec) {
        fadeOut(animationSpec = effectsSpec) +
            shrinkVertically(
                animationSpec = spatialSpec,
                shrinkTowards = Alignment.Top,
            )
    }
}

@Composable
fun AnimatedPrayerRelativeTimeStrip(
    visible: Boolean,
    targetInstant: Instant,
    currentInstant: StateFlow<Instant>,
    locale: Locale,
    textColor: Color,
    iconTint: Color,
    dividerColor: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = rememberPrayerRelativeTimeEnterTransition(),
        exit = rememberPrayerRelativeTimeExitTransition(),
        modifier = modifier,
    ) {
        val nowState = currentInstant.collectAsStateWithLifecycle()
        PrayerRelativeTimeStrip(
            targetInstant = targetInstant,
            nowProvider = { nowState.value },
            locale = locale,
            textColor = textColor,
            iconTint = iconTint,
            dividerColor = dividerColor,
        )
    }
}

@Composable
fun AnimatedPrayerRelativeTimeStrip(
    visible: Boolean,
    targetInstant: Instant,
    nowProvider: () -> Instant,
    locale: Locale,
    textColor: Color,
    iconTint: Color,
    dividerColor: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = rememberPrayerRelativeTimeEnterTransition(),
        exit = rememberPrayerRelativeTimeExitTransition(),
        modifier = modifier,
    ) {
        PrayerRelativeTimeStrip(
            targetInstant = targetInstant,
            nowProvider = nowProvider,
            locale = locale,
            textColor = textColor,
            iconTint = iconTint,
            dividerColor = dividerColor,
        )
    }
}

@Composable
fun PrayerRelativeTimeStrip(
    targetInstant: Instant,
    nowProvider: () -> Instant,
    locale: Locale,
    textColor: Color,
    iconTint: Color,
    dividerColor: Color,
    modifier: Modifier = Modifier,
) {
    val relativeTime = resolvePrayerRelativeTime(
        targetInstant = targetInstant,
        now = nowProvider(),
    )
    val formattedText = rememberFormattedPrayerRelativeTime(
        relativeTime = relativeTime,
        locale = locale,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = dividerColor,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formattedText,
                style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "Upcoming - Light", showBackground = true)
@Composable
private fun PrayerRelativeTimeStripUpcomingPreview() {
    val now = Instant.parse("2026-12-12T09:00:00Z")
    PrayerTimesTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
            PrayerRelativeTimeStrip(
                targetInstant = now.plusSeconds((2 * 3600) + (15 * 60)),
                nowProvider = { now },
                locale = Locale.US,
                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                dividerColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f),
            )
        }
    }
}

@Preview(name = "Passed - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PrayerRelativeTimeStripPassedDarkPreview() {
    val now = Instant.parse("2026-12-12T09:00:00Z")
    PrayerTimesTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            PrayerRelativeTimeStrip(
                targetInstant = now.minusSeconds(45 * 60),
                nowProvider = { now },
                locale = Locale.US,
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconTint = MaterialTheme.colorScheme.primary,
                dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@Preview(name = "Arabic RTL", locale = "ar", showBackground = true)
@Composable
private fun PrayerRelativeTimeStripArabicPreview() {
    val now = Instant.parse("2026-12-12T09:00:00Z")
    PrayerTimesTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            PrayerRelativeTimeStrip(
                targetInstant = now.plusSeconds(3600 + 25 * 60),
                nowProvider = { now },
                locale = Locale.forLanguageTag("ar"),
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconTint = MaterialTheme.colorScheme.primary,
                dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}
