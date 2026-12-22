package app.otto.storage

import app.otto.garage.carFileKey
import app.otto.garage.walk.WalkFrame
import app.otto.garage.walk.WalkRecord
import app.otto.garage.walk.WalkShot
import app.otto.model.CarId
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.moveTo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class CarWalkFolder(
    filesDir: File,
    private val zips: File,
    private val work: CoroutineDispatcher = Dispatchers.IO,
    private val roomIn: (File) -> Long = File::getUsableSpace,
) {
    private val folder = File(filesDir, NAME)
    private val turn = Mutex()

    suspend fun read(car: CarId): WalkRecord? = alone {
        val kept = recordIn(folderOf(car))
        val named = kept?.shots.orEmpty().map { it.file } + WALK_JSON
        folderOf(car).listFiles().orEmpty().filterNot { it.name in named }.forEach(File::delete)
        kept
    }

    suspend fun keep(car: CarId, shot: WalkShot, take: suspend (File) -> WalkFrame): WalkRecord {
        val place = folderOf(car)
        val photo = File(place, shot.file)
        val next = File(place, shot.file + NEW_COPY)
        withContext(work) { Files.createDirectories(place.toPath()) }
        val frame = take(next)
        return alone {
            RandomAccessFile(next, "rw").use { it.fd.sync() }
            next.toPath().moveTo(photo.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            val record = recordIn(place)?.with(shot, frame) ?: WalkRecord(frame, listOf(shot))
            record.also { File(place, WALK_JSON).replaceWith(it.encoded().encodeToByteArray()) }
        }
    }

    suspend fun hasRoomFor(bytes: Long): Boolean = withContext(work) { roomIn(nearestFolder()) >= bytes }

    suspend fun zip(car: CarId, name: String): File = alone {
        val place = folderOf(car)
        val record = recordIn(place) ?: throw IOException("this car has no photos")
        if (!zips.deleteRecursively()) throw IOException("the last photo zip was not deleted")
        Files.createDirectories(zips.toPath())
        val zip = File(zips, name)
        try {
            ZipOutputStream(zip.outputStream().buffered()).use { out ->
                out.setMethod(ZipOutputStream.STORED)
                for (file in listOf(WALK_JSON) + record.shots.map { it.file }.sorted()) out.store(File(place, file))
            }
        } catch (e: IOException) {
            zip.delete()
            throw e
        }
        zip
    }

    suspend fun remove(car: CarId) = alone {
        deleteZips()
        check(folderOf(car).deleteRecursively()) { "the photos of $car were not deleted" }
    }

    suspend fun removeAll() = alone {
        deleteZips()
        check(folder.deleteRecursively()) { "the photos of the cars were not deleted" }
    }

    private suspend fun <T> alone(use: () -> T): T = turn.withLock { withContext(work) { use() } }

    private fun recordIn(place: File): WalkRecord? {
        val saved = File(place, WALK_JSON)
        if (!saved.exists()) return null
        val record = WalkRecord.parse(saved.readText()) ?: throw IOException("$saved is damaged")
        return record.copy(shots = record.shots.filter { File(place, it.file).length() > 0 })
    }

    private fun ZipOutputStream.store(file: File) {
        val sum = CRC32()
        file.inputStream().use { source -> source.copyTo(Summing(sum)) }
        putNextEntry(
            ZipEntry(file.name).apply {
                size = file.length()
                compressedSize = size
                crc = sum.value
            },
        )
        file.inputStream().use { it.copyTo(this) }
        closeEntry()
    }

    private class Summing(private val sum: CRC32) : OutputStream() {
        override fun write(byte: Int) = sum.update(byte)

        override fun write(bytes: ByteArray, from: Int, count: Int) = sum.update(bytes, from, count)
    }

    private fun deleteZips() = check(zips.deleteRecursively()) { "the photo zip was not deleted" }

    private fun nearestFolder(): File = generateSequence(folder) { it.parentFile }.first(File::exists)

    private fun folderOf(car: CarId) = File(folder, carFileKey(car))

    companion object {
        const val NAME = "car-walk"
        const val WALK_JSON = "walk.json"
        const val WALK_AND_ZIP_BYTES = 400L * 1024 * 1024
        const val PHOTO_BYTES = 8L * 1024 * 1024
    }
}

fun sharedWalks(cacheDir: File) = File(cacheDir, "car-walk")
