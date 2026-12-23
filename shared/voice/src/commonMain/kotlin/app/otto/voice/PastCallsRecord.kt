package app.otto.voice

import app.otto.model.CarId
import app.otto.model.Fuel
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
internal data class PastCallsRecord(
    val calls: List<PastCallRecord>,
    val serverDeletes: List<Long> = emptyList(),
    val serverDeletesEvery: Boolean = false,
) {
    fun kept(): PastCalls.Kept = PastCalls.Kept(calls.map(PastCallRecord::call), deletes())

    private fun deletes(): List<ServerDelete> =
        if (serverDeletesEvery) listOf(ServerDelete.EveryCall) else serverDeletes.map { ServerDelete.OneCall(Instant.fromEpochMilliseconds(it)) }

    companion object {
        fun of(kept: PastCalls.Kept) = PastCallsRecord(
            kept.calls.map(PastCallRecord::of),
            kept.serverDeletes.filterIsInstance<ServerDelete.OneCall>().map { it.started.toEpochMilliseconds() },
            ServerDelete.EveryCall in kept.serverDeletes,
        )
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
    val carId: String? = null,
    val carKind: CarKindRecord? = null,
    val log: List<LoggedLineRecord> = emptyList(),
    val startCar: StartCarRecord? = null,
    val toolAnswers: List<AnsweredToolRecord> = emptyList(),
    val rating: String? = null,
    val ratingCopy: RatingCopy = RatingCopy.NotSent,
    val appVersion: String? = null,
) {
    fun call() = PastCall(
        Instant.fromEpochMilliseconds(startedMs), car, lengthMs.milliseconds, lines.map(PastLineRecord::line), tools, training, garageCar(), log.map(LoggedLineRecord::logged),
        startCar?.car(), toolAnswers.map(AnsweredToolRecord::answered), rating?.let(::savedRating), ratingCopy, appVersion,
    )

    companion object {
        fun of(call: PastCall) = PastCallRecord(
            call.started.toEpochMilliseconds(),
            call.car,
            call.length.inWholeMilliseconds,
            call.lines.map(PastLineRecord::of),
            call.tools,
            call.training,
            call.carId?.value,
            CarKindRecord.entries.firstOrNull { it.car == call.garageCar },
            call.log.map(LoggedLineRecord::of),
            call.startCar?.let(StartCarRecord::of),
            call.toolAnswers.map(AnsweredToolRecord::of),
            call.rating?.saved,
            call.ratingCopy,
            call.appVersion,
        )
    }

    private fun garageCar(): PastCallCar = carKind?.car ?: carId?.let { PastCallCar.Own(CarId(it)) } ?: PastCallCar.NoCar
}

@Serializable
internal enum class CarKindRecord(val car: PastCallCar) {
    Guest(PastCallCar.Guest),
    Changed(PastCallCar.Changed),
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

@Serializable
internal data class LoggedLineRecord(val atMs: Long, val line: String) {
    fun logged() = LoggedLine(atMs.milliseconds, line)

    companion object {
        fun of(logged: LoggedLine) = LoggedLineRecord(logged.at.inWholeMilliseconds, logged.line)
    }
}

@Serializable
internal data class StartCarRecord(
    val year: Int? = null,
    val make: String? = null,
    val model: String? = null,
    val engineLiters: Double? = null,
    val fuel: String? = null,
    val codes: List<String>? = null,
) {
    fun car() = CallStartCar(year, make, model, engineLiters, fuel?.let(Fuel::valueOf), codes)

    companion object {
        fun of(car: CallStartCar) = StartCarRecord(car.year, car.make, car.model, car.engineLiters, car.fuel?.name, car.codes)
    }
}

@Serializable
internal data class AnsweredToolRecord(val atMs: Long, val tool: String, val answer: String) {
    fun answered() = AnsweredTool(atMs.milliseconds, tool, answer)

    companion object {
        fun of(answered: AnsweredTool) = AnsweredToolRecord(answered.at.inWholeMilliseconds, answered.tool, answered.answer)
    }
}
