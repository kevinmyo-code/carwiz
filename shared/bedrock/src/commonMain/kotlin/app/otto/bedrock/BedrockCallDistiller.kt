package app.otto.bedrock

import app.otto.voice.AccountWatch
import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelUsage
import app.otto.voice.PastCall
import app.otto.voice.ProfileAnswer
import app.otto.voice.Remembered
import app.otto.voice.RepairCase
import app.otto.voice.VoiceLog
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class BedrockCallDistiller(
    private val link: ModelLink,
    private val keys: BedrockKeys,
    private val accounts: AccountWatch,
    private val log: VoiceLog,
    private val wait: Duration = WAIT,
) : CallDistiller {
    override suspend fun distill(call: PastCall, known: List<Remembered>, profile: List<ProfileAnswer>, cases: List<RepairCase>): Distilled {
        val key = try {
            keys.current()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Distilled.Retry(NO_KEY)
        }
        val body = DistilRequest.body(call, known, profile, cases).toString()
        log.write("distil sent call=${call.started.toEpochMilliseconds()} known=${known.size} profile=${profile.size} diagnoses=${cases.size} transcript_chars=${DistilRequest.transcript(call.lines).length}")
        val reply = Reply()
        val answer = try {
            withTimeoutOrNull(wait) { answerText(key, body, reply) } ?: return Distilled.Failed(TIMED_OUT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ModelLinkRefused) {
            BedrockAccount.stop(e)?.let(accounts::stopped)
            return Distilled.Failed(REFUSED)
        } catch (e: Exception) {
            return if (reply.started) Distilled.Failed(CUT) else Distilled.Retry(NOT_SENT)
        }
        return read(answer, cases)
    }

    private suspend fun answerText(key: BedrockKey, body: String, reply: Reply): String {
        var bytes = ByteArray(0)
        link.chunks(BedrockRoute.converseUrl(key.region), BedrockRoute.headers(key), body).collect { chunk ->
            reply.started = true
            bytes += chunk
        }
        return bytes.decodeToString()
    }

    private fun read(text: String, cases: List<RepairCase>): Distilled {
        val answer = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (unreadable: SerializationException) {
            null
        } ?: return Distilled.Failed(UNREADABLE)
        val stop = (answer["stopReason"] as? JsonPrimitive)?.contentOrNull
        log.write("distil answered stop=${stop ?: "none"} ${ModelUsage.fields((answer["usage"] as? JsonObject)?.let(BedrockUsage::of))}")
        if (stop == MAX_TOKENS) return Distilled.Failed(CUT)
        return toolInput(answer)?.let { DistilAnswer.of(it, cases) } ?: Distilled.Failed(UNREADABLE)
    }

    private fun toolInput(answer: JsonObject): JsonObject? {
        val content = ((answer["output"] as? JsonObject)?.get("message") as? JsonObject)?.get("content") as? JsonArray ?: return null
        val used = content.mapNotNull { (it as? JsonObject)?.get("toolUse") as? JsonObject }
        return used.firstOrNull { (it["name"] as? JsonPrimitive)?.contentOrNull == DistilAnswer.TOOL }?.get("input") as? JsonObject
    }

    private class Reply {
        var started = false
    }

    companion object {
        val WAIT = 20.seconds
        private const val MAX_TOKENS = "max_tokens"
        const val NO_KEY = "the distil got no model key"
        const val TIMED_OUT = "the model did not answer in time"
        const val REFUSED = "the server or the model refused the distil"
        const val UNREADABLE = "the answer was not readable"
        const val NOT_SENT = "the distil did not reach the server"
        const val CUT = "the answer was cut off"
        val REASONS = setOf(NO_KEY, TIMED_OUT, REFUSED, UNREADABLE, NOT_SENT, CUT)
    }
}
