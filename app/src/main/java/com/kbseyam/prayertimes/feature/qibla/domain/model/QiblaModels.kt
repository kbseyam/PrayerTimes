package com.kbseyam.prayertimes.feature.qibla.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class QiblaInfo(
    val bearingDegrees: Double,
    val declinationDegrees: Float,
    val isAtKaaba: Boolean,
)

enum class CompassAccuracy {
    HIGH,
    MEDIUM,
    LOW,
    UNRELIABLE,
    UNAVAILABLE,
}

@Immutable
data class CompassReading(
    val trueAzimuthDegrees: Float,
    val accuracy: CompassAccuracy,
)
