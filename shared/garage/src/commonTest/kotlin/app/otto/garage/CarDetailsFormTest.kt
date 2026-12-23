package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CarDetailsFormTest {
    private val now = at(1_800_000_000)
    private val id = CarId("corolla")
    private val decodedEngine = Engine.Combustion(1.8, 4, "2ZR-FE", Induction.Turbocharged, "Valvematic")
    private val decoded = CarDetails("Toyota", "Corolla", 2018, decodedEngine, Fuel.PlugInHybrid)
    private val fromTheVin = Garage().add(id, UNNAMED_CAR, corollaVin).decoded(id, corollaVin, VinDecode.Decoded(decoded, emptySet()))
    private val byHand = Garage().add(id, UNNAMED_CAR)

    private fun Garage.car(): SavedCar = checkNotNull(car(id))

    private fun Garage.edited(units: Units = Units.UsCustomary, type: (CarForm) -> CarForm): Garage =
        car().detailsForm().let { start -> editDetails(id, start, type(start), units, now) }

    @Test
    fun theFormOpensOnWhatTheCarShowsWithNoOdometerNameOrVin() {
        assertEquals(CarForm("", "", "Toyota", "Corolla", "2018", "1.8", Fuel.PlugInHybrid, ""), fromTheVin.car().detailsForm())
    }

    @Test
    fun aSaveWithNothingChangedLeavesTheGarageAsItWas() {
        assertEquals(fromTheVin, fromTheVin.edited { it })
    }

    @Test
    fun onlyTheChangedFieldIsToldAndTheRestStaysAsDecoded() {
        val car = fromTheVin.edited { it.copy(model = " Corolla Hatchback ") }.car()
        assertEquals(CarDetails.None.copy(model = "Corolla Hatchback"), car.told)
        assertEquals(decoded.copy(model = "Corolla Hatchback"), car.details)
    }

    @Test
    fun aBlankedFieldFallsBackToTheVinDecode() {
        val told = fromTheVin.tell(id, CarDetails("Lexus", "CT", 2015, Engine.Combustion(2.5, 6), Fuel.Gasoline))
        val car = told.edited { it.copy(make = "", model = " ", year = "", engine = "", fuel = null) }.car()
        assertEquals(CarDetails.None, car.told)
        assertEquals(decoded, car.details)
    }

    @Test
    fun aBlankedFieldOnACarWithNoVinIsUnknownAgain() {
        val car = byHand.tell(id, CarDetails("Lexus", "CT", 2015, null, null)).edited { it.copy(year = "") }.car()
        assertEquals(CarDetails("Lexus", "CT", null, null, null), car.details)
    }

    @Test
    fun newLitresReplaceTheWholeEngine() {
        val told = byHand.tell(id, CarDetails(null, null, null, decodedEngine, null))
        assertEquals(Engine.Combustion(2.0, null), told.edited { it.copy(engine = "2.0") }.car().details.engine)
    }

    @Test
    fun theSameLitresTypedAnotherWayKeepTheEnginesCodeAndCylinders() {
        val told = byHand.tell(id, CarDetails(null, null, null, decodedEngine, null))
        assertEquals(decodedEngine, told.edited { it.copy(engine = "1,80", model = "Corolla") }.car().details.engine)
    }

    @Test
    fun aGasCarMadeElectricGetsAMotorAndBack() {
        val gas = byHand.tell(id, CarDetails("Kia", "Niro", 2020, Engine.Combustion(1.6, 4), Fuel.Hybrid))
        val electric = gas.edited { it.copy(fuel = Fuel.Electric, engine = "") }
        assertEquals(CarDetails("Kia", "Niro", 2020, Engine.ElectricMotor, Fuel.Electric), electric.car().details)
        assertEquals(CarDetails("Kia", "Niro", 2020, null, Fuel.Gasoline), electric.edited { it.copy(fuel = Fuel.Gasoline) }.car().details)
    }

    @Test
    fun aKnownFieldLeavesTheNotKnownListAndTheOthersStayOnIt() {
        val asked = byHand.notKnown(id, setOf(CriticalDetail.Year, CriticalDetail.Fuel, CriticalDetail.Odometer), at(1_700_000_000))
        val car = asked.edited { it.copy(year = "2018") }.car()
        assertEquals(setOf(CriticalDetail.Fuel, CriticalDetail.Odometer), car.notKnown.keys)
    }

    @Test
    fun aTypedOdometerIsKeptInMilesAndAnswersTheOpenQuestion() {
        val asked = byHand.notKnown(id, setOf(CriticalDetail.Odometer), at(1_700_000_000))
        val car = asked.edited(Units.Metric) { it.copy(odometer = "16,093") }.car()
        assertEquals(OdometerReading(Miles(10_000), now, OdometerSource.Told), car.odometers.newest)
        assertEquals(emptySet(), car.notKnown.keys)
    }

    @Test
    fun aCarOttoNamedFollowsItsDetailsAndANameTheUserGaveStays() {
        assertEquals("2019 Toyota Corolla", fromTheVin.edited { it.copy(year = "2019") }.car().name)
        assertEquals("The wagon", fromTheVin.rename(id, "The wagon").edited { it.copy(year = "2019") }.car().name)
    }

    @Test
    fun aFieldTheUserTypedWrongStopsTheSave() {
        val start = fromTheVin.car().detailsForm()
        val form = start.copy(year = "19", engine = "big")
        assertEquals(setOf(FormField.Year, FormField.Engine), form.wrongSince(start))
        assertFailsWith<IllegalArgumentException> { fromTheVin.editDetails(id, start, form, Units.UsCustomary, now) }
    }

    @Test
    fun aDecodedEngineTooBigToTypeDoesNotBlockTheOtherFieldsAndCanStillBeReplaced() {
        val truck = Engine.Combustion(14.9, 6)
        val garage = byHand.tell(id, CarDetails("Freightliner", null, null, truck, Fuel.Diesel))
        val start = garage.car().detailsForm()
        assertEquals(emptySet(), start.copy(model = "Cascadia").wrongSince(start))
        assertEquals(truck, garage.edited { it.copy(model = "Cascadia") }.car().details.engine)
        assertEquals(null, garage.edited { it.copy(engine = "") }.car().details.engine)
    }

    @Test
    fun anEditOfACarThatIsGoneChangesNothing() {
        val start = fromTheVin.car().detailsForm()
        assertEquals(Garage(), Garage().editDetails(id, start, start.copy(make = "Kia"), Units.UsCustomary, now))
    }
}
