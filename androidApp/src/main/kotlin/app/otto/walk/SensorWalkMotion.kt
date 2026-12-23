package app.otto.walk

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import app.otto.garage.walk.PhoneAim
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.nanoseconds
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

private const val MATRIX_SIZE = 9

class LookDirection(val heading: Double, val pitch: Double)

fun lookDirection(rotationVector: FloatArray): LookDirection {
    val phoneToWorld = FloatArray(MATRIX_SIZE).also { SensorManager.getRotationMatrixFromVector(it, rotationVector) }
    val (east, north, up) = listOf(-phoneToWorld[2], -phoneToWorld[5], -phoneToWorld[8]).map(Float::toDouble)
    return LookDirection(Math.toDegrees(atan2(east, north)).mod(360.0), Math.toDegrees(asin(up.coerceIn(-1.0, 1.0))))
}

fun degreesASecond(gyroscope: FloatArray): Double =
    Math.toDegrees(sqrt(gyroscope.take(3).sumOf { it.toDouble() * it }))

class SensorWalkMotion(context: Context) : WalkMotion {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val rotation: Sensor? = sensors.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    private val gyroscope: Sensor? = sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    override val isOnThisPhone: Boolean = rotation != null && gyroscope != null

    override val aims: Flow<PhoneAim> = callbackFlow {
        val listener = object : SensorEventListener {
            private var turnRate: Double? = null

            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_GYROSCOPE -> turnRate = degreesASecond(event.values)
                    Sensor.TYPE_GAME_ROTATION_VECTOR -> turnRate?.let {
                        val look = lookDirection(event.values)
                        trySend(PhoneAim(look.heading, look.pitch, it, event.timestamp.nanoseconds))
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        val thread = HandlerThread("walk-motion").apply { start() }
        val handler = Handler(thread.looper)
        for (sensor in listOf(gyroscope, rotation)) sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME, handler)
        awaitClose {
            sensors.unregisterListener(listener)
            thread.quitSafely()
        }
    }.conflate()
}
