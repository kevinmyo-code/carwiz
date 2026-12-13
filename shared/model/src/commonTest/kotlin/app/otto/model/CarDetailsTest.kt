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
    fun noDetailsFillNothing() {
        val told = CarDetails("Toyota", null, 2018, null, null)
        assertEquals(told, CarDetails.None.orElse(told))
        assertEquals(told, told.orElse(CarDetails.None))
    }
}
