package app.otto.backend

import app.otto.garage.CarTransferServer
import app.otto.garage.OfferedCar
import app.otto.garage.SealedCar
import app.otto.garage.SentState
import app.otto.garage.TransferAnswer
import app.otto.garage.TransferLink
import app.otto.garage.TransferRefusal
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class BackendCarTransfers(private val http: Http, backend: String, private val log: DebugLog) : CarTransferServer {
    private val root = backend.trimEnd('/')
    private val transfers = "$root/car_transfers"

    override fun address(link: TransferLink): String = "$root/car/${link.code}#${link.key}"

    override suspend fun offer(claim: String, sealed: ByteArray): TransferAnswer<OfferedCar> {
        val body = buildJsonObject {
            put("claim", claim)
            put("sealed", Base64.encode(sealed))
        }
        return asked("offer", HttpRequest(HttpMethod.Post, transfers, json = body.toString(), readTimeout = MOVES_A_CAR_WITHIN)) { OfferedCar(it.text("code"), it.time("expires_at")) }
    }

    override suspend fun state(code: String): TransferAnswer<SentState> = asked("state", HttpRequest(HttpMethod.Get, "$transfers/$code")) {
        when (val state = it.text("state")) {
            "waiting" -> SentState.Waiting
            "taken" -> SentState.Taken
            "received" -> SentState.Received
            else -> throw IllegalArgumentException("the state $state is not known")
        }
    }

    override suspend fun cancel(code: String): TransferAnswer<Unit> = asked("cancel", HttpRequest(HttpMethod.Delete, "$transfers/$code")) { }

    override suspend fun open(code: String, claim: String): TransferAnswer<SealedCar> =
        asked("open", claiming("$transfers/$code/open", claim)) { SealedCar(Base64.decode(it.text("sealed")), it.time("sent_at"), it.getValue("app_confirmed").jsonPrimitive.boolean) }

    override suspend fun take(code: String, claim: String): TransferAnswer<Unit> = asked("take", claiming("$transfers/$code/take", claim)) { }

    override suspend fun received(code: String, claim: String): TransferAnswer<Unit> = asked("received", claiming("$transfers/$code/received", claim)) { }

    private fun claiming(url: String, claim: String) =
        HttpRequest(HttpMethod.Post, url, json = buildJsonObject { put("claim", claim) }.toString(), readTimeout = MOVES_A_CAR_WITHIN)

    private suspend fun <T> asked(step: String, request: HttpRequest, read: (JsonObject) -> T): TransferAnswer<T> {
        val answer = try {
            http.send(request)
        } catch (unreachable: TransportException) {
            return noAnswer(step, unreachable.message.orEmpty())
        }
        return when (answer.status) {
            in OK -> try {
                TransferAnswer.Done(read(if (answer.status == NO_CONTENT) JsonObject(emptyMap()) else Json.parseToJsonElement(answer.body).jsonObject))
            } catch (unreadable: IllegalArgumentException) {
                noAnswer(step, "unreadable answer: ${unreadable::class.simpleName}")
            } catch (missing: NoSuchElementException) {
                noAnswer(step, "a field is missing: ${missing.message}")
            }
            NOT_FOUND -> TransferAnswer.Refused(TransferRefusal.Gone)
            CONFLICT -> TransferAnswer.Refused(TransferRefusal.Taken)
            else -> REFUSED_BY_NAME[errorIn(answer.body)]?.let { TransferAnswer.Refused(it) } ?: noAnswer(step, "status ${answer.status}")
        }
    }

    private fun errorIn(body: String): String? = try {
        (Json.parseToJsonElement(body) as? JsonObject)?.get("error")?.jsonPrimitive?.content
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun noAnswer(step: String, why: String): TransferAnswer.Refused {
        log.write(LogTopic.Garage, "a car transfer's $step got no answer: $why")
        return TransferAnswer.Refused(TransferRefusal.NoAnswer)
    }

    private fun JsonObject.text(field: String): String = getValue(field).jsonPrimitive.content

    private fun JsonObject.time(field: String): Instant = Instant.parse(text(field))

    private companion object {
        val OK = 200..299
        const val NO_CONTENT = 204
        const val NOT_FOUND = 404
        const val CONFLICT = 409
        val REFUSED_BY_NAME = mapOf("own_transfer" to TransferRefusal.Own, "too_many_open" to TransferRefusal.TooMany)
        val MOVES_A_CAR_WITHIN = 30.seconds
    }
}
