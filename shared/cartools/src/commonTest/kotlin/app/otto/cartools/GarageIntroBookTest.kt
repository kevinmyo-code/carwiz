package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GarageIntroBookTest {
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private fun book() = GarageIntroBook(SavedGarage(GarageStore(file, setAside = {})))

    @Test
    fun aNewInstallIsDueItsIntroduction() = runTest {
        assertTrue(book().due())
    }

    @Test
    fun theIntroductionStaysDoneAfterARestart() = runTest {
        book().introduced()
        assertFalse(book().due())
    }

    @Test
    fun markingTheIntroductionLeavesTheCarsAsTheyWere() = runTest {
        val garage = SavedGarage(GarageStore(file, setAside = {}))
        garage.update { it.add(CarId("civic"), "Civic") }
        GarageIntroBook(garage).introduced()
        assertEquals(listOf("Civic"), SavedGarage(GarageStore(file, setAside = {})).load().cars.map { it.name })
    }

    @Test
    fun aNewInstallThatAddsACarBeforeItsFirstCallIsStillDueAfterARestart() = runTest {
        SavedGarage(GarageStore(file, setAside = {})).update { it.add(CarId("civic"), "Civic") }
        assertTrue(book().due())
    }

    @Test
    fun aGarageFileFromBeforeTheIntroductionWithACarIsAnExistingUserAndIsNotDueIt() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic"}],"selected":"civic"}"""
        assertFalse(book().due())
    }

    @Test
    fun aGarageFileFromBeforeTheIntroductionWithNoCarIsDueIt() = runTest {
        file.text = """{"cars":[]}"""
        assertTrue(book().due())
    }

    @Test
    fun anUnreadableIntroductionMarkCountsAsIntroducedWhenTheGarageHoldsACarAndTheCarsStillLoad() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic"}],"introduced":"yes"}"""
        assertFalse(book().due())
        assertEquals(listOf("Civic"), SavedGarage(GarageStore(file, setAside = {})).load().cars.map { it.name })
    }

    @Test
    fun anUnreadableIntroductionMarkWithNoCarLeavesTheIntroductionDue() = runTest {
        file.text = """{"cars":[],"introduced":"yes"}"""
        assertTrue(book().due())
    }
}
