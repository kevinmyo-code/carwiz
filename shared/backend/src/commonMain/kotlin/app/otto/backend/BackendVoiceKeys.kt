package app.otto.backend

import app.otto.voice.DailyLimitReached
import app.otto.voice.UsageLimit
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class BedrockGrant(val key: String, val region: String)

data class VoiceKeys(val cartesiaToken: String, val bedrock: BedrockGrant?)

class BackendVoiceKeys(
    private val http: Http,
    backend: String,
    scope: CoroutineScope,
    private val clock: TimeSource = TimeSource.Monotonic,
    private val now: () -> Instant = { Clock.System.now() },
) {
    private val url = "${backend.trimEnd('/')}/voice_tokens"
    private val renewals = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))
    private val fetching = Mutex()

    @Volatile
    private var held: Held? = null

    suspend fun current(): VoiceKeys {
        val have = held
        if (have != null && have.lasts(RENEW_BEFORE, now())) return have.keys
        val coming = renewals.async { renewed() }
        return (have?.takeIf { it.lasts(TOO_OLD_BEFORE, now()) } ?: coming.await()).keys
    }

    suspend fun bedrockRegion(): String = held?.keys?.bedrock?.region ?: bedrock().region

    suspend fun bedrock(): BedrockGrant =
        current().bedrock ?: throw BackendRefused("the backend sent no bedrock key, so its deploy needs BEDROCK_TOKEN_ACCESS_KEY_ID and BEDROCK_TOKEN_SECRET_ACCESS_KEY")

    private suspend fun renewed(): Held = fetching.withLock {
        held?.takeIf { it.lasts(RENEW_BEFORE, now()) } ?: try {
            fetch().also { held = it }
        } catch (limit: DailyLimitReached) {
            held = null
            throw limit
        }
    }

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
            bedrock = keys.takeIf { BEDROCK in it }?.run { BedrockGrant(field(BEDROCK, "key"), field(BEDROCK, "region")) },
        )
        return Held(minted, clock.markNow() + lasts, now() + lasts)
    }

    private fun JsonObject.field(vendor: String, name: String): String =
        (get(vendor) as? JsonObject)?.get(name)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: throw BackendRefused("the backend sent voice keys with no $vendor $name")

    private class Held(val keys: VoiceKeys, private val expires: TimeMark, private val expiresOnTheWall: Instant) {
        fun lasts(atLeast: Duration, wall: Instant): Boolean = (expires - atLeast).hasNotPassedNow() && wall < expiresOnTheWall - atLeast
    }

    companion object {
        val RENEW_BEFORE = 5.minutes
        val TOO_OLD_BEFORE = 1.minutes
        private const val BEDROCK = "bedrock"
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
