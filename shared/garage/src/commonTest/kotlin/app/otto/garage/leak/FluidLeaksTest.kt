package app.otto.garage.leak

import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.LeakingFluid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FluidLeaksTest {
    private val n52 = Engine.Combustion(liters = 3.0, cylinders = 6)

    private fun parts(model: String, year: Int, engine: Engine? = n52): List<Pair<String, LeakingFluid>> =
        checkedFluidLeaks.forCar(CarDetails("BMW", model, year, engine, Fuel.Gasoline)).map { it.part to it.fluid }

    @Test
    fun anN52ThreeSeriesGetsItsSpotsInCheckOrder() {
        assertEquals(
            listOf(
                "Valve cover gasket" to LeakingFluid.EngineOil,
                "Oil filter housing gasket" to LeakingFluid.EngineOil,
                "Electric water pump and thermostat" to LeakingFluid.Coolant,
            ),
            parts("328i", 2008),
        )
    }

    @Test
    fun anN52FiveSeriesGetsTheOilSpotsOnly() {
        assertEquals(listOf("Valve cover gasket" to LeakingFluid.EngineOil, "Oil filter housing gasket" to LeakingFluid.EngineOil), parts("528i", 2009))
    }

    @Test
    fun aCarOutsideTheTableGetsNoSpots() {
        assertEquals(emptyList(), parts("328i", 2014))
        assertEquals(emptyList(), checkedFluidLeaks.forCar(CarDetails("Honda", "Accord", 2016, null, null)))
        assertEquals(emptyList(), checkedFluidLeaks.forCar(CarDetails.None))
    }

    @Test
    fun aSpotThatNamesAnEngineSizeStaysSilentUntilTheEngineIsKnown() {
        assertEquals(emptyList(), parts("X3", 2008, engine = null))
        assertEquals(2, parts("X3", 2008).size)
    }

    @Test
    fun everyGuideASpotNamesIsAShippedGuide() {
        val named = checkedFluidLeaks.all.mapNotNull { it.guide }.toSet()
        assertEquals(emptySet(), named - checkedRepairGuides.all.map { it.id }.toSet())
    }

    @Test
    fun everyGuideASpotNamesFitsACarTheSpotFits() {
        checkedFluidLeaks.all.filter { it.guide != null }.forEach { leak ->
            val guide = checkedRepairGuides.named(leak.guide!!)!!
            assertTrue(leak.cars.any { it in guide.cars }, "${leak.part} names ${leak.guide}, which shares none of its cars")
        }
    }

    private fun oilSpots(make: String, model: String, year: Int, liters: Double): List<String> =
        checkedFluidLeaks.forCar(CarDetails(make, model, year, Engine.Combustion(liters = liters, cylinders = 4), Fuel.Gasoline))
            .filter { it.fluid == LeakingFluid.EngineOil }.map { it.part }

    @Test
    fun aBSeriesBmwGetsOnlyTheLeaksBmwFoundOnItsBody() {
        val four = Engine.Combustion(liters = 2.0, cylinders = 4)
        assertEquals(
            listOf("Oil filter housing", "Coolant vent line at the cylinder head", "Oil return line at the turbo"),
            parts("330i", 2018, four).map { it.first },
        )
        assertEquals(listOf("Breathing line from the cylinder head to the coolant tank"), parts("530i", 2019, four).map { it.first })
        assertEquals(listOf("Quick connectors on the coolant hoses, in deep cold"), parts("X3", 2019, four).map { it.first })
        assertTrue("Heater hose at the steering shaft" in parts("540i", 2018).map { it.first })
        assertTrue("Heater hose at the steering shaft" in parts("740i", 2017).map { it.first })
        assertTrue("Heater hose at the steering shaft" !in parts("540i", 2019).map { it.first })
    }

    @Test
    fun eachTesterCarWithACheckedSourceGetsItsOwnSpots() {
        assertEquals(listOf("Valve cover gasket", "Cam angle sensor O-ring", "Front cam and crankshaft seals", "Oil pressure switch"), oilSpots("Mazda", "Miata", 1995, 1.8))
        assertEquals(listOf("Valve cover gasket", "Front cam and crankshaft seals"), oilSpots("Mazda", "Miata", 2001, 1.8))
        assertEquals(listOf("Valve cover gasket", "Oil filter adapter seals", "Oil pan gasket"), oilSpots("Jeep", "Cherokee", 1995, 4.0))
        assertEquals(listOf("Front crankshaft oil seal"), oilSpots("Mitsubishi", "Lancer Evolution", 2010, 2.0))
        assertEquals(
            listOf(
                "VTEC solenoid gaskets",
                "Distributor O-ring",
                "Valve cover gasket and spark plug seals",
                "Cam and crank seals behind the timing belt",
                "Rear main oil seal",
            ),
            oilSpots("Honda", "Civic", 1999, 1.6),
        )
        assertEquals(listOf("Valve cover gasket"), oilSpots("Honda", "Civic Si", 2008, 2.0))
        assertEquals(emptyList(), oilSpots("Honda", "Civic", 2008, 1.8))
        assertEquals(listOf("Valve cover gasket", "Front crankshaft seal"), oilSpots("Honda", "CR-V", 2008, 2.4))
        assertEquals(listOf("Front crankshaft seal"), oilSpots("Honda", "CR-V", 2005, 2.4))
        assertEquals(listOf("Front crankshaft oil seal", "Timing chain case joint"), oilSpots("Mitsubishi", "Lancer Evolution", 2008, 2.0))
        assertEquals(listOf("Valve cover gasket", "Front crankshaft seal"), oilSpots("Nissan", "240SX", 1993, 2.4))
        assertEquals(listOf("Spark plug hole gaskets"), oilSpots("Suzuki", "Swift Sport", 2008, 1.6))
        assertEquals(emptyList(), oilSpots("Suzuki", "Swift", 2008, 1.3))
        assertEquals(emptyList(), oilSpots("Suzuki", "Swift+", 2008, 1.6))
        assertEquals(listOf("Oil pan seal"), oilSpots("Ford", "F-150", 2018, 3.5))
        assertEquals(listOf("Valve cover gasket", "Oil filter housing gasket"), oilSpots("BMW", "328i", 1997, 2.8))
        assertEquals(listOf("Valve cover gasket", "Oil filter housing gasket"), oilSpots("BMW", "M3", 1998, 3.2))
        assertEquals(listOf("Valve cover gasket"), oilSpots("BMW", "318i", 1997, 1.9))
        assertEquals(listOf("Valve cover gasket", "Oil filter housing gasket"), oilSpots("BMW", "330i", 2003, 3.0))
        assertEquals(listOf("Valve cover gasket and plug tube seals"), oilSpots("BMW", "M3", 2004, 3.2))
        assertEquals(listOf("Turbo band clamp", "Oil filter housing"), oilSpots("BMW", "340i", 2017, 3.0))
        assertEquals(listOf("Oil filter housing" to LeakingFluid.Coolant), parts("330i", 2020, Engine.Combustion(liters = 2.0, cylinders = 4)))
    }

    @Test
    fun everyE46GetsThePowerSteeringHosesAndAnE36AndAnE90DoNot() {
        val hoses = "Power steering hoses at the reservoir" to LeakingFluid.PowerSteeringFluid
        listOf(parts("330i", 2003), parts("325xi", 2005), parts("328i", 1999), parts("M3", 2004)).forEach { assertEquals(1, it.count(hoses::equals)) }
        listOf(parts("328i", 1997), parts("M3", 1998), parts("328i", 2008)).forEach { assertEquals(false, hoses in it) }
    }

    @Test
    fun onlyAnE46FromTheFirstYearsGetsTheTorqueConverterSeal() {
        val seal = "Torque converter seal on the GM automatic" to LeakingFluid.TransmissionFluid
        listOf(parts("328i", 1999), parts("330xi", 2001)).forEach { assertEquals(true, seal in it) }
        listOf(parts("330xi", 2002), parts("M3", 2001), parts("328i", 1997)).forEach { assertEquals(false, seal in it) }
    }

    private fun miataSpots(year: Int, liters: Double): List<Pair<String, LeakingFluid>> =
        checkedFluidLeaks.forCar(CarDetails("Mazda", "MX-5 Miata", year, Engine.Combustion(liters = liters, cylinders = 4), Fuel.Gasoline)).map { it.part to it.fluid }

    @Test
    fun aLaterMx5GetsOnlyTheSpotsMazdaNamesForItsYears() {
        assertEquals(listOf("Water pump" to LeakingFluid.Coolant), miataSpots(2008, 2.0))
        assertEquals(listOf("Drive belt tensioner" to LeakingFluid.EngineOil, "Water pump" to LeakingFluid.Coolant), miataSpots(2018, 2.0))
        assertEquals(listOf("Water pump" to LeakingFluid.Coolant), miataSpots(2020, 2.0))
        assertEquals(emptyList(), miataSpots(2023, 2.0))
    }

    private fun evoFuelSpots(year: Int): List<String> =
        checkedFluidLeaks.forCar(CarDetails("Mitsubishi", "Lancer Evolution", year, null, Fuel.Gasoline)).filter { it.fluid == LeakingFluid.Fuel }.map { it.part }

    @Test
    fun anEvoXGetsTheFuelLeakOfItsOwnRecall() {
        assertEquals(listOf("Fuel return pipe"), evoFuelSpots(2009))
        assertEquals(emptyList(), evoFuelSpots(2012))
        assertEquals(listOf("Fuel tank, at the right parking brake cable"), evoFuelSpots(2015))
    }

    @Test
    fun a240SxGetsItsClutchFluidSpotsAndOnlyTheSingleCamOneGetsTheOilSwitch() {
        fun fits(year: Int, liters: Double) =
            checkedFluidLeaks.forCar(CarDetails("Nissan", "240SX", year, Engine.Combustion(liters = liters, cylinders = 4), Fuel.Gasoline))
                .map { it.part to it.fluid }
        val clutch = listOf("Clutch slave cylinder" to LeakingFluid.BrakeFluid, "Clutch master cylinder" to LeakingFluid.BrakeFluid)
        assertEquals(clutch, fits(1997, 2.4).filter { it.second == LeakingFluid.BrakeFluid })
        assertTrue("Oil pressure switch" to LeakingFluid.EngineOil in fits(1990, 2.4))
        assertTrue("Oil pressure switch" to LeakingFluid.EngineOil !in fits(1993, 2.4))
        assertEquals(emptyList(), fits(1992, 2.0))
    }

    private fun f150Spots(year: Int, induction: Induction? = null): List<String> =
        checkedFluidLeaks.forCar(CarDetails("Ford", "F-150", year, Engine.Combustion(liters = 3.5, cylinders = 6, induction = induction), Fuel.Gasoline)).map { it.part }

    @Test
    fun anF150SoldWithAPlainV6TooGetsTheEcoBoostSpotsOnlyOnceItsTurbosAreKnown() {
        assertEquals(listOf("Turbo coolant line fittings"), f150Spots(2012))
        assertEquals(emptyList(), f150Spots(2016))
        assertEquals(listOf("Turbo coolant line fittings"), f150Spots(2016, Induction.Turbocharged))
        assertEquals(emptyList(), f150Spots(2017))
        assertEquals(listOf("Oil pan seal"), f150Spots(2017, Induction.Turbocharged))
    }

    @Test
    fun aPentastarOilFilterHousingIsASpotForOilAndForCoolant() {
        val wrangler = CarDetails("Jeep", "Wrangler", 2014, Engine.Combustion(liters = 3.6, cylinders = 6), Fuel.Gasoline)
        assertEquals(
            listOf("Oil filter housing" to LeakingFluid.EngineOil, "Oil filter housing" to LeakingFluid.Coolant),
            checkedFluidLeaks.forCar(wrangler).map { it.part to it.fluid },
        )
    }

    @Test
    fun aSpotMissingWhatTheVoiceToolNeedsIsRefused() {
        val leak = FluidLeak("Water pump", LeakingFluid.Coolant, listOf(CarMatch("Jeep", setOf("Cherokee"), 1991..2001)), "Look at the weep hole.", null, "https://example.com/pump")
        listOf(
            { leak.copy(part = " ") },
            { leak.copy(cars = emptyList()) },
            { leak.copy(look = "") },
            { leak.copy(source = "http://example.com/pump") },
        ).forEach { build -> assertFailsWith<IllegalArgumentException> { build() } }
    }
}
