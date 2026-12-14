package app.otto.gates

import app.otto.voice.CarCode
import app.otto.voice.SetupResult
import app.otto.voice.SetupStop
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object GateCarryOns {
    private val carryOnKeys = setOf("stopped_on", "then")
    private val connectedKeys = setOf("connected", "codes")
    private val codeKeys = setOf("code", "meaning")
    private val permissionStops = SetupStop.entries.filter { it.waitsForPermission }

    fun parse(field: JsonElement?): GateCarryOn? {
        if (field == null) return null
        val carryOn = requireNotNull(field as? JsonObject) { "\"carry_on\" must be an object with ${carryOnKeys.joinToString()}" }
        onlyKeys(carryOn, carryOnKeys, "\"carry_on\"")
        val stop = stop(carryOn["stopped_on"], "\"carry_on\" \"stopped_on\"")
        require(stop.waitsForPermission) { "\"carry_on\" \"stopped_on\" is $stop, which owes no connect; use ${permissionStops.joinToString()}" }
        return GateCarryOn(stop, then(carryOn["then"]))
    }

    private fun then(field: JsonElement?): SetupResult = when (field) {
        is JsonPrimitive -> SetupResult.Stopped(stop(field, "\"carry_on\" \"then\""))
        is JsonObject -> connected(field)
        else -> throw IllegalArgumentException("\"carry_on\" \"then\" must be a SetupStop name or {\"connected\": <adapter>, \"codes\": [...]}")
    }

    private fun connected(then: JsonObject): SetupResult.Connected {
        onlyKeys(then, connectedKeys, "\"carry_on\" \"then\"")
        val adapter = text(then, "connected", "\"carry_on\" \"then\"")
        val codes = requireNotNull(then["codes"] as? JsonArray) { "\"carry_on\" \"then\" \"codes\" must be a list, empty for no codes" }
        return SetupResult.Connected(adapter, codes.map { code(it) })
    }

    private fun code(field: JsonElement): CarCode {
        val code = requireNotNull(field as? JsonObject) { "a \"carry_on\" code must be {\"code\": ..., \"meaning\": ...}, not $field" }
        onlyKeys(code, codeKeys, "a \"carry_on\" code")
        return CarCode(text(code, "code", "a \"carry_on\" code"), text(code, "meaning", "a \"carry_on\" code"))
    }

    private fun stop(field: JsonElement?, where: String): SetupStop {
        val name = (field as? JsonPrimitive)?.takeIf { it.isString }?.content
        return requireNotNull(SetupStop.entries.firstOrNull { it.name == name }) { "$where must name a SetupStop, not $field; the names are ${SetupStop.entries.joinToString()}" }
    }

    private fun onlyKeys(field: JsonObject, keys: Set<String>, where: String) {
        val unknown = field.keys - keys
        require(unknown.isEmpty()) { "$where holds only ${keys.joinToString()}, not ${unknown.sorted().joinToString()}" }
        val missing = keys - field.keys
        require(missing.isEmpty()) { "$where needs ${missing.sorted().joinToString()}" }
    }

    private fun text(field: JsonObject, key: String, where: String): String =
        requireNotNull((field[key] as? JsonPrimitive)?.takeIf { it.isString }?.content) { "$where \"$key\" must be text" }
}
