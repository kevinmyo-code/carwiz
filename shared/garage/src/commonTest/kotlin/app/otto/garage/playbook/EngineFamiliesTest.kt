package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.EngineMount
import app.otto.model.Fuel
import app.otto.model.IgnitionCoils
import app.otto.model.Induction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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
    fun anEngineWithNoSourceHasNoFamily() {
        assertNull(engineOf("Toyota", "Camry", 2016, 3.5))
        assertNull(EngineFamilies.of(CarDetails.None))
    }

    @Test
    fun everyFamilyHasItsOwnLeakList() {
        EngineFamilies.all.forEach { family -> assertNotNull(VacuumLeakMaps.engines.singleOrNull { it.family == family }, family.name) }
    }
}
