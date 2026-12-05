package io.appfactory.plumbarc.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.TiltSample
import io.appfactory.plumbarc.domain.model.TiltSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Hardware tilt provider using TYPE_ROTATION_VECTOR with TYPE_ACCELEROMETER fallback
 * and a low-pass complementary filter. Emits a clean 0.0° baseline immediately if no
 * physical sensor is present (e.g., headless CI emulator).
 */
class TiltSensorRepository(context: Context) {
    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    val hasHardwareSensor: Boolean
        get() =
            sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    fun observeHardwareTilt(): Flow<TiltSample> = callbackFlow {
        val manager = sensorManager
        val rotationSensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val activeSensor = rotationSensor ?: accelSensor

        trySend(TiltSample(rollDeg = 0.0, pitchDeg = 0.0, source = TiltSource.SENSOR))

        if (manager == null || activeSensor == null) {
            awaitClose { }
            return@callbackFlow
        }

        val handlerThread = HandlerThread("PlumbArcTiltSensor").apply { start() }
        val sensorHandler = Handler(handlerThread.looper)

        var filtered = TiltSample(rollDeg = 0.0, pitchDeg = 0.0, source = TiltSource.SENSOR)
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawSample =
                        parseSensorValues(
                            sensorType = event.sensor.type,
                            values = event.values,
                            rotationMatrix = rotationMatrix,
                            orientation = orientation,
                        ) ?: return
                    filtered = SlopeMathEngine.applyLowPassFilter(filtered, rawSample)
                    trySend(filtered)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

        val registered =
            runCatching {
                manager.registerListener(listener, activeSensor, SensorManager.SENSOR_DELAY_UI, sensorHandler)
            }.getOrDefault(false)
        awaitClose {
            if (registered) {
                manager.unregisterListener(listener)
            }
            handlerThread.quitSafely()
        }
    }

    companion object {
        internal fun parseSensorValues(
            sensorType: Int,
            values: FloatArray,
            rotationMatrix: FloatArray = FloatArray(9),
            orientation: FloatArray = FloatArray(3),
        ): TiltSample? {
            val hasValidBase =
                values.size >= 3 &&
                    values[0].isFinite() &&
                    values[1].isFinite() &&
                    values[2].isFinite()
            return if (!hasValidBase) {
                null
            } else if (sensorType == Sensor.TYPE_ROTATION_VECTOR) {
                val safeVector =
                    if (values.size > 3 && values.any { !it.isFinite() }) {
                        floatArrayOf(values[0], values[1], values[2])
                    } else {
                        values
                    }
                SensorManager.getRotationMatrixFromVector(rotationMatrix, safeVector)
                SensorManager.getOrientation(rotationMatrix, orientation)
                if (orientation[1].isFinite() && orientation[2].isFinite()) {
                    val pitchDeg = (-orientation[1] * 180.0 / PI).coerceIn(-90.0, 90.0)
                    val rollDeg = (orientation[2] * 180.0 / PI).coerceIn(-90.0, 90.0)
                    TiltSample(rollDeg = rollDeg, pitchDeg = pitchDeg, source = TiltSource.SENSOR)
                } else {
                    null
                }
            } else {
                val ax = values[0].toDouble()
                val ay = values[1].toDouble()
                val az = values[2].toDouble()
                val rollDenom = sqrt(ay * ay + az * az)
                val pitchDenom = sqrt(ax * ax + az * az)
                val rollDeg = SlopeMathEngine.sanitizeAngle(atan2(ax, rollDenom) * 180.0 / PI).coerceIn(-90.0, 90.0)
                val pitchDeg = SlopeMathEngine.sanitizeAngle(atan2(ay, pitchDenom) * 180.0 / PI).coerceIn(-90.0, 90.0)
                TiltSample(rollDeg = rollDeg, pitchDeg = pitchDeg, source = TiltSource.SENSOR)
            }
        }
    }
}
