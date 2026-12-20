package app.otto.voice

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LeakSketchTest {
    private fun inside(point: SketchPoint, height: Double) =
        point.x - LeakSketch.PIN_RADIUS >= 0.0 && point.x + LeakSketch.PIN_RADIUS <= 1.0 && point.y - LeakSketch.PIN_RADIUS >= 0.0 && point.y + LeakSketch.PIN_RADIUS <= height

    @Test
    fun everyZoneHasAPlaceInsideTheSketchOfEveryLayout() {
        EngineLayout.entries.forEach { layout ->
            LeakZone.entries.forEach { zone ->
                (0..2).forEach { nth -> assertTrue(inside(LeakSketch.spotAt(zone, layout, nth), LeakSketch.HEIGHT), "$zone #$nth on $layout") }
            }
        }
    }

    @Test
    fun spotsInTheSameZoneGetTheirOwnPin() {
        val pipes = (1..3).map { LeakSpot("Charge pipe $it", LeakZone.ChargePipe, "Boost leak test.") }
        val sketch = LeakSketch.of(LeakMap("Ford 3.5 EcoBoost", EngineLayout.V6, turbo = true, pipes, listOf("https://example.com/")))
        val pins = sketch.marks.filterIsInstance<SketchMark.Pin>()
        assertEquals(listOf(1, 2, 3), pins.map { it.number })
        pins.forEach { pin ->
            pins.filter { it != pin }.forEach { other -> assertTrue(hypot(pin.center.x - other.center.x, pin.center.y - other.center.y) >= 2 * pin.radius, "$pin overlaps $other") }
        }
    }

    @Test
    fun aDialNeedleSweepsFromTheLowerLeftOverTheTopToTheLowerRight() {
        assertEquals(135.0, StepPictogram.needleDegrees(0.0))
        assertEquals(270.0, StepPictogram.needleDegrees(0.5))
        assertEquals(405.0, StepPictogram.needleDegrees(1.0))
    }
}
