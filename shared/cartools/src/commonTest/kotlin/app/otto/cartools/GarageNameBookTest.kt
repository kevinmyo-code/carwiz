package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GarageNameBookTest {
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private fun garage() = SavedGarage(GarageStore(file, setAside = {}))

    @Test
    fun aNewInstallHasNotBeenAskedItsName() = runTest {
        assertEquals(UserName.NotAsked, GarageNameBook(garage()).name())
    }

    @Test
    fun aSavedNameAndADeclineStayAfterARestart() = runTest {
        GarageNameBook(garage()).save(UserName.Known("Kevin"))
        assertEquals(UserName.Known("Kevin"), GarageNameBook(garage()).name())
        GarageNameBook(garage()).save(UserName.Declined)
        assertEquals(UserName.Declined, GarageNameBook(garage()).name())
    }

    @Test
    fun savingTheNameLeavesTheCarsAsTheyWere() = runTest {
        garage().update { it.add(CarId("civic"), "Civic") }
        GarageNameBook(garage()).save(UserName.Known("Kevin"))
        assertEquals(listOf("Civic"), garage().load().cars.map { it.name })
    }

    @Test
    fun aGarageFileFromBeforeTheNameHasNotBeenAskedIt() = runTest {
        file.text = """{"cars":[],"introduced":true}"""
        assertEquals(UserName.NotAsked, GarageNameBook(garage()).name())
    }

    @Test
    fun anUnreadableNameIsDroppedAndTheCarsStillLoad() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic"}],"introduced":true,"user":"Kevin"}"""
        assertEquals(UserName.NotAsked, GarageNameBook(garage()).name())
        assertEquals(listOf("Civic"), garage().load().cars.map { it.name })
    }

    @Test
    fun erasingTheGarageForgetsTheName() = runTest {
        val garage = garage()
        GarageNameBook(garage).save(UserName.Known("Kevin"))
        garage.erase()
        assertEquals(UserName.NotAsked, GarageNameBook(garage()).name())
    }
}
