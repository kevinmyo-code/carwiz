package app.otto.storage

import app.otto.garage.CAR_PHOTO_FOLDER
import app.otto.garage.carPhotoFileName
import app.otto.model.CarId
import app.otto.voice.Photo
import app.otto.voice.PhotoType
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CarPhoto(val file: File, val savedAt: Long)

class CarPhotoFolder(filesDir: File, private val work: CoroutineDispatcher = Dispatchers.IO) {
    private val folder = File(filesDir, CAR_PHOTO_FOLDER)

    suspend fun save(car: CarId, photo: Photo) {
        require(photo.type == PhotoType.Jpeg) { "a car photo is kept as a JPEG" }
        withContext(work) {
            Files.createDirectories(folder.toPath())
            fileOf(car).replaceWith(photo.bytes)
        }
    }

    suspend fun photo(car: CarId): CarPhoto? = withContext(work) {
        fileOf(car).takeIf(File::isFile)?.let { CarPhoto(it, it.lastModified()) }
    }

    suspend fun remove(car: CarId) {
        withContext(work) { fileOf(car).deleteWithItsNewCopy() }
    }

    suspend fun removeAll() {
        withContext(work) {
            check(folder.deleteRecursively()) { "car photos not deleted" }
        }
    }

    private fun fileOf(car: CarId) = File(folder, carPhotoFileName(car))
}
