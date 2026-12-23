package app.otto.storage

import app.otto.garage.carFileKey
import app.otto.garage.walk.CarWalk
import app.otto.garage.walk.WalkRecord
import app.otto.garage.walk.WalkRing
import app.otto.model.CarId
import app.otto.walk.WalkCameraFailure
import app.otto.walk.takeAPhoto
import app.otto.walk.walkFrame
import app.otto.walk.walkShot
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest

class CarWalkFolderTest {
    private val phone = createTempDirectory("phone").toFile()
    private val filesDir = File(phone, "files").apply { mkdirs() }
    private val truck = CarId("truck")
    private val gti = CarId("gti")
    private val truckFolder = File(filesDir, "car-walk/${carFileKey(truck)}")

    private fun folder() = carWalkFolder(filesDir)

    @AfterTest
    fun cleanUp() {
        phone.deleteRecursively()
    }

    private suspend fun keep(ring: WalkRing, slot: Int, car: CarId = truck) = folder().keep(car, walkShot(ring, slot), ::takeAPhoto)

    private fun filesOnThePhone(): List<String> = phone.walk().filter(File::isFile).map { it.relativeTo(phone).path }.sorted().toList()

    @Test
    fun aKilledAppFindsTheWalkAgain() = runTest {
        assertEquals(null, folder().read(truck))
        keep(WalkRing.Low, 0)
        keep(WalkRing.High, 35)
        val again = checkNotNull(folder().read(truck))
        assertEquals(CarWalk().with(WalkRing.Low, 0).with(WalkRing.High, 35), again.walk)
        assertEquals(walkFrame, again.frame)
        assertEquals(listOf("high-035.jpg", "low-000.jpg", "walk.json"), truckFolder.list().orEmpty().sorted())
        assertEquals("photo low-000.jpg", File(truckFolder, "low-000.jpg").readText())
        assertEquals(null, folder().read(gti))
    }

    @Test
    fun aHalfWrittenPhotoDoesNotCountAndIsCleanedUp() = runTest {
        keep(WalkRing.Low, 0)
        assertFailsWith<WalkCameraFailure> {
            folder().keep(truck, walkShot(slot = 1)) {
                it.toFile().writeText("half")
                throw WalkCameraFailure("the app was closed")
            }
        }
        File(truckFolder, "low-002.jpg").writeText("saved, but the app was killed before walk.json")
        assertEquals(CarWalk().with(WalkRing.Low, 0), folder().read(truck)?.walk)
        assertEquals(listOf("low-000.jpg", "walk.json"), truckFolder.list().orEmpty().sorted())
    }

    @Test
    fun aPhotoThatIsGoneOrEmptyIsMissingAgain() = runTest {
        keep(WalkRing.Low, 0)
        keep(WalkRing.Low, 1)
        keep(WalkRing.Low, 2)
        File(truckFolder, "low-000.jpg").delete()
        File(truckFolder, "low-001.jpg").writeText("")
        assertEquals(CarWalk().with(WalkRing.Low, 2), folder().read(truck)?.walk)
    }

    @Test
    fun aDamagedRecordIsAnErrorAndKeepsThePhotos() = runTest {
        keep(WalkRing.Low, 0)
        File(truckFolder, "walk.json").writeText("{")
        assertFailsWith<IOException> { folder().read(truck) }
        assertEquals("photo low-000.jpg", File(truckFolder, "low-000.jpg").readText())
    }

    @Test
    fun removingACarTakesItsPhotosAndKeepsTheOtherCar() = runTest {
        keep(WalkRing.Low, 0)
        keep(WalkRing.Low, 0, gti)
        folder().remove(truck)
        val gtis = "files/car-walk/${carFileKey(gti)}"
        assertEquals(listOf("$gtis/low-000.jpg", "$gtis/walk.json"), filesOnThePhone())
        folder().remove(truck)
        folder().removeAll()
        folder().removeAll()
        assertEquals(emptyList(), filesOnThePhone())
    }

    @Test
    fun aPhotoOfACarThatIsRemovedMeanwhileIsNotKept() = runTest {
        keep(WalkRing.Low, 0)
        assertFailsWith<IOException> {
            folder().keep(truck, walkShot(slot = 1)) { into ->
                takeAPhoto(into).also { folder().remove(truck) }
            }
        }
        assertEquals(emptyList(), filesOnThePhone())
    }
}
