package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class GarageBuildFactsBookTest {
    private val now = Instant.parse("2026-12-22T09:00:00Z")
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private fun garage() = SavedGarage(GarageStore(file, setAside = {}))

    @Test
    fun theFactsStayToldForThatCarAloneAfterARestart() = runTest {
        val garage = garage()
        garage.update { it.add(CarId("civic"), "Civic").add(CarId("truck"), "Truck") }
        GarageBuildFactsBook(garage, now = { now }).told(CarId("truck"))
        assertEquals(mapOf("Civic" to null, "Truck" to now), garage().load().cars.associate { it.name to it.buildFactsToldAt })
    }
}
