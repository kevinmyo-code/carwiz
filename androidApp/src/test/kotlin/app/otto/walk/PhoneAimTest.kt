package app.otto.walk

import android.graphics.Rect
import android.util.Size
import android.util.SizeF
import app.otto.garage.walk.LookDirection
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhoneAimTest {
    private class Turn(val w: Double, val x: Double, val y: Double, val z: Double) {
        operator fun times(o: Turn) = Turn(
            w * o.w - x * o.x - y * o.y - z * o.z,
            w * o.x + x * o.w + y * o.z - z * o.y,
            w * o.y - x * o.z + y * o.w + z * o.x,
            w * o.z + x * o.y - y * o.x + z * o.w,
        )
    }

    private fun about(x: Double, y: Double, z: Double, degrees: Double): Turn {
        val half = Math.toRadians(degrees) / 2
        return Turn(cos(half), x * sin(half), y * sin(half), z * sin(half))
    }

    private fun held(heading: Double, pitch: Double, roll: Double = 0.0): LookDirection {
        val turn = about(0.0, 0.0, 1.0, -heading) * about(1.0, 0.0, 0.0, 90 + pitch) * about(0.0, 0.0, 1.0, roll)
        return lookDirection(floatArrayOf(turn.x.toFloat(), turn.y.toFloat(), turn.z.toFloat(), turn.w.toFloat()))
    }

    @Test
    fun anUprightPhoneLooksWhereItsBackCameraPoints() {
        for (heading in listOf(0.0, 90.0, 200.0, 350.0)) {
            for (pitch in listOf(-50.0, 0.0, 20.0)) {
                val look = held(heading, pitch)
                assertEquals(0.0, (look.heading - heading + 180).mod(360.0) - 180, absoluteTolerance = 0.1)
                assertEquals(pitch, look.pitch, absoluteTolerance = 0.1)
            }
        }
    }

    @Test
    fun aPhoneHeldSidewaysLooksTheSameWay() {
        val look = held(heading = 120.0, pitch = -20.0, roll = 90.0)
        assertEquals(120.0, look.heading, absoluteTolerance = 0.1)
        assertEquals(-20.0, look.pitch, absoluteTolerance = 0.1)
    }

    @Test
    fun theTurnRateCountsEveryAxis() {
        assertEquals(50.0, degreesASecond(floatArrayOf(Math.toRadians(30.0).toFloat(), 0f, Math.toRadians(-40.0).toFloat())), absoluteTolerance = 0.001)
    }

    @Test
    fun theFocalLengthFollowsTheSizeOfThePhoto() {
        val lens = Lens(focalMm = 5f, sensorMm = SizeF(8f, 6f), sensorPixels = Size(4000, 3000), active = Rect(0, 0, 4000, 3000))
        assertEquals(1250.0, lens.focalPx(2000, 1500), absoluteTolerance = 0.01)
        assertEquals(1250.0, lens.focalPx(1500, 2000), absoluteTolerance = 0.01)
        assertEquals(1250.0, lens.focalPx(2000, 1125), absoluteTolerance = 0.01)
        assertEquals(null, (null as Lens?).frame(2000, 1500).focalPx)
    }
}
