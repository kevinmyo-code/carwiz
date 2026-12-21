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
    fun aChangeThatChangesNothingIsNotWritten() = runTest {
        val saved = SavedGarage(store())
        saved.update { it.add(CarId("civic"), "Daily driver", civicVin) }
        saved.update { it.rename(CarId("civic"), "Daily driver") }
        saved.update { it }
        assertEquals(1, file.writes)
    }

    @Test
    fun aRefreshThatFindsNothingNewIsNotWritten() = runTest {
        val civic = CarId("civic")
        val saved = SavedGarage(store())
        saved.update { it.add(civic, "Daily driver", civicVin, listOf(Scan(at(100), carScan(civicVin, stored = codes("P0171"))))) }
        saved.update { it.refresh(Scan(at(400), carScan(civicVin, stored = codes("P0171"))), civic) }
        assertEquals(1, file.writes)
        saved.update { it.refresh(Scan(at(700), carScan(civicVin, stored = codes("P0171", "P0300"))), civic) }
        assertEquals(2, file.writes)
    }

    @Test
    fun aChangeThePhoneCouldNotWriteIsKeptToldOnceAndWrittenByTheNextSave() = runTest {
        val civic = CarId("civic")
        val saved = SavedGarage(store())
        saved.load()
        file.full = true
        saved.update { it.add(civic, "Daily driver", civicVin) }
        assertEquals("Daily driver", saved.garage.value?.car(civic)?.name)
        assertEquals(1L, saved.notSaved.value)
        saved.update { it }
        assertEquals(1L, saved.notSaved.value)
        saved.notSavedShown(1L)
        assertNull(saved.notSaved.value)
        file.full = false
        saved.update { it }
        val reloaded = SavedGarage(store())
        assertEquals(saved.garage.value, reloaded.load())
        assertNull(saved.notSaved.value)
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
