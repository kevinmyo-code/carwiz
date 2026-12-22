package app.otto.garage

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

internal val recordJson = Json { ignoreUnknownKeys = true }

internal fun <T> JsonElement?.readOrNull(serializer: KSerializer<T>): T? = this?.let {
    try {
        recordJson.decodeFromJsonElement(serializer, it)
    } catch (_: IllegalArgumentException) {
        null
    }
}
