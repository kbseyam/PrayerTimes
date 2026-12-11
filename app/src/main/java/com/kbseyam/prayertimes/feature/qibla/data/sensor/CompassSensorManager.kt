package com.kbseyam.prayertimes.feature.qibla.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.HandlerThread
import android.view.Display
import android.view.Surface
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassReading
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Singleton
class CompassSensorManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sensorManager: SensorManager? by lazy {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    private val displayManager: DisplayManager? by lazy {
        context.getSystemService(DisplayManager::class.java)
    }

    fun hasCompassSensor(): Boolean {
        val manager = sensorManager ?: return false
        val rotationVector = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        return rotationVector != null || (accelerometer != null && magnetometer != null)
    }

    fun observeCompass(declinationProvider: () -> Float): Flow<CompassReading> = callbackFlow {
        val manager = sensorManager
        if (manager == null || !hasCompassSensor()) {
            trySend(CompassReading(trueAzimuthDegrees = 0f, accuracy = CompassAccuracy.UNAVAILABLE))
            close()
            return@callbackFlow
        }

        val rotationVectorSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometerSensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometerSensor = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        var currentAccuracy = CompassAccuracy.HIGH
        var hasGravity = false
        var hasGeomagnetic = false
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        var hasSmoothedSample = false
        var smoothedSin = 0.0
        var smoothedCos = 1.0

        val handlerThread = HandlerThread("CompassSensorThread").apply { start() }
        val sensorHandler = Handler(handlerThread.looper)

        val currentDisplayRotation = AtomicInteger(
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0,
        )
        val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    currentDisplayRotation.set(
                        displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0,
                    )
                }
            }
        }
        displayManager?.registerDisplayListener(displayListener, sensorHandler)
        currentDisplayRotation.set(
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0,
        )

        fun emitAzimuthFromRotationMatrix() {
            val rotation = currentDisplayRotation.get()
            val matrixToUse = when (rotation) {
                Surface.ROTATION_90 -> {
                    SensorManager.remapCoordinateSystem(
                        rotationMatrix,
                        SensorManager.AXIS_Y,
                        SensorManager.AXIS_MINUS_X,
                        remappedMatrix,
                    )
                    remappedMatrix
                }
                Surface.ROTATION_180 -> {
                    SensorManager.remapCoordinateSystem(
                        rotationMatrix,
                        SensorManager.AXIS_MINUS_X,
                        SensorManager.AXIS_MINUS_Y,
                        remappedMatrix,
                    )
                    remappedMatrix
                }
                Surface.ROTATION_270 -> {
                    SensorManager.remapCoordinateSystem(
                        rotationMatrix,
                        SensorManager.AXIS_MINUS_Y,
                        SensorManager.AXIS_X,
                        remappedMatrix,
                    )
                    remappedMatrix
                }
                else -> rotationMatrix
            }

            SensorManager.getOrientation(matrixToUse, orientation)
            val magneticAzimuthDeg = Math.toDegrees(orientation[0].toDouble())
            val trueAzimuthDeg = normalizeDegrees(magneticAzimuthDeg + declinationProvider())
            val step = smoothAzimuthStep(
                trueAzimuthDegrees = trueAzimuthDeg,
                hasPrevious = hasSmoothedSample,
                prevSin = smoothedSin,
                prevCos = smoothedCos,
            )
            smoothedSin = step.sin
            smoothedCos = step.cos
            hasSmoothedSample = true

            trySend(
                CompassReading(
                    trueAzimuthDegrees = step.azimuthDegrees.toFloat(),
                    accuracy = currentAccuracy,
                ),
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        emitAzimuthFromRotationMatrix()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        for (i in 0..2) {
                            gravity[i] = lowPassFilterAxis(
                                previous = gravity[i],
                                current = event.values[i],
                                hasPrevious = hasGravity,
                                alpha = ACCEL_FILTER_ALPHA,
                            )
                        }
                        hasGravity = true
                        if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            emitAzimuthFromRotationMatrix()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        for (i in 0..2) {
                            geomagnetic[i] = lowPassFilterAxis(
                                previous = geomagnetic[i],
                                current = event.values[i],
                                hasPrevious = hasGeomagnetic,
                                alpha = MAG_FILTER_ALPHA,
                            )
                        }
                        hasGeomagnetic = true
                        if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            emitAzimuthFromRotationMatrix()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_ROTATION_VECTOR || sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    currentAccuracy = mapSensorAccuracy(accuracy)
                    val currentAzimuth = normalizeDegrees(Math.toDegrees(atan2(smoothedSin, smoothedCos)))
                    if (hasSmoothedSample) {
                        trySend(
                            CompassReading(
                                trueAzimuthDegrees = currentAzimuth.toFloat(),
                                accuracy = currentAccuracy,
                            ),
                        )
                    }
                }
            }
        }

        if (rotationVectorSensor != null) {
            manager.registerListener(
                listener,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_UI,
                sensorHandler,
            )
        } else {
            accelerometerSensor?.let {
                manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, sensorHandler)
            }
            magnetometerSensor?.let {
                manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, sensorHandler)
            }
        }

        awaitClose {
            manager.unregisterListener(listener)
            displayManager?.unregisterDisplayListener(displayListener)
            handlerThread.quitSafely()
        }
    }

    internal data class SmoothedCompassVector(
        val azimuthDegrees: Double,
        val sin: Double,
        val cos: Double,
    )

    internal companion object {
        const val SMOOTHING_ALPHA = 0.18
        const val ACCEL_FILTER_ALPHA = 0.25f
        const val MAG_FILTER_ALPHA = 0.25f

        fun normalizeDegrees(degrees: Double): Double {
            return ((degrees % 360.0) + 360.0) % 360.0
        }

        fun smoothAzimuthStep(
            trueAzimuthDegrees: Double,
            hasPrevious: Boolean,
            prevSin: Double,
            prevCos: Double,
            alpha: Double = SMOOTHING_ALPHA,
        ): SmoothedCompassVector {
            val radians = Math.toRadians(normalizeDegrees(trueAzimuthDegrees))
            val sinVal = sin(radians)
            val cosVal = cos(radians)
            val nextSin = if (!hasPrevious) sinVal else prevSin + alpha * (sinVal - prevSin)
            val nextCos = if (!hasPrevious) cosVal else prevCos + alpha * (cosVal - prevCos)
            val filteredAzimuth = normalizeDegrees(Math.toDegrees(atan2(nextSin, nextCos)))
            return SmoothedCompassVector(
                azimuthDegrees = filteredAzimuth,
                sin = nextSin,
                cos = nextCos,
            )
        }

        fun lowPassFilterAxis(
            previous: Float,
            current: Float,
            hasPrevious: Boolean,
            alpha: Float,
        ): Float {
            return if (hasPrevious) {
                previous + alpha * (current - previous)
            } else {
                current
            }
        }

        fun mapSensorAccuracy(accuracy: Int): CompassAccuracy {
            return when (accuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
                else -> CompassAccuracy.UNRELIABLE
            }
        }
    }
}
