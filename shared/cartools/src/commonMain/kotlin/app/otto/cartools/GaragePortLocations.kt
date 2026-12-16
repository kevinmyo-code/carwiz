package app.otto.cartools

import app.otto.garage.PortTable
import app.otto.voice.PortLocation
import app.otto.voice.PortLocations

class GaragePortLocations(private val table: PortTable) : PortLocations {
    override fun find(make: String, model: String, year: Int): PortLocation =
        table.find(make, model, year)?.let { PortLocation.Found(it.where) } ?: PortLocation.NotInTable
}
