package app.otto.storage

import app.otto.model.CarId
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class CarPhotoFolderTest {
    private val filesDir = createTempDirectory("files").toFile()
    private val photos = CarPhotoFolder(filesDir)
    private val gti = CarId("gti")
    private val corolla = CarId("corolla")

    private fun jpeg(vararg bytes: Int) = Photo(ByteArray(bytes.size) { bytes[it].toByte() }, PhotoType.Jpeg)

    private suspend fun bytesOf(car: CarId): ByteArray = assertNotNull(photos.photo(car)).file.readBytes()

    @Test
    fun aCarWithNoPhotoReadsAsAbsent() = runTest {
        assertNull(photos.photo(gti))
    }

    @Test
    fun aSavedPhotoReadsBackAsTheSameBytes() = runTest {
        photos.save(gti, jpeg(1, 2, 3))
        assertContentEquals(byteArrayOf(1, 2, 3), bytesOf(gti))
        assertNull(photos.photo(corolla))
    }

    @Test
    fun aSecondPhotoReplacesTheFirst() = runTest {
        photos.save(gti, jpeg(1, 2, 3))
        photos.save(gti, jpeg(9))
        assertContentEquals(byteArrayOf(9), bytesOf(gti))
    }

    @Test
    fun removingOneCarsPhotoKeepsTheOthers() = runTest {
        photos.save(gti, jpeg(1))
        photos.save(corolla, jpeg(2))
        photos.remove(gti)
        assertNull(photos.photo(gti))
        assertContentEquals(byteArrayOf(2), bytesOf(corolla))
    }

    @Test
    fun removingAPhotoThatIsNotThereIsFine() = runTest {
        photos.remove(gti)
        assertNull(photos.photo(gti))
    }

    @Test
    fun removingAllLeavesNoPhotoAndAPhotoCanBeSavedAfter() = runTest {
        photos.save(gti, jpeg(1))
        photos.save(corolla, jpeg(2))
        photos.removeAll()
        assertNull(photos.photo(gti))
        assertNull(photos.photo(corolla))
        photos.removeAll()
        photos.save(gti, jpeg(3))
        assertContentEquals(byteArrayOf(3), bytesOf(gti))
    }
}
