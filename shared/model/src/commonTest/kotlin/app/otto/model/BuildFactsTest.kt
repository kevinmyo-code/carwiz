package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class BuildFactsTest {
    private fun kind(engine: Engine?, form: EngineForm? = null) = BuildFacts("F-150", engine, Build(engineForm = form)).engineKind

    @Test
    fun anEngineIsNamedByItsBoostAndItsCylinders() {
        assertEquals("turbo V6", kind(Engine.Combustion(3.5, 6, induction = Induction.Turbocharged), EngineForm.V))
        assertEquals("flat-4", kind(Engine.Combustion(2.5, 4), EngineForm.Flat))
        assertEquals("supercharged 8-cylinder", kind(Engine.Combustion(5.0, 8, induction = Induction.Supercharged)))
    }

    @Test
    fun aFormWithNoCylinderCountSaysNothing() {
        assertEquals(null, kind(Engine.Combustion(3.5, null), EngineForm.V))
        assertEquals("turbo", kind(Engine.Combustion(3.5, null, induction = Induction.Turbocharged)))
    }

    @Test
    fun anElectricMotorOrNoEngineHasNoKind() {
        assertEquals(null, kind(Engine.ElectricMotor))
        assertEquals(null, kind(null))
    }
}
