package app.otto.backend

import app.otto.garage.model3d.BuildFile
import app.otto.garage.model3d.BuildPass
import app.otto.garage.model3d.CarBuildDesk
import app.otto.garage.model3d.FetchAnswer
import app.otto.garage.model3d.SendAnswer
import app.otto.garage.model3d.StartAnswer
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

class BuilderDesk(private val http: Http, private val transfers: FileTransfers, private val log: DebugLog) : CarBuildDesk {
    override suspend fun send(to: BuildPass, file: BuildFile): SendAnswer {
        val answer = reached("photo") { transfers.send(file.path, "${to.url}/photos/${file.name}", to.header) } ?: return SendAnswer.NoAnswer
        return when (answer.status) {
            NO_CONTENT -> SendAnswer.Kept
            UNAUTHORIZED -> SendAnswer.PassExpired
            CONFLICT -> SendAnswer.AlreadyStarted
            BAD_REQUEST, TOO_LARGE -> SendAnswer.Refused
            else -> SendAnswer.NoAnswer.also { note("photo", answer.status) }
        }
    }

    override suspend fun start(build: BuildPass): StartAnswer {
        val answer = reached("start") { http.send(HttpRequest(HttpMethod.Post, "${build.url}/start", headers = build.header)) } ?: return StartAnswer.NoAnswer
        return when (answer.status) {
            ACCEPTED -> StartAnswer.Started
            UNAUTHORIZED -> StartAnswer.PassExpired
            BAD_REQUEST -> StartAnswer.Refused
            CONFLICT -> missingIn(answer.body)?.let { StartAnswer.Missing(it) } ?: StartAnswer.Started
            else -> StartAnswer.NoAnswer.also { note("start", answer.status) }
        }
    }

    override suspend fun fetch(from: BuildPass, into: String): FetchAnswer {
        val status = reached("car") { transfers.fetch(from.url, from.header, into) } ?: return FetchAnswer.NoAnswer
        return when (status) {
            OK -> FetchAnswer.Fetched
            NOT_FOUND -> FetchAnswer.Gone
            else -> FetchAnswer.NoAnswer.also { note("car", status) }
        }
    }

    override suspend fun delete(car: BuildPass) {
        val status = reached("delete") { http.send(HttpRequest(HttpMethod.Delete, car.url, headers = car.header, answer = AnswerUse.StatusOnly)) }?.status
        if (status != null && status != NO_CONTENT) note("delete", status)
    }

    private suspend fun <T> reached(step: String, call: suspend () -> T): T? = try {
        call()
    } catch (unreachable: TransportException) {
        log.write(LogTopic.Garage, "the 3D car builder was not reached for the $step: ${unreachable::class.simpleName}")
        null
    }

    private fun note(step: String, status: Int) = log.write(LogTopic.Garage, "the 3D car builder answered the $step with $status")

    private fun missingIn(body: String): Set<String>? = try {
        ((Json.parseToJsonElement(body) as? JsonObject)?.get("missing") as? JsonArray)?.map { it.jsonPrimitive.content }?.toSet()
    } catch (_: IllegalArgumentException) {
        null
    }

    private val BuildPass.header: Map<String, String> get() = mapOf(BearerHeader.header(pass))

    private companion object {
        const val OK = 200
        const val ACCEPTED = 202
        const val NO_CONTENT = 204
        const val BAD_REQUEST = 400
        const val UNAUTHORIZED = 401
        const val NOT_FOUND = 404
        const val CONFLICT = 409
        const val TOO_LARGE = 413
    }
}
