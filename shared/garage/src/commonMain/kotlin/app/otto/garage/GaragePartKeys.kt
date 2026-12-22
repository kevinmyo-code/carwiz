package app.otto.garage

import app.otto.model.ServiceEntry
import app.otto.sync.PartKey
import app.otto.sync.partKey
import kotlin.time.Instant
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal val introducedKey = partKey("introduced")

private const val CAR = "car"
private const val CAR_KEY_NAMES = 2
internal const val ODOMETER_TOLD = "told"
internal const val ODOMETER_READ = "car"

internal enum class PieceKind(val wire: String, val goesOnlyByARule: Boolean = false) {
    Named("name"),
    Told("told"),
    NotKnown("notKnown", goesOnlyByARule = true),
    Odometer("odometer"),
    Interval("interval"),
    ServiceNotKnown("serviceNotKnown", goesOnlyByARule = true),
    QuickCheck("quickCheck"),
    Received("received"),
    Logged("entry"),
    Scanned("scan"),
    Cleared("clear"),
    Diagnosed("diagnosis", goesOnlyByARule = true),
    LeftFactoryWith("buildSheet"),
}

internal val AccountCarId.key: PartKey get() = partKey(CAR, value)

internal fun AccountCarId.key(piece: CarPiece): PartKey = PartKey(key.names + piece.names())

internal fun PartKey.accountCar(): AccountCarId? = if (names.size >= CAR_KEY_NAMES && names[0] == CAR) AccountCarId(names[1]) else null

internal fun PartKey.pieceNames(): List<String> = names.drop(CAR_KEY_NAMES)

internal fun PartKey.pieceKind(): PieceKind? = accountCar()?.let { pieceNames().firstOrNull()?.let(::pieceKindNamed) }

internal fun pieceKindNamed(name: String): PieceKind? = PieceKind.entries.firstOrNull { it.wire == name }

internal fun PartKey.owningCar(): PartKey? = accountCar()?.takeIf { pieceNames().isNotEmpty() }?.key

internal fun CarPiece.names(): List<String> = when (this) {
    is CarPiece.Identity -> emptyList()
    is CarPiece.Named -> listOf(PieceKind.Named.wire)
    is CarPiece.Told -> listOf(PieceKind.Told.wire, field.wire)
    is CarPiece.NotKnown -> listOf(PieceKind.NotKnown.wire, detail.name)
    is CarPiece.OdometerTold -> listOf(PieceKind.Odometer.wire, ODOMETER_TOLD)
    is CarPiece.OdometerRead -> listOf(PieceKind.Odometer.wire, ODOMETER_READ)
    is CarPiece.Interval -> listOf(PieceKind.Interval.wire, item.name)
    is CarPiece.ServiceNotKnown -> listOf(PieceKind.ServiceNotKnown.wire, item.name)
    is CarPiece.QuickCheck -> listOf(PieceKind.QuickCheck.wire)
    is CarPiece.Received -> listOf(PieceKind.Received.wire)
    is CarPiece.Logged -> listOf(PieceKind.Logged.wire, entryText(entry))
    is CarPiece.Scanned -> listOf(PieceKind.Scanned.wire, millis(scan.at))
    is CarPiece.Cleared -> listOf(PieceKind.Cleared.wire, millis(clear.at))
    is CarPiece.Diagnosed -> listOf(PieceKind.Diagnosed.wire, millis(diagnosis.call))
    is CarPiece.LeftFactoryWith -> listOf(PieceKind.LeftFactoryWith.wire)
}

internal fun entryText(entry: ServiceEntry): String {
    val saved = ServiceEntryRecord.of(entry)
    return buildJsonObject {
        saved.item?.let { put("item", it) }
        saved.description?.let { put("description", it) }
        put("source", saved.source)
        saved.doneOn?.let { put("doneOn", it) }
        saved.monthsAgo?.let { put("monthsAgo", it) }
        saved.toldAt?.let { put("toldAt", it) }
        saved.miles?.let { put("miles", it) }
        saved.cost?.let { put("cost", it) }
        saved.doneBy?.let { put("doneBy", it) }
        saved.note?.let { put("note", it) }
    }.toString()
}

private fun millis(at: Instant): String = at.toEpochMilliseconds().toString()
