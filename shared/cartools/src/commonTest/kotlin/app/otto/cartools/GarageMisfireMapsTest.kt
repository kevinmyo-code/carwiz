package app.otto.cartools

import app.otto.garage.playbook.MisfireCounts
import app.otto.model.CarDetails
import app.otto.model.CylinderOrder
import app.otto.model.Engine
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.Fuel
import app.otto.model.NumberedEngine
import app.otto.obd.CylinderMisfires
import app.otto.obd.DtcCode
import app.otto.voice.CountSpan
import app.otto.voice.MisfireCount
import app.otto.voice.MisfireEngine
import app.otto.voice.MisfireMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GarageMisfireMapsTest {
    private val crv = CarDetails("Honda", "CR-V", 2009, Engine.Combustion(2.4, 4), Fuel.Gasoline)
    private val camry = CarDetails("Toyota", "Camry", 2016, Engine.Combustion(3.5, 6), Fuel.Gasoline)

    private fun mapFor(code: String, car: CarDetails, counts: MisfireCounts = MisfireCounts.NotRead): MisfireMap? =
        GarageMisfireMaps.of(checkNotNull(DtcCode.parse(code)), car, counts, history = null)

    private fun counted(thisDrive: List<Int?>, lastTen: List<Int?>) =
        MisfireCounts.Reported(thisDrive.zip(lastTen).mapIndexed { index, (drive, average) -> CylinderMisfires(index + 1, drive, average) })

    @Test
    fun aKnownEngineBringsItsOwnLayoutAndACoilToSwapWith() {
        val map = checkNotNull(mapFor("P0302", crv))
        assertEquals(MisfireEngine.Known("Honda K20 or K24", NumberedEngine(EnginePlan(EngineLayout.Inline4, EngineMount.Crosswise), CylinderOrder.BankByBank)), map.engine)
        assertEquals(2 to 3, map.swap)
    }

    @Test
    fun anUnknownEngineBringsOnlyItsCylinderCount() {
        val map = checkNotNull(mapFor("P0305", camry))
        assertEquals(MisfireEngine.Unmapped(6), map.engine)
        assertNull(map.swap)
    }

    @Test
    fun aCylinderTheKnownEngineDoesNotHaveDropsTheLayout() {
        assertEquals(MisfireEngine.Unmapped(4), mapFor("P0306", crv)?.engine)
    }

    @Test
    fun theCardCountsThisDriveFirstThenTheLastTen() {
        assertEquals(MisfireCount(CountSpan.ThisDrive, mapOf(1 to 0, 2 to 214, 3 to 0, 4 to 0)), mapFor("P0302", crv, counted(listOf(0, 214, 0, 0), listOf(1, 30, 0, 0)))?.counts)
        assertEquals(MisfireCount(CountSpan.LastTenDrives, mapOf(1 to 1, 2 to 30, 3 to 0, 4 to 0)), mapFor("P0302", crv, counted(listOf(0, 0, 0, 0), listOf(1, 30, 0, 0)))?.counts)
    }

    @Test
    fun countsThatPointElsewhereStayOffTheCard() {
        assertNull(mapFor("P0302", crv, counted(listOf(0, 0, 0, 0), listOf(0, 0, 0, 40)))?.counts)
        assertNull(mapFor("P0302", crv, MisfireCounts.NotReported)?.counts)
    }
}
