package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.sync.SyncMarks
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface GarageProblem {
    data object Unreadable : GarageProblem
    data class VinNotRead(val carName: String, val savedText: String) : GarageProblem
    data class DetailsNotRead(val carName: String, val savedText: String) : GarageProblem
}

data class LoadedGarage(val garage: Garage, val problems: List<GarageProblem>, val marks: SyncMarks? = null)

class GarageStore(private val file: TextFile, private val setAside: SetAside, private val log: DebugLog = DebugLog.Off) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(): LoadedGarage {
        val text = file.read() ?: return LoadedGarage(Garage(), problems = emptyList())
        val decoded = try {
            json.decodeGarage(text)
        } catch (_: SerializationException) {
            return recover(text, LoadedGarage(Garage(), listOf(GarageProblem.Unreadable)))
        }
        decoded.dropped.forEach { log.write(LogTopic.Garage, "dropped unreadable ${it.name}") }
        val loaded = LoadedGarage(decoded.record.garage(), decoded.record.cars.flatMap(CarRecord::problems), decoded.marks)
        if (loaded.marks != decoded.record.sync) log.write(LogTopic.Garage, "kept only the owner of the sync marks, because a part that syncs loaded with a loss")
        return if (loaded.problems.isEmpty()) loaded else recover(text, loaded)
    }

    private suspend fun recover(text: String, recovered: LoadedGarage): LoadedGarage {
        setAside.keep(text)
        save(recovered.garage, recovered.marks)
        return recovered
    }

    suspend fun save(garage: Garage, marks: SyncMarks? = null) {
        file.write(json.encodeToString(GarageRecord.of(garage, marks)))
    }
}
