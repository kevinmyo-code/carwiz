package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.sync.PartKey
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

internal fun readPart(key: PartKey, body: JsonElement): GaragePart? {
    if (key == introducedKey) return GaragePart.Introduced.takeIf { body == introducedBody }
    val car = key.accountCar() ?: return null
    val piece = readPiece(key.pieceNames(), body)?.takeIf { it.inRange() && car.key(it) == key } ?: return null
    return GaragePart.OfCar(car, piece)
}

private fun readPiece(names: List<String>, body: JsonElement): CarPiece? {
    if (names.isEmpty()) return body.readOrNull(IdentityRecord.serializer())?.whole(IdentityRecord.serializer(), IdentityRecord::identity)
    return when (PieceKind.entries.firstOrNull { it.wire == names.first() }) {
        PieceKind.Details -> body.readOrNull(DetailsRecord.serializer())?.whole(DetailsRecord.serializer(), DetailsRecord::details)
        PieceKind.Odometer -> body.readOrNull(OdometersRecord.serializer())?.settled()?.whole(OdometersRecord.serializer(), OdometersRecord::odometer)
        PieceKind.Upkeep -> body.readOrNull(MaintenanceRecord.serializer())?.whole(MaintenanceRecord.serializer()) { it.log()?.upkeep() }
        PieceKind.Logged -> body.readOrNull(ServiceEntryRecord.serializer())?.whole(ServiceEntryRecord.serializer()) { it.entry()?.named(names) }
        PieceKind.Scanned -> body.readOrNull(ScanRecord.serializer())?.whole(ScanRecord.serializer()) { CarPiece.Scanned(it.scan()) }
        PieceKind.Cleared -> body.readOrNull(CodeClearRecord.serializer())?.whole(CodeClearRecord.serializer()) { it.clear()?.let(CarPiece::Cleared) }
        PieceKind.Diagnosed -> body.readOrNull(DiagnosisRecord.serializer())?.whole(DiagnosisRecord.serializer()) { it.diagnosis()?.let(CarPiece::Diagnosed) }
        null -> null
    }
}

private fun <R> R.whole(serializer: KSerializer<R>, piece: (R) -> CarPiece?): CarPiece? =
    piece(this)?.takeIf { it.body() == recordJson.encodeToJsonElement(serializer, this) }

private fun MaintenanceLog.upkeep() = CarPiece.Upkeep(notKnown, offeredAt, intervals)

private fun ServiceEntry.named(names: List<String>): CarPiece.Logged {
    val copy = names.last().removePrefix(entryText(this)).removePrefix("#").toIntOrNull()
    return CarPiece.Logged(this, copy?.takeIf { it > 1 } ?: 1)
}

private fun CarPiece.inRange(): Boolean = when (this) {
    is CarPiece.Odometer -> readings.told?.miles.inRange() && readings.car?.miles.inRange()
    is CarPiece.Logged -> entry.inRange()
    is CarPiece.Cleared -> clear.miles.inRange()
    is CarPiece.Diagnosed -> diagnosis.miles.inRange() && (diagnosis.state as? DiagnosisState.Linked)?.fix?.entry?.inRange() != false
    is CarPiece.Identity, is CarPiece.Details, is CarPiece.Upkeep, is CarPiece.Scanned -> true
}

private fun ServiceEntry.inRange(): Boolean = mileage.inRange() && ((done as? DoneWhen.About)?.monthsAgo ?: 0) >= 0

private fun Miles?.inRange(): Boolean = this == null || value >= 0
