package app.otto.garage

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface TextFile {
    suspend fun read(): String?

    suspend fun write(text: String)
}

fun interface SetAside {
    suspend fun keep(text: String)
}

sealed interface GarageProblem {
    data object Unreadable : GarageProblem
}

data class LoadedGarage(val garage: Garage, val problems: List<GarageProblem>)

class GarageStore(private val file: TextFile, private val setAside: SetAside) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(): LoadedGarage {
        val text = file.read() ?: return LoadedGarage(Garage(), problems = emptyList())
        val record = try {
            json.decodeFromString<GarageRecord>(text)
        } catch (_: SerializationException) {
            setAside.keep(text)
            return LoadedGarage(Garage(), listOf(GarageProblem.Unreadable))
        }
        return LoadedGarage(record.garage(), problems = emptyList())
    }

    suspend fun save(garage: Garage) {
        file.write(json.encodeToString(GarageRecord.of(garage)))
    }
}
