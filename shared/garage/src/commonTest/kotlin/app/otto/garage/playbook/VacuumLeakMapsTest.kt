package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.LeakZone
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VacuumLeakMapsTest {
    private fun car(make: String, model: String, year: Int, liters: Double, induction: Induction? = null, fuel: Fuel = Fuel.Gasoline) =
        CarDetails(make, model, year, Engine.Combustion(liters, null, induction = induction), fuel)

    private fun engineOf(car: CarDetails): String = VacuumLeakMaps.of(car).engine

    @Test
    fun theOwnersPopularCarsGetTheirOwnEngine() {
        assertEquals("BMW N52", engineOf(car("BMW", "328i", 2009, 3.0)))
        assertEquals("BMW M54", engineOf(car("BMW", "330Ci", 2004, 3.0)))
        assertEquals("BMW N54 or N55", engineOf(car("BMW", "335i", 2008, 3.0, Induction.Turbocharged)))
        assertEquals("BMW B58", engineOf(car("BMW", "M340i", 2021, 3.0, Induction.Turbocharged)))
        assertEquals("Jeep 4.0", engineOf(car("Jeep", "Cherokee", 1998, 4.0)))
        assertEquals("Jeep 3.6 Pentastar", engineOf(car("Jeep", "Wrangler", 2016, 3.6)))
        assertEquals("Ford 3.5 EcoBoost", engineOf(car("Ford", "F-150", 2019, 3.5)))
        assertEquals("Ford 5.0 Coyote", engineOf(car("Ford", "Mustang", 2018, 5.0)))
        assertEquals("Ford 5.4 Triton", engineOf(car("Ford", "F-150", 2006, 5.4)))
        assertEquals("Honda K20 or K24", engineOf(car("Honda", "CR-V", 2009, 2.4)))
        assertEquals("Honda R18", engineOf(car("Honda", "Civic", 2012, 1.8)))
        assertEquals("Honda J35", engineOf(car("Honda", "Pilot", 2012, 3.5)))
    }

    @Test
    fun aCarWhoseEngineTheSourcesDoNotCoverGetsTheListForAnyEngine() {
        assertEquals("Any engine", engineOf(CarDetails.None))
        assertEquals("Any engine", engineOf(car("Toyota", "Camry", 2015, 2.5)))
        assertEquals("Any engine", engineOf(car("Ford", "Taurus", 2014, 3.5)))
        assertEquals("Ford 3.5 EcoBoost", engineOf(car("Ford", "Taurus", 2014, 3.5, Induction.Turbocharged)))
    }

    @Test
    fun aLateFourCylinder328iIsNotAnN52() {
        assertEquals("BMW N52", engineOf(car("BMW", "328i", 2012, 3.0)))
        assertEquals("Any engine", engineOf(car("BMW", "328i", 2012, 2.0, Induction.Turbocharged)))
    }

    @Test
    fun aThreeLiterX4IsAB58OnlyFrom2019() {
        assertEquals("Any engine", engineOf(car("BMW", "X4", 2018, 3.0, Induction.Turbocharged)))
        assertEquals("BMW B58", engineOf(car("BMW", "X4", 2019, 3.0, Induction.Turbocharged)))
    }

    @Test
    fun aTwoLiterBSeriesBmwGetsItsOwnListAndAnN20DoesNot() {
        assertEquals("BMW B46 or B48", engineOf(car("BMW", "330i", 2018, 2.0, Induction.Turbocharged)))
        assertEquals("BMW B46 or B48", engineOf(car("BMW", "X1", 2016, 2.0, Induction.Turbocharged)))
        assertEquals("BMW B58", engineOf(car("BMW", "X3", 2019, 3.0, Induction.Turbocharged)))
        assertEquals("Any engine", engineOf(car("BMW", "328i", 2016, 2.0, Induction.Turbocharged)))
    }

    @Test
    fun theSpotsKeepTheOrderOfTheNote() {
        val n52 = VacuumLeakMaps.of(car("BMW", "328i", 2009, 3.0))
        assertEquals(
            listOf(LeakZone.ValveCoverVent, LeakZone.AirIntakeBoot, LeakZone.OilFillerCap, LeakZone.IntakeManifoldGasket),
            n52.spots.map { it.zone },
        )
    }

    @Test
    fun noLeakSpotRestsOnAPageThatIsBelowTheSourceBar() {
        val belowTheBar = listOf("go-parts.com", "bmwinsights.com", "cartipsdaily.com", "700r4transmissionhq.com")
        (VacuumLeakMaps.engines + VacuumLeakMaps.anyEngine).forEach { map ->
            map.source.links.forEach { link -> assertFalse(belowTheBar.any { it in link }, "${map.engine}: $link") }
        }
    }

    @Test
    fun noCheckSpraysAFlammableCleanerAtARunningEngine() {
        (VacuumLeakMaps.engines + VacuumLeakMaps.anyEngine).forEach { map ->
            map.spots.forEach { spot -> assertFalse("cleaner" in spot.check, "${map.engine}: ${spot.check}") }
        }
    }

    @Test
    fun everyBoostLeakTestStartsWithTheEngineOffAndTheOilCapOff() {
        val testers = VacuumLeakMaps.engines.map { map -> map.spots.map { it.check }.filter { "oost leak test" in it } }.filter { it.isNotEmpty() }
        assertTrue(testers.isNotEmpty())
        testers.forEach { checks ->
            assertTrue("with the engine off and the oil filler cap off" in checks.first(), checks.first())
            assertTrue("never past its maker's limit" in checks.first(), checks.first())
        }
    }

    @Test
    fun everyEngineNamesAtLeastThreeSpotsAndLinksItsSources() {
        (VacuumLeakMaps.engines + VacuumLeakMaps.anyEngine).forEach { map ->
            assertTrue(map.spots.size >= 3, map.toString())
            assertTrue(map.source.links.all { it.startsWith("https://") }, map.toString())
            assertEquals(map.spots.map { it.name }, map.spots.map { it.name }.distinct())
        }
    }

    @Test
    fun noCarFitsTwoEngines() {
        val rows = VacuumLeakMaps.engines.flatMap { map -> map.cars.map { map to it } }
        rows.forEach { (map, match) ->
            match.years.forEach { year ->
                match.models.forEach { model ->
                    val fits = VacuumLeakMaps.engines.filter { other -> other.cars.any { it.fits(car(match.make, model, year, match.liters ?: 3.0, match.induction, match.fuel ?: Fuel.Gasoline)) } }
                    assertEquals(listOf(map.engine to map.drawing), fits.map { it.engine to it.drawing }, "$year ${match.make} $model")
                }
            }
        }
    }

    @Test
    fun theLeanCodesPlaybookNamesAVacuumLeakAndTheRichOneDoesNot() {
        assertTrue(Playbooks.of(DtcCode.parse("P0171")!!)!!.namesVacuumLeak)
        assertFalse(Playbooks.of(DtcCode.parse("P0172")!!)!!.namesVacuumLeak)
    }
}
