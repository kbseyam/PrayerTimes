package com.kbseyam.prayertimes.feature.qibla.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.extendedColors
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val ALIGNMENT_THRESHOLD_DEGREES = 3.0f

private class AlignmentHapticTracker(
    var wasAligned: Boolean = false,
)

@Composable
fun QiblaCompassDial(
    qiblaInfo: QiblaInfo,
    hasCompassSensor: Boolean,
    azimuthDegrees: StateFlow<Float>,
    modifier: Modifier = Modifier,
) {
    val rawAzimuthState = azimuthDegrees.collectAsStateWithLifecycle()

    val isAlignedState = remember(hasCompassSensor, qiblaInfo.isAtKaaba, qiblaInfo.bearingDegrees) {
        computedStateOf {
            if (hasCompassSensor && !qiblaInfo.isAtKaaba) {
                abs(shortestSignedDeltaDegrees(rawAzimuthState.value, qiblaInfo.bearingDegrees)) <=
                    ALIGNMENT_THRESHOLD_DEGREES
            } else {
                false
            }
        }
    }
    val isAligned = isAlignedState.value

    val statusState = remember(hasCompassSensor, qiblaInfo.isAtKaaba, qiblaInfo.bearingDegrees) {
        computedStateOf {
            when {
                qiblaInfo.isAtKaaba -> DialStatus.AT_KAABA
                !hasCompassSensor -> DialStatus.STATIC_BEARING
                isAlignedState.value -> DialStatus.ALIGNED
                shortestSignedDeltaDegrees(rawAzimuthState.value, qiblaInfo.bearingDegrees) > 0f ->
                    DialStatus.TURN_RIGHT
                else -> DialStatus.TURN_LEFT
            }
        }
    }
    val statusProvider = remember(statusState) { { statusState.value } }

    val initialAzimuth = remember(hasCompassSensor, qiblaInfo.isAtKaaba) {
        if (hasCompassSensor && !qiblaInfo.isAtKaaba) azimuthDegrees.value else 0f
    }
    val animatedAzimuthState = remember { mutableFloatStateOf(initialAzimuth) }
    val azimuthSpringSpec = remember {
        FloatSpringSpec(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
            visibilityThreshold = 0.01f,
        )
    }
    LaunchedEffect(azimuthDegrees, hasCompassSensor, qiblaInfo.isAtKaaba) {
        if (!hasCompassSensor || qiblaInfo.isAtKaaba) {
            animatedAzimuthState.floatValue = 0f
            return@LaunchedEffect
        }

        var currentValue = animatedAzimuthState.floatValue
        var currentVelocity = 0f
        var targetValue = currentValue

        while (isActive) {
            val latestRaw = azimuthDegrees.value
            val initialDelta = wrapAngleDelta(targetValue, latestRaw)
            if (abs(initialDelta) > 0.01f) {
                targetValue += initialDelta
            } else if ((abs(targetValue - currentValue) <= 0.01f) && (abs(currentVelocity) <= 0.1f)) {
                val nextRaw = azimuthDegrees.first { raw ->
                    abs(wrapAngleDelta(targetValue, raw)) > 0.01f
                }
                targetValue += wrapAngleDelta(targetValue, nextRaw)
            }

            var lastFrameNanos = AnimationConstants.UnspecifiedTime
            while (isActive) {
                val settled = withFrameNanos { frameTimeNanos ->
                    val rawNow = azimuthDegrees.value
                    val frameDelta = wrapAngleDelta(targetValue, rawNow)
                    if (abs(frameDelta) > 0.001f) {
                        targetValue += frameDelta
                    }

                    val dtNanos = if (lastFrameNanos == AnimationConstants.UnspecifiedTime) {
                        16_666_667L
                    } else {
                        (frameTimeNanos - lastFrameNanos).coerceIn(1L, 64_000_000L)
                    }
                    lastFrameNanos = frameTimeNanos

                    val remaining = targetValue - currentValue
                    if ((abs(remaining) <= 0.01f) && (abs(currentVelocity) <= 0.1f)) {
                        currentValue = targetValue
                        currentVelocity = 0f
                        animatedAzimuthState.floatValue = targetValue
                        true
                    } else {
                        val nextVal = azimuthSpringSpec.getValueFromNanos(
                            playTimeNanos = dtNanos,
                            initialValue = currentValue,
                            targetValue = targetValue,
                            initialVelocity = currentVelocity,
                        )
                        val nextVel = azimuthSpringSpec.getVelocityFromNanos(
                            playTimeNanos = dtNanos,
                            initialValue = currentValue,
                            targetValue = targetValue,
                            initialVelocity = currentVelocity,
                        )
                        currentValue = nextVal
                        currentVelocity = nextVel
                        animatedAzimuthState.floatValue = nextVal
                        false
                    }
                }
                if (settled) break
            }
        }
    }

    val hapticFeedback = LocalHapticFeedback.current
    val alignmentTracker = remember { AlignmentHapticTracker() }
    LaunchedEffect(isAligned) {
        if (isAligned && !alignmentTracker.wasAligned) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        alignmentTracker.wasAligned = isAligned
    }

    val isHighlighted = isAligned || qiblaInfo.isAtKaaba

    val pillScaleState = animateFloatAsState(
        targetValue = if (isHighlighted) 1.06f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "StatusPillScale",
    )
    val pillShadowElevationState = animateDpAsState(
        targetValue = if (isHighlighted) 4.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "StatusPillElevation",
    )

    val pillContainerColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.success
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "StatusPillContainerColor",
    )
    val pillContentColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccess
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "StatusPillContentColor",
    )

    val dialContainerColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.successContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialContainerColor",
    )
    val dialBorderWidthState = animateDpAsState(
        targetValue = if (isHighlighted) 4.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialBorderWidth",
    )
    val dialBorderColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.success
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialBorderColor",
    )

    val qiblaAccentColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.success
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "QiblaAccentColor",
    )

    val qiblaOnAccentColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccess
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "QiblaOnAccentColor",
    )

    val dialA11y = stringResource(R.string.qibla_compass_dial_a11y)

    val northLabel = stringResource(R.string.qibla_cardinal_n)
    val eastLabel = stringResource(R.string.qibla_cardinal_e)
    val southLabel = stringResource(R.string.qibla_cardinal_s)
    val westLabel = stringResource(R.string.qibla_cardinal_w)

    val textMeasurer = rememberTextMeasurer()
    val cardinalStyle = MaterialTheme.typography.labelLarge
    val northLayout = remember(textMeasurer, northLabel, cardinalStyle) {
        textMeasurer.measure(text = northLabel, style = cardinalStyle)
    }
    val eastLayout = remember(textMeasurer, eastLabel, cardinalStyle) {
        textMeasurer.measure(text = eastLabel, style = cardinalStyle)
    }
    val southLayout = remember(textMeasurer, southLabel, cardinalStyle) {
        textMeasurer.measure(text = southLabel, style = cardinalStyle)
    }
    val westLayout = remember(textMeasurer, westLabel, cardinalStyle) {
        textMeasurer.measure(text = westLabel, style = cardinalStyle)
    }

    val northColor = MaterialTheme.colorScheme.error
    val cardinalColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccessContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialCardinalColor",
    )
    val tickMinorColorState = animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccessContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialTickMinorColor",
    )
    val surfaceHubColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Alignment & Turn Direction Pill
        CompassStatusPill(
            statusProvider = statusProvider,
            pillScaleState = pillScaleState,
            pillShadowElevationState = pillShadowElevationState,
            pillContainerColorState = pillContainerColorState,
            pillContentColorState = pillContentColorState,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Stationary Top Reference Notch (Phone forward axis)
        if (!qiblaInfo.isAtKaaba && hasCompassSensor) {
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = 12.dp)
                    .drawWithCache {
                        val notchPath = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        onDrawBehind {
                            drawPath(
                                path = notchPath,
                                color = qiblaAccentColorState.value,
                            )
                        }
                    },
            )
            Spacer(modifier = Modifier.height(4.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Compass Dial
        Box(
            modifier = Modifier
                .sizeIn(maxWidth = 312.dp, maxHeight = 312.dp)
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .drawWithCache {
                    val stroke2Px = 2.dp.toPx()
                    val stroke4Px = 4.dp.toPx()
                    val stroke2 = Stroke(width = stroke2Px)
                    val stroke4 = Stroke(width = stroke4Px)
                    val radius2 = (size.minDimension - stroke2Px) / 2f
                    val radius4 = (size.minDimension - stroke4Px) / 2f
                    onDrawBehind {
                        drawCircle(color = dialContainerColorState.value)
                        val strokePx = dialBorderWidthState.value.toPx()
                        if (strokePx > 0f) {
                            val borderRadius = when (strokePx) {
                                stroke2Px -> radius2
                                stroke4Px -> radius4
                                else -> (size.minDimension - strokePx) / 2f
                            }
                            val borderStroke = when (strokePx) {
                                stroke2Px -> stroke2
                                stroke4Px -> stroke4
                                else -> Stroke(width = strokePx)
                            }
                            drawCircle(
                                color = dialBorderColorState.value,
                                radius = borderRadius,
                                style = borderStroke,
                            )
                        }
                    }
                }
                .semantics { contentDescription = dialA11y },
        ) {
            if (qiblaInfo.isAtKaaba) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.extendedColors.success,
                        contentColor = MaterialTheme.extendedColors.onSuccess,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = stringResource(R.string.qibla_kaaba_icon_desc),
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.qibla_at_kaaba_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.extendedColors.onSuccessContainer,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.qibla_at_kaaba_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.extendedColors.onSuccessContainer,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val bearingDegrees = qiblaInfo.bearingDegrees.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f
                            val innerRingRadius = radius * 0.62f
                            val innerRingStroke = Stroke(width = 1.5.dp.toPx())
                            val arcTopLeft = Offset(
                                center.x - (radius * 0.88f),
                                center.y - (radius * 0.88f),
                            )
                            val arcSize = Size(radius * 1.76f, radius * 1.76f)
                            val cardinalRadius = radius * 0.72f

                            val cardinalStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            val majorStroke = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round)
                            val minorStroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)

                            val northTickPath = Path()
                            val cardinalTicksPath = Path()
                            val majorTicksPath = Path()
                            val minorTicksPath = Path()
                            val outerR = radius * 0.94f
                            for (deg in 0 until 360 step 5) {
                                val isMajor = deg % 30 == 0
                                val isCardinal = deg % 90 == 0
                                val innerR = when {
                                    isCardinal -> radius * 0.82f
                                    isMajor -> radius * 0.86f
                                    else -> radius * 0.90f
                                }
                                val angleRad = Math.toRadians((deg - 90).toDouble())
                                val cosA = cos(angleRad).toFloat()
                                val sinA = sin(angleRad).toFloat()
                                val targetPath = when {
                                    deg == 0 -> northTickPath
                                    isCardinal -> cardinalTicksPath
                                    isMajor -> majorTicksPath
                                    else -> minorTicksPath
                                }
                                targetPath.moveTo(center.x + innerR * cosA, center.y + innerR * sinA)
                                targetPath.lineTo(center.x + outerR * cosA, center.y + outerR * sinA)
                            }

                            val needleTipY = center.y - radius * 0.62f
                            val needleTailY = center.y + radius * 0.24f
                            val halfWidth = 6.dp.toPx()

                            val tailPath = Path().apply {
                                moveTo(center.x, needleTailY)
                                lineTo(center.x - halfWidth * 0.7f, center.y)
                                lineTo(center.x + halfWidth * 0.7f, center.y)
                                close()
                            }
                            val forwardPath = Path().apply {
                                moveTo(center.x, needleTipY)
                                lineTo(center.x - halfWidth, center.y)
                                lineTo(center.x + halfWidth, center.y)
                                close()
                            }

                            val kaabaCenter = Offset(center.x, center.y - radius * 0.74f)
                            val badgeRadius = 16.dp.toPx()
                            val kaabaSizePx = badgeRadius * 1.05f
                            val kaabaHalf = kaabaSizePx / 2f
                            val kaabaTopLeft = Offset(
                                kaabaCenter.x - kaabaHalf,
                                kaabaCenter.y - kaabaHalf,
                            )
                            val kaabaSize = Size(kaabaSizePx, kaabaSizePx)
                            val kaabaCornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            val bandInset = 1.5.dp.toPx()
                            val bandTopLeft = Offset(
                                kaabaTopLeft.x + bandInset,
                                kaabaTopLeft.y + kaabaSizePx * 0.24f,
                            )
                            val bandSize = Size(
                                kaabaSizePx - (bandInset * 2f),
                                kaabaSizePx * 0.14f,
                            )

                            val hubOuterRadius = 12.dp.toPx()
                            val hubInnerRadius = 6.dp.toPx()

                            onDrawBehind {
                                val currentAzimuth = animatedAzimuthState.floatValue
                                val dialRotation = -currentAzimuth
                                val qiblaRelativeAngle = bearingDegrees - currentAzimuth
                                val accentColor = qiblaAccentColorState.value
                                val onAccentColor = qiblaOnAccentColorState.value
                                val cardinalColor = cardinalColorState.value
                                val tickMinorColor = tickMinorColorState.value
                                val innerRingColor = tickMinorColor.copy(alpha = 0.4f)
                                val alignedNow = isAlignedState.value

                                // Concentric inner guide ring
                                drawCircle(
                                    color = innerRingColor,
                                    radius = innerRingRadius,
                                    center = center,
                                    style = innerRingStroke,
                                )

                                // Qibla alignment cone
                                drawArc(
                                    color = accentColor.copy(alpha = if (alignedNow) 0.22f else 0.12f),
                                    startAngle = qiblaRelativeAngle - 90f - 14f,
                                    sweepAngle = 28f,
                                    useCenter = true,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                )

                                // Rotating degree ticks
                                rotate(degrees = dialRotation, pivot = center) {
                                    drawPath(
                                        path = minorTicksPath,
                                        color = tickMinorColor,
                                        style = minorStroke,
                                    )
                                    drawPath(
                                        path = majorTicksPath,
                                        color = cardinalColor,
                                        style = majorStroke,
                                    )
                                    drawPath(
                                        path = cardinalTicksPath,
                                        color = cardinalColor,
                                        style = cardinalStroke,
                                    )
                                    drawPath(
                                        path = northTickPath,
                                        color = northColor,
                                        style = cardinalStroke,
                                    )
                                }

                                // Upright Cardinal Labels orbiting the dial
                                drawCardinalLabel(
                                    textLayout = northLayout,
                                    angleDegrees = 0f + dialRotation,
                                    radius = cardinalRadius,
                                    center = center,
                                    color = northColor,
                                )
                                drawCardinalLabel(
                                    textLayout = eastLayout,
                                    angleDegrees = 90f + dialRotation,
                                    radius = cardinalRadius,
                                    center = center,
                                    color = cardinalColor,
                                )
                                drawCardinalLabel(
                                    textLayout = southLayout,
                                    angleDegrees = 180f + dialRotation,
                                    radius = cardinalRadius,
                                    center = center,
                                    color = cardinalColor,
                                )
                                drawCardinalLabel(
                                    textLayout = westLayout,
                                    angleDegrees = 270f + dialRotation,
                                    radius = cardinalRadius,
                                    center = center,
                                    color = cardinalColor,
                                )

                                // Qibla Needle + Kaaba Marker
                                rotate(degrees = qiblaRelativeAngle, pivot = center) {
                                    drawPath(
                                        path = tailPath,
                                        color = tickMinorColor,
                                    )
                                    drawPath(
                                        path = forwardPath,
                                        color = accentColor,
                                    )
                                    drawCircle(
                                        color = accentColor,
                                        radius = badgeRadius,
                                        center = kaabaCenter,
                                    )
                                    drawRoundRect(
                                        color = onAccentColor,
                                        topLeft = kaabaTopLeft,
                                        size = kaabaSize,
                                        cornerRadius = kaabaCornerRadius,
                                    )
                                    drawRect(
                                        color = accentColor,
                                        topLeft = bandTopLeft,
                                        size = bandSize,
                                    )
                                }

                                // Center hub
                                drawCircle(
                                    color = surfaceHubColor,
                                    radius = hubOuterRadius,
                                    center = center,
                                )
                                drawCircle(
                                    color = accentColor,
                                    radius = hubInnerRadius,
                                    center = center,
                                )
                            }
                        },
                )
            }
        }

        if (!hasCompassSensor && !qiblaInfo.isAtKaaba) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.qibla_no_sensor_desc),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun CompassStatusPill(
    statusProvider: () -> DialStatus,
    pillScaleState: State<Float>,
    pillShadowElevationState: State<Dp>,
    pillContainerColorState: State<Color>,
    pillContentColorState: State<Color>,
) {
    val currentStatus = statusProvider()
    Box(
        modifier = Modifier
            .graphicsLayer {
                val scale = pillScaleState.value
                scaleX = scale
                scaleY = scale
                shadowElevation = pillShadowElevationState.value.toPx()
                shape = CircleShape
                clip = true
            }
            .drawBehind {
                drawRect(pillContainerColorState.value)
            },
    ) {
        AnimatedContent(
            targetState = currentStatus,
            transitionSpec = {
                fadeIn(spring(stiffness = Spring.StiffnessMedium))
                    .togetherWith(fadeOut(spring(stiffness = Spring.StiffnessMedium)))
            },
            label = "CompassStatusPillAnimation",
        ) { state ->
            val isStateHighlighted = (state == DialStatus.ALIGNED) || (state == DialStatus.AT_KAABA)
            Row(
                modifier = Modifier.padding(
                    horizontal = if (isStateHighlighted) 24.dp else 16.dp,
                    vertical = if (isStateHighlighted) 12.dp else 8.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                // Physical turn directions (clockwise / counter-clockwise) must not mirror in RTL
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Icon(
                        painter = rememberVectorPainter(
                            image = when (state) {
                                DialStatus.AT_KAABA -> Icons.Rounded.Mosque
                                DialStatus.ALIGNED -> Icons.Rounded.CheckCircle
                                DialStatus.TURN_RIGHT -> Icons.AutoMirrored.Rounded.RotateRight
                                DialStatus.TURN_LEFT -> Icons.AutoMirrored.Rounded.RotateLeft
                                DialStatus.STATIC_BEARING -> Icons.Rounded.Explore
                            },
                        ),
                        tint = { pillContentColorState.value },
                        contentDescription = null,
                        modifier = Modifier.size(if (isStateHighlighted) 24.dp else 16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BasicText(
                    text = when (state) {
                        DialStatus.AT_KAABA -> stringResource(R.string.qibla_at_kaaba_title)
                        DialStatus.STATIC_BEARING -> stringResource(R.string.qibla_static_bearing_status)
                        DialStatus.ALIGNED -> stringResource(R.string.qibla_aligned_status)
                        DialStatus.TURN_RIGHT -> stringResource(R.string.qibla_turn_right)
                        DialStatus.TURN_LEFT -> stringResource(R.string.qibla_turn_left)
                    },
                    style = if (isStateHighlighted) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = { pillContentColorState.value },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun wrapAngleDelta(fromDegrees: Float, toDegrees: Float): Float {
    var delta = (toDegrees - fromDegrees) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}

private fun DrawScope.drawCardinalLabel(
    textLayout: TextLayoutResult,
    angleDegrees: Float,
    radius: Float,
    center: Offset,
    color: Color,
) {
    val rad = Math.toRadians((angleDegrees - 90f).toDouble())
    val x = center.x + radius * cos(rad).toFloat() - textLayout.size.width / 2f
    val y = center.y + radius * sin(rad).toFloat() - textLayout.size.height / 2f
    drawText(
        textLayoutResult = textLayout,
        color = color,
        topLeft = Offset(x, y),
    )
}

private enum class DialStatus {
    AT_KAABA,
    STATIC_BEARING,
    ALIGNED,
    TURN_RIGHT,
    TURN_LEFT,
}

private val previewQiblaInfo = QiblaInfo(
    bearingDegrees = 138.4,
    declinationDegrees = 3.4f,
    isAtKaaba = false,
)

@Preview(name = "Light Theme - Aligned", showBackground = true)
@Composable
private fun QiblaCompassDialAlignedPreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            QiblaCompassDial(
                qiblaInfo = previewQiblaInfo,
                hasCompassSensor = true,
                azimuthDegrees = MutableStateFlow(138.0f),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme - Turn Right", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QiblaCompassDialDarkPreview() {
    PrayerTimesTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            QiblaCompassDial(
                qiblaInfo = previewQiblaInfo,
                hasCompassSensor = true,
                azimuthDegrees = MutableStateFlow(45.0f),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "No Compass Sensor", showBackground = true)
@Composable
private fun QiblaCompassDialNoSensorPreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            QiblaCompassDial(
                qiblaInfo = previewQiblaInfo,
                hasCompassSensor = false,
                azimuthDegrees = MutableStateFlow(0f),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "At Kaaba", showBackground = true)
@Composable
private fun QiblaCompassDialAtKaabaPreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            QiblaCompassDial(
                qiblaInfo = previewQiblaInfo.copy(isAtKaaba = true),
                hasCompassSensor = true,
                azimuthDegrees = MutableStateFlow(0f),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Preview(name = "Arabic RTL - Turn Right", showBackground = true, locale = "ar")
@Composable
private fun QiblaCompassDialArabicRtlPreview() {
    PrayerTimesTheme(dynamicColor = false) {
        Surface {
            QiblaCompassDial(
                qiblaInfo = previewQiblaInfo,
                hasCompassSensor = true,
                azimuthDegrees = MutableStateFlow(45.0f),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
