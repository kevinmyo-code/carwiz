package app.otto.cartools

import app.otto.garage.checkedPorts
import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.voice.PortLocation
import app.otto.voice.PortReport
import app.otto.voice.VehicleKey

sealed interface PortForCar {
    data class DetailsNeeded(val missing: List<CriticalDetail>) : PortForCar

    data class LookedUp(val vehicle: VehicleKey, val location: PortLocation) : PortForCar
}

val usualPortSpot: String = PortReport.USUAL_SPOT.capitalized()

private val locations = GaragePortLocations(checkedPorts)

fun portFor(details: CarDetails): PortForCar = when (val lookup = VehicleLookup.of(details)) {
    is VehicleLookup.DetailsNeeded -> PortForCar.DetailsNeeded(lookup.missing)
    is VehicleLookup.Ready -> with(lookup.vehicle) { PortForCar.LookedUp(this, locations.find(make, model, year)) }
}
