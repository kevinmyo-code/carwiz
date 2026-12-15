package app.otto.garage

import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class SavedGarageTest {
    private val file = MemoryFile()
    private fun store() = GarageStore(file, KeptCopies())

    @Test
    fun garageIsUnknownUntilLoaded() = runTest {
        val saved = SavedGarage(store())
        assertNull(saved.garage.value)
        saved.load()
        assertEquals(Garage(), saved.garage.value)
    }

    @Test
    fun everyChangeIsOnThePhoneBeforeItShows() = runTest {
        val saved = SavedGarage(store())
        saved.load()
        saved.update { it.add(CarId("civic"), "Daily driver", civicVin) }
        val reloaded = SavedGarage(store())
        reloaded.load()
        assertEquals(saved.garage.value, reloaded.garage.value)
        assertEquals(SelectedCar.Own(CarId("civic")), reloaded.garage.value?.selected)
    }

    @Test
    fun aGarageThatCouldNotBeReadIsReportedUntilDismissed() = runTest {
        file.text = "{ not json"
        val saved = SavedGarage(store())
        saved.load()
        assertEquals(Garage(), saved.garage.value)
        assertEquals(listOf(GarageProblem.Unreadable), saved.problems.value)
        saved.dismissProblems()
        assertEquals(emptyList(), saved.problems.value)
    }

    @Test
    fun aChangeBeforeTheFirstLoadStillReportsTheProblem() = runTest {
        file.text = "{ not json"
        val saved = SavedGarage(store())
        saved.update { it.add(CarId("civic"), "Daily driver") }
        assertEquals(listOf(GarageProblem.Unreadable), saved.problems.value)
    }
}
