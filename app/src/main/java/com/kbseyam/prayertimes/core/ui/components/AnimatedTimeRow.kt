package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.temporal.ChronoUnit

@Composable
fun AnimatedTimeRow(
    localTime: LocalTime,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    countDown: Boolean? = null,
) {
    val displayTime = remember(localTime) { localTime.truncatedTo(ChronoUnit.MINUTES) }
    val autoCountDown = rememberIsCountingDown(displayTime)
    val effectiveCountDown = countDown ?: autoCountDown

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { configuration.locales[0] }
    val tabularStyle = style.withTabularFigures()

    val hoursPattern = if (use24HourFormat) "HH" else "hh"
    val hoursStr = remember(displayTime, hoursPattern, locale) {
        DateTimeFormatter.ofPattern(hoursPattern, locale)
            .withDecimalStyle(DecimalStyle.of(locale))
            .format(displayTime)
    }
    val minutesStr = remember(displayTime, locale) {
        DateTimeFormatter.ofPattern("mm", locale)
            .withDecimalStyle(DecimalStyle.of(locale))
            .format(displayTime)
    }
    val periodStr = remember(displayTime, use24HourFormat, locale) {
        if (use24HourFormat) {
            ""
        } else {
            DateTimeFormatter.ofPattern("a", locale)
                .withDecimalStyle(DecimalStyle.of(locale))
                .format(displayTime)
        }
    }
    val accessibleTime = remember(displayTime, use24HourFormat, locale) {
        val fullPattern = if (use24HourFormat) "HH:mm" else "hh:mm a"
        DateTimeFormatter.ofPattern(fullPattern, locale)
            .withDecimalStyle(DecimalStyle.of(locale))
            .format(displayTime)
    }

    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = accessibleTime
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberDigitRow(
                    numberString = hoursStr,
                    style = tabularStyle,
                    color = color,
                    countDown = effectiveCountDown,
                )
                Text(
                    text = stringResource(R.string.time_separator),
                    style = tabularStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                )
                NumberDigitRow(
                    numberString = minutesStr,
                    style = tabularStyle,
                    color = color,
                    countDown = effectiveCountDown,
                )
            }
        }
        if (periodStr.isNotEmpty()) {
            Spacer(modifier = Modifier.width(4.dp))
            AnimatedRollingText(
                text = periodStr,
                style = tabularStyle,
                color = color,
                countDown = effectiveCountDown,
                overflow = TextOverflow.Ellipsis,
                label = "TimePeriodAnimation",
            )
        }
    }
}

@Preview(name = "Light Theme - 12h", showBackground = true)
@Composable
private fun AnimatedTimeRowLightPreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            AnimatedTimeRow(
                localTime = LocalTime.of(15, 38),
                use24HourFormat = false,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme - 24h", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AnimatedTimeRowDarkPreview() {
    PrayerTimesTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            AnimatedTimeRow(
                localTime = LocalTime.of(15, 38),
                use24HourFormat = true,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun AnimatedTimeRowFontScalePreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            AnimatedTimeRow(
                localTime = LocalTime.of(5, 1),
                use24HourFormat = false,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
