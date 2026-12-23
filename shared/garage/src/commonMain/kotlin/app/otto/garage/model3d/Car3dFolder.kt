package app.otto.garage.model3d

import app.otto.garage.carFileKey
import app.otto.garage.settle
import app.otto.garage.textOf
import app.otto.model.CarId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.Source
import okio.buffer
import okio.openZip
import okio.use

enum class Car3dRefusal { NotA3dCar, TooBig, Damaged, NotCopied }

sealed interface Car3dFile {
    data object None : Car3dFile

    class Kept(val model: Car3dModel) : Car3dFile

    data class Refused(val why: Car3dRefusal) : Car3dFile
}

class Car3dFolder(files: Path, private val disk: FileSystem, private val work: CoroutineDispatcher) {
    private val folder = files / NAME
    private val turn = Mutex()

    suspend fun read(car: CarId): Car3dFile = alone {
        try {
            modelIn(settled(car))
        } catch (_: IOException) {
            Car3dFile.Refused(Car3dRefusal.Damaged)
        }
    }

    suspend fun import(car: CarId, copy: suspend (into: Path) -> Unit): Car3dFile {
        val zip = folder / (carFileKey(car) + ".zip")
        return try {
            withContext(work) { disk.createDirectories(folder) }
            copy(zip)
            alone { unpacked(car, zip) }
        } catch (_: IOException) {
            Car3dFile.Refused(Car3dRefusal.NotCopied)
        } finally {
            withContext(NonCancellable + work) { disk.delete(zip, mustExist = false) }
        }
    }

    suspend fun remove(car: CarId) = alone { listOf(oldOf(car), nextOf(car), keptOf(car)).forEach(disk::deleteRecursively) }

    suspend fun removeAll() = alone { disk.deleteRecursively(folder) }

    private suspend fun <T> alone(use: () -> T): T = turn.withLock { withContext(work) { use() } }

    private fun unpacked(car: CarId, zip: Path): Car3dFile {
        val next = nextOf(car)
        disk.deleteRecursively(next)
        disk.createDirectories(next)
        try {
            val refusal = unpack(zip, next)
            val fresh = if (refusal == null) modelIn(next) else Car3dFile.Refused(refusal)
            return if (fresh is Car3dFile.Kept) swapIn(car) else fresh
        } finally {
            disk.deleteRecursively(next)
        }
    }

    private fun unpack(zip: Path, into: Path): Car3dRefusal? {
        if (!disk.read(zip) { request(zipStart.size.toLong()) && rangeEquals(0, zipStart) }) return Car3dRefusal.NotA3dCar
        val packed = try {
            disk.openZip(zip)
        } catch (_: IOException) {
            return Car3dRefusal.Damaged
        }
        for ((name, most) in mostBytes) {
            val part = "/".toPath() / name
            if (!packed.exists(part)) return Car3dRefusal.NotA3dCar
            if (!packed.source(part).use { it.copiedWithin(most, into / name) }) return Car3dRefusal.TooBig
        }
        return null
    }

    private fun Source.copiedWithin(most: Long, file: Path): Boolean {
        var left = most
        disk.sink(file).buffer().use { out ->
            val chunk = Buffer()
            while (true) {
                val read = read(chunk, CHUNK)
                if (read < 0) break
                left -= read
                if (left < 0) return false
                out.write(chunk, read)
            }
        }
        disk.settle(file)
        return true
    }

    private fun modelIn(place: Path): Car3dFile {
        if (!disk.exists(place)) return Car3dFile.None
        val json = place / CAR_JSON
        val bin = place / CAR_BIN
        val spots = spotsIn(disk.textOf(json), disk.metadata(bin).size ?: 0) ?: return Car3dFile.Refused(Car3dRefusal.Damaged)
        return Car3dFile.Kept(Car3dModel(json, bin, spots))
    }

    private fun swapIn(car: CarId): Car3dFile {
        val kept = settled(car)
        if (disk.exists(kept)) disk.atomicMove(kept, oldOf(car))
        disk.atomicMove(nextOf(car), kept)
        return modelIn(settled(car))
    }

    private fun settled(car: CarId): Path {
        val kept = keptOf(car)
        val old = oldOf(car)
        if (!disk.exists(kept) && disk.exists(old)) disk.atomicMove(old, kept) else disk.deleteRecursively(old)
        return kept
    }

    private fun keptOf(car: CarId) = folder / carFileKey(car)

    private fun nextOf(car: CarId) = folder / (carFileKey(car) + ".next")

    private fun oldOf(car: CarId) = folder / (carFileKey(car) + ".old")

    companion object {
        const val NAME = "car-3d"
        const val MOST_JSON_BYTES = 256L * 1024
        const val MOST_BIN_BYTES = 64L * 1024 * 1024
        private const val CHUNK = 64L * 1024
        private val zipStart = "PK".encodeUtf8()
        private val mostBytes = mapOf(CAR_JSON to MOST_JSON_BYTES, CAR_BIN to MOST_BIN_BYTES)
    }
}
