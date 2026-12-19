package app.otto.gates

import app.otto.cartools.toCarAlert
import app.otto.garage.DriveAlert
import app.otto.garage.FuelBank
import app.otto.garage.NewCode
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.voice.CarAlert
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object GateNotices {
    private val alerts: Map<String, (JsonElement) -> DriveAlert> = mapOf(
        "overheating" to { value -> DriveAlert.Overheating(coolant(value, "overheating")) },
        "overheating_earlier" to { value -> DriveAlert.Overheating(coolant(value, "overheating_earlier")) },
        "new_codes" to { value -> DriveAlert.NewCodes(requireNotNull(value as? JsonArray) { "\"new_codes\" is a list of codes" }.map { code(it.jsonObject) }) },
        "trim_moved" to { value -> value.jsonObject.let { DriveAlert.LongTrimMoved(bank(it), it.number("from"), it.number("to")) } },
        "trim_beyond" to { value -> value.jsonObject.let { DriveAlert.TrimTotalBeyond(bank(it), it.number("total")) } },
        "car_silent" to { value ->
            require(value == JsonPrimitive(true)) { "\"car_silent\" must be true" }
            DriveAlert.CarWentSilent
        },
    )

    private val earlier = setOf("overheating_earlier")

    private val kinds = mapOf("stored" to CodeKind.Stored, "pending" to CodeKind.Pending)

    fun parse(field: JsonElement, units: Units): List<CarAlert> {
        val listed = requireNotNull(field as? JsonArray) { "\"noticed\" must be a list of alerts" }
        require(listed.isNotEmpty()) { "\"noticed\" is empty; list at least one alert" }
        return listed.map { entry ->
            val alert = entry.jsonObject.entries.singleOrNull() ?: throw IllegalArgumentException("each \"noticed\" alert holds one of ${alerts.keys.joinToString()}: $entry")
            val read = requireNotNull(alerts[alert.key]) { "\"noticed\" holds ${alerts.keys.joinToString()}, not ${alert.key}" }
            val car = read(alert.value).toCarAlert(units, null)
            if (alert.key in earlier && car is CarAlert.HotEngine) car.copy(earlier = true) else car
        }
    }

    private fun coolant(value: JsonElement, field: String): Double = requireNotNull(value.jsonPrimitive.doubleOrNull) { "\"$field\" is the coolant in °C" }

    private fun code(entry: JsonObject): NewCode {
        val code = requireNotNull(entry["code"]?.jsonPrimitive?.content?.let(DtcCode::parse)) { "a new code needs \"code\", such as P0301: $entry" }
        val kind = requireNotNull(kinds[entry["kind"]?.jsonPrimitive?.content]) { "a new code's \"kind\" is one of ${kinds.keys.joinToString()}: $entry" }
        return NewCode(code, kind)
    }

    private fun bank(entry: JsonObject): FuelBank {
        val number = entry["bank"]?.jsonPrimitive?.int
        return requireNotNull(FuelBank.entries.firstOrNull { it.number == number }) { "\"bank\" is 1 or 2: $entry" }
    }

    private fun JsonObject.number(field: String): Double = requireNotNull(this[field]?.jsonPrimitive) { "\"$field\" must be a number: $this" }.double
}
