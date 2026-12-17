package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CarDetailsTest {
    @Test
    fun eachBlankDetailIsFilledFromTheOtherAndEachKnownDetailIsKept() {
        val fromVin = CarDetails("TOYOTA", "Corolla", null, null, Fuel.Gasoline)
        val told = CarDetails("Toyota", null, 2018, Engine.Combustion(1.8, 4), Fuel.Hybrid)
        assertEquals(CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), fromVin.orElse(told))
    }

    @Test
    fun eachBlankPartOfTheBuildIsFilledFromTheOther() {
        val fromVin = CarDetails.None.copy(build = Build(trim = "EX-V6", body = BodyStyle.Coupe))
        val told = CarDetails.None.copy(build = Build(trim = "LX", transmission = Transmission(Gearbox.Manual, 5)))
        assertEquals(Build(trim = "EX-V6", body = BodyStyle.Coupe, transmission = Transmission(Gearbox.Manual, 5)), fromVin.orElse(told).build)
    }

    @Test
    fun noDetailsFillNothing() {
        val told = CarDetails("Toyota", null, 2018, null, null)
        assertEquals(told, CarDetails.None.orElse(told))
        assertEquals(told, told.orElse(CarDetails.None))
    }

    @Test
    fun anEngineOfTheSameSizeFillsItsBlankPartsFromTheOther() {
        val told = CarDetails.None.copy(engine = Engine.Combustion(3.5, 6, induction = Induction.Turbocharged, name = "twin turbo EcoBoost"))
        val fromVin = CarDetails.None.copy(engine = Engine.Combustion(3.5, null, code = "GTDI"))
        assertEquals(Engine.Combustion(3.5, 6, "GTDI", Induction.Turbocharged, "twin turbo EcoBoost"), told.orElse(fromVin).engine)
    }

    @Test
    fun anEngineOfAnotherSizeKeepsOnlyItsOwnParts() {
        val told = CarDetails.None.copy(engine = Engine.Combustion(5.0, 8))
        val fromVin = CarDetails.None.copy(engine = Engine.Combustion(3.5, 6, induction = Induction.Turbocharged))
        assertEquals(Engine.Combustion(5.0, 8), told.orElse(fromVin).engine)
    }
}
