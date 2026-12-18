package app.otto.gemini

import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.ModelEvent
import app.otto.voice.PastCall
import app.otto.voice.ProfileAnswer
import app.otto.voice.Remembered
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject

class GeminiCallDistiller(private val gemini: GeminiStream, private val log: VoiceLog, private val wait: Duration = WAIT) : CallDistiller {
    override suspend fun distill(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>): Distilled {
        val body = GeminiDistilRequest.body(call, known, profile)
        gemini.startTurn(GeminiTurn(turnId(call), GeminiTurn.Kind.Distil))
        log.write("distil sent call=${call.started.toEpochMilliseconds()} known=${known.size} profile=${profile.size} transcript_chars=${GeminiDistilRequest.transcript(call.lines).length}")
        val reply = Reply()
        val answer = try {
            withTimeoutOrNull(wait) { answerText(body, reply) } ?: return Distilled.Failed(TIMED_OUT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: DistilLimitReached) {
            return Distilled.Skipped(OVER_CAP)
        } catch (e: GeminiFailed) {
            return Distilled.Failed(REFUSED)
        } catch (e: Exception) {
            return if (reply.started) Distilled.Failed(CUT) else Distilled.Retry(NOT_SENT)
        }
        return GeminiDistilAnswer.of(answer) ?: Distilled.Failed(UNREADABLE)
    }

    private suspend fun answerText(body: JsonObject, reply: Reply): String {
        val text = StringBuilder()
        gemini.events(GeminiTextRequest.MODEL, body).collect { event ->
            reply.started = true
            GeminiTextEvents.of(event).filterIsInstance<ModelEvent.Text>().forEach { text.append(it.delta) }
        }
        return text.toString()
    }

    private class Reply {
        var started = false
    }

    companion object {
        val WAIT = 20.seconds
        const val TURN_PREFIX = "distil-"
        const val OVER_CAP = "the daily distil cap is reached"
        const val TIMED_OUT = "the model did not answer in time"
        const val REFUSED = "the server or the model refused the distil"
        const val UNREADABLE = "the answer was not readable"
        const val NOT_SENT = "the distil did not reach the server"
        const val CUT = "the answer was cut off"
        val REASONS = setOf(OVER_CAP, TIMED_OUT, REFUSED, UNREADABLE, NOT_SENT, CUT)

        fun turnId(call: PastCall): String = "$TURN_PREFIX${call.started.toEpochMilliseconds()}"
    }
}
