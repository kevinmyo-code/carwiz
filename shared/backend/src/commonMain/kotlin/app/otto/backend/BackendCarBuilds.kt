package app.otto.backend

import app.otto.garage.model3d.BuildAnswer
import app.otto.garage.model3d.BuildFailure
import app.otto.garage.model3d.BuildPass
import app.otto.garage.model3d.BuildRefusal
import app.otto.garage.model3d.BuildState
import app.otto.garage.model3d.CarBuildServer
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class BackendCarBuilds(private val http: Http, backend: String, private val log: DebugLog) : CarBuildServer {
    private val builds = "${backend.trimEnd('/')}/car_builds"

    override suspend fun ask(build: String, photos: Int): BuildAnswer<BuildPass> {
        val body = buildJsonObject {
            put("build_id", build)
            put("photos", photos)
        }
        return asked("ask", HttpRequest(HttpMethod.Post, builds, json = body.toString())) { it.pass("upload") }
    }

    override suspend fun state(build: String): BuildAnswer<BuildState> = asked("state", HttpRequest(HttpMethod.Get, "$builds/$build")) {
        when (val state = it.text("state")) {
            "waiting" -> BuildState.Working
            "ready" -> BuildState.Ready(it.pass("car"))
            "failed" -> BuildState.Failed(FAILURE_BY_NAME[it.text("reason")] ?: BuildFailure.BuilderBroke)
            else -> throw IllegalArgumentException("the state $state is not known")
        }
    }

    override suspend fun giveUp(build: String): Boolean = try {
        http.send(HttpRequest(HttpMethod.Delete, "$builds/$build", answer = AnswerUse.StatusOnly)).status < SERVER_FAILED
    } catch (unreachable: TransportException) {
        log.write(LogTopic.Garage, "a 3D car build was not given up: ${unreachable.message.orEmpty()}")
        false
    }

    private suspend fun <T> asked(step: String, request: HttpRequest, read: (JsonObject) -> T): BuildAnswer<T> {
        val answer = try {
            http.send(request)
        } catch (unreachable: TransportException) {
            return noAnswer(step, unreachable.message.orEmpty())
        }
        if (answer.status !in OK) return refusal(step, answer)
        return try {
            BuildAnswer.Done(read(Json.parseToJsonElement(answer.body).jsonObject))
        } catch (unreadable: IllegalArgumentException) {
            noAnswer(step, "unreadable answer: ${unreadable::class.simpleName}")
        } catch (missing: NoSuchElementException) {
            noAnswer(step, "a field is missing: ${missing.message}")
        }
    }

    private fun refusal(step: String, answer: HttpAnswer): BuildAnswer.Refused =
        REFUSED_BY_NAME[errorIn(answer.body)]?.let { BuildAnswer.Refused(it) } ?: noAnswer(step, "status ${answer.status}")

    private fun errorIn(body: String): String? = try {
        ((Json.parseToJsonElement(body) as? JsonObject)?.get("error") as? JsonPrimitive)?.content
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun noAnswer(step: String, why: String): BuildAnswer.Refused {
        log.write(LogTopic.Garage, "a 3D car build's $step got no answer: $why")
        return BuildAnswer.Refused(BuildRefusal.NoAnswer)
    }

    private fun JsonObject.text(field: String): String = getValue(field).jsonPrimitive.content

    private fun JsonObject.pass(field: String): BuildPass = getValue(field).jsonObject.let { BuildPass(it.text("url"), it.text("pass")) }

    private companion object {
        val OK = 200..299
        const val SERVER_FAILED = 500
        val REFUSED_BY_NAME = mapOf(
            "app_check" to BuildRefusal.AppCheck,
            "one_at_a_time" to BuildRefusal.OneAtATime,
            "daily_limit" to BuildRefusal.DailyLimit,
            "all_installs_limit" to BuildRefusal.EveryoneLimit,
            "builder_not_configured" to BuildRefusal.NotSetUp,
            "build_is_over" to BuildRefusal.Over,
            "no_build" to BuildRefusal.Gone,
        )
        val FAILURE_BY_NAME = mapOf(
            "photos_unreadable" to BuildFailure.PhotosUnreadable,
            "too_few_photos_placed" to BuildFailure.TooFewPhotosPlaced,
            "no_car_found" to BuildFailure.NoCarFound,
            "car_not_separated" to BuildFailure.CarNotSeparated,
            "front_not_known" to BuildFailure.FrontNotKnown,
        )
    }
}
