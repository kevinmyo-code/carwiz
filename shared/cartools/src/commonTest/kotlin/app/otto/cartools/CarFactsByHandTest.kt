package app.otto.cartools

import app.otto.garage.checkedPorts
import app.otto.garage.leak.checkedFluidLeaks
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.LeakingFluid
import app.otto.voice.PortLocation
import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CarFactsByHandTest {
    private val civic = CarDetails("Honda", "Civic", 1999, Engine.Combustion(1.6, 4), Fuel.Gasoline)

    @Test
    fun theLeakCheckOffersEveryFluidWithItsSignsAndWarning() {
        val fluids = leakCheck(CarDetails.None)
        assertEquals(LeakingFluid.entries.toList(), fluids.map { it.fluid })
        val brakes = fluids.single { it.fluid == LeakingFluid.BrakeFluid }
        assertEquals("Brake fluid", brakes.name)
        assertEquals("Clear to amber and slick, near a wheel or on the pedal side", brakes.signs)
        assertTrue(brakes.warning.startsWith("Do not drive the car"))
        assertEquals(emptyList(), brakes.places)
    }

    @Test
    fun aFluidListsThisCarsPlacesInTableOrderWithTheirGuides() {
        val oil = leakCheck(civic).single { it.fluid == LeakingFluid.EngineOil }.places
        assertEquals(checkedFluidLeaks.forCar(civic).filter { it.fluid == LeakingFluid.EngineOil }.map { it.part to it.look }, oil.map { it.part to it.look })
        assertEquals("honda-vtec-solenoid-gasket", oil.single { it.part == "VTEC solenoid gaskets" }.guide)
    }

    @Test
    fun aCarWithItsMakeModelAndYearGetsItsCheckedPort() {
        val checked = checkedPorts.entries.first()
        val key = VehicleKey(checked.make, checked.models.first(), checked.years.first)
        val answer = portFor(CarDetails(key.make, key.model, key.year, null, null))
        assertEquals(PortForCar.LookedUp(key, GaragePortLocations(checkedPorts).find(key.make, key.model, key.year)), answer)
        assertTrue((answer as PortForCar.LookedUp).location != PortLocation.NotInTable)
    }

    @Test
    fun aCarNotInTheTableOrWithDetailsMissingSaysWhich() {
        assertEquals(PortLocation.NotInTable, (portFor(CarDetails("Lada", "Niva", 1980, null, null)) as PortForCar.LookedUp).location)
        assertEquals(PortForCar.DetailsNeeded(listOf(CriticalDetail.Year)), portFor(CarDetails("Honda", "Civic", null, null, null)))
        assertTrue(usualPortSpot.startsWith("Under the dashboard on the driver's side"))
    }
}
