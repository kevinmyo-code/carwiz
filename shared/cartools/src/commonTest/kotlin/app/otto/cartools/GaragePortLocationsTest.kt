package app.otto.cartools

import app.otto.garage.CheckedPort
import app.otto.garage.PortTable
import app.otto.garage.checkedPorts
import app.otto.voice.PortLocation
import kotlin.test.Test
import kotlin.test.assertEquals

class GaragePortLocationsTest {
    private val golf = CheckedPort("Volkswagen", "Golf GTI", 2015..2021, "left of the steering column, above the hood release", "checked in the car")

    @Test
    fun aCheckedEntryIsFoundWithItsLocation() {
        assertEquals(PortLocation.Found(golf.where), GaragePortLocations(PortTable(listOf(golf))).find("VOLKSWAGEN", "Golf GTI", 2019))
    }

    @Test
    fun aCarWithNoEntryIsNotInTheTable() {
        assertEquals(PortLocation.NotInTable, GaragePortLocations(PortTable(listOf(golf))).find("Honda", "Civic", 2016))
        assertEquals(PortLocation.NotInTable, GaragePortLocations(checkedPorts).find("VOLKSWAGEN", "Golf GTI", 2019))
    }
}
