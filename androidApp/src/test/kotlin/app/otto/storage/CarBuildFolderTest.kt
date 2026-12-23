package app.otto.storage

import app.otto.car3d.FakeCarBuilder
import app.otto.car3d.carBuilds
import app.otto.car3d.carZip
import app.otto.garage.model3d.BuildPass
import app.otto.garage.model3d.Car3dFolder
import app.otto.garage.model3d.BuildState
import app.otto.garage.model3d.Car3dFile
import app.otto.garage.model3d.CarBuildFolder
import app.otto.garage.model3d.CarBuildProgress
import app.otto.garage.model3d.FetchAnswer
import app.otto.garage.model3d.KeptCar
import app.otto.garage.model3d.SavedBuild
import app.otto.garage.walk.WalkRing
import app.otto.model.CarId
import app.otto.walk.takeAPhoto
import app.otto.walk.walkShot
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout

class CarBuildFolderTest {
    private val phone = createTempDirectory("phone").toFile()
    private val filesDir = File(phone, "files").apply { mkdirs() }
    private val walks = carWalkFolder(filesDir)
    private val models = car3dFolder(filesDir)
    private val truck = CarId("truck")
    private val gti = CarId("gti")

    private fun folder() = carBuildFolder(filesDir, walks, models)

    private fun arriving() = File(filesDir, Car3dFolder.NAME).list().orEmpty().filter { it.endsWith(".zip") }

    @AfterTest
    fun cleanUp() {
        phone.deleteRecursively()
    }

    @Test
    fun aKilledAppFindsItsBuildsAgain() = runTest {
        folder().save(truck, SavedBuild("a", setOf("low-000.jpg")))
        folder().save(gti, SavedBuild("b", started = true))
        assertEquals(mapOf(truck to SavedBuild("a", setOf("low-000.jpg")), gti to SavedBuild("b", started = true)), folder().saved())
        folder().forget(truck)
        assertEquals(setOf(gti), folder().saved().keys)
        folder().forgetAll()
        assertEquals(emptyMap(), folder().saved())
        assertEquals(emptyList(), filesDir.list().orEmpty().toList())
    }

    @Test
    fun theWalkIsItsRecordAndItsPhotos() = runTest {
        assertNull(folder().walk(truck))
        walks.keep(truck, walkShot(WalkRing.Low, 1), ::takeAPhoto)
        walks.keep(truck, walkShot(WalkRing.Eye, 0), ::takeAPhoto)
        val walk = checkNotNull(folder().walk(truck))
        assertEquals("walk.json", walk.record.name)
        assertEquals(listOf("eye-000.jpg", "low-001.jpg"), walk.photos.map { it.name })
        assertEquals("photo low-001.jpg", File(walk.photos.last().path).readText())
        File(walk.record.path).writeText("{")
        assertNull(folder().walk(truck))
    }

    @Test
    fun aFetchedCarReplacesNothingUntilItIsWhole() = runTest {
        assertEquals(KeptCar.Kept, folder().keep(truck) { FetchAnswer.Fetched.also { _ -> File(it).writeBytes(carZip()) } })
        assertEquals(KeptCar.NotSaved, folder().keep(truck) { FetchAnswer.Fetched.also { _ -> File(it).writeText("<html>") } })
        assertEquals(KeptCar.NotFetched, folder().keep(truck) { FetchAnswer.NoAnswer })
        assertEquals(KeptCar.Gone, folder().keep(truck) { FetchAnswer.Gone })
        assertIs<Car3dFile.Kept>(models.read(truck))
        assertEquals(emptyList(), arriving())
    }

    @Test
    fun aWalkComesBackAsTheCarsModel() = runBlocking {
        walks.keep(truck, walkShot(WalkRing.Low, 0), ::takeAPhoto)
        val builder = FakeCarBuilder().apply { state = BuildState.Ready(BuildPass("car", "pass")) }
        val builds = carBuilds(folder(), builder)
        builds.start(truck)
        withTimeout(10.seconds) { builds.progress.first { it[truck] == CarBuildProgress.Done } }
        assertEquals(listOf("low-000.jpg", "walk.json"), builder.arrived)
        assertIs<Car3dFile.Kept>(models.read(truck))
        assertEquals(emptyMap(), folder().saved())
    }
}
