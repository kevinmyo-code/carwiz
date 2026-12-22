package app.otto.garage

import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.Vin
import kotlin.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class IdentityRecord(val vin: String? = null) {
    fun identity(): CarPiece.Identity? = CarPiece.Identity(vin?.let { Vin.parse(it) ?: return null })
}

@Serializable
internal data class NameRecord(val name: String, val byOtto: Boolean = false) {
    fun named(): CarPiece.Named? = CarPiece.Named(name, byOtto).takeIf { name != UNNAMED_CAR }
}

@Serializable
internal data class NotedRecord(val at: Long) {
    fun time(): Instant = Instant.fromEpochMilliseconds(at)
}

@Serializable
internal data class LoggedRecord(val entry: ServiceEntryRecord, val copies: Int = 1) {
    fun logged(): CarPiece.Logged? = entry.entry()?.let { CarPiece.Logged(it, copies) }
}

@Serializable
internal data class OdometersRecord(val told: OdometerRecord? = null, val car: OdometerRecord? = null, val conflictConfirmed: Boolean = false) {
    fun odometer(): CarPiece.Odometer? = CarPiece.Odometer(readings()).takeIf { it.readings != OdometerReadings.None }

    fun settled(): OdometersRecord = copy(conflictConfirmed = readings().conflictConfirmed)

    private fun readings() = OdometerReadings.saved(told?.reading(OdometerSource.Told), car?.reading(OdometerSource.Car), conflictConfirmed)
}

internal fun CarPiece.body(): JsonElement = when (this) {
    is CarPiece.Identity -> body(IdentityRecord.serializer(), IdentityRecord(vin?.value))
    is CarPiece.Named -> body(NameRecord.serializer(), NameRecord(name, byOtto))
    is CarPiece.Told -> body(ToldRecord.serializer(), ToldRecord.of(details))
    is CarPiece.Noted -> body(NotedRecord.serializer(), NotedRecord(at.toEpochMilliseconds()))
    is CarPiece.Odometer ->
        body(OdometersRecord.serializer(), OdometersRecord(readings.told?.let(OdometerRecord::of), readings.car?.let(OdometerRecord::of), readings.conflictConfirmed))
    is CarPiece.Interval -> body(IntervalRecord.serializer(), IntervalRecord.of(interval))
    is CarPiece.Logged -> body(LoggedRecord.serializer(), LoggedRecord(ServiceEntryRecord.of(entry), copies))
    is CarPiece.Scanned -> body(ScanRecord.serializer(), ScanRecord.of(scan))
    is CarPiece.Cleared -> body(CodeClearRecord.serializer(), CodeClearRecord.of(clear))
    is CarPiece.Diagnosed -> body(DiagnosisRecord.serializer(), DiagnosisRecord.of(diagnosis).copy(outcome = null, outcomeId = null))
}

private fun <R> body(serializer: KSerializer<R>, record: R): JsonElement = recordJson.encodeToJsonElement(serializer, record)
