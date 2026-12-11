package app.otto.voice.gemini

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

object Fixtures {
    fun text(name: String): String {
        val stream = checkNotNull(Fixtures::class.java.getResourceAsStream("/gemini/$name")) { "no fixture $name" }
        return stream.bufferedReader().use { it.readText() }
    }

    fun json(name: String): JsonObject = parse(text(name))

    fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject
}
