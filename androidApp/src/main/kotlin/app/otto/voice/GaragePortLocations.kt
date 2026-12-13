package app.otto.voice

import app.otto.garage.PortTable

class GaragePortLocations(private val table: PortTable) : PortLocations {
    override fun find(make: String, model: String, year: Int): PortLocation =
        table.find(make, model, year)?.let { PortLocation.Found(it.where) } ?: PortLocation.NotInTable
}
