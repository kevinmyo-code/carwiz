package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Units
import app.otto.garage.playbook.VacuumLeakMaps
import app.otto.voice.LeakMap
import app.otto.voice.LeakSketch
import app.otto.voice.SketchMark
import app.otto.voice.PlaybookLookup
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class PlaybookLeakMapTest {
    private val n52 = CarDetails("BMW", "328i", 2010, Engine.Combustion(3.0, 6), Fuel.Gasoline)
    private val ecoBoost = CarDetails("Ford", "F-150", 2019, Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), Fuel.Gasoline)

    private suspend fun leaksFor(code: String, car: CarDetails): LeakMap? =
        (GarageCodePlaybooks({ car }, { null }, { CallLive.Off }, { _, _ -> CallRead.NoAdapter }, { Units.UsCustomary }, { null }).lookUp(code) as PlaybookLookup.Found).playbook.leaks

    @Test
    fun aLeanCodeCarriesTheLeakSpotsOfTheCarsOwnEngine() = runTest {
        val leaks = checkNotNull(leaksFor("P0171", n52))
        assertEquals("BMW N52" to EnginePlan(EngineLayout.Inline6, EngineMount.Lengthwise), leaks.title to leaks.drawing.plan)
        assertEquals("Crankcase vent (PCV) diaphragm, built into a plastic valve cover", leaks.spots.first().name)
        assertEquals(listOf("g42.bimmerpost.com", "motor.com"), leaks.sites)
    }

    @Test
    fun aTurboEngineSaysSo() = runTest {
        val leaks = checkNotNull(leaksFor("P0174", ecoBoost))
        assertEquals("Ford 3.5 EcoBoost" to EnginePlan(EngineLayout.V6, EngineMount.Lengthwise, turbo = true), leaks.title to leaks.drawing.plan)
    }

    @Test
    fun theSameEngineSitsCrosswiseInAnExplorer() = runTest {
        val explorer = ecoBoost.copy(model = "Explorer", year = 2015)
        assertEquals(EngineMount.Crosswise, leaksFor("P0171", explorer)?.drawing?.plan?.mount)
    }

    @Test
    fun aCarWithUnknownDetailsGetsTheSpotsForAnyEngine() = runTest {
        val leaks = checkNotNull(leaksFor("P0171", CarDetails.None))
        assertEquals("Any engine" to "A typical engine from above, not a map of yours.", leaks.title to leaks.caption)
    }

    @Test
    fun aCodeWhosePlaybookNamesNoVacuumLeakCarriesNoLeakSpots() = runTest {
        assertNull(leaksFor("P0172", n52))
    }

    @Test
    fun everyEnginesPinsSitInsideItsSketchWithoutCoveringEachOther() {
        val known = VacuumLeakMaps.engines.map { LeakMap(it.engine, it.drawing, it.spots, it.source.links) }
        (known + GarageLeakMaps.of(CarDetails.None)).forEach { map ->
            val sketch = LeakSketch.of(map)
            val pins = sketch.marks.filterIsInstance<SketchMark.Pin>()
            assertEquals(map.spots.indices.map { it + 1 }, pins.map { it.number }, map.title)
            pins.forEach { pin ->
                assertTrue(pin.center.x - pin.radius >= 0 && pin.center.x + pin.radius <= 1 && pin.center.y + pin.radius <= sketch.height, "${map.title} pin ${pin.number}")
                pins.filter { it.number > pin.number }.forEach { other ->
                    assertTrue(hypot(pin.center.x - other.center.x, pin.center.y - other.center.y) >= 2 * pin.radius, "${map.title} pins ${pin.number} and ${other.number}")
                }
            }
        }
    }
}
