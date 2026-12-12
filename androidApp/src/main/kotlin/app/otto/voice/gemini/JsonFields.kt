package app.otto.voice.gemini

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

internal fun JsonObject.obj(name: String): JsonObject? = get(name) as? JsonObject

internal fun JsonObject.list(name: String): List<JsonObject> = (get(name) as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

internal fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.content?.takeIf { it.isNotEmpty() }

internal fun JsonObject.flag(name: String): Boolean = (get(name) as? JsonPrimitive)?.booleanOrNull == true

internal fun JsonObject.blockReason(): String? = obj("promptFeedback")?.text("blockReason")

internal fun JsonObject.errorCategory(): String? = obj("error")?.let { GeminiFailed.category(it.text("code").orEmpty()) }
