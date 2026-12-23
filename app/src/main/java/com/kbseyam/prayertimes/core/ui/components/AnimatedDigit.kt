package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures

@Composable
fun NumberDigitRow(
    numberString: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = Color.Unspecified,
    countDown: Boolean? = null,
    colorProducer: ColorProducer? = null,
) {
    val tabularStyle = style.withTabularFigures()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.clearAndSetSemantics {
                contentDescription = numberString
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            numberString.forEachIndexed { index, char ->
                key(numberString.length - 1 - index) {
                    AnimatedDigit(
                        char = char,
                        style = tabularStyle,
                        color = color,
                        countDown = countDown,
                        colorProducer = colorProducer,
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedDigit(
    char: Char,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = Color.Unspecified,
    countDown: Boolean? = null,
    colorProducer: ColorProducer? = null,
) {
    val tabularStyle = style.withTabularFigures()
    val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    AnimatedContent(
        targetState = char,
        transitionSpec = {
            val direction = when {
                countDown == true -> -1
                countDown == false -> 1
                initialState.isDigit() && targetState.isDigit() ->
                    if (targetState >= initialState) 1 else -1
                else -> 1
            }
            verticalRollTransitionSpec(
                slideSpec = slideSpec,
                fadeSpec = fadeSpec,
                direction = direction,
            )
        },
        label = "DigitAnimation",
        modifier = modifier.clipToBounds(),
    ) { c ->
        if (colorProducer != null) {
            BasicText(
                text = c.toString(),
                style = tabularStyle,
                color = colorProducer,
                maxLines = 1,
                softWrap = false,
            )
        } else {
            Text(
                text = c.toString(),
                style = tabularStyle,
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun NumberDigitRowLightPreview() {
    PrayerTimesTheme {
        Surface {
            NumberDigitRow(
                numberString = "0432",
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NumberDigitRowDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        Surface {
            NumberDigitRow(
                numberString = "0432",
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun NumberDigitRowFontScalePreview() {
    PrayerTimesTheme {
        Surface {
            NumberDigitRow(
                numberString = "15",
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

