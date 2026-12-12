package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import kotlin.test.Test
import kotlin.test.assertEquals

class HeardDetailsTest {
    private val reading = OdometerReading(Miles(88_000), at(1_700_000_000))
    private val fresh = CarId("fresh")
    private val corolla = CarId("corolla")
    private val twoCars = Garage().add(CarId("civic"), "Daily driver", civicVin).add(corolla, "Mum's Corolla")

    @Test
    fun whatOttoHearsIsSavedOnTheSelectedCar() {
        val heard = twoCars.hear(CarDetails("Toyota", null, 2018, null, Fuel.Hybrid), reading, fresh)
        assertEquals(CarDetails("Toyota", null, 2018, null, Fuel.Hybrid), heard.car(corolla)?.told)
        assertEquals(reading, heard.car(corolla)?.odometer)
        assertEquals(twoCars.cars.map { it.id }, heard.cars.map { it.id })
    }

    @Test
    fun aLaterAnswerKeepsWhatWasToldBefore() {
        val heard = twoCars
            .hear(CarDetails("Subaru", null, null, null, null), null, fresh)
            .hear(CarDetails(null, null, 2016, null, null), null, fresh)
        assertEquals(CarDetails("Subaru", null, 2016, null, null), heard.car(corolla)?.told)
        assertEquals(null, heard.car(corolla)?.odometer)
    }

    @Test
    fun withNoCarTheFirstAnswerStartsTheFirstCarNamedForWhatWasHeard() {
        val heard = Garage().hear(CarDetails("Subaru", "Outback", null, null, null), reading, fresh)
        val car = heard.car(fresh)
        assertEquals(fresh, heard.selected)
        assertEquals("Subaru Outback", car?.name)
        assertEquals(CarDetails("Subaru", "Outback", null, null, null), car?.told)
        assertEquals(reading, car?.odometer)
    }

    @Test
    fun aFirstCarWithNoMakeOrModelYetIsCalledNewCar() {
        assertEquals("New car", Garage().hear(CarDetails(null, null, 2016, null, null), null, fresh).car(fresh)?.name)
    }
}
