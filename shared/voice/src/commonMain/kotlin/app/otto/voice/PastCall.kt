package app.otto.voice

import app.otto.model.CarId
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration
import kotlin.time.Instant

data class PastCall(val started: Instant, val car: String?, val length: Duration, val lines: List<PastLine>, val carId: CarId? = null) {
    val gist: String?
        get() {
            val said = lines.filterIsInstance<PastLine.Said>()
            return (said.firstOrNull { it.who == Who.User } ?: said.lastOrNull())?.text
        }

    companion object {
        fun of(call: OttoCall, started: Instant) = PastCall(
            started = Instant.fromEpochMilliseconds(started.toEpochMilliseconds()),
            car = call.car,
            length = call.length(),
            lines = call.transcript.value.map(PastLine::of),
            carId = call.carId(),
        )
    }
}
