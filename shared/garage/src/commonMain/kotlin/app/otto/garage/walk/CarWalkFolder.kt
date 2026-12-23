package app.otto.garage.walk

import app.otto.garage.carFileKey
import app.otto.garage.model3d.BuildFile
import app.otto.garage.model3d.WalkFiles
import app.otto.garage.newCopy
import app.otto.garage.replace
import app.otto.garage.settle
import app.otto.garage.textOf
import app.otto.model.CarId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path

class CarWalkFolder(files: Path, private val disk: FileSystem, private val work: CoroutineDispatcher, private val room: () -> Long) {
    private val folder = files / NAME
    private val turn = Mutex()

    suspend fun read(car: CarId): WalkRecord? = alone {
        val kept = recordIn(folderOf(car))
        val named = kept?.shots.orEmpty().map { it.file } + WALK_JSON
        disk.listOrNull(folderOf(car)).orEmpty().filterNot { it.name in named }.forEach(disk::delete)
        kept
    }

    suspend fun keep(car: CarId, shot: WalkShot, take: suspend (into: Path) -> WalkFrame): WalkRecord {
        val place = folderOf(car)
        val photo = place / shot.file
        withContext(work) { disk.createDirectories(place) }
        val frame = take(photo.newCopy)
        return alone {
            disk.settle(photo.newCopy)
            disk.atomicMove(photo.newCopy, photo)
            val record = recordIn(place)?.with(shot, frame) ?: WalkRecord(frame, listOf(shot))
            record.also { disk.replace(place / WALK_JSON, it.encoded()) }
        }
    }

    suspend fun hasRoomFor(bytes: Long): Boolean = withContext(work) { room() >= bytes }

    suspend fun files(car: CarId): WalkFiles? = alone {
        val place = folderOf(car)
        val fileOf = { name: String -> BuildFile(name, (place / name).toString()) }
        recordIn(place)?.let { record -> WalkFiles(fileOf(WALK_JSON), record.shots.map { fileOf(it.file) }.sortedBy { it.name }) }
    }

    suspend fun remove(car: CarId) = alone { disk.deleteRecursively(folderOf(car)) }

    suspend fun removeAll() = alone { disk.deleteRecursively(folder) }

    private suspend fun <T> alone(use: () -> T): T = turn.withLock { withContext(work) { use() } }

    private fun recordIn(place: Path): WalkRecord? {
        val saved = place / WALK_JSON
        if (!disk.exists(saved)) return null
        val record = WalkRecord.parse(disk.textOf(saved)) ?: throw IOException("$saved is damaged")
        return record.copy(shots = record.shots.filter { (disk.metadataOrNull(place / it.file)?.size ?: 0) > 0 })
    }

    private fun folderOf(car: CarId) = folder / carFileKey(car)

    companion object {
        const val NAME = "car-walk"
        const val WALK_JSON = "walk.json"
        const val WALK_BYTES = 200L * 1024 * 1024
        const val PHOTO_BYTES = 8L * 1024 * 1024
    }
}
