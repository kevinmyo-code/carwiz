package app.otto.storage

import app.otto.car3d.carBin
import app.otto.car3d.carJson
import app.otto.car3d.carZip
import app.otto.car3d.importZip
import app.otto.car3d.zipOf
import app.otto.garage.carFileKey
import app.otto.garage.model3d.CAR_BIN
import app.otto.garage.model3d.CAR_JSON
import app.otto.garage.model3d.Car3dFile
import app.otto.garage.model3d.Car3dFolder
import app.otto.garage.model3d.Car3dModel
import app.otto.garage.model3d.Car3dRefusal
import app.otto.garage.model3d.CarSpot
import app.otto.model.CarId
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class Car3dFolderTest {
    private val phone = createTempDirectory("phone").toFile()
    private val filesDir = File(phone, "files").apply { mkdirs() }
    private val folder = car3dFolder(filesDir)
    private val truck = CarId("truck")
    private val gti = CarId("gti")

    @AfterTest
    fun cleanUp() {
        phone.deleteRecursively()
    }

    private suspend fun import(zip: ByteArray, car: CarId = truck) = folder.importZip(car, zip)

    private suspend fun kept(car: CarId = truck): Car3dModel = assertIs<Car3dFile.Kept>(folder.read(car)).model

    private suspend fun assertRefused(why: Car3dRefusal, zip: ByteArray) {
        assertEquals(Car3dFile.Refused(why), import(zip))
        assertEquals(Car3dFile.None, folder.read(truck))
        assertEquals(emptyList(), filesOnThePhone())
    }

    private fun filesOnThePhone(): List<String> = phone.walk().filter(File::isFile).map { it.relativeTo(phone).path }.sorted().toList()

    @Test
    fun aGoodFileIsKeptForItsCar() = runTest {
        val imported = assertIs<Car3dFile.Kept>(import(carZip())).model
        assertEquals(setOf(CarSpot.FrontLeft, CarSpot.Hood, CarSpot.Windshield), imported.spots)
        assertContentEquals(carBin(), kept().bin.toFile().readBytes())
        assertEquals(carJson(), kept().json.toFile().readText())
        assertEquals(listOf(CAR_BIN, CAR_JSON).map { "files/car-3d/${carFileKey(truck)}/$it" }, filesOnThePhone())
        assertEquals(Car3dFile.None, folder.read(gti))
    }

    @Test
    fun aSecondFileReplacesTheFirst() = runTest {
        import(carZip())
        import(carZip(carJson("rear-left", count = 8), carBin(8, seed = 2)))
        assertEquals(setOf(CarSpot.RearLeft), kept().spots)
        assertContentEquals(carBin(8, seed = 2), kept().bin.toFile().readBytes())
        assertEquals(2, filesOnThePhone().size)
    }

    @Test
    fun aFailedImportKeepsTheOldModel() = runTest {
        import(carZip())
        val zip = carZip()
        assertEquals(Car3dFile.Refused(Car3dRefusal.Damaged), import(zip.copyOf(zip.size / 2)))
        assertEquals(Car3dFile.Refused(Car3dRefusal.Damaged), import(carZip(bin = carBin(3))))
        assertEquals(Car3dFile.Refused(Car3dRefusal.NotA3dCar), import("hello".toByteArray()))
        assertContentEquals(carBin(), kept().bin.toFile().readBytes())
        assertEquals(2, filesOnThePhone().size)
    }

    @Test
    fun aSwapThatThePhoneCutShortKeepsTheOldModel() = runTest {
        import(carZip())
        val kept = File(filesDir, "car-3d/${carFileKey(truck)}")
        assertTrue(kept.renameTo(File(kept.path + ".old")))
        assertContentEquals(carBin(), kept().bin.toFile().readBytes())
    }

    @Test
    fun aTruncatedFileIsDamaged() = runTest {
        val zip = carZip()
        assertRefused(Car3dRefusal.Damaged, zip.copyOf(zip.size / 2))
    }

    @Test
    fun aBinOfTheWrongSizeIsDamaged() = runTest {
        assertRefused(Car3dRefusal.Damaged, carZip(bin = carBin(63)))
        assertRefused(Car3dRefusal.Damaged, carZip(bin = carBin() + byteArrayOf(1)))
        assertRefused(Car3dRefusal.Damaged, carZip(carJson(count = 0), ByteArray(0)))
    }

    @Test
    fun aCarJsonThatDoesNotParseIsDamaged() = runTest {
        assertRefused(Car3dRefusal.Damaged, carZip(json = "{ not json"))
        assertRefused(Car3dRefusal.Damaged, carZip(json = "[]"))
        assertRefused(Car3dRefusal.Damaged, carZip(json = """{"count": 64}"""))
        assertRefused(Car3dRefusal.Damaged, carZip(json = carJson("front-left", "sunroof")))
        assertRefused(Car3dRefusal.Damaged, carZip(json = carJson("hood", "hood")))
        assertRefused(Car3dRefusal.Damaged, carZip(json = carJson().replace("[1.9, 0.4, -0.8]", "[1.9, 0.4]")))
    }

    @Test
    fun aFileWithoutBothPartsIsNotA3dCar() = runTest {
        assertRefused(Car3dRefusal.NotA3dCar, "a photo".toByteArray())
        assertRefused(Car3dRefusal.NotA3dCar, ByteArray(0))
        assertRefused(Car3dRefusal.NotA3dCar, zipOf(CAR_JSON to carJson().toByteArray()))
    }

    @Test
    fun aNameThatPointsOutsideTheFolderIsNeverWritten() = runTest {
        assertRefused(Car3dRefusal.NotA3dCar, zipOf("../car/$CAR_JSON" to carJson().toByteArray(), "../../$CAR_BIN" to carBin()))
        import(zipOf("../../evil.txt" to byteArrayOf(1), CAR_JSON to carJson().toByteArray(), CAR_BIN to carBin()))
        assertEquals(listOf(CAR_BIN, CAR_JSON).map { "files/car-3d/${carFileKey(truck)}/$it" }, filesOnThePhone())
    }

    @Test
    fun aPartOverItsLimitIsTooBig() = runTest {
        assertRefused(Car3dRefusal.TooBig, carZip(json = " ".repeat(Car3dFolder.MOST_JSON_BYTES.toInt() + 1)))
        assertRefused(Car3dRefusal.TooBig, carZip(bin = ByteArray(Car3dFolder.MOST_BIN_BYTES.toInt() + 1)))
    }

    @Test
    fun aFileThatCannotBeOpenedOrReadIsNotCopied() = runTest {
        val notCopied = Car3dFile.Refused(Car3dRefusal.NotCopied)
        assertEquals(notCopied, folder.import(truck) { into -> copyOf(into) { null } })
        assertEquals(notCopied, folder.import(truck) { into -> copyOf(into) { throw SecurityException("the grant is gone") } })
        assertEquals(notCopied, folder.import(truck) { into -> copyOf(into) { failing } })
        assertEquals(emptyList(), filesOnThePhone())
    }

    @Test
    fun removingOneCarsModelKeepsTheOthersAndRemovingAllLeavesNone() = runTest {
        import(carZip())
        import(carZip(), gti)
        folder.remove(truck)
        assertEquals(Car3dFile.None, folder.read(truck))
        assertContentEquals(carBin(), kept(gti).bin.toFile().readBytes())
        folder.remove(truck)
        folder.removeAll()
        assertEquals(emptyList(), filesOnThePhone())
        folder.removeAll()
    }

    private val failing = object : InputStream() {
        override fun read(): Int = throw IOException("the cloud file did not download")
    }
}
