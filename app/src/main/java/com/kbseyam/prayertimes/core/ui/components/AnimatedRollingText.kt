package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

// Material 3 Expressive spring physics (fast spatial + fast effects)
val ExpressiveRollSlideSpec = spring(
    dampingRatio = 0.8f,
    stiffness = 800.0f,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

val ExpressiveRollFadeSpec = spring<Float>(
    dampingRatio = 1.0f,
    stiffness = 3800.0f,
)

fun verticalRollTransitionSpec(
    direction: Int = 1,
    slideFraction: Int = 3,
): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(animationSpec = ExpressiveRollFadeSpec) +
        slideInVertically(animationSpec = ExpressiveRollSlideSpec) { height -> direction * (height / slideFraction) },
    initialContentExit = fadeOut(animationSpec = ExpressiveRollFadeSpec) +
        slideOutVertically(animationSpec = ExpressiveRollSlideSpec) { height -> -direction * (height / slideFraction) },
    sizeTransform = SizeTransform(clip = false),
)

@Composable
fun <T : Comparable<T>> rememberIsCountingDown(value: T): Boolean? {
    val tracker = remember { DirectionTracker(value) }
    val isCountingDown = if (value != tracker.lastValue) {
        value < tracker.lastValue
    } else {
        tracker.countDown
    }
    SideEffect(value) {
        if (value != tracker.lastValue) {
            tracker.countDown = isCountingDown
            tracker.lastValue = value
        }
    }
    return isCountingDown
}

private class DirectionTracker<T>(
    var lastValue: T,
    var countDown: Boolean? = null,
)

@Composable
fun AnimatedRollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    countDown: Boolean? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = false,
    label: String = "AnimatedRollingText",
    colorProducer: ColorProducer? = null,
) {
    val direction = if (countDown == true) -1 else 1

    AnimatedContent(
        targetState = text,
        transitionSpec = {
            verticalRollTransitionSpec(direction = direction)
        },
        label = label,
        modifier = modifier.clipToBounds(),
    ) { targetText ->
        if (colorProducer != null) {
            val resolvedStyle = if (textAlign != null) style.copy(textAlign = textAlign) else style
            BasicText(
                text = targetText,
                style = resolvedStyle,
                color = colorProducer,
                maxLines = maxLines,
                overflow = overflow,
                softWrap = softWrap,
            )
        } else {
            Text(
                text = targetText,
                style = style,
                color = color,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = overflow,
                softWrap = softWrap,
            )
        }
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun AnimatedRollingTextLightPreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            AnimatedRollingText(
                text = "Friday",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AnimatedRollingTextDarkPreview() {
    PrayerTimesTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            AnimatedRollingText(
                text = "Friday",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Font Scale 1.5x", showBackground = true, fontScale = 1.5f)
@Composable
private fun AnimatedRollingTextFontScalePreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            AnimatedRollingText(
                text = "December",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
