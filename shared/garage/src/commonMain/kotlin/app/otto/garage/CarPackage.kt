package app.otto.garage

import app.otto.model.CarId
import app.otto.model.EntryDetails
import app.otto.model.ServiceEntry
import app.otto.model.oneLine
import app.otto.sync.PartKey
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
internal data class PackedPiece(val key: List<String>, val body: JsonElement)

@Serializable
internal data class CarPackage(val format: Int, val pieces: List<PackedPiece>, val name: String? = null)

internal const val PACKAGE_FORMAT = 1
private const val SCANS_LEFT_OUT_AT_ONCE = 10
private val CAR_IN_PACKAGE = AccountCarId("car")

internal fun SavedCar.packed(): ByteArray {
    val pieces = handedOver().map { PackedPiece(it.names(), it.body()) }.filter { CarPackageLimits.textFits(it.body) }
    val made = nameFor(details)?.takeIf { CarPackageLimits.textFits(JsonPrimitive(it)) }
    val bytes = recordJson.encodeToString(CarPackage.serializer(), CarPackage(PACKAGE_FORMAT, pieces, made)).encodeToByteArray()
    if (scans.isEmpty() || bytes.size <= CarPackageLimits.MOST_BYTES && pieces.size <= CarPackageLimits.MOST_PIECES) return bytes
    return copy(scans = scans.drop(maxOf(1, scans.size / SCANS_LEFT_OUT_AT_ONCE))).packed()
}

private fun SavedCar.handedOver(): List<CarPiece> =
    copy(maintenance = maintenance.copy(entries = maintenance.entries.map(ServiceEntry::withoutDetails))).pieces().filter(CarPiece::goesToTheNewOwner)

private fun ServiceEntry.withoutDetails() = copy(details = EntryDetails())

private fun CarPiece.goesToTheNewOwner(): Boolean = when (this) {
    is CarPiece.Identity, is CarPiece.Told, is CarPiece.OdometerTold, is CarPiece.OdometerRead, is CarPiece.Interval, is CarPiece.Logged, is CarPiece.Scanned, is CarPiece.Cleared -> true
    is CarPiece.Named, is CarPiece.NotKnown, is CarPiece.ServiceNotKnown, is CarPiece.QuickCheck, is CarPiece.Received, is CarPiece.Diagnosed, is CarPiece.LeftFactoryWith -> false
}

internal fun unpacked(plain: ByteArray, id: CarId, sentAt: Instant): SavedCar? {
    val sent = try {
        recordJson.decodeFromString(CarPackage.serializer(), plain.decodeToString())
    } catch (_: SerializationException) {
        return null
    }
    if (sent.format != PACKAGE_FORMAT || sent.pieces.size > CarPackageLimits.MOST_PIECES || sent.name?.let { CarPackageLimits.textFits(JsonPrimitive(it)) } == false) return null
    val pieces = sent.pieces.map { (key, body) ->
        val part = readPart(PartKey(CAR_IN_PACKAGE.key.names + key), body) as? GaragePart.OfCar
        part?.piece?.takeIf { it.goesToTheNewOwner() && CarPackageLimits.textFits(body) }?.onOneLine() ?: return null
    }
    val identity = pieces.filterIsInstance<CarPiece.Identity>().singleOrNull() ?: return null
    if (pieces.sumOf { (it as? CarPiece.Logged)?.copies ?: 0 } > CarPackageLimits.MOST_ENTRIES) return null
    val car = SavedCar(id, UNNAMED_CAR, identity.vin, scans = emptyList()).placing(pieces.filter { CarPackageLimits.couldHaveHappened(it, sentAt) })
    return Garage(listOf(car)).underOwnRules().cars.single().let { it.named(nameFor(it.details) ?: sent.name?.let(::oneLine)?.ifEmpty { null } ?: UNNAMED_CAR, byOtto = true) }
}

private fun onOneLine(body: JsonElement): JsonElement = when (body) {
    is JsonPrimitive -> if (body.isString) JsonPrimitive(oneLine(body.content)) else body
    is JsonArray -> JsonArray(body.map(::onOneLine))
    is JsonObject -> JsonObject(body.mapValues { onOneLine(it.value) })
}

private fun CarPiece.onOneLine(): CarPiece? = readPiece(names(), onOneLine(body()))

internal fun Garage.alreadyHolding(sent: SavedCar): SavedCar? = sent.vin?.let(::carWith) ?: car(sent.id)

internal fun Garage.receiving(sent: SavedCar, at: Instant): Pair<Garage, CarId> {
    val received = sent.placing(listOf(CarPiece.Received(at)))
    val here = alreadyHolding(sent) ?: return copy(cars = cars + received, selected = SelectedCar.Own(received.id)) to received.id
    val merged = changeCar(here.id) { it.joinedBy(received) }.underOwnRules()
    return merged.copy(selected = SelectedCar.Own(here.id)) to here.id
}

private fun SavedCar.joinedBy(sent: SavedCar): SavedCar {
    val mine = pieces().associateBy(CarPiece::names)
    val detailed = maintenance.entries.filter { it.details != EntryDetails() }.groupingBy { entryText(it.withoutDetails()) }.eachCount()
    val theirs = sent.pieces().filterNot { it is CarPiece.Named }.mapNotNull { if (it is CarPiece.Logged) it.beyond(detailed[entryText(it.entry)] ?: 0) else it }
    return placing(theirs.map { mine[it.names()]?.over(it) ?: it })
}

private fun CarPiece.Logged.beyond(alreadyHere: Int): CarPiece.Logged? = copy(copies = copies - alreadyHere).takeIf { it.copies > 0 }
