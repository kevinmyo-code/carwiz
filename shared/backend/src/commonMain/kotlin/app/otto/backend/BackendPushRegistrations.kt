package app.otto.backend

import app.otto.voice.VehicleKey
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class BackendPushRegistrations(
    http: Http,
    token: InstallToken,
    backend: String,
    private val appVersion: String,
    private val platform: Platform,
    private val sendTimeout: Duration = SEND_TIMEOUT,
) : PushRegistrations {
    private val withInstall = BearerCalls(http, token)

    private val registration = "${backend.trimEnd('/')}/push_registration"

    override val timesInstallForgotten: StateFlow<Int> = token.timesForgotten

    override suspend fun register(signup: PushSignup): PushSent {
        val request = HttpRequest(HttpMethod.Put, registration, json = body(signup).toString(), answer = AnswerUse.StatusOnly)
        val answer = try {
            withTimeoutOrNull(sendTimeout) { withInstall.send(request) } ?: return PushSent.Failed("no answer in $sendTimeout")
        } catch (e: TransportException) {
            return PushSent.Failed("network: ${e::class.simpleName}")
        }
        return when (answer.status) {
            STORED -> PushSent.Stored
            REFUSED -> PushSent.Refused("http_${answer.status}")
            else -> PushSent.Failed("http_${answer.status}")
        }
    }

    private fun body(signup: PushSignup): JsonObject = buildJsonObject {
        put("token", signup.token)
        put("platform", platform.wire)
        put("time_zone", signup.timeZone)
        put("app_version", appVersion)
        put("recall_alerts", signup.recallAlerts)
        put("cars", buildJsonArray { signup.cars.take(MAX_CARS).forEach { add(car(it)) } })
    }

    private fun car(car: VehicleKey): JsonObject = buildJsonObject {
        put("make", car.make)
        put("model", car.model)
        put("model_year", car.year)
    }

    private companion object {
        const val STORED = 204
        const val REFUSED = 400
        const val MAX_CARS = 10
        val SEND_TIMEOUT = 20.seconds
    }
}
