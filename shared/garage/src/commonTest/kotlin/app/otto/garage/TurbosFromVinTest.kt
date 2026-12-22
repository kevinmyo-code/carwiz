package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.Vin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TurbosFromVinTest {
    private val withTurbos = checkNotNull(Vin.parse("1FTEW1EG0GZ000000"))
    private val withoutTurbos = checkNotNull(Vin.parse("1FTEW1E80GZ000000"))

    private fun truck(vin: Vin?, year: Int = 2016, liters: Double = 3.5, model: String = "F-150", told: CarDetails = CarDetails.None): SavedCar {
        val decoded = CarDetails("Ford", model, year, Engine.Combustion(liters, 6), Fuel.Gasoline)
        return SavedCar(CarId("truck"), "Truck", vin, emptyList(), VinDecode.Decoded(decoded, emptySet()), told = told)
    }

    private val SavedCar.induction get() = (details.engine as Engine.Combustion).induction

    @Test
    fun theVinOfA2015Or2016F150SaysWhetherItsThreePointFiveHasTurbos() {
        assertEquals(listOf(Induction.Turbocharged, Induction.Turbocharged), listOf(2015, 2016).map { truck(withTurbos, year = it).induction })
        assertNull(truck(withoutTurbos).induction)
        assertNull(truck(vin = null).induction)
    }

    @Test
    fun theVinCountsWhenTheOwnerNamedTheEngineSizeToo() {
        val told = CarDetails(null, null, null, Engine.Combustion(3.5, null), null)
        assertEquals(Induction.Turbocharged, truck(withTurbos, told = told).induction)
    }

    @Test
    fun theSameLetterMeansNothingOnAnotherYearSizeOrModel() {
        assertNull(truck(withTurbos, year = 2017).induction)
        assertNull(truck(withTurbos, liters = 2.7).induction)
        assertNull(truck(withTurbos, model = "Explorer").induction)
    }
}
