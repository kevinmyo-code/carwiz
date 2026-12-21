package app.otto.garage

import app.otto.obd.LogTopic
import kotlin.time.Instant

data class LogLine(val at: Instant, val topic: LogTopic, val text: String)

data class LogBatch(val id: String, val lines: List<LogLine>, val dropped: Int)

sealed interface LogSent {
    data object Stored : LogSent

    data class Refused(val why: String) : LogSent

    data class Failed(val why: String) : LogSent
}

sealed interface LogDelete {
    data object Done : LogDelete

    data class Failed(val why: String) : LogDelete
}

interface LogUploads {
    suspend fun upload(batch: LogBatch): LogSent

    suspend fun deleteAll(): LogDelete
}
