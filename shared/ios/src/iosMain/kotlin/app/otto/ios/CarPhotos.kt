package app.otto.ios

import app.otto.garage.CAR_PHOTO_FOLDER
import app.otto.garage.carPhotoFileName
import app.otto.model.CarId
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSFileManager
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class)
internal class CarPhotos(garageFolder: PhoneFolder) {
    private val folder = PhoneFolder(garageFolder.file(CAR_PHOTO_FOLDER), backedUp = true)

    fun existing(car: CarId): String? = path(car).takeIf { NSFileManager.defaultManager.fileExistsAtPath(it) }

    fun save(car: CarId, jpeg: NSData) {
        folder.ready()
        val path = path(car)
        tried("writing $path") { jpeg.writeToFile(path, options = NSDataWritingAtomic, error = it) }
    }

    fun remove(car: CarId) = removeIfThere(path(car))

    fun removeAll() = removeIfThere(folder.path)

    private fun path(car: CarId): String = folder.file(carPhotoFileName(car))
}
