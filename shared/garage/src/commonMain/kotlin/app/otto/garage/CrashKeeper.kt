package app.otto.garage

import app.otto.obd.LogTopic
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class CrashKeeper(
    private val pending: PendingLog,
    private val file: TextFile,
    private val now: () -> Instant = Clock.System::now,
) {
    suspend fun keep(id: String, crash: Throwable) {
        val batch = pending.takeWithCrash(id, crashLines(now(), crash)) ?: return
        file.write(Json.encodeToString(SavedCrash.of(batch)))
    }

    suspend fun saved(): LogBatch? {
        val text = file.read()?.takeIf(String::isNotBlank) ?: return null
        return try {
            Json.decodeFromString<SavedCrash>(text).batch()
        } catch (e: SerializationException) {
            forget()
            null
        } catch (e: IllegalArgumentException) {
            forget()
            null
        }
    }

    suspend fun forget() {
        if (!file.read().isNullOrBlank()) file.write("")
    }

    companion object {
        const val MOST_TRACE_LINES = 120
    }
}

internal fun crashLines(at: Instant, crash: Throwable): List<LogLine> =
    crash.stackTraceToString().lines().filter(String::isNotBlank).take(CrashKeeper.MOST_TRACE_LINES).map { LogLine(at, LogTopic.Crash, uploadable(it.trim())) }

@Serializable
private data class SavedCrash(val id: String, val dropped: Int, val lines: List<SavedLine>) {
    fun batch() = LogBatch(id, lines.map { LogLine(Instant.parse(it.at), LogTopic.valueOf(it.topic), it.text) }, dropped)

    companion object {
        fun of(batch: LogBatch) = SavedCrash(batch.id, batch.dropped, batch.lines.map { SavedLine(it.at.toString(), it.topic.name, it.text) })
    }
}

@Serializable
private data class SavedLine(val at: String, val topic: String, val text: String)
