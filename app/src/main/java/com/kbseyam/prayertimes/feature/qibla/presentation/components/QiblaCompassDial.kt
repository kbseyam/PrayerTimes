package com.kbseyam.prayertimes.feature.qibla.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.extendedColors
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val ALIGNMENT_THRESHOLD_DEGREES = 3.0f

@Composable
fun QiblaCompassDial(
    qiblaInfo: QiblaInfo,
    hasCompassSensor: Boolean,
    azimuthDegrees: StateFlow<Float>,
    modifier: Modifier = Modifier,
) {
    val rawAzimuth by azimuthDegrees.collectAsStateWithLifecycle()
    val effectiveAzimuth = if (hasCompassSensor && !qiblaInfo.isAtKaaba) rawAzimuth else 0f

    // Maintain continuous unwrapped angle so crossing 0°/360° rotates via shortest path
    var unwrappedAzimuth by remember { mutableFloatStateOf(effectiveAzimuth) }
    val delta = remember(effectiveAzimuth) {
        (((effectiveAzimuth - (unwrappedAzimuth % 360f)) + 540f) % 360f) - 180f
    }
    LaunchedEffect(effectiveAzimuth) {
        unwrappedAzimuth += delta
    }

    val animatedAzimuth by animateFloatAsState(
        targetValue = unwrappedAzimuth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "CompassAzimuthAnimation",
    )

    val signedDeltaToQibla = if (hasCompassSensor && !qiblaInfo.isAtKaaba) {
        shortestSignedDeltaDegrees(effectiveAzimuth, qiblaInfo.bearingDegrees)
    } else {
        0f
    }
    val isAligned = (hasCompassSensor && !qiblaInfo.isAtKaaba) &&
        (abs(signedDeltaToQibla) <= ALIGNMENT_THRESHOLD_DEGREES)

    val hapticFeedback = LocalHapticFeedback.current
    var wasAligned by rememberSaveable { mutableStateOf(value = false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val isHighlighted = isAligned || qiblaInfo.isAtKaaba

    val pillScale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.06f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "StatusPillScale",
    )
    val pillShadowElevation by animateDpAsState(
        targetValue = if (isHighlighted) 4.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "StatusPillElevation",
    )

    val pillContainerColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.success
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "StatusPillContainerColor",
    )
    val pillContentColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccess
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "StatusPillContentColor",
    )

    val dialContainerColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.successContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialContainerColor",
    )
    val dialBorderWidth by animateDpAsState(
        targetValue = if (isHighlighted) 4.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialBorderWidth",
    )
    val dialBorderColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.success
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialBorderColor",
    )

    val qiblaAccentColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.success
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "QiblaAccentColor",
    )

    val qiblaOnAccentColor by animateColorAsState(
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
    val northColor = MaterialTheme.colorScheme.error
    val cardinalColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccessContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialCardinalColor",
    )
    val tickMajorColor = cardinalColor
    val tickMinorColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.extendedColors.onSuccessContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DialTickMinorColor",
    )
    val innerRingColor = tickMinorColor.copy(alpha = 0.4f)
    val surfaceHubColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Alignment & Turn Direction Pill
        Surface(
            modifier = Modifier.graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            },
            shape = CircleShape,
            color = pillContainerColor,
            contentColor = pillContentColor,
            shadowElevation = pillShadowElevation,
        ) {
            val statusState = when {
                qiblaInfo.isAtKaaba -> DialStatus.AT_KAABA
                !hasCompassSensor -> DialStatus.STATIC_BEARING
                isAligned -> DialStatus.ALIGNED
                signedDeltaToQibla > 0f -> DialStatus.TURN_RIGHT
                else -> DialStatus.TURN_LEFT
            }
            AnimatedContent(
                targetState = statusState,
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
                            imageVector = when (state) {
                                DialStatus.AT_KAABA -> Icons.Rounded.Mosque
                                DialStatus.ALIGNED -> Icons.Rounded.CheckCircle
                                DialStatus.TURN_RIGHT -> Icons.AutoMirrored.Rounded.RotateRight
                                DialStatus.TURN_LEFT -> Icons.AutoMirrored.Rounded.RotateLeft
                                DialStatus.STATIC_BEARING -> Icons.Rounded.Explore
                            },
                            contentDescription = null,
                            modifier = Modifier.size(if (isStateHighlighted) 24.dp else 16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Stationary Top Reference Notch (Phone forward axis)
        if (!qiblaInfo.isAtKaaba && hasCompassSensor) {
            Canvas(
                modifier = Modifier.size(width = 24.dp, height = 12.dp),
            ) {
                val notchPath = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(
                    path = notchPath,
                    color = qiblaAccentColor,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Compass Dial
        Surface(
            modifier = Modifier
                .sizeIn(maxWidth = 312.dp, maxHeight = 312.dp)
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .semantics { contentDescription = dialA11y },
            shape = CircleShape,
            color = dialContainerColor,
            border = BorderStroke(
                width = dialBorderWidth,
                color = dialBorderColor,
            ),
            tonalElevation = 2.dp,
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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f
                    val dialRotation = -animatedAzimuth
                    val qiblaRelativeAngle = qiblaInfo.bearingDegrees.toFloat() - animatedAzimuth

                    // Concentric inner guide ring
                    drawCircle(
                        color = innerRingColor,
                        radius = radius * 0.62f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    // Qibla alignment cone
                    drawArc(
                        color = qiblaAccentColor.copy(alpha = if (isAligned) 0.22f else 0.12f),
                        startAngle = qiblaRelativeAngle - 90f - 14f,
                        sweepAngle = 28f,
                        useCenter = true,
                        topLeft = Offset(center.x - (radius * 0.88f), center.y - (radius * 0.88f)),
                        size = Size(radius * 1.76f, radius * 1.76f),
                    )

                    // Rotating degree ticks
                    rotate(degrees = dialRotation, pivot = center) {
                        for (deg in 0 until 360 step 5) {
                            val isMajor = deg % 30 == 0
                            val isCardinal = deg % 90 == 0
                            val outerR = radius * 0.94f
                            val innerR = when {
                                isCardinal -> radius * 0.82f
                                isMajor -> radius * 0.86f
                                else -> radius * 0.90f
                            }
                            val angleRad = Math.toRadians((deg - 90).toDouble())
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            drawLine(
                                color = when {
                                    deg == 0 -> northColor
                                    isMajor -> tickMajorColor
                                    else -> tickMinorColor
                                },
                                start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                                end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                                strokeWidth = when {
                                    isCardinal -> 2.5.dp.toPx()
                                    isMajor -> 1.75.dp.toPx()
                                    else -> 1.dp.toPx()
                                },
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // Upright Cardinal Labels orbiting the dial
                    drawCardinalLabel(
                        textMeasurer = textMeasurer,
                        label = northLabel,
                        angleDegrees = 0f + dialRotation,
                        radius = radius * 0.72f,
                        center = center,
                        style = cardinalStyle,
                        color = northColor,
                    )
                    drawCardinalLabel(
                        textMeasurer = textMeasurer,
                        label = eastLabel,
                        angleDegrees = 90f + dialRotation,
                        radius = radius * 0.72f,
                        center = center,
                        style = cardinalStyle,
                        color = cardinalColor,
                    )
                    drawCardinalLabel(
                        textMeasurer = textMeasurer,
                        label = southLabel,
                        angleDegrees = 180f + dialRotation,
                        radius = radius * 0.72f,
                        center = center,
                        style = cardinalStyle,
                        color = cardinalColor,
                    )
                    drawCardinalLabel(
                        textMeasurer = textMeasurer,
                        label = westLabel,
                        angleDegrees = 270f + dialRotation,
                        radius = radius * 0.72f,
                        center = center,
                        style = cardinalStyle,
                        color = cardinalColor,
                    )

                    // Qibla Needle + Kaaba Marker
                    rotate(degrees = qiblaRelativeAngle, pivot = center) {
                        val needleTipY = center.y - radius * 0.62f
                        val needleTailY = center.y + radius * 0.24f
                        val halfWidth = 6.dp.toPx()

                        // Tail counter-needle
                        val tailPath = Path().apply {
                            moveTo(center.x, needleTailY)
                            lineTo(center.x - halfWidth * 0.7f, center.y)
                            lineTo(center.x + halfWidth * 0.7f, center.y)
                            close()
                        }
                        drawPath(
                            path = tailPath,
                            color = tickMinorColor,
                        )

                        // Forward Qibla pointer shaft
                        val forwardPath = Path().apply {
                            moveTo(center.x, needleTipY)
                            lineTo(center.x - halfWidth, center.y)
                            lineTo(center.x + halfWidth, center.y)
                            close()
                        }
                        drawPath(
                            path = forwardPath,
                            color = qiblaAccentColor,
                        )

                        // Kaaba badge at needle perimeter
                        val kaabaCenter = Offset(center.x, center.y - radius * 0.74f)
                        val badgeRadius = 16.dp.toPx()
                        drawCircle(
                            color = qiblaAccentColor,
                            radius = badgeRadius,
                            center = kaabaCenter,
                        )
                        drawKaabaGlyph(
                            center = kaabaCenter,
                            sizePx = badgeRadius * 1.05f,
                            cubeColor = qiblaOnAccentColor,
                            bandColor = qiblaAccentColor,
                        )
                    }

                    // Center hub
                    drawCircle(
                        color = surfaceHubColor,
                        radius = 12.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = qiblaAccentColor,
                        radius = 6.dp.toPx(),
                        center = center,
                    )
                }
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

private fun DrawScope.drawCardinalLabel(
    textMeasurer: TextMeasurer,
    label: String,
    angleDegrees: Float,
    radius: Float,
    center: Offset,
    style: TextStyle,
    color: androidx.compose.ui.graphics.Color,
) {
    val measured = textMeasurer.measure(text = label, style = style)
    val rad = Math.toRadians((angleDegrees - 90f).toDouble())
    val x = center.x + radius * cos(rad).toFloat() - measured.size.width / 2f
    val y = center.y + radius * sin(rad).toFloat() - measured.size.height / 2f
    drawText(
        textLayoutResult = measured,
        color = color,
        topLeft = Offset(x, y),
    )
}

private fun DrawScope.drawKaabaGlyph(
    center: Offset,
    sizePx: Float,
    cubeColor: androidx.compose.ui.graphics.Color,
    bandColor: androidx.compose.ui.graphics.Color,
) {
    val half = sizePx / 2f
    val topLeft = Offset(center.x - half, center.y - half)
    drawRoundRect(
        color = cubeColor,
        topLeft = topLeft,
        size = Size(sizePx, sizePx),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
    )
    // Kiswah horizontal band near top of the Kaaba cube
    drawRect(
        color = bandColor,
        topLeft = Offset(topLeft.x + 1.5.dp.toPx(), topLeft.y + sizePx * 0.24f),
        size = Size(sizePx - 3.dp.toPx(), sizePx * 0.14f),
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
