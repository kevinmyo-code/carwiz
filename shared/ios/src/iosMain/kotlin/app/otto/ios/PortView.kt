package app.otto.ios

import app.otto.cartools.PortForCar
import app.otto.cartools.portFor
import app.otto.model.CarDetails
import app.otto.voice.PortLocation

sealed class PortView

object PortUsualSpotView : PortView()

class PortFoundView internal constructor(val vehicle: String, val spot: String) : PortView()

class PortNotStandardView internal constructor(val instead: String) : PortView()

object PortNotCheckedView : PortView()

internal fun portView(details: CarDetails): PortView = when (val port = portFor(details)) {
    is PortForCar.DetailsNeeded -> PortUsualSpotView
    is PortForCar.LookedUp -> when (val location = port.location) {
        is PortLocation.Found -> PortFoundView(port.vehicle.spoken, location.where)
        is PortLocation.NoObd2Port -> PortNotStandardView(location.instead)
        PortLocation.NotInTable -> PortNotCheckedView
    }
}
