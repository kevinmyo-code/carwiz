package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class CarFormTest {
    private val now = at(1_700_000_000)
    private val id = CarId("by-hand")
    private val empty = CarForm(name = "", vin = "", make = "", model = "", year = "", engine = "", fuel = null, odometer = "")

    private fun added(form: CarForm, units: Units = Units.UsCustomary): SavedCar =
        checkNotNull(Garage().addByHand(id, form, units, now).car(id))

    @Test
    fun anEmptyFormHasNothingWrong() {
        assertEquals(emptySet(), empty.wrong())
    }

    @Test
    fun everyFieldThatDoesNotParseIsWrong() {
        val form = empty.copy(vin = "2T1BURHE0JC00000O", year = "1899", engine = "12", odometer = "-4")
        assertEquals(setOf(FormField.Vin, FormField.Year, FormField.Engine, FormField.Odometer), form.wrong())
    }

    @Test
    fun wordsInANumberFieldAreWrong() {
        assertEquals(setOf(FormField.Year, FormField.Engine, FormField.Odometer), empty.copy(year = "new", engine = "big", odometer = "lots").wrong())
    }

    @Test
    fun aVinIsReadInAnyCaseAndWithSpaceAround() {
        assertEquals(emptySet(), empty.copy(vin = " 2t1burhe0jc000001 ").wrong())
        assertEquals(corollaVin, added(empty.copy(vin = " 2t1burhe0jc000001 ")).vin)
    }

    @Test
    fun aVinAlreadyInTheGarageIsFoundInAnyCase() {
        val garage = Garage().addByHand(id, empty.copy(vin = "2T1BURHE0JC000001"), Units.UsCustomary, now)
        assertTrue(garage.hasVinOf(empty.copy(vin = " 2t1burhe0jc000001 ")))
        assertFalse(garage.hasVinOf(empty.copy(vin = "2T1BURHE0JC000002")))
        assertFalse(garage.hasVinOf(empty))
    }

    @Test
    fun aYearRunsFromNineteenHundredToNextYear() {
        val next = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year + 1
        assertEquals(emptySet(), empty.copy(year = "1900").wrong())
        assertEquals(emptySet(), empty.copy(year = "$next").wrong())
        assertEquals(setOf(FormField.Year), empty.copy(year = "${next + 1}").wrong())
    }

    @Test
    fun anEngineRunsFromHalfALitreToTenAndTakesADecimalComma() {
        assertEquals(emptySet(), empty.copy(engine = "0.5").wrong())
        assertEquals(emptySet(), empty.copy(engine = "10").wrong())
        assertEquals(Engine.Combustion(2.5, null), added(empty.copy(engine = "2,5")).details.engine)
        assertEquals(setOf(FormField.Engine), empty.copy(engine = "0.4").wrong())
    }

    @Test
    fun anOdometerTakesThousandsCommas() {
        assertEquals(Miles(84_210), added(empty.copy(odometer = "84,210")).odometers.newest?.miles)
        assertEquals(setOf(FormField.Odometer), empty.copy(odometer = "84.5").wrong())
    }

    @Test
    fun aFilledFormAddsTheCarWithEveryDetailAndSelectsIt() {
        val form = CarForm("Weekend truck", "2T1BURHE0JC000001", "Toyota", "Corolla", "2018", "1.8", Fuel.Gasoline, "84210")
        val garage = Garage().addByHand(id, form, Units.UsCustomary, now)
        val car = checkNotNull(garage.car(id))
        assertEquals(SelectedCar.Own(id), garage.selected)
        assertEquals("Weekend truck", car.name)
        assertEquals(corollaVin, car.vin)
        assertEquals(CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, null), Fuel.Gasoline), car.details)
        assertEquals(OdometerReading(Miles(84_210), now, OdometerSource.Told), car.odometers.newest)
    }

    @Test
    fun aCarWithNoNameIsNamedForItsYearMakeAndModel() {
        assertEquals("2018 Toyota Corolla", added(empty.copy(make = "Toyota", model = " Corolla ", year = "2018")).name)
    }

    @Test
    fun aCarWithNoNameAndNoMakeOrModelIsCalledNewCar() {
        assertEquals("New car", added(empty.copy(year = "2018")).name)
    }

    @Test
    fun aNamedCarKeepsItsName() {
        assertEquals("Mum's car", added(empty.copy(name = " Mum's car ", make = "Toyota", model = "Corolla")).name)
    }

    @Test
    fun anElectricCarWithNoEngineSizeHasAnElectricMotor() {
        assertEquals(Engine.ElectricMotor, added(empty.copy(fuel = Fuel.Electric)).details.engine)
        assertEquals(null, added(empty.copy(fuel = Fuel.Gasoline)).details.engine)
    }

    @Test
    fun anOdometerInKilometresIsKeptInMiles() {
        assertEquals(Miles(10_000), added(empty.copy(odometer = "16093"), Units.Metric).odometers.newest?.miles)
    }

    @Test
    fun aFormWithAWrongFieldIsNotAdded() {
        assertFailsWith<IllegalArgumentException> { Garage().addByHand(id, empty.copy(year = "19"), Units.UsCustomary, now) }
    }
}
