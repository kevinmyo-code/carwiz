package app.otto.voice

import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.LeakSpot
import app.otto.model.LeakZone
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LeakSketchTest {
    private val plans = EngineLayout.entries.flatMap { layout -> EngineMount.entries.flatMap { mount -> listOf(false, true).map { EnginePlan(layout, mount, turbo = it) } } }
        .filterNot { it.turbo && it.mount == EngineMount.Crosswise && it.layout.banks == 1 }

    private fun zonesOf(plan: EnginePlan) = LeakZone.entries.filter { plan.turbo || it !in setOf(LeakZone.ChargePipe, LeakZone.Intercooler) }

    private fun pinsOf(plan: EnginePlan, zones: List<LeakZone>): Pair<Sketch, List<SketchMark.Pin>> {
        val sketch = LeakSketch.of(LeakMap("Test engine", plan, zones.map { LeakSpot(it.name, it, "Look for cracks.") }, listOf("https://example.com/")))
        return sketch to sketch.marks.filterIsInstance<SketchMark.Pin>()
    }

    @Test
    fun everyZoneHasAPlaceInsideTheSketchOfEveryEngine() {
        plans.forEach { plan ->
            val (sketch, pins) = pinsOf(plan, zonesOf(plan))
            pins.forEach { pin ->
                val spot = "${zonesOf(plan)[pin.number - 1]} on $plan"
                assertTrue(pin.center.x - pin.radius >= 0.0 && pin.center.x + pin.radius <= 1.0, spot)
                assertTrue(pin.center.y - pin.radius >= NOSE_HEIGHT && pin.center.y + pin.radius <= sketch.height, spot)
            }
        }
    }

    @Test
    fun spotsInTheSameZoneGetTheirOwnPin() {
        plans.forEach { plan ->
            zonesOf(plan).forEach { zone ->
                val (_, pins) = pinsOf(plan, listOf(zone, zone, zone))
                assertEquals(listOf(1, 2, 3), pins.map { it.number })
                pins.forEach { pin ->
                    pins.filter { it != pin }.forEach { other ->
                        assertTrue(hypot(pin.center.x - other.center.x, pin.center.y - other.center.y) >= 2 * pin.radius, "$zone on $plan: $pin overlaps $other")
                    }
                }
            }
        }
    }

    @Test
    fun anEngineShowsAPartOnlyWhenItsListNamesOne() {
        val plan = EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise)
        val (bare, _) = pinsOf(plan, listOf(LeakZone.AirIntakeBoot))
        val (withBooster, _) = pinsOf(plan, listOf(LeakZone.AirIntakeBoot, LeakZone.BrakeBoosterHose))
        val pinAndHalo = 2
        assertTrue(withBooster.marks.size > bare.marks.size + pinAndHalo)
    }

    @Test
    fun aDialNeedleSweepsFromTheLowerLeftOverTheTopToTheLowerRight() {
        assertEquals(135.0, StepPictogram.needleDegrees(0.0))
        assertEquals(270.0, StepPictogram.needleDegrees(0.5))
        assertEquals(405.0, StepPictogram.needleDegrees(1.0))
    }
}
