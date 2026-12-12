package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class SavedHold(private val file: TextFile, private val log: DebugLog = DebugLog.Off) {
    @Serializable
    private data class HoldRecord(val address: String, val name: String? = null)

    suspend fun read(): NearbyAdapter? {
        val text = file.read()?.takeIf { it.isNotBlank() } ?: return null
        val record = try {
            Json.decodeFromString<HoldRecord>(text)
        } catch (e: SerializationException) {
            log.write(LogTopic.Ble, "held adapter not restored, unreadable: ${e.message}")
            return null
        }
        return NearbyAdapter(record.address, record.name)
    }

    suspend fun write(adapter: NearbyAdapter?) {
        file.write(adapter?.let { Json.encodeToString(HoldRecord(it.address, it.name)) } ?: "")
    }
}
