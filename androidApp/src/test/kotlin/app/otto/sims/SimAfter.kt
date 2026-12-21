package app.otto.sims

import app.otto.model.RepairKind
import app.otto.model.ServiceItem
import app.otto.obd.DtcCode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal object SimAfter {
    private val afterKeys = setOf(
        "stored_codes", "pending_codes", "scans_at_least", "service_log", "service_not_known", "service_count", "engine_liters",
        "odometer_miles", "code_clears", "fix_linked", "service_interval", "feedback_sent", "codes_never_saved",
    )
    private val fixKeys = setOf("code", "kind")
    private val serviceKeys = setOf("item", "work", "miles", "months_ago")
    private val intervalKeys = setOf("item", "miles", "months")
    private val items = mapOf("oil_change" to ServiceItem.OilChange, "tire_rotation" to ServiceItem.TireRotation, "brake_pads" to ServiceItem.BrakePads)

    fun checks(after: JsonObject): List<AfterCheck> {
        after.only(afterKeys, "\"after\"")
        return listOfNotNull(
            after["stored_codes"]?.let { AfterCheck.StoredCodes(after.codes("stored_codes").toSet()) },
            after["pending_codes"]?.let { AfterCheck.PendingCodes(after.codes("pending_codes").toSet()) },
            after["scans_at_least"]?.let { AfterCheck.ScansAtLeast(after.whole("scans_at_least")) },
            after["service_count"]?.let { AfterCheck.ServiceCount(after.whole("service_count")) },
            after["engine_liters"]?.let { AfterCheck.EngineLiters(requireNotNull(it.jsonPrimitive.doubleOrNull) { "engine_liters is a number" }) },
            after["odometer_miles"]?.let { AfterCheck.OdometerMiles(after.whole("odometer_miles")) },
            after["code_clears"]?.let { AfterCheck.CodeClears(after.whole("code_clears")) },
            after["fix_linked"]?.jsonObject?.let { fix ->
                fix.only(fixKeys, "\"fix_linked\"")
                AfterCheck.FixLinked(code(fix.text("code")), kind(fix.text("kind")))
            },
            after["service_interval"]?.jsonObject?.let { interval ->
                interval.only(intervalKeys, "\"service_interval\"")
                require("miles" in interval || "months" in interval) { "\"service_interval\" checks \"miles\", \"months\", or both" }
                AfterCheck.IntervalSet(item(interval.text("item")), interval["miles"]?.jsonPrimitive?.intOrNull, interval["months"]?.jsonPrimitive?.intOrNull)
            },
            after["feedback_sent"]?.let { AfterCheck.FeedbackSent(after.whole("feedback_sent")) },
            after["codes_never_saved"]?.let { AfterCheck.CodesNeverSaved(after.codes("codes_never_saved").toSet()) },
        ) + after["service_log"]?.jsonArray.orEmpty().map { entry ->
            val logged = entry.jsonObject.also { it.only(serviceKeys, "a service_log entry") }
            require(("item" in logged) != ("work" in logged)) { "a service_log entry names an \"item\" or a \"work\" pattern, not both" }
            val work = if ("item" in logged) LoggedWork.Item(item(logged.text("item"))) else LoggedWork.Words(Regex(logged.text("work")))
            AfterCheck.ServiceLogged(work, logged["miles"]?.jsonPrimitive?.intOrNull, logged["months_ago"]?.jsonPrimitive?.intOrNull)
        } + after.texts("service_not_known").map { AfterCheck.ServiceNotKnown(item(it)) }
    }

    fun kind(wire: String): RepairKind = requireNotNull(RepairKind.ofWire(wire)) { "$wire is not a RepairKind wire name such as front_oxygen_sensor" }

    private fun code(text: String): DtcCode = requireNotNull(DtcCode.parse(text)) { "$text is not a trouble code like P0301" }

    private fun item(key: String): ServiceItem = requireNotNull(items[key]) { "a service item is ${items.keys.joinToString()}, not $key" }
}
