package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CodeClearStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)
    private val civic = CarId("civic")

    private fun code(text: String) = DtcCode.parse(text)!!

    @Test
    fun eachKindOfClearComesBackAfterARestart() = runTest {
        val garage = Garage().add(civic, "Civic")
            .cleared(civic, CodeClear(at(1_800_000_000), listOf(code("P0420"), code("P0133")), ClearEnd.Cleared, Miles(61_500)))
            .cleared(civic, CodeClear(at(1_800_100_000), listOf(code("P0301")), ClearEnd.CameBack(listOf(code("P0301"))), null))
            .cleared(civic, CodeClear(at(1_800_200_000), listOf(code("P0171")), ClearEnd.Unconfirmed, null))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun aGarageFileSavedBeforeClearsLoadsWithNoClears() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic"}],"selected":"civic"}"""
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(emptyList(), load.garage.cars.single().clears)
    }

    @Test
    fun aGarbledClearIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val text = """{"cars":[{"id":"a","name":"Civic","clears":[{"at":1,"before":["P0420"],"end":"Erased"}]}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("Civic", """[{"at":1,"before":["P0420"],"end":"Erased"}]""")), load.problems)
        assertEquals(emptyList(), load.garage.cars.single().clears)
        assertEquals(listOf(text), kept.texts)
    }
}
