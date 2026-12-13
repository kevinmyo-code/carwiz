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
}
