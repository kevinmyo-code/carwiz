package app.otto.backend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class BackendRegistration(private val http: Http, backend: String, private val device: InstallDevice) : Registration {
    private val installs = "${backend.trimEnd('/')}/installs"

    override suspend fun register(): String {
        val body = buildJsonObject { put("device", device.wire) }
        val answer = http.send(HttpRequest(HttpMethod.Post, installs, json = body.toString()))
        if (answer.status != CREATED) throw BackendRefused("install registration answered ${answer.status}")
        return token(answer.body)
    }

    private fun token(body: String): String = try {
        Json.parseToJsonElement(body).jsonObject["token"]?.jsonPrimitive?.contentOrNull
    } catch (unreadable: IllegalArgumentException) {
        throw BackendRefused("install registration answered with unreadable JSON", unreadable)
    } ?: throw BackendRefused("install registration answered without a token")

    private companion object {
        const val CREATED = 201
    }
}
