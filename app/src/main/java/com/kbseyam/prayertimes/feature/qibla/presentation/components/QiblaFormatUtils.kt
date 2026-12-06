package com.kbseyam.prayertimes.feature.qibla.presentation.components

import androidx.annotation.StringRes
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy

@StringRes
fun CompassAccuracy.toLabelResId(): Int = when (this) {
    CompassAccuracy.HIGH -> R.string.qibla_accuracy_high
    CompassAccuracy.MEDIUM -> R.string.qibla_accuracy_medium
    CompassAccuracy.LOW -> R.string.qibla_accuracy_low
    CompassAccuracy.UNRELIABLE -> R.string.qibla_accuracy_unreliable
    CompassAccuracy.UNAVAILABLE -> R.string.qibla_accuracy_unavailable
}

/**
 * Computes the signed shortest angular delta from [currentAzimuth] to [targetBearing] in [-180, 180].
 * Positive means turn right (clockwise); negative means turn left (counter-clockwise).
 */
fun shortestSignedDeltaDegrees(currentAzimuth: Float, targetBearing: Double): Float {
    val diff = ((targetBearing - currentAzimuth + 540.0) % 360.0) - 180.0
    return diff.toFloat()
}
