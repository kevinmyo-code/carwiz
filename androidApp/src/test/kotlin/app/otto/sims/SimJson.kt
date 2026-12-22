package app.otto.sims

import app.otto.obd.DtcCode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

internal fun JsonObject.only(keys: Set<String>, what: String) {
    val unknown = this.keys - keys
    require(unknown.isEmpty()) { "$what holds only ${keys.joinToString()}, not ${unknown.sorted().joinToString()}" }
}

internal fun JsonObject.text(key: String): String {
    val value = requireNotNull(this[key]) { "missing \"$key\"" }
    require(value is JsonPrimitive && value.isString) { "\"$key\" is text" }
    return value.content
}

internal fun JsonObject.whole(key: String): Int = requireNotNull(this[key]?.jsonPrimitive?.intOrNull) { "\"$key\" is a whole number" }

internal fun JsonObject.yes(key: String): Boolean = this[key]?.let { requireNotNull(it.jsonPrimitive.booleanOrNull) { "\"$key\" is true or false" } } ?: false

internal fun JsonObject.texts(key: String): List<String> = (this[key] as JsonElement?)?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()

internal fun JsonObject.codes(key: String): List<String> = texts(key).onEach { requireNotNull(DtcCode.parse(it)) { "$it is not a trouble code like P0301" } }

internal fun JsonObject.regexes(key: String): List<Regex> = texts(key).map(::Regex)

internal fun liveValues(values: JsonObject): Map<SimPid, List<Double>> = values.entries.associate { (key, value) ->
    val numbers = if (value is JsonArray) value.toList() else listOf(value)
    require(numbers.isNotEmpty()) { "$key lists at least one number" }
    SimPid.of(key) to numbers.map { requireNotNull(it.jsonPrimitive.doubleOrNull) { "$key is a number or a list of numbers" } }
}
