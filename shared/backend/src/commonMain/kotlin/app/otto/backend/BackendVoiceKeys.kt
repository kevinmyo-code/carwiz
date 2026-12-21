package app.otto.backend

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class BedrockGrant(val key: String, val region: String)

data class VoiceKeys(val cartesiaToken: String, val bedrock: BedrockGrant?)

class BackendVoiceKeys(
    private val http: Http,
    backend: String,
    private val appCheck: AppCheck,
    private val clock: TimeSource = TimeSource.Monotonic,
    private val now: () -> Instant = { Clock.System.now() },
) {
    private val url = "${backend.trimEnd('/')}/voice_tokens"
    private val fetching = Mutex()
    private var held: Held? = null

    suspend fun current(): VoiceKeys = fetching.withLock {
        held?.takeIf { it.isGood(now()) }?.keys ?: fetch().also { held = it }.keys
    }

    suspend fun bedrockRegion(): String = fetching.withLock { held?.keys?.bedrock?.region } ?: bedrock().region

    suspend fun bedrock(): BedrockGrant =
        current().bedrock ?: throw BackendRefused("the backend sent no bedrock key, so its deploy needs BEDROCK_TOKEN_ACCESS_KEY_ID and BEDROCK_TOKEN_SECRET_ACCESS_KEY")

    private suspend fun fetch(): Held {
        val answer = ask()
        if (!refusesTheApp(answer)) return read(answer)
        val offer = offerIn(answer) ?: throw appUnconfirmed()
        val check = appCheck.finish(offer)
        val second = ask()
        if (!refusesTheApp(second)) return read(second)
        throw when (check) {
            AppCheckEnd.Settled -> appUnconfirmed()
            AppCheckEnd.Interrupted -> BackendRefused("the backend refuses voice keys until the app check gets through")
        }
    }

    private suspend fun ask(): HttpAnswer = http.send(HttpRequest(HttpMethod.Post, url))

    private suspend fun read(answer: HttpAnswer): Held = when (answer.status) {
        in MINTED -> held(answer.body).also { offerIn(answer)?.let { offer -> appCheck.start(offer) } }
        DAILY_CAP -> throw limitReached(answer.body)
        else -> throw BackendRefused("the backend answered ${answer.status} to voice keys: ${answer.body.take(REFUSAL_CHARS)}")
    }

    private fun refusesTheApp(answer: HttpAnswer): Boolean =
        answer.status == FORBIDDEN && (jsonObjectIn(answer.body)?.get("why") as? JsonPrimitive)?.contentOrNull == APP_CHECK

    private fun offerIn(answer: HttpAnswer): AppCheckOffer? = jsonObjectIn(answer.body)?.let(AppCheckOffer::inside)

    private fun appUnconfirmed() = AccountRefused(AccountStop.AppUnconfirmed, BackendRefused("the backend could not confirm that this app is genuine"))

    private fun jsonObjectIn(body: String): JsonObject? = try {
        Json.parseToJsonElement(body) as? JsonObject
    } catch (unreadable: SerializationException) {
        null
    }

    private fun limitReached(body: String): DailyLimitReached {
        val refusal = jsonObjectIn(body)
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
        private const val BEDROCK = "bedrock"
        private val MINTED = setOf(200, 201)
        private const val FORBIDDEN = 403
        private const val APP_CHECK = "app_check"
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
