package app.otto.storage

import app.otto.garage.carFileKey
import app.otto.garage.model3d.CarBuildFiles
import app.otto.garage.model3d.KeptCar
import app.otto.garage.model3d.SavedBuild
import app.otto.garage.model3d.WalkFiles
import app.otto.model.CarId
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

class CarBuildFolder(filesDir: File, cacheDir: File, private val walks: CarWalkFolder, private val models: Car3dFolder, private val work: CoroutineDispatcher = Dispatchers.IO) : CarBuildFiles {
    private val list = File(filesDir, NAME)
    private val arriving = File(cacheDir, ARRIVING)
    private val turn = Mutex()

    override suspend fun walk(car: CarId): WalkFiles? = try {
        walks.files(car)
    } catch (_: IOException) {
        null
    }

    override suspend fun keep(car: CarId, fetch: suspend (into: String) -> Boolean): KeptCar {
        withContext(work) { Files.createDirectories(arriving.toPath()) }
        val zip = File(arriving, "${carFileKey(car)}.zip")
        try {
            if (!fetch(zip.path)) return KeptCar.NotFetched
            return if (models.import(car, zip::inputStream) is Car3dFile.Kept) KeptCar.Kept else KeptCar.NotSaved
        } finally {
            zip.delete()
        }
    }

    override suspend fun saved(): Map<CarId, SavedBuild> = alone { read().mapKeys { (car, _) -> CarId(car) } }

    override suspend fun save(car: CarId, build: SavedBuild) = alone { write(read() + (car.value to build)) }

    override suspend fun forget(car: CarId) = alone { read().let { if (car.value in it) write(it - car.value) } }

    override suspend fun forgetAll() = alone { list.deleteWithItsNewCopy() }

    private suspend fun <T> alone(use: () -> T): T = turn.withLock { withContext(work) { use() } }

    private fun read(): Map<String, SavedBuild> = if (list.exists()) Json.decodeFromString(table, list.readText()) else emptyMap()

    private fun write(builds: Map<String, SavedBuild>) = list.replaceWith(Json.encodeToString(table, builds).encodeToByteArray())

    companion object {
        const val NAME = "car-builds.json"
        const val ARRIVING = "car-3d-arriving"
        private val table = MapSerializer(String.serializer(), SavedBuild.serializer())
    }
}
