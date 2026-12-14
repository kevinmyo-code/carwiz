package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class PastCallsRecord(val calls: List<PastCallRecord>) {
    fun calls(): List<PastCall> = calls.map(PastCallRecord::call)

    companion object {
        fun of(calls: List<PastCall>) = PastCallsRecord(calls.map(PastCallRecord::of))
    }
}

@Serializable
internal data class PastCallRecord(
    val startedMs: Long,
    val car: String? = null,
    val lengthMs: Long,
    val lines: List<PastLineRecord>,
    val tools: List<String> = emptyList(),
    val training: TrainingCopy = TrainingCopy.Withheld,
) {
    fun call() = PastCall(Instant.fromEpochMilliseconds(startedMs), car, lengthMs.milliseconds, lines.map(PastLineRecord::line), tools, training)

    companion object {
        fun of(call: PastCall) = PastCallRecord(
            call.started.toEpochMilliseconds(),
            call.car,
            call.length.inWholeMilliseconds,
            call.lines.map(PastLineRecord::of),
            call.tools,
            call.training,
        )
    }
}

@Serializable
internal data class PastLineRecord(val who: Who, val atMs: Long, val text: String = "", val photo: Boolean = false) {
    fun line(): PastLine = if (photo) PastLine.PhotoSent(atMs.milliseconds) else PastLine.Said(who, text, atMs.milliseconds)

    companion object {
        fun of(line: PastLine) = when (line) {
            is PastLine.Said -> PastLineRecord(line.who, line.at.inWholeMilliseconds, line.text)
            is PastLine.PhotoSent -> PastLineRecord(line.who, line.at.inWholeMilliseconds, photo = true)
        }
    }
}
