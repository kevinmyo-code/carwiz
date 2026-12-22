package app.otto.backend

import app.otto.garage.CaseFrame
import app.otto.garage.CaseSnapshot
import app.otto.garage.OutcomeEvidence
import app.otto.garage.ReadingSummary
import app.otto.model.Transmission
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun caseEvidence(evidence: OutcomeEvidence, transmission: Transmission?): JsonObject = buildJsonObject {
    put("gearbox", transmission?.gearbox?.name)
    put("speeds", transmission?.speeds)
    put("miles", evidence.miles?.value)
    put("cost_cents", evidence.cost?.cents)
    put("codes_back", codes(evidence.codesBack))
    put("before", snapshot(evidence.before))
    put("after", evidence.after?.let(::snapshot) ?: JsonNull)
}

private fun snapshot(snapshot: CaseSnapshot): JsonElement = if (snapshot.holdsNothing) JsonNull else buildJsonObject {
    put("stored", snapshot.stored?.let(::codes) ?: JsonNull)
    put("pending", snapshot.pending?.let(::codes) ?: JsonNull)
    put("permanent", snapshot.permanent?.let(::codes) ?: JsonNull)
    put("freeze_frame", snapshot.frame?.let(::frame) ?: JsonNull)
    put("outside_c", snapshot.outside?.celsius)
    put("pressure_kpa", snapshot.outside?.pressureKpa)
    put("readings", snapshot.readings?.byName(::summary) ?: JsonNull)
}

private fun frame(frame: CaseFrame): JsonObject = buildJsonObject {
    put("code", frame.code.value)
    put("values", frame.values.byName(::JsonPrimitive))
}

private fun summary(summary: ReadingSummary): JsonObject = buildJsonObject {
    put("low", summary.low)
    put("middle", summary.middle)
    put("high", summary.high)
    put("samples", summary.samples)
}

private fun codes(codes: Collection<DtcCode>): JsonArray = JsonArray(codes.map { JsonPrimitive(it.value) })

private fun <T> Map<LivePid, T>.byName(body: (T) -> JsonElement): JsonObject = JsonObject(entries.associate { (pid, value) -> pid.name to body(value) })
