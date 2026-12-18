package app.otto.voice

import app.otto.model.CarId
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration
import kotlin.time.Instant

data class PastCall(
    val started: Instant,
    val car: String?,
    val length: Duration,
    val lines: List<PastLine>,
    val tools: List<String> = emptyList(),
    val training: TrainingCopy = TrainingCopy.Withheld,
    val garageCar: PastCallCar = PastCallCar.NoCar,
    val log: List<LoggedLine> = emptyList(),
) {
    fun trained(training: TrainingCopy): PastCall = copy(training = training, log = log.takeIf { training == TrainingCopy.Due }.orEmpty())

    val carId: CarId? get() = (garageCar as? PastCallCar.Own)?.id

    val gist: String?
        get() {
            val said = lines.filterIsInstance<PastLine.Said>()
            return (said.firstOrNull { it.who == Who.User } ?: said.lastOrNull())?.text
        }

    companion object {
        fun of(call: OttoCall, started: Instant, training: TrainingCopy) = PastCall(
            started = Instant.fromEpochMilliseconds(started.toEpochMilliseconds()),
            car = call.car,
            length = call.length(),
            lines = call.transcript.value.map(PastLine::of),
            tools = call.toolsRan(),
            training = training,
            garageCar = call.carToRemember(),
            log = if (training == TrainingCopy.Due) call.logged() else emptyList(),
        )
    }
}
