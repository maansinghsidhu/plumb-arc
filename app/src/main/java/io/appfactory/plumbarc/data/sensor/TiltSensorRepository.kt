package io.appfactory.plumbarc.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
class TiltSensorRepository(
    context: Context,
) {
    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    val hasHardwareSensor: Boolean
        get() =
            sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    fun observeHardwareTilt(): Flow<TiltSample> =
        callbackFlow {
            val manager = sensorManager
            val rotationSensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelSensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val activeSensor = rotationSensor ?: accelSensor

            trySend(TiltSample(rollDeg = 0.0, pitchDeg = 0.0, source = TiltSource.SENSOR))

            if (manager == null || activeSensor == null) {
                awaitClose { }
                return@callbackFlow
            }

            var filtered = TiltSample(rollDeg = 0.0, pitchDeg = 0.0, source = TiltSource.SENSOR)
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)

            val listener =
                object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val rawSample =
                            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                                SensorManager.getOrientation(rotationMatrix, orientation)
                                val pitchDeg = (-orientation[1] * 180.0 / PI).coerceIn(-90.0, 90.0)
                                val rollDeg = (orientation[2] * 180.0 / PI).coerceIn(-90.0, 90.0)
                                TiltSample(rollDeg = rollDeg, pitchDeg = pitchDeg, source = TiltSource.SENSOR)
                            } else {
                                val ax = event.values[0].toDouble()
                                val ay = event.values[1].toDouble()
                                val az = event.values[2].toDouble()
                                val rollDeg = atan2(ax, sqrt(ay * ay + az * az)) * 180.0 / PI
                                val pitchDeg = atan2(ay, sqrt(ax * ax + az * az)) * 180.0 / PI
                                TiltSample(rollDeg = rollDeg, pitchDeg = pitchDeg, source = TiltSource.SENSOR)
                            }
                        filtered = SlopeMathEngine.applyLowPassFilter(filtered, rawSample)
                        trySend(filtered)
                    }

                    override fun onAccuracyChanged(
                        sensor: Sensor?,
                        accuracy: Int,
                    ) = Unit
                }

            manager.registerListener(listener, activeSensor, SensorManager.SENSOR_DELAY_UI)
            awaitClose { manager.unregisterListener(listener) }
        }
}
