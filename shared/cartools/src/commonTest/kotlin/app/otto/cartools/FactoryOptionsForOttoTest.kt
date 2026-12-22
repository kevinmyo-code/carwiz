package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.removeBuildSheet
import app.otto.garage.saveBuildSheet
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.printedSheet
import app.otto.voice.CarSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class FactoryOptionsForOttoTest {
    private val now = Instant.parse("2026-12-22T09:00:00Z")
    private val car = CarId("bimmer")

    private fun options(garage: Garage): List<String> =
        assertIs<CarSnapshot.NotScanned>(carSnapshot(garage, now, Units.UsCustomary)).setup.factoryOptions.map { it.name }

    @Test
    fun ottoGetsTheOptionsOfTheSheetUntilItIsRemoved() {
        val (garage, _) = Garage().add(car, "Bimmer").saveBuildSheet(car, printedSheet(listOf("0688 Harman Kardon", "2TB Sport automatic gearbox")), now)
        assertEquals(listOf("Harman Kardon", "Sport automatic gearbox"), options(garage))
        assertEquals(emptyList(), options(garage.removeBuildSheet(car)))
    }
}
