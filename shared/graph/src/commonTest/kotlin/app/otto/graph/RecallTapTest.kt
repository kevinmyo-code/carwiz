package app.otto.graph

import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecallTapTest {
    private val garage = Garage(
        listOf(
            SavedCar(CarId("outlander"), "Outlander", vin = null, scans = emptyList(), told = CarDetails("Mitsubishi", "Outlander", 2019, engine = null, fuel = null)),
            SavedCar(CarId("f150"), "Truck", vin = null, scans = emptyList(), told = CarDetails("Ford", "F-150", 2015, engine = null, fuel = null)),
        ),
    )

    @Test
    fun aRecallPushOpensTheGarageCarItNames() {
        val tap = RecallTap.of(mapOf("kind" to "recall", "make" to "Ford", "model" to "F-150", "model_year" to "2015"))

        assertEquals(RecallTap(VehicleKey("Ford", "F-150", 2015)), tap)
        assertEquals(CarId("f150"), tap?.carIn(garage))
    }

    @Test
    fun anotherKindOrAMissingFieldIsNotARecallTap() {
        assertNull(RecallTap.of(mapOf("kind" to "report", "make" to "Ford", "model" to "F-150", "model_year" to "2015")))
        assertNull(RecallTap.of(mapOf("kind" to "recall", "make" to "Ford", "model_year" to "2015")))
        assertNull(RecallTap.of(mapOf("kind" to "recall", "make" to "Ford", "model" to "F-150", "model_year" to "soon")))
    }

    @Test
    fun aCarNoLongerInTheGarageOpensNothing() {
        assertNull(RecallTap(VehicleKey("BMW", "M3", 2011)).carIn(garage))
    }
}
