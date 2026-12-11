package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.graphics.ColorProducer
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
import com.kbseyam.prayertimes.core.ui.prayer.getTimeFormatterBundle
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun AnimatedTimeRow(
    localTime: LocalTime,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    countDown: Boolean? = null,
    locale: Locale = LocalConfiguration.current.locales[0],
    colorProducer: ColorProducer? = null,
) {
    val displayTime = localTime.truncatedTo(ChronoUnit.MINUTES)
    val effectiveCountDown = countDown ?: rememberIsCountingDown(displayTime)

    val tabularStyle = style.withTabularFigures()
    val formatterBundle = remember(locale) { getTimeFormatterBundle(locale) }
    val timeParts = remember(displayTime, use24HourFormat, formatterBundle) {
        formatterBundle.formatParts(displayTime, use24HourFormat)
    }

    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = timeParts.accessible
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberDigitRow(
                    numberString = timeParts.hours,
                    style = tabularStyle,
                    color = color,
                    countDown = effectiveCountDown,
                    colorProducer = colorProducer,
                )
                val separatorText = stringResource(R.string.time_separator)
                if (colorProducer != null) {
                    BasicText(
                        text = separatorText,
                        style = tabularStyle,
                        color = colorProducer,
                        maxLines = 1,
                        softWrap = false,
                    )
                } else {
                    Text(
                        text = separatorText,
                        style = tabularStyle,
                        color = color,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                NumberDigitRow(
                    numberString = timeParts.minutes,
                    style = tabularStyle,
                    color = color,
                    countDown = effectiveCountDown,
                    colorProducer = colorProducer,
                )
            }
        }
        if (timeParts.period.isNotEmpty()) {
            Spacer(modifier = Modifier.width(4.dp))
            AnimatedRollingText(
                text = timeParts.period,
                style = tabularStyle,
                color = color,
                countDown = effectiveCountDown,
                overflow = TextOverflow.Ellipsis,
                label = "TimePeriodAnimation",
                colorProducer = colorProducer,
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
