package app.otto.backend

import app.otto.voice.DailyLimitReached
import app.otto.voice.UsageLimit
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class VertexGrant(val token: String, val project: String, val region: String)

data class BedrockGrant(val key: String, val region: String)

data class VoiceKeys(val cartesiaToken: String, val vertex: VertexGrant?, val bedrock: BedrockGrant?, val geminiLive: String?)

class BackendVoiceKeys(
    private val http: Http,
    backend: String,
    private val clock: TimeSource = TimeSource.Monotonic,
    private val now: () -> Instant = { Clock.System.now() },
) {
    private val url = "${backend.trimEnd('/')}/voice_tokens"
    private val fetching = Mutex()
    private var held: Held? = null

    suspend fun current(): VoiceKeys = fetching.withLock {
        held?.takeIf { it.isGood(now()) }?.keys ?: fetch().also { held = it }.keys
    }

    suspend fun vertex(): VertexGrant = current().vertex ?: throw noBrainKey(VERTEX, VERTEX_SECRETS)

    suspend fun bedrockRegion(): String = fetching.withLock { held?.keys?.bedrock?.region } ?: bedrock().region

    suspend fun bedrock(): BedrockGrant = current().bedrock ?: throw noBrainKey(BEDROCK, "BEDROCK_TOKEN_ACCESS_KEY_ID and BEDROCK_TOKEN_SECRET_ACCESS_KEY")

    suspend fun geminiLive(): String = current().geminiLive ?: throw noBrainKey(GEMINI_LIVE, "GEMINI_API_KEY, $VERTEX_SECRETS")

    private fun noBrainKey(vendor: String, secrets: String) =
        BackendRefused("the backend sent no $vendor key for the voice picked in Settings, so its deploy needs $secrets")

    private suspend fun fetch(): Held {
        val answer = http.send(HttpRequest(HttpMethod.Post, url))
        when (answer.status) {
            in MINTED -> return held(answer.body)
            DAILY_CAP -> throw limitReached(answer.body)
            else -> throw BackendRefused("the backend answered ${answer.status} to voice keys: ${answer.body.take(REFUSAL_CHARS)}")
        }
    }

    private fun limitReached(body: String): DailyLimitReached {
        val refusal = try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (unreadable: SerializationException) {
            null
        }
        val resetsAt = try {
            refusal?.get("resets_at")?.jsonPrimitive?.contentOrNull?.let(Instant::parse)
        } catch (notATime: IllegalArgumentException) {
            null
        }
        return DailyLimitReached(resetsAt, LIMITS[refusal?.get("why")?.jsonPrimitive?.contentOrNull] ?: UsageLimit.TodaysTalk)
    }

    private fun held(body: String): Held {
        val keys = try {
            Json.parseToJsonElement(body).jsonObject
        } catch (unreadable: SerializationException) {
            throw BackendRefused("the backend sent voice keys that are not JSON", unreadable)
        } catch (notAnObject: IllegalArgumentException) {
            throw BackendRefused("the backend sent voice keys that are not a JSON object", notAnObject)
        }
        val lasts = keys["expires_in"]?.jsonPrimitive?.intOrNull?.seconds ?: throw BackendRefused("the backend sent voice keys with no expires_in")
        val minted = VoiceKeys(
            cartesiaToken = keys.field("cartesia", "token"),
            vertex = keys.takeIf { VERTEX in it }?.run { VertexGrant(field(VERTEX, "token"), field(VERTEX, "project"), field(VERTEX, "region")) },
            bedrock = keys.takeIf { BEDROCK in it }?.run { BedrockGrant(field(BEDROCK, "key"), field(BEDROCK, "region")) },
            geminiLive = keys.takeIf { GEMINI_LIVE in it }?.field(GEMINI_LIVE, "token"),
        )
        val goodFor = (lasts - REFRESH_BEFORE).coerceAtLeast(Duration.ZERO)
        return Held(minted, clock.markNow() + goodFor, now() + goodFor)
    }

    private fun JsonObject.field(vendor: String, name: String): String =
        (get(vendor) as? JsonObject)?.get(name)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw BackendRefused("the backend sent voice keys with no $vendor $name")

    private class Held(val keys: VoiceKeys, private val goodUntil: TimeMark, private val goodUntilOnTheWall: Instant) {
        fun isGood(wall: Instant): Boolean = goodUntil.hasNotPassedNow() && wall < goodUntilOnTheWall
    }

    companion object {
        val REFRESH_BEFORE = 5.minutes
        private const val VERTEX = "vertex"
        private const val BEDROCK = "bedrock"
        private const val GEMINI_LIVE = "gemini_live"
        private const val VERTEX_SECRETS = "GOOGLE_TOKEN_MINTER_KEY, VERTEX_PROJECT, and VERTEX_CALLER_SERVICE_ACCOUNT"
        private val MINTED = setOf(200, 201)
        private const val DAILY_CAP = 429
        private val LIMITS = mapOf(
            "talk_limit" to UsageLimit.TodaysTalk,
            "daily_limit" to UsageLimit.TodaysKeys,
            "all_installs_limit" to UsageLimit.TodaysKeys,
            "spend_limit" to UsageLimit.ThisMonthsSpend,
        )
        private const val REFUSAL_CHARS = 200
    }
}
