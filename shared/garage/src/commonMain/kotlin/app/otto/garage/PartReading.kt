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

internal fun readPiece(names: List<String>, body: JsonElement): CarPiece? {
    if (names.isEmpty()) return body.whole(IdentityRecord.serializer()) { it.identity() }
    val fact = names.last()
    return when (pieceKindNamed(names.first())) {
        PieceKind.Named -> body.whole(NameRecord.serializer()) { it.named() }
        PieceKind.Told -> body.whole(ToldRecord.serializer()) { it.details()?.toldAs(fact) }
        PieceKind.NotKnown -> body.noted { at -> CriticalDetail.entries.firstOrNull { it.name == fact }?.let { CarPiece.NotKnown(it, at) } }
        PieceKind.Odometer -> body.odometer(fact)
        PieceKind.Interval -> body.whole(IntervalRecord.serializer()) { it.interval()?.setFor(fact) }
        PieceKind.ServiceNotKnown -> body.noted { at -> itemNamed(fact)?.let { CarPiece.ServiceNotKnown(it, at) } }
        PieceKind.QuickCheck -> body.noted(CarPiece::QuickCheck)
        PieceKind.Received -> body.noted(CarPiece::Received)
        PieceKind.Logged -> body.whole(LoggedRecord.serializer()) { it.logged() }
        PieceKind.Scanned -> body.whole(ScanRecord.serializer()) { CarPiece.Scanned(it.scan()) }
        PieceKind.Cleared -> body.whole(CodeClearRecord.serializer()) { it.clear()?.let(CarPiece::Cleared) }
        PieceKind.Diagnosed -> body.whole(DiagnosisRecord.serializer()) { it.diagnosis()?.let(CarPiece::Diagnosed) }
        PieceKind.LeftFactoryWith -> body.whole(BuildSheetRecord.serializer()) { it.sheet()?.let(CarPiece::LeftFactoryWith) }
        null -> null
    }
}

private fun JsonElement.odometer(source: String): CarPiece? = when (source) {
    ODOMETER_TOLD -> whole(ToldOdometerRecord.serializer()) { CarPiece.OdometerTold(it.reading(), it.beforeService()) }
    ODOMETER_READ -> whole(OdometerReadRecord.serializer()) { it.odometer() }
    else -> null
}

private fun <R> JsonElement.whole(serializer: KSerializer<R>, piece: (R) -> CarPiece?): CarPiece? {
    val record = readOrNull(serializer) ?: return null
    return piece(record)?.takeIf { it.body() == recordJson.encodeToJsonElement(serializer, record) }
}

private fun JsonElement.noted(piece: (Instant) -> CarPiece.Noted?): CarPiece? = whole(NotedRecord.serializer()) { piece(it.time()) }

private fun CarDetails.toldAs(field: String): CarPiece.Told? = ToldField.entries.firstOrNull { it.wire == field }?.of(this)

private fun ServiceInterval.setFor(item: String): CarPiece.Interval? = itemNamed(item)?.let { CarPiece.Interval(it, this) }

private fun CarPiece.inRange(): Boolean = when (this) {
    is CarPiece.OdometerTold -> reading.miles.inRange() && beforeService?.told?.miles.inRange()
    is CarPiece.OdometerRead -> reading.miles.inRange()
    is CarPiece.Logged -> entry.inRange() && copies in 1..CarPiece.Logged.MOST_COPIES
    is CarPiece.Cleared -> clear.miles.inRange()
    is CarPiece.Diagnosed -> diagnosis.miles.inRange() && diagnosis.state.fixEntry()?.inRange() != false
    is CarPiece.Identity, is CarPiece.Named, is CarPiece.Told, is CarPiece.Noted, is CarPiece.Interval, is CarPiece.Scanned, is CarPiece.LeftFactoryWith -> true
}

private fun ServiceEntry.inRange(): Boolean = mileage.inRange() && ((done as? DoneWhen.About)?.monthsAgo ?: 0) >= 0

private fun Miles?.inRange(): Boolean = this == null || value >= 0

private fun DiagnosisState.fixEntry(): ServiceEntry? = ((this as? DiagnosisState.Linked)?.fix?.source as? FixSource.Logged)?.entry
