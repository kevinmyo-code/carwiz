package app.otto.storage

import app.otto.car3d.carBuilds
import app.otto.car3d.importZip
import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.model3d.Car3dState
import app.otto.model.CarId
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class Car3dShelfTest {
    private val filesDir: File = createTempDirectory("phone").toFile()
    private val folder = car3dFolder(filesDir, Dispatchers.Unconfined)
    private val shelf = Car3dShelf(folder, carBuilds(carBuildFolder(filesDir, carWalkFolder(filesDir), folder)), CoroutineScope(Dispatchers.Unconfined))
    private val truck = CarId("truck")
    private val gti = CarId("gti")

    @AfterTest
    fun cleanUp() {
        filesDir.deleteRecursively()
    }

    private suspend fun showBoth() = listOf(truck, gti).forEach {
        folder.importZip(it)
        shelf.load(it)
        assertIs<Car3dState.Shown>(shelf.states.value[it])
    }

    @Test
    fun aRemovedModelIsNoLongerShownWhenItsCarComesBack() = runTest {
        showBoth()
        shelf.remove(truck)
        shelf.load(truck)
        assertEquals(Car3dState.Empty(damaged = false), shelf.states.value[truck])
        assertIs<Car3dState.Shown>(shelf.states.value[gti])
    }

    @Test
    fun noModelIsShownOnceAllAreRemoved() = runTest {
        showBoth()
        shelf.removeAll()
        listOf(truck, gti).forEach(shelf::load)
        assertEquals(setOf<Car3dState>(Car3dState.Empty(damaged = false)), shelf.states.value.values.toSet())
    }
}
