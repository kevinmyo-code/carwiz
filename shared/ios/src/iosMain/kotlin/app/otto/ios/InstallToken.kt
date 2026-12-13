package app.otto.ios

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal class InstallToken(private val store: TokenStore, private val http: FoundationHttp, backend: String) {
    private val installs = "${backend.trimEnd('/')}/installs"
    private val registering = Mutex()

    suspend fun value(): String = registering.withLock { store.read() ?: register().also(store::write) }

    fun saved(): String? = store.read()

    fun forget() = store.clear()

    private suspend fun register(): String {
        val answer = http.send(HttpRequest(installs, "POST", emptyMap(), ""))
        if (answer.status != CREATED) throw TransportFailed("install registration answered ${answer.status}")
        val token = runCatching { Json.parseToJsonElement(answer.body).jsonObject["token"]?.jsonPrimitive?.contentOrNull }
            .getOrElse { throw TransportFailed("install registration answered with unreadable JSON") }
        return token ?: throw TransportFailed("install registration answered without a token")
    }

    private companion object {
        const val CREATED = 201
    }
}
