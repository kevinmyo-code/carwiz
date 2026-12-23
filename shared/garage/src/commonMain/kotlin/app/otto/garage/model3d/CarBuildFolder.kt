package app.otto.garage.model3d

import app.otto.garage.deleteWithItsNewCopy
import app.otto.garage.replace
import app.otto.garage.textOf
import app.otto.garage.walk.CarWalkFolder
import app.otto.model.CarId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.IOException
import okio.Path

class CarBuildFolder(files: Path, private val disk: FileSystem, private val walks: CarWalkFolder, private val models: Car3dFolder, private val work: CoroutineDispatcher) : CarBuildFiles {
    private val list = files / NAME
    private val turn = Mutex()

    override suspend fun walk(car: CarId): WalkFiles? = try {
        walks.files(car)
    } catch (_: IOException) {
        null
    }

    override suspend fun keep(car: CarId, fetch: suspend (into: String) -> FetchAnswer): KeptCar {
        var answer = FetchAnswer.NoAnswer
        val kept = models.import(car) { into ->
            answer = fetch(into.toString())
            if (answer != FetchAnswer.Fetched) throw IOException("the car did not arrive")
        }
        return when {
            answer == FetchAnswer.Gone -> KeptCar.Gone
            answer == FetchAnswer.NoAnswer -> KeptCar.NotFetched
            kept is Car3dFile.Kept -> KeptCar.Kept
            else -> KeptCar.NotSaved
        }
    }

    override suspend fun saved(): Map<CarId, SavedBuild> = alone { read().mapKeys { (car, _) -> CarId(car) } }

    override suspend fun save(car: CarId, build: SavedBuild) = alone { write(read() + (car.value to build)) }

    override suspend fun forget(car: CarId) = alone { read().let { if (car.value in it) write(it - car.value) } }

    override suspend fun forgetAll() = alone { disk.deleteWithItsNewCopy(list) }

    private suspend fun <T> alone(use: () -> T): T = turn.withLock { withContext(work) { use() } }

    private fun read(): Map<String, SavedBuild> = if (disk.exists(list)) Json.decodeFromString(table, disk.textOf(list)) else emptyMap()

    private fun write(builds: Map<String, SavedBuild>) = disk.replace(list, Json.encodeToString(table, builds))

    companion object {
        const val NAME = "car-builds.json"
        private val table = MapSerializer(String.serializer(), SavedBuild.serializer())
    }
}
