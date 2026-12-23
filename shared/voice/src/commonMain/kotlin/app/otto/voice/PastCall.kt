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
    val startCar: CallStartCar? = null,
    val toolAnswers: List<AnsweredTool> = emptyList(),
    val rating: CallRating? = null,
    val ratingCopy: RatingCopy = RatingCopy.NotSent,
    val appVersion: String? = null,
) {
    fun trained(training: TrainingCopy): PastCall {
        val due = training == TrainingCopy.Due
        return copy(
            training = training,
            log = log.takeIf { due }.orEmpty(),
            startCar = startCar.takeIf { due },
            toolAnswers = toolAnswers.takeIf { due }.orEmpty(),
            ratingCopy = if (training.mayBeOnServer) ratingCopy else RatingCopy.NotSent,
        )
    }

    fun rated(rating: CallRating, sendingAllowed: Boolean): PastCall {
        val sent = sendingAllowed && training.mayBeOnServer && rating is CallRating.Told
        return copy(rating = rating, ratingCopy = if (sent) RatingCopy.Due else RatingCopy.NotSent)
    }

    fun ratingWithheld(): PastCall = if (ratingCopy == RatingCopy.Due) copy(ratingCopy = RatingCopy.NotSent) else this

    val carId: CarId? get() = (garageCar as? PastCallCar.Own)?.id

    val gist: String?
        get() {
            val said = lines.filterIsInstance<PastLine.Said>()
            return (said.firstOrNull { it.who == Who.User } ?: said.lastOrNull())?.text
        }

    companion object {
        fun of(call: OttoCall, started: Instant, training: TrainingCopy, appVersion: String?) = PastCall(
            started = Instant.fromEpochMilliseconds(started.toEpochMilliseconds()),
            car = call.car,
            length = call.length(),
            lines = call.transcript.value.map(PastLine::of),
            tools = call.toolsRan(),
            garageCar = call.carToRemember(),
            log = call.logged(),
            startCar = call.carAtStart(),
            toolAnswers = call.toolAnswers(),
            appVersion = appVersion,
        ).trained(training)
    }
}
