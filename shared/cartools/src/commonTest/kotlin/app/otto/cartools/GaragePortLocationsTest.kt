package app.otto.cartools

import app.otto.garage.CheckedPort
import app.otto.garage.PortSpot
import app.otto.garage.PortTable
import app.otto.garage.checkedPorts
import app.otto.voice.PortLocation
import kotlin.test.Test
import kotlin.test.assertEquals

class GaragePortLocationsTest {
    private val golf = CheckedPort(
        "Volkswagen",
        setOf("Golf GTI"),
        2015..2021,
        PortSpot.At("left of the steering column, above the hood release"),
        "checked in the car",
    )
    private val beetle = CheckedPort(
        "Volkswagen",
        setOf("Beetle"),
        1970..1979,
        PortSpot.NoObd2Port("no diagnostic plug at all"),
        "checked in the car",
    )
    private val locations = GaragePortLocations(PortTable(listOf(golf, beetle)))

    @Test
    fun aCheckedEntryIsFoundWithItsLocation() {
        assertEquals(PortLocation.Found("left of the steering column, above the hood release"), locations.find("VOLKSWAGEN", "Golf GTI", 2019))
    }

    @Test
    fun aCarWithNoObd2PortSaysWhatItHasInstead() {
        assertEquals(PortLocation.NoObd2Port("no diagnostic plug at all"), locations.find("Volkswagen", "Beetle", 1974))
    }

    @Test
    fun aCarWithNoEntryIsNotInTheTable() {
        assertEquals(PortLocation.NotInTable, locations.find("Honda", "Civic", 2016))
        assertEquals(PortLocation.NotInTable, GaragePortLocations(checkedPorts).find("VOLKSWAGEN", "Golf GTI", 2019))
    }
}
