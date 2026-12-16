package app.otto.gemini

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

object Fixtures {
    fun text(name: String): String = checkNotNull(fixtureFiles[name]) { "no fixture $name" }

    fun json(name: String): JsonObject = parse(text(name))

    fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject
}
