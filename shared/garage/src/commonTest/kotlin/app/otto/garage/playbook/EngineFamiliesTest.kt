package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.EngineDrawing
import app.otto.model.EngineLayout
import app.otto.model.EngineMount
import app.otto.model.EnginePlan
import app.otto.model.Fuel
import app.otto.model.IgnitionCoils
import app.otto.model.Induction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EngineFamiliesTest {
    private fun engineOf(make: String, model: String, year: Int, liters: Double, induction: Induction? = null) =
        EngineFamilies.of(CarDetails(make, model, year, Engine.Combustion(liters, null, induction = induction), Fuel.Gasoline))?.engine

    @Test
    fun aHondaSitsCrosswiseAndABmwLengthwise() {
        assertEquals(EngineMount.Crosswise, engineOf("Honda", "CR-V", 2009, 2.4)?.plan?.mount)
        assertEquals(EngineMount.Lengthwise, engineOf("BMW", "328i", 2009, 3.0)?.plan?.mount)
    }

    @Test
    fun theSameEcoBoostSitsLengthwiseInATruckAndCrosswiseInAnExplorer() {
        assertEquals(EngineMount.Lengthwise, engineOf("Ford", "F-150", 2019, 3.5)?.plan?.mount)
        assertEquals(EngineMount.Crosswise, engineOf("Ford", "Explorer", 2014, 3.5, Induction.Turbocharged)?.plan?.mount)
    }

    @Test
    fun theJeepFourLiterSharesItsCoils() {
        assertEquals(IgnitionCoils.Shared, engineOf("Jeep", "Cherokee", 1998, 4.0)?.plan?.coils)
    }

    @Test
    fun theTypeRSharesItsNumberingWithTheOtherKSeriesCars() {
        assertEquals(engineOf("Honda", "CR-V", 2009, 2.4), engineOf("Honda", "Civic Type R", 2008, 2.0))
    }

    @Test
    fun anEngineWithALeakListButNoNumberingIsDrawnAsATypicalOne() {
        val civic = CarDetails("Honda", "Civic", 1998, Engine.Combustion(1.6, 4), Fuel.Gasoline)
        assertNull(EngineFamilies.of(civic))
        assertEquals(EngineDrawing(EnginePlan.typical(EngineLayout.Inline4), ofThisCar = false), VacuumLeakMaps.of(civic).drawing)
    }

    @Test
    fun anEngineWithNoSourceHasNoFamily() {
        assertNull(engineOf("Toyota", "Camry", 2016, 3.5))
        assertNull(EngineFamilies.of(CarDetails.None))
    }

    @Test
    fun everyFamilyHasItsOwnLeakList() {
        EngineFamilies.all.forEach { family ->
            assertEquals(1, VacuumLeakMaps.engines.count { it.drawing == EngineDrawing(family.engine.plan, ofThisCar = true) && it.cars == family.cars }, family.name)
        }
    }
}
