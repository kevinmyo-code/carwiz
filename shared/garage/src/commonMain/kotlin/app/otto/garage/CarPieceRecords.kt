package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Vin
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class IdentityRecord(val name: String, val vin: String? = null) {
    fun identity(): CarPiece.Identity? = CarPiece.Identity(name, vin?.let { Vin.parse(it) ?: return null })
}

@Serializable
internal data class DetailsRecord(val told: ToldRecord? = null, val notKnown: Map<String, Long> = emptyMap()) {
    fun details(): CarPiece.Details? = CarPiece.Details(
        told?.let { it.details() ?: return null } ?: CarDetails.None,
        NotKnownRecord.notKnown(notKnown) ?: return null,
    )
}

@Serializable
internal data class OdometersRecord(val told: OdometerRecord? = null, val car: OdometerRecord? = null, val conflictConfirmed: Boolean = false) {
    fun odometer() = CarPiece.Odometer(OdometerReadings.saved(told?.reading(OdometerSource.Told), car?.reading(OdometerSource.Car), conflictConfirmed))

    fun settled(): OdometersRecord = copy(conflictConfirmed = odometer().readings.conflictConfirmed)
}

private val emptyBody = JsonObject(emptyMap())

internal fun CarPiece.body(): JsonElement? = when (this) {
    is CarPiece.Identity -> body(IdentityRecord.serializer(), IdentityRecord(name, vin?.value))
    is CarPiece.Details ->
        body(DetailsRecord.serializer(), DetailsRecord(told.takeIf { it != CarDetails.None }?.let(ToldRecord::of), NotKnownRecord.of(notKnown)))
    is CarPiece.Odometer ->
        body(OdometersRecord.serializer(), OdometersRecord(readings.told?.let(OdometerRecord::of), readings.car?.let(OdometerRecord::of), readings.conflictConfirmed))
    is CarPiece.Upkeep ->
        body(MaintenanceRecord.serializer(), MaintenanceRecord.of(MaintenanceLog(notKnown = notKnown, offeredAt = offeredAt, intervals = intervals)))
    is CarPiece.Logged -> body(ServiceEntryRecord.serializer(), ServiceEntryRecord.of(entry))
    is CarPiece.Scanned -> body(ScanRecord.serializer(), ScanRecord.of(scan))
    is CarPiece.Cleared -> body(CodeClearRecord.serializer(), CodeClearRecord.of(clear))
    is CarPiece.Diagnosed -> body(DiagnosisRecord.serializer(), DiagnosisRecord.of(diagnosis).copy(outcome = null, outcomeId = null))
}.takeIf { it != emptyBody }

private fun <R> body(serializer: KSerializer<R>, record: R): JsonElement = recordJson.encodeToJsonElement(serializer, record)
