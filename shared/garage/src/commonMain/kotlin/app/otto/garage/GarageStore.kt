package app.otto.garage

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface TextFile {
    suspend fun read(): String?

    suspend fun write(text: String)
}

class GarageStore(private val file: TextFile, private val unreadable: TextFile) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(): Garage {
        val text = file.read() ?: return Garage()
        return try {
            json.decodeFromString<GarageRecord>(text).garage()
        } catch (_: SerializationException) {
            unreadable.write(text)
            Garage()
        }
    }

    suspend fun save(garage: Garage) {
        file.write(json.encodeToString(GarageRecord.of(garage)))
    }
}
