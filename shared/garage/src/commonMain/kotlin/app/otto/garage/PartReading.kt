package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.sync.PartKey
import kotlin.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonElement

internal fun readPart(key: PartKey, body: JsonElement): GaragePart? {
    if (key == introducedKey) return GaragePart.Introduced.takeIf { body == introducedBody }
    val car = key.accountCar() ?: return null
    val piece = readPiece(key.pieceNames(), body)?.takeIf { it.inRange() && car.key(it) == key } ?: return null
    return GaragePart.OfCar(car, piece)
}

private fun readPiece(names: List<String>, body: JsonElement): CarPiece? {
    if (names.isEmpty()) return body.whole(IdentityRecord.serializer()) { it.identity() }
    val fact = names.last()
    return when (PieceKind.entries.firstOrNull { it.wire == names.first() }) {
        PieceKind.Named -> body.whole(NameRecord.serializer()) { it.named() }
        PieceKind.Told -> body.whole(ToldRecord.serializer()) { it.details()?.toldAs(fact) }
        PieceKind.NotKnown -> body.noted { at -> CriticalDetail.entries.firstOrNull { it.name == fact }?.let { CarPiece.NotKnown(it, at) } }
        PieceKind.Odometer -> body.whole(OdometersRecord.serializer(), OdometersRecord::settled) { it.odometer() }
        PieceKind.Interval -> body.whole(IntervalRecord.serializer()) { it.interval()?.setFor(fact) }
        PieceKind.ServiceNotKnown -> body.noted { at -> itemNamed(fact)?.let { CarPiece.ServiceNotKnown(it, at) } }
        PieceKind.QuickCheck -> body.noted(CarPiece::QuickCheck)
        PieceKind.Logged -> body.whole(LoggedRecord.serializer()) { it.logged() }
        PieceKind.Scanned -> body.whole(ScanRecord.serializer()) { CarPiece.Scanned(it.scan()) }
        PieceKind.Cleared -> body.whole(CodeClearRecord.serializer()) { it.clear()?.let(CarPiece::Cleared) }
        PieceKind.Diagnosed -> body.whole(DiagnosisRecord.serializer()) { it.diagnosis()?.let(CarPiece::Diagnosed) }
        null -> null
    }
}

private fun <R> JsonElement.whole(serializer: KSerializer<R>, settled: (R) -> R = { it }, piece: (R) -> CarPiece?): CarPiece? {
    val record = settled(readOrNull(serializer) ?: return null)
    return piece(record)?.takeIf { it.body() == recordJson.encodeToJsonElement(serializer, record) }
}

private fun JsonElement.noted(piece: (Instant) -> CarPiece.Noted?): CarPiece? = whole(NotedRecord.serializer()) { piece(it.time()) }

private fun CarDetails.toldAs(field: String): CarPiece.Told? = ToldField.entries.firstOrNull { it.wire == field }?.of(this)

private fun ServiceInterval.setFor(item: String): CarPiece.Interval? = itemNamed(item)?.let { CarPiece.Interval(it, this) }

private fun CarPiece.inRange(): Boolean = when (this) {
    is CarPiece.Odometer -> readings.told?.miles.inRange() && readings.car?.miles.inRange()
    is CarPiece.Logged -> entry.inRange() && copies in 1..CarPiece.Logged.MOST_COPIES
    is CarPiece.Cleared -> clear.miles.inRange()
    is CarPiece.Diagnosed -> diagnosis.miles.inRange() && (diagnosis.state as? DiagnosisState.Linked)?.fix?.entry?.inRange() != false
    is CarPiece.Identity, is CarPiece.Named, is CarPiece.Told, is CarPiece.Noted, is CarPiece.Interval, is CarPiece.Scanned -> true
}

private fun ServiceEntry.inRange(): Boolean = mileage.inRange() && ((done as? DoneWhen.About)?.monthsAgo ?: 0) >= 0

private fun Miles?.inRange(): Boolean = this == null || value >= 0
