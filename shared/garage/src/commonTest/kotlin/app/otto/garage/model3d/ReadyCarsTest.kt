package app.otto.garage.model3d

import app.otto.garage.SavedCar
import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.CarDetails
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadyCarsTest {
    private fun carShownFor(make: String?, model: String?, year: Int?, build: Build = Build.None): String? =
        SavedCar(CarId("car"), "Moose", vin = null, scans = emptyList(), told = CarDetails(make, model, year, null, null, build)).readyCar?.id

    @Test
    fun aCherokeeOfTheseYearsShowsTheXj() {
        assertEquals(listOf("jeep-cherokee-xj", "jeep-cherokee-xj"), listOf(1997, 2001).map { carShownFor("jeep", "Cherokee", it) })
    }

    @Test
    fun a128iShowsTheCoupeUnlessItIsAConvertible() {
        val shown = listOf(null, BodyStyle.Coupe, BodyStyle.Convertible).map { carShownFor("BMW", "128i", 2011, Build(body = it)) }
        assertEquals(listOf("bmw-1-series-e82", "bmw-1-series-e82", null), shown)
    }

    @Test
    fun anF150ShowsTheFourDoorTruckUnlessItHasAnotherCab() {
        val shown = listOf(null, Cab.Crew, Cab.Extended, Cab.Regular).map { carShownFor("FORD", "F-150", 2016, Build(cab = it)) }
        assertEquals(listOf("ford-f-150-2015", "ford-f-150-2015", null, null), shown)
    }

    @Test
    fun anOutlanderShowsOnlyInTheYearsWithThisNose() {
        val shown = (2018..2022).map { carShownFor("Mitsubishi", "Outlander", it) }
        assertEquals(listOf(null, "mitsubishi-outlander-2019", "mitsubishi-outlander-2019", null, null), shown)
    }

    @Test
    fun aCarWithNoModelOfItsOwnShowsNone() {
        val others = listOf(
            carShownFor("Jeep", "Cherokee", 1996),
            carShownFor("Jeep", "Cherokee", 2015),
            carShownFor("Jeep", "Grand Cherokee", 1999),
            carShownFor("Jeep", "Cherokee", null),
            carShownFor("BMW", "135i", 2011),
            carShownFor("Ford", "F-150", 2018),
            carShownFor(null, null, null),
        )
        assertEquals(List(others.size) { null }, others)
    }

    @Test
    fun noTwoCarsShareAnId() {
        assertEquals(readyCars.size, readyCars.map(ReadyCar::id).toSet().size)
    }
}
