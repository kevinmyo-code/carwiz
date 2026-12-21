package app.otto.backend

import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

class BackendWantedBuilds(private val http: Http, backend: String, platform: Platform) : WantedBuildsSource {
    private val url = "${backend.trimEnd('/')}/app_versions/${platform.wire}"

    override suspend fun current(): WantedBuilds {
        val answer = http.send(HttpRequest(HttpMethod.Get, url, readTimeout = ANSWERS_WITHIN))
        if (answer.status != OK) throw BackendRefused("the backend answered ${answer.status} to the wanted builds")
        val builds = try {
            Json.parseToJsonElement(answer.body).jsonObject
        } catch (unreadable: SerializationException) {
            throw BackendRefused("the backend sent wanted builds that are not JSON", unreadable)
        } catch (notAnObject: IllegalArgumentException) {
            throw BackendRefused("the backend sent wanted builds that are not a JSON object", notAnObject)
        }
        return WantedBuilds(builds.build("minimum_build"), builds.build("recommended_build"), (builds["store_url"] as? JsonPrimitive)?.contentOrNull)
    }

    private fun JsonObject.build(name: String): Int? = (get(name) as? JsonPrimitive)?.intOrNull

    private companion object {
        const val OK = 200
        val ANSWERS_WITHIN = 10.seconds
    }
}
