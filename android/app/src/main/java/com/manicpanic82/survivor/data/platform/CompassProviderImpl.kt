package com.manicpanic82.survivor.data.platform

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.manicpanic82.survivor.domain.navigation.CompassAccuracy
import com.manicpanic82.survivor.domain.navigation.CompassHelpers
import com.manicpanic82.survivor.domain.navigation.CompassProvider
import com.manicpanic82.survivor.domain.navigation.CompassReading
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Platform compass (ROADMAP Phase 6). TYPE_ROTATION_VECTOR if present, else
 * ACCELEROMETER+MAGNETIC_FIELD fusion. Registered only while collected (awaitClose unregisters).
 * No sensor -> a single Unavailable emission; a heading is never faked. No permission is required or added.
 */
class CompassProviderImpl(context: Context) : CompassProvider {
    private val appContext = context.applicationContext

    override val readings: Flow<CompassReading> = callbackFlow {
        val sm = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotation = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sm == null || (rotation == null && (accel == null || magnet == null))) {
            trySend(CompassReading.unavailable(now = System.currentTimeMillis()))
            close()
            return@callbackFlow
        }

        var accuracy: CompassAccuracy = CompassAccuracy.UNCALIBRATED
        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        val rotationMatrix = FloatArray(9)

        fun emitHeadingDeg(deg: Float) {
            trySend(CompassHelpers.reading(deg, accuracy, System.currentTimeMillis()))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        emitHeadingDeg(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        gravity = event.values.clone()
                        val g = gravity; val m = geomagnetic
                        if (g != null && m != null) emitFromAccelMag(g, m, rotationMatrix) { emitHeadingDeg(it) }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        geomagnetic = event.values.clone()
                        val g = gravity; val m = geomagnetic
                        if (g != null && m != null) emitFromAccelMag(g, m, rotationMatrix) { emitHeadingDeg(it) }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracyValue: Int) {
                // Registry/event accuracy is best-effort: keep last known level for subsequent readings.
                accuracy = CompassHelpers.accuracyFromSensorStatus(accuracyValue)
            }
        }

        try {
            if (rotation != null) {
                sm.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
            } else {
                sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
            }
        } catch (e: Exception) {
            trySend(CompassReading.unavailable("Compass unavailable on this device", System.currentTimeMillis()))
            close()
            return@callbackFlow
        }
        awaitClose { runCatching { sm.unregisterListener(listener) } }
    }

    private fun emitFromAccelMag(
        gravity: FloatArray, geomagnetic: FloatArray, rotationMatrix: FloatArray,
        emit: (Float) -> Unit,
    ) {
        val incline = FloatArray(3)
        val ok = SensorManager.getRotationMatrix(rotationMatrix, incline, gravity, geomagnetic)
        if (!ok) return
        val orientation = FloatArray(3)
        SensorManager.getOrientation(rotationMatrix, orientation)
        emit(Math.toDegrees(orientation[0].toDouble()).toFloat())
    }
}

/** True when any compass-capable sensor path exists (used by capability refresh). */
internal fun hasCompassSensor(sm: SensorManager?): Boolean {
    if (sm == null) return false
    if (sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null) return true
    return sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
        sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
}
