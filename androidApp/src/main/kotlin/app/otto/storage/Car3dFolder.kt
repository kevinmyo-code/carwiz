package app.otto.storage

import app.otto.car3d.CAR_BIN
import app.otto.car3d.CAR_JSON
import app.otto.car3d.Car3dModel
import app.otto.car3d.spotsIn
import app.otto.garage.carFileKey
import app.otto.model.CarId
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import kotlin.io.path.moveTo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class Car3dRefusal { NotA3dCar, TooBig, Damaged, NotCopied }

sealed interface Car3dFile {
    data object None : Car3dFile

    class Kept(val model: Car3dModel) : Car3dFile

    data class Refused(val why: Car3dRefusal) : Car3dFile
}

class Car3dFolder(filesDir: File, private val work: CoroutineDispatcher = Dispatchers.IO) {
    private val folder = File(filesDir, NAME)
    private val turn = Mutex()

    suspend fun read(car: CarId): Car3dFile = alone {
        try {
            modelIn(settled(car))
        } catch (_: IOException) {
            Car3dFile.Refused(Car3dRefusal.Damaged)
        }
    }

    suspend fun import(car: CarId, open: () -> InputStream?): Car3dFile = alone {
        try {
            val next = nextOf(car)
            next.deleteRecursively()
            Files.createDirectories(next.toPath())
            val refusal = (open() ?: throw IOException("the picked file did not open")).use { unpack(it, next) }
            val fresh = if (refusal == null) modelIn(next) else Car3dFile.Refused(refusal)
            if (fresh is Car3dFile.Kept) swapIn(car) else fresh
        } catch (_: ZipException) {
            Car3dFile.Refused(Car3dRefusal.Damaged)
        } catch (_: EOFException) {
            Car3dFile.Refused(Car3dRefusal.Damaged)
        } catch (_: IllegalArgumentException) {
            Car3dFile.Refused(Car3dRefusal.Damaged)
        } catch (_: IOException) {
            Car3dFile.Refused(Car3dRefusal.NotCopied)
        } catch (_: SecurityException) {
            Car3dFile.Refused(Car3dRefusal.NotCopied)
        } finally {
            nextOf(car).deleteRecursively()
        }
    }

    suspend fun remove(car: CarId) = alone {
        for (gone in listOf(oldOf(car), nextOf(car), keptOf(car))) check(gone.deleteRecursively()) { "$gone not deleted" }
    }

    suspend fun removeAll() = alone { check(folder.deleteRecursively()) { "3D cars not deleted" } }

    private suspend fun <T> alone(use: () -> T): T = turn.withLock { withContext(work) { use() } }

    private fun unpack(source: InputStream, into: File): Car3dRefusal? {
        val zip = ZipInputStream(source)
        val wanted = mostBytes.toMutableMap()
        while (wanted.isNotEmpty()) {
            val entry = zip.nextEntry ?: return Car3dRefusal.NotA3dCar
            val most = wanted.remove(entry.name) ?: continue
            if (!zip.copiedWithin(most, File(into, entry.name))) return Car3dRefusal.TooBig
        }
        return null
    }

    private fun InputStream.copiedWithin(most: Long, file: File): Boolean = file.outputStream().use { out ->
        val chunk = ByteArray(DEFAULT_BUFFER_SIZE)
        var left = most
        while (true) {
            val read = read(chunk)
            if (read < 0) break
            left -= read
            if (left < 0) return false
            out.write(chunk, 0, read)
        }
        out.fd.sync()
        true
    }

    private fun modelIn(place: File): Car3dFile {
        if (!place.exists()) return Car3dFile.None
        val json = File(place, CAR_JSON)
        val bin = File(place, CAR_BIN)
        val spots = spotsIn(json.readText(), bin.length()) ?: return Car3dFile.Refused(Car3dRefusal.Damaged)
        return Car3dFile.Kept(Car3dModel(json, bin, spots))
    }

    private fun swapIn(car: CarId): Car3dFile {
        val kept = settled(car)
        if (kept.exists()) kept.renamedTo(oldOf(car))
        nextOf(car).renamedTo(kept)
        return modelIn(settled(car))
    }

    private fun settled(car: CarId): File {
        val kept = keptOf(car)
        val old = oldOf(car)
        if (!kept.exists() && old.exists()) old.renamedTo(kept) else old.deleteRecursively()
        return kept
    }

    private fun File.renamedTo(to: File) {
        toPath().moveTo(to.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    private fun keptOf(car: CarId) = File(folder, carFileKey(car))

    private fun nextOf(car: CarId) = File(folder, carFileKey(car) + ".next")

    private fun oldOf(car: CarId) = File(folder, carFileKey(car) + ".old")

    companion object {
        const val NAME = "car-3d"
        const val MOST_JSON_BYTES = 256L * 1024
        const val MOST_BIN_BYTES = 64L * 1024 * 1024
        private val mostBytes = mapOf(CAR_JSON to MOST_JSON_BYTES, CAR_BIN to MOST_BIN_BYTES)
    }
}
