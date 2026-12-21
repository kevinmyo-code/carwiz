package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.EngineLayout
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
        (GarageCodePlaybooks({ car }, { CallLive.Off }, { _, _ -> CallRead.NoAdapter }, { Units.UsCustomary }).lookUp(code) as PlaybookLookup.Found).playbook.leaks

    @Test
    fun aLeanCodeCarriesTheLeakSpotsOfTheCarsOwnEngine() = runTest {
        val leaks = checkNotNull(leaksFor("P0171", n52))
        assertEquals(Triple("BMW N52", EngineLayout.Inline6, false), Triple(leaks.engine, leaks.layout, leaks.turbo))
        assertEquals("Crankcase vent (PCV) diaphragm, built into a plastic valve cover", leaks.spots.first().name)
        assertEquals(listOf("g42.bimmerpost.com", "motor.com"), leaks.sites)
    }

    @Test
    fun aTurboEngineSaysSo() = runTest {
        val leaks = checkNotNull(leaksFor("P0174", ecoBoost))
        assertEquals(Triple("Ford 3.5 EcoBoost", EngineLayout.V6, true), Triple(leaks.engine, leaks.layout, leaks.turbo))
    }

    @Test
    fun aCarWithUnknownDetailsGetsTheSpotsForAnyEngine() = runTest {
        assertEquals("Any engine", leaksFor("P0171", CarDetails.None)?.engine)
    }

    @Test
    fun aCodeWhosePlaybookNamesNoVacuumLeakCarriesNoLeakSpots() = runTest {
        assertNull(leaksFor("P0172", n52))
    }

    @Test
    fun everyEnginesPinsSitInsideItsSketchWithoutCoveringEachOther() {
        (VacuumLeakMaps.engines + VacuumLeakMaps.anyEngine).forEach { row ->
            val map = LeakMap(row.engine, row.layout, row.turbo, row.spots, row.source.links)
            val pins = LeakSketch.of(map).marks.filterIsInstance<SketchMark.Pin>()
            assertEquals(row.spots.indices.map { it + 1 }, pins.map { it.number }, row.engine)
            pins.forEach { pin ->
                assertTrue(pin.center.x - pin.radius >= 0 && pin.center.x + pin.radius <= 1 && pin.center.y + pin.radius <= LeakSketch.HEIGHT, "${row.engine} pin ${pin.number}")
                pins.filter { it.number > pin.number }.forEach { other ->
                    assertTrue(hypot(pin.center.x - other.center.x, pin.center.y - other.center.y) >= 2 * pin.radius, "${row.engine} pins ${pin.number} and ${other.number}")
                }
            }
        }
    }
}
