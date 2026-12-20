package app.otto.cartools

import app.otto.garage.PortSpot
import app.otto.garage.PortTable
import app.otto.voice.PortLocation
import app.otto.voice.PortLocations

class GaragePortLocations(private val table: PortTable) : PortLocations {
    override fun find(make: String, model: String, year: Int): PortLocation =
        when (val spot = table.find(make, model, year)?.spot) {
            is PortSpot.At -> PortLocation.Found(spot.where)
            is PortSpot.NoObd2Port -> PortLocation.NoObd2Port(spot.instead)
            null -> PortLocation.NotInTable
        }
}
