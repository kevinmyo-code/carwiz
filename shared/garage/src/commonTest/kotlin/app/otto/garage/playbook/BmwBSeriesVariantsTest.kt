package app.otto.garage.playbook

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BmwBSeriesVariantsTest {
    private val nearMisses = listOf(
        car("320i", 2016, 2.0),
        car("328i", 2016, 2.0),
        car("228i", 2016, 2.0),
        car("335i", 2016, 3.0),
        car("X4", 2018, 3.0),
        car("X5", 2018, 2.0, Fuel.Hybrid),
        car("X5", 2018, 3.0, Fuel.Diesel),
        car("X5", 2020, 4.4),
        car("Camry", 2020, 2.5, make = "Toyota"),
        CarDetails.None,
    )

    private fun car(model: String, year: Int, liters: Double, fuel: Fuel = Fuel.Gasoline, make: String = "BMW", trim: String? = null) =
        CarDetails(make, model, year, Engine.Combustion(liters, null), fuel, Build(trim = trim))

    private fun variants(code: String, car: CarDetails) = Playbooks.variantsFor(DtcCode.parse(code)!!, car)

    private fun bulletins(code: String, car: CarDetails): Set<String?> =
        variants(code, car).mapNotNull { (it.source as? Bulletin)?.number }.toSet()

    private fun ownerFindings(code: String, car: CarDetails): List<String> =
        variants(code, car).filter { it.source is OwnerReports }.map { it.finding }

    @Test
    fun aB46GetsTheCoolantLeakThatBmwFoundOnItsModel() {
        assertEquals(setOf("SI B17 01 21"), bulletins("P0217", car("330i", 2017, 2.0)))
        assertEquals(setOf("SI B01 05 25"), bulletins("P0217", car("530i", 2018, 2.0)))
        assertEquals(setOf("SI B11 10 25"), bulletins("P0217", car("X3", 2022, 2.0)))
        assertEquals(emptySet(), bulletins("P0217", car("X3", 2022, 3.0)))
    }

    @Test
    fun theFourAndTheSixGetTheirOwnCoolantReports() {
        assertTrue(ownerFindings("P0217", car("330i", 2018, 2.0)).single().startsWith("On B46 and B48 fours"))
        assertTrue(ownerFindings("P0217", car("M340i", 2021, 3.0)).single().startsWith("On the B58 six"))
        assertTrue(ownerFindings("P0217", car("X3", 2019, 3.0)).single().startsWith("On the B58 six"))
    }

    @Test
    fun aFourCylinderMisfireGetsItsOwnReport() {
        assertTrue(ownerFindings("P0303", car("330i", 2018, 2.0)).single().startsWith("On the B46 and B48"))
        assertTrue(ownerFindings("P0303", car("X3", 2019, 3.0)).single().startsWith("On the B58"))
        assertEquals(emptyList(), ownerFindings("P0305", car("330i", 2018, 2.0)))
    }

    @Test
    fun lowVoltageNamesTheBeltFaultOfThatCar() {
        assertEquals(setOf("SI B11 05 21"), bulletins("P0562", car("M340i", 2021, 3.0)))
        assertEquals(setOf("SI B11 01 19"), bulletins("P0562", car("330i", 2018, 2.0)))
        assertEquals(setOf("SI B11 01 19"), bulletins("P0562", car("X5", 2019, 3.0)))
        assertEquals(emptySet(), bulletins("P0562", car("330i", 2019, 2.0)))
        assertEquals(emptySet(), bulletins("P0562", car("330i", 2021, 2.0)))
        assertEquals(emptySet(), bulletins("P0562", car("M340i", 2022, 3.0)))
    }

    @Test
    fun onlyTheFirstX3GetsTheRubbedVentLine() {
        assertTrue("SI B13 02 19" in bulletins("P0455", car("X3", 2018, 2.0)))
        assertTrue("SI B13 02 19" in bulletins("P0442", car("X3", 2018, 3.0)))
        assertFalse("SI B13 02 19" in bulletins("P0455", car("X3", 2020, 2.0)))
        assertFalse("SI B13 02 19" in bulletins("P0455", car("X4", 2019, 2.0)))
    }

    @Test
    fun aSupraGetsTheB58ReportsAndNoBmwBulletin() {
        val supra = car("GR Supra", 2021, 3.0, make = "Toyota")
        assertEquals(1, ownerFindings("P0299", supra).size)
        assertEquals(1, ownerFindings("P0302", supra).size)
        assertEquals(emptySet(), bulletins("P0171", supra))
    }

    @Test
    fun onlyTheFirstB58GetsTheCrankcaseValveWarranty() {
        listOf("P0171", "P0306").forEach { code ->
            assertTrue("SI B01 14 23" in bulletins(code, car("340i", 2017, 3.0)), code)
            assertTrue("SI B01 14 23" in bulletins(code, car("X3", 2019, 3.0)), code)
            assertFalse("SI B01 14 23" in bulletins(code, car("M340i", 2021, 3.0)), code)
            assertFalse("SI B01 14 23" in bulletins(code, car("540i", 2021, 3.0)), code)
        }
    }

    @Test
    fun lowBoostNamesTheWastegateFaultOfThatCar() {
        assertEquals(setOf("SI B12 28 16"), bulletins("P0299", car("340i", 2016, 3.0)))
        assertEquals(setOf("SI B11 04 24"), bulletins("P0299", car("M340i", 2022, 3.0)))
        assertEquals(emptySet(), bulletins("P0299", car("540i", 2022, 3.0)))
        assertEquals(setOf("SI B01 02 25"), bulletins("P0299", car("M235i xDrive", 2021, 2.0)))
        assertEquals(setOf("SI B01 07 21"), bulletins("P0299", car("530e", 2019, 2.0, Fuel.Hybrid)))
    }

    @Test
    fun anM340iThatVpicCallsA340iGetsTheSameFindings() {
        val byVpic = car("340i", 2023, 3.0)
        listOf("P0171", "P0299", "P0217").forEach { code ->
            assertEquals(variants(code, car("M340i", 2023, 3.0)), variants(code, byVpic), code)
        }
    }

    @Test
    fun aMixtureCodeNamesThePurgeValveWarrantyThatCoversTheCar() {
        assertTrue("SI B01 03 24" in bulletins("P0171", car("M340i", 2022, 3.0)))
        assertTrue("SI B01 04 19" in bulletins("P0171", car("330i", 2017, 2.0)))
        assertTrue("SI B01 04 24" in bulletins("P0171", car("530i", 2017, 2.0)))
        assertEquals(setOf("SI B11 07 17"), bulletins("P0172", car("330i", 2017, 2.0)))
        assertTrue("SI B01 01 26" in bulletins("P0171", car("430i", 2022, 2.0)))
        assertTrue("SI B01 01 26" in bulletins("P0171", car("840i", 2021, 3.0)))
        assertEquals(setOf("SI B01 13 25"), bulletins("P0171", car("330e", 2017, 2.0, Fuel.PlugInHybrid)))
        assertEquals(setOf("SI B01 14 25"), bulletins("P0171", car("X5", 2022, 3.0, Fuel.PlugInHybrid)))
        assertEquals(setOf("SI B01 13 25"), bulletins("P0171", car("i8", 2019, 1.5, Fuel.PlugInHybrid)))
        assertEquals(setOf("SI B01 03 24"), bulletins("P0171", car("640xi", 2018, 3.0)))
        assertEquals(emptySet(), bulletins("P0171", car("640i", 2018, 3.0)))
    }

    @Test
    fun aPurgeValveThatBreaksInsideAlsoNamesTheWarrantyThatPaysForIt() {
        val finding = variants("P0441", car("340i", 2017, 3.0)).single { (it.source as? Bulletin)?.number == "SI B13 04 20" }.finding
        assertTrue("SI B01 02 24" in finding, finding)
    }

    @Test
    fun anX3MHasAnotherEngineAndGetsOnlyTheBulletinsThatNameIt() {
        val m40i = car("X3", 2021, 3.0, trim = "M40i")
        val x3M = car("X3", 2021, 3.0, trim = "X3 M/M Competition")
        assertEquals(1, ownerFindings("P0299", m40i).size)
        assertEquals(emptyList(), ownerFindings("P0299", x3M))
        assertEquals(setOf("SI B01 03 24", "SI B16 03 22"), bulletins("P0441", x3M))
    }

    @Test
    fun aThrottleCanFreezeOnlyOnTheCarsWithTheNewerFour() {
        assertEquals(setOf("SI B12 04 20"), bulletins("P2112", car("X1", 2020, 2.0)))
        assertEquals(setOf("SI B12 04 20"), bulletins("P2112", car("X2", 2019, 2.0)))
        assertEquals(emptySet(), bulletins("P2112", car("X1", 2018, 2.0)))
    }

    @Test
    fun aHybridMisfireNamesTheSoftwareAndAGasolineOneDoesNot() {
        assertEquals(setOf("SI B12 10 21"), bulletins("P0301", car("330e", 2021, 2.0, Fuel.PlugInHybrid)))
        assertEquals(setOf("SI B12 10 21"), bulletins("P0301", car("530e", 2019, 2.0, Fuel.PlugInHybrid)))
        assertEquals(setOf("SI B12 10 21"), bulletins("P0301", car("X3", 2021, 2.0, Fuel.PlugInHybrid)))
        assertEquals(emptySet(), bulletins("P0301", car("X3", 2021, 2.0)))
        assertEquals(emptySet(), bulletins("P0301", car("330i", 2021, 2.0)))
    }

    @Test
    fun anOlderEngineWithTheSameSizeGetsNoB46B48OrB58Finding() {
        val sharedWithOlderEngines = setOf(LOST_CRANK_SIGNAL.source)
        val bSeries = BMW_B_SERIES_BULLETIN_VARIANTS + BMW_B_SERIES_OWNER_REPORTS
        nearMisses.forEach { car ->
            val fitting = bSeries.filter { variant -> variant.source !in sharedWithOlderEngines && variant.cars.any { it.fits(car) } }
            assertEquals(emptyList(), fitting.map { it.finding }, "${car.year} ${car.model}")
        }
    }

    @Test
    fun theCrankSensorBulletinAlsoCoversTheOlderEnginesItNames() {
        assertEquals(setOf("SI B12 23 19"), bulletins("P0420", car("330i", 2018, 2.0)))
        assertEquals(setOf("SI B12 23 19"), bulletins("P0420", car("430i", 2019, 2.0)))
        assertEquals(setOf("SI B12 23 19"), bulletins("P0420", car("328i", 2016, 2.0)))
        assertEquals(emptySet(), bulletins("P0420", car("M340i", 2021, 3.0)))
    }

    @Test
    fun eachFindingGivesATestAndAFixAndIsShortEnoughToSay() {
        (BMW_B_SERIES_BULLETIN_VARIANTS + BMW_B_SERIES_OWNER_REPORTS).forEach { variant ->
            assertTrue("Test: " in variant.finding && "Fix: " in variant.finding, variant.finding)
            assertTrue(variant.finding.split(" ").size in 60..110, variant.finding)
        }
    }
}
