package app.otto.garage.model3d

import app.otto.garage.SavedCar
import app.otto.model.CarDetails
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadyCarsTest {
    private fun carShownFor(make: String?, model: String?, year: Int?): String? =
        SavedCar(CarId("car"), "Moose", vin = null, scans = emptyList(), told = CarDetails(make, model, year, null, null)).readyCar?.id

    @Test
    fun aCherokeeOfTheseYearsShowsTheXj() {
        assertEquals(listOf("jeep-cherokee-xj", "jeep-cherokee-xj"), listOf(1997, 2001).map { carShownFor("jeep", "Cherokee", it) })
    }

    @Test
    fun aCarWithNoModelOfItsOwnShowsNone() {
        val others = listOf(
            carShownFor("Jeep", "Cherokee", 1996),
            carShownFor("Jeep", "Cherokee", 2015),
            carShownFor("Jeep", "Grand Cherokee", 1999),
            carShownFor("Jeep", "Cherokee", null),
            carShownFor(null, null, null),
        )
        assertEquals(List(others.size) { null }, others)
    }

    @Test
    fun noTwoCarsShareAnId() {
        assertEquals(readyCars.size, readyCars.map(ReadyCar::id).toSet().size)
    }
}
