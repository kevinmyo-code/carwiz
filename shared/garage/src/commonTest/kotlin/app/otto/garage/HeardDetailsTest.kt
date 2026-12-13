package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

class HeardDetailsTest {
    private val now = at(1_700_000_000)
    private val reading = OdometerReading(Miles(88_000), now, OdometerSource.Told)
    private val fresh = CarId("fresh")
    private val corolla = CarId("corolla")
    private val twoCars = Garage().add(CarId("civic"), "Daily driver", civicVin).add(corolla, "Mum's Corolla")

    @Test
    fun whatOttoHearsIsSavedOnTheSelectedCar() {
        val heard = twoCars.hear(CarDetails("Toyota", null, 2018, null, Fuel.Hybrid), Miles(88_000), emptySet(), now, fresh)
        assertEquals(CarDetails("Toyota", null, 2018, null, Fuel.Hybrid), heard.car(corolla)?.told)
        assertEquals(reading, heard.car(corolla)?.odometers?.told)
        assertEquals(twoCars.cars.map { it.id }, heard.cars.map { it.id })
    }

    @Test
    fun aLaterAnswerKeepsWhatWasToldBefore() {
        val heard = twoCars
            .hear(CarDetails("Subaru", null, null, null, null), null, emptySet(), now, fresh)
            .hear(CarDetails(null, null, 2016, null, null), null, emptySet(), now, fresh)
        assertEquals(CarDetails("Subaru", null, 2016, null, null), heard.car(corolla)?.told)
        assertEquals(null, heard.car(corolla)?.odometers?.told)
    }

    @Test
    fun withNoCarTheFirstAnswerStartsTheFirstCarNamedForWhatWasHeard() {
        val heard = Garage().hear(CarDetails("Subaru", "Outback", null, null, null), Miles(88_000), emptySet(), now, fresh)
        val car = heard.car(fresh)
        assertEquals(fresh, heard.selected)
        assertEquals("Subaru Outback", car?.name)
        assertEquals(CarDetails("Subaru", "Outback", null, null, null), car?.told)
        assertEquals(reading, car?.odometers?.told)
    }

    @Test
    fun aFirstCarWithNoMakeOrModelYetIsCalledNewCar() {
        assertEquals("New car", Garage().hear(CarDetails(null, null, 2016, null, null), null, emptySet(), now, fresh).car(fresh)?.name)
    }

    @Test
    fun aFirstCarIsNamedOnlyOnceBothMakeAndModelAreKnown() {
        val makeOnly = Garage().hear(CarDetails("Subaru", null, null, null, null), null, emptySet(), now, fresh)
        assertEquals("New car", makeOnly.car(fresh)?.name)
        val both = makeOnly.hear(CarDetails(null, "Outback", null, null, null), null, emptySet(), now, fresh)
        assertEquals("Subaru Outback", both.car(fresh)?.name)
    }

    @Test
    fun aNameTheUserGaveIsNeverReplaced() {
        val heard = twoCars.hear(CarDetails("Toyota", "Corolla", null, null, null), null, emptySet(), now, fresh)
        assertEquals("Mum's Corolla", heard.car(corolla)?.name)
    }

    @Test
    fun theFirstCarIsNotRenamedOnceItHasAName() {
        val named = Garage().hear(CarDetails("Subaru", "Outback", null, null, null), null, emptySet(), now, fresh)
        val corrected = named.hear(CarDetails("Subaru", "Forester", null, null, null), null, emptySet(), now, fresh)
        assertEquals("Subaru Outback", corrected.car(fresh)?.name)
    }

    @Test
    fun aDetailTheUserDoesNotKnowIsMarkedWithWhenTheySaidSo() {
        val heard = twoCars.hear(CarDetails("Toyota", null, null, null, null), null, setOf(CriticalDetail.Engine, CriticalDetail.Odometer), now, fresh)
        assertEquals(mapOf(CriticalDetail.Engine to now, CriticalDetail.Odometer to now), heard.car(corolla)?.notKnown)
        assertEquals(emptyList(), heard.car(corolla)?.criticalGaps(now + 29.days)?.filter { it.detail == CriticalDetail.Engine })
    }

    @Test
    fun learningADetailLaterEndsItsNotKnownMark() {
        val heard = twoCars
            .hear(CarDetails.None, null, setOf(CriticalDetail.Engine, CriticalDetail.Odometer), now, fresh)
            .hear(CarDetails(null, null, null, Engine.ElectricMotor, null), Miles(40_000), emptySet(), now + 1.days, fresh)
        assertEquals(emptyMap(), heard.car(corolla)?.notKnown)
    }

    @Test
    fun aDetailGivenInTheSameAnswerIsNotMarkedNotKnown() {
        val heard = twoCars.hear(CarDetails("Toyota", null, null, null, null), null, setOf(CriticalDetail.Make), now, fresh)
        assertEquals(emptyMap(), heard.car(corolla)?.notKnown)
    }
}
