package com.kbseyam.prayertimes.feature.qibla.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassReading
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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

        fun emitAzimuthFromRotationMatrix() {
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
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
            val trueAzimuthDeg = ((magneticAzimuthDeg + declinationProvider()) % 360.0 + 360.0) % 360.0
            val radians = Math.toRadians(trueAzimuthDeg)

            val sinVal = sin(radians)
            val cosVal = cos(radians)
            if (!hasSmoothedSample) {
                smoothedSin = sinVal
                smoothedCos = cosVal
                hasSmoothedSample = true
            } else {
                smoothedSin += SMOOTHING_ALPHA * (sinVal - smoothedSin)
                smoothedCos += SMOOTHING_ALPHA * (cosVal - smoothedCos)
            }

            val filteredAzimuth = ((Math.toDegrees(atan2(smoothedSin, smoothedCos)) % 360.0) + 360.0) % 360.0
            trySend(
                CompassReading(
                    trueAzimuthDegrees = filteredAzimuth.toFloat(),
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
                            gravity[i] = if (hasGravity) {
                                gravity[i] + ACCEL_FILTER_ALPHA * (event.values[i] - gravity[i])
                            } else {
                                event.values[i]
                            }
                        }
                        hasGravity = true
                        if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            emitAzimuthFromRotationMatrix()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        for (i in 0..2) {
                            geomagnetic[i] = if (hasGeomagnetic) {
                                geomagnetic[i] + MAG_FILTER_ALPHA * (event.values[i] - geomagnetic[i])
                            } else {
                                event.values[i]
                            }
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
                    val currentAzimuth = ((Math.toDegrees(atan2(smoothedSin, smoothedCos)) % 360.0) + 360.0) % 360.0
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
            manager.registerListener(listener, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelerometerSensor?.let {
                manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
            magnetometerSensor?.let {
                manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
        }

        awaitClose {
            manager.unregisterListener(listener)
        }
    }

    private fun mapSensorAccuracy(accuracy: Int): CompassAccuracy {
        return when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
            else -> CompassAccuracy.UNRELIABLE
        }
    }

    private companion object {
        const val SMOOTHING_ALPHA = 0.18
        const val ACCEL_FILTER_ALPHA = 0.25f
        const val MAG_FILTER_ALPHA = 0.25f
    }
}
