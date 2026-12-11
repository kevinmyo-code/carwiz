package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class SnapshotCarToolsTest {
    @Test
    fun ottoSeesTheSelectedCarAsTheGarageChangesIt() {
        val garageCar = MutableStateFlow<CarSnapshot>(CarSnapshot.NoCar)
        val tools = SnapshotCarTools(garageCar)
        garageCar.value = CarSnapshot.NotScanned("GTI")
        assertEquals(CarSnapshot.NotScanned("GTI"), tools.car.value)
    }

    @Test
    fun aToolOttoDoesNotHaveFailsLoudly() = runTest {
        val tools = SnapshotCarTools(MutableStateFlow(CarSnapshot.NoCar))
        assertFailsWith<IllegalStateException> { tools.run(ModelEvent.ToolCall("switch_car", mapOf("name" to "Civic"))) }
    }
}
