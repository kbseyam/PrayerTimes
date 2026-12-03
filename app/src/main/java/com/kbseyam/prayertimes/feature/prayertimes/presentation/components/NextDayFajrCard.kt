package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import java.time.Instant
import java.time.LocalTime

@Composable
fun NextDayFajrCard(
    fajrItem: PrayerItem,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { configuration.locales[0] }
    val formattedTime = remember(fajrItem.localTime, use24HourFormat, activeLocale) {
        formatLocalTime(fajrItem.localTime, use24HourFormat, activeLocale)
    }
    val timeTextStyle = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
    val subtleContainerColor = lerp(
        start = MaterialTheme.colorScheme.background,
        stop = MaterialTheme.colorScheme.surfaceContainerLow,
        fraction = 0.45f,
    )

    Card(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = subtleContainerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = getPrayerIcon(PrayerType.FAJR),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.prayer_fajr),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.tomorrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedContent(
                targetState = formattedTime,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(180)) + slideInVertically(animationSpec = tween(180)) { height -> height / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(120)) + slideOutVertically(animationSpec = tween(120)) { height -> -height / 2 },
                        )
                },
                label = "NextDayFajrTimeAnimation",
            ) { timeText ->
                Text(
                    text = timeText,
                    style = timeTextStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val previewNextDayFajrItem = PrayerItem(
    type = PrayerType.FAJR,
    instant = Instant.now(),
    localTime = LocalTime.of(5, 1),
    isCurrent = false,
    isNext = false,
)

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun NextDayFajrCardPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NextDayFajrCard(
                fajrItem = previewNextDayFajrItem,
                use24HourFormat = false,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NextDayFajrCardPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NextDayFajrCard(
                fajrItem = previewNextDayFajrItem,
                use24HourFormat = false,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun NextDayFajrCardPreviewFontScaled() {
    PrayerTimesTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            NextDayFajrCard(
                fajrItem = previewNextDayFajrItem,
                use24HourFormat = true,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
