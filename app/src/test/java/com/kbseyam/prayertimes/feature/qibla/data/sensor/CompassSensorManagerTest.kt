package com.kbseyam.prayertimes.feature.qibla.data.sensor

import android.hardware.SensorManager
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassSensorManagerTest {

    @Test
    fun normalizeDegrees_wrapsNegativeAndOverflowAnglesInto0To360Range() {
        assertEquals(0.0, CompassSensorManager.normalizeDegrees(0.0), 1e-6)
        assertEquals(0.0, CompassSensorManager.normalizeDegrees(360.0), 1e-6)
        assertEquals(10.0, CompassSensorManager.normalizeDegrees(370.0), 1e-6)
        assertEquals(345.0, CompassSensorManager.normalizeDegrees(-15.0), 1e-6)
        assertEquals(270.0, CompassSensorManager.normalizeDegrees(-450.0), 1e-6)
    }

    @Test
    fun smoothAzimuthStep_takesShortestCircularPathAcrossZeroWraparound() {
        val first = CompassSensorManager.smoothAzimuthStep(
            trueAzimuthDegrees = 359.0,
            hasPrevious = false,
            prevSin = 0.0,
            prevCos = 1.0,
        )
        assertEquals(359.0, first.azimuthDegrees, 0.01)

        // Next sample is 2° -> shortest path crosses 0° instead of swinging through 180°
        val second = CompassSensorManager.smoothAzimuthStep(
            trueAzimuthDegrees = 2.0,
            hasPrevious = true,
            prevSin = first.sin,
            prevCos = first.cos,
            alpha = 0.5,
        )
        assertTrue(
            "Expected smoothed angle near 0.5°, got ${second.azimuthDegrees}",
            second.azimuthDegrees < 3.0 || second.azimuthDegrees > 358.0,
        )
    }

    @Test
    fun smoothAzimuthStep_handles180ToMinus180EquivalentWrap() {
        val first = CompassSensorManager.smoothAzimuthStep(
            trueAzimuthDegrees = 179.0,
            hasPrevious = false,
            prevSin = 0.0,
            prevCos = 1.0,
        )
        val second = CompassSensorManager.smoothAzimuthStep(
            trueAzimuthDegrees = -179.0, // equivalent to 181.0°
            hasPrevious = true,
            prevSin = first.sin,
            prevCos = first.cos,
            alpha = 0.5,
        )
        assertEquals(180.0, second.azimuthDegrees, 0.2)
    }

    @Test
    fun lowPassFilterAxis_initializesOnFirstSampleAndSmoothsSubsequentSamples() {
        val first = CompassSensorManager.lowPassFilterAxis(
            previous = 0f,
            current = 9.8f,
            hasPrevious = false,
            alpha = 0.25f,
        )
        assertEquals(9.8f, first, 1e-5f)

        val second = CompassSensorManager.lowPassFilterAxis(
            previous = first,
            current = 5.8f,
            hasPrevious = true,
            alpha = 0.25f,
        )
        assertEquals(8.8f, second, 1e-5f)
    }

    @Test
    fun mapSensorAccuracy_mapsAllAndroidSensorStatusesCorrectly() {
        assertEquals(
            CompassAccuracy.HIGH,
            CompassSensorManager.mapSensorAccuracy(SensorManager.SENSOR_STATUS_ACCURACY_HIGH),
        )
        assertEquals(
            CompassAccuracy.MEDIUM,
            CompassSensorManager.mapSensorAccuracy(SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM),
        )
        assertEquals(
            CompassAccuracy.LOW,
            CompassSensorManager.mapSensorAccuracy(SensorManager.SENSOR_STATUS_ACCURACY_LOW),
        )
        assertEquals(
            CompassAccuracy.UNRELIABLE,
            CompassSensorManager.mapSensorAccuracy(SensorManager.SENSOR_STATUS_UNRELIABLE),
        )
        assertEquals(
            CompassAccuracy.UNRELIABLE,
            CompassSensorManager.mapSensorAccuracy(SensorManager.SENSOR_STATUS_NO_CONTACT),
        )
    }
}
