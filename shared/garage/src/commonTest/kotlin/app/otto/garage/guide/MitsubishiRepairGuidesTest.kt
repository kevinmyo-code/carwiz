package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MitsubishiRepairGuidesTest {
    private fun guides(model: String, year: Int, liters: Double? = null): List<String> = checkedRepairGuides
        .forCar(CarDetails("Mitsubishi", model, year, liters?.let { Engine.Combustion(it, 4) }, Fuel.Gasoline))
        .map { it.id }

    @Test
    fun flashCodesAreForTheOldLancerAndNotForOnesThatSpeakObd2() {
        assertTrue("ck-lancer-flash-codes" in guides("Lancer", 1998))
        assertTrue("ck-lancer-flash-codes" in guides("Lancer CK", 2002))
        assertFalse("ck-lancer-flash-codes" in guides("Lancer", 2002))
        assertFalse("ck-lancer-flash-codes" in guides("Mirage", 1998))
        assertFalse("ck-lancer-flash-codes" in guides("Lancer Evolution", 1998))
    }

    @Test
    fun theEvoGuidesStayOffTheOldEvoAndThePlainLancer() {
        assertTrue("evo-x-sst-fluid" in guides("Evo X", 2010))
        assertEquals(emptyList(), guides("Lancer Evolution", 2006, 2.0))
        assertEquals(listOf("lancer-cvt-fluid"), guides("Lancer", 2012, 2.0))
    }

    @Test
    fun anOutlanderGetsTheFluidGuideOfItsOwnTransmission() {
        assertEquals(listOf("outlander-2003-transmission-fluid-check"), guides("Outlander", 2005))
        assertTrue("outlander-cvt-fluid" in guides("Outlander", 2010, 2.4))
        assertFalse("outlander-cvt-fluid" in guides("Outlander", 2010, 3.0))
        assertTrue("outlander-v6-transmission-fluid-check" in guides("Outlander", 2010, 3.0))
    }

    @Test
    fun theFourCylinderOutlanderWithTheCvt8GetsItsOwnGuides() {
        val cvt8 = listOf("outlander-cvt-8-fluid", "outlander-cvt-water-hose")
        val engine = listOf("outlander-2014-spark-plugs", "outlander-pcv-valve", "outlander-maf-sensor", "outlander-purge-valve")
        assertEquals((cvt8 + engine).toSet(), guides("Outlander", 2020, 2.4).toSet())
        assertEquals(engine.toSet(), guides("Outlander", 2015, 2.4).toSet())
        assertEquals(listOf("outlander-purge-valve"), guides("Outlander", 2020, 3.0))
        assertEquals(listOf("outlander-purge-valve"), guides("Outlander", 2020))
    }
}
