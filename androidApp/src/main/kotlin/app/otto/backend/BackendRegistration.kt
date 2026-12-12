package app.otto.backend

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class BackendRegistration(private val client: OkHttpClient, backend: String) : Registration {
    private val installs = "${backend.trimEnd('/')}/installs"

    override fun register(): String {
        val request = Request.Builder().url(installs).post(ByteArray(0).toRequestBody()).build()
        return client.newCall(request).execute().use { response ->
            if (response.code != CREATED) throw BackendRefused("install registration answered ${response.code}")
            token(response.body?.string().orEmpty())
        }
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
