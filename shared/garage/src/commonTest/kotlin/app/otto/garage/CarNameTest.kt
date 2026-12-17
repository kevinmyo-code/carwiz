package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals

class CarNameTest {
    private val now = at(1_700_000_000)
    private val fresh = CarId("fresh")
    private val corolla = CarId("corolla")

    private fun Garage.told(make: String? = null, model: String? = null, year: Int? = null, notKnown: Set<CriticalDetail> = emptySet()) =
        hear(CarDetails(make, model, year, null, null), null, notKnown, now, fresh)

    private fun name(garage: Garage, id: CarId = fresh): String? = garage.car(id)?.name

    @Test
    fun aFirstCarWithNoMakeOrModelYetIsCalledNewCar() {
        assertEquals("New car", name(Garage().told(year = 2016)))
    }

    @Test
    fun aFirstCarIsNamedForItsYearMakeAndModel() {
        assertEquals("2016 Subaru Outback", name(Garage().told(make = "Subaru", model = "Outback", year = 2016)))
    }

    @Test
    fun aFirstCarWhoseMakeTheUserDoesNotKnowIsNamedForItsYearAndModel() {
        val setUp = Garage().told(year = 2016).told(notKnown = setOf(CriticalDetail.Make)).told(model = "Civic")
        assertEquals("2016 Civic", name(setUp))
    }

    @Test
    fun theNameGrowsAsSetupLearnsMore() {
        val makeOnly = Garage().told(make = "Subaru")
        assertEquals("Subaru", name(makeOnly))
        assertEquals("2016 Subaru Outback", name(makeOnly.told(model = "Outback").told(year = 2016)))
    }

    @Test
    fun aCorrectionRenamesACarOttoNamed() {
        val named = Garage().told(make = "Subaru", model = "Outback")
        assertEquals("Subaru Forester", name(named.told(model = "Forester")))
    }

    @Test
    fun aNameTheUserGaveIsNeverReplaced() {
        val twoCars = Garage().add(CarId("civic"), "Daily driver", civicVin).add(corolla, "Mum's Corolla")
        assertEquals("Mum's Corolla", name(twoCars.told(make = "Toyota", model = "Corolla", year = 2018), corolla))
    }

    @Test
    fun aNameTheUserGaveLaterIsNeverReplaced() {
        val renamed = Garage().told(make = "Subaru", model = "Outback").rename(fresh, "The wagon")
        assertEquals("The wagon", name(renamed.told(year = 2016)))
    }

    @Test
    fun aVinDecodeNamesANewCar() {
        val unnamed = Garage().told(year = 2018).withVin(fresh, corollaVin)
        val decoded = unnamed.decoded(fresh, corollaVin, VinDecode.Decoded(CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline), emptySet()))
        assertEquals("2018 Toyota Corolla", name(decoded))
    }

    private fun spoken(garage: Garage, id: CarId = fresh): String? = garage.car(id)?.spokenName

    @Test
    fun aCarOttoNamedIsSpokenOfByItsModel() {
        assertEquals("the F-150", spoken(Garage().told(make = "Ford", model = "F-150", year = 2016)))
    }

    @Test
    fun aCarOttoNamedWithNoModelYetIsSpokenOfByItsMake() {
        assertEquals("the Ford", spoken(Garage().told(make = "Ford", year = 2016)))
    }

    @Test
    fun aNewCarWithNoMakeOrModelHasNoSpokenName() {
        assertEquals(null, spoken(Garage().told(year = 2016)))
    }

    @Test
    fun aCarTheUserNamedIsSpokenOfByThatName() {
        val renamed = Garage().told(make = "Ford", model = "F-150", year = 2016).rename(fresh, "Big Red")
        assertEquals("Big Red", spoken(renamed))
    }

    private fun Garage.withVin(id: CarId, vin: Vin): Garage = copy(cars = cars.map { if (it.id == id) it.copy(vin = vin) else it })
}
