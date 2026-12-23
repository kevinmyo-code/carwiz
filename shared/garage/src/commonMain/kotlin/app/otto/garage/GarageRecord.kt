package app.otto.garage

import app.otto.garage.model3d.CarPaint
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CountedDistance
import app.otto.model.CriticalDetail
import app.otto.model.DrivenDistance
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import app.otto.model.UserName
import app.otto.model.Vin
import app.otto.obd.AdapterProfile
import app.otto.obd.AdapterSetting
import app.otto.obd.CarOdometer
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Monitor
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import app.otto.obd.SettingReply
import app.otto.sync.SyncMarks
import kotlin.time.Instant
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
internal data class GarageRecord(
    val cars: List<CarRecord>,
    val selected: String? = null,
    val adapters: Map<String, AdapterRecord> = emptyMap(),
    val introduced: Boolean,
    val user: UserNameRecord? = null,
    val sync: SyncMarks? = null,
) {
    fun garage() = Garage(
        cars.map(CarRecord::car),
        selected?.let { SelectedCar.Own(CarId(it)) },
        adapters.mapValues { it.value.profile() },
        introduced,
        user?.name() ?: UserName.NotAsked,
    )

    companion object {
        fun of(garage: Garage, marks: SyncMarks?) = GarageRecord(
            garage.cars.map(CarRecord::of),
            garage.selected.kept?.value,
            garage.adapters.mapValues { AdapterRecord.of(it.value) },
            garage.introduced,
            UserNameRecord.of(garage.userName),
            marks,
        )
    }
}

@Serializable
internal data class UserNameRecord(val name: String? = null, val declined: Boolean = false) {
    fun name(): UserName = when {
        name != null -> UserName.Known(name)
        declined -> UserName.Declined
        else -> UserName.NotAsked
    }

    companion object {
        fun of(name: UserName): UserNameRecord? = when (name) {
            UserName.NotAsked -> null
            UserName.Declined -> UserNameRecord(declined = true)
            is UserName.Known -> UserNameRecord(name = name.text)
        }
    }
}

internal data class DroppedPart(val name: String, val synced: Boolean = false)

internal data class DecodedGarage(val record: GarageRecord, val dropped: List<DroppedPart>) {
    val marks: SyncMarks? get() = if (losesSyncedParts) record.sync?.let { SyncMarks.ofOwner(it.account) } else record.sync

    private val losesSyncedParts: Boolean get() = dropped.any(DroppedPart::synced) || record.cars.any(CarRecord::losesSyncedParts)
}

@Serializable
private class LooseGarageRecord(
    val cars: List<CarRecord>,
    val selected: JsonElement = JsonNull,
    val adapters: JsonElement = JsonObject(emptyMap()),
    val introduced: JsonElement = JsonNull,
    val user: JsonElement = JsonNull,
    val sync: JsonElement = JsonNull,
)

internal fun Json.decodeGarage(text: String): DecodedGarage {
    val loose = decodeFromString<LooseGarageRecord>(text)
    val dropped = mutableListOf<DroppedPart>()
    fun <T> optional(name: String, element: JsonElement, serializer: KSerializer<T>, synced: Boolean = false): T? = try {
        decodeFromJsonElement(serializer, element)
    } catch (_: SerializationException) {
        dropped += DroppedPart(name, synced)
        null
    }
    val selected = optional("selected car", loose.selected, String.serializer().nullable)
    val adapters = optional("adapters", loose.adapters, MapSerializer(String.serializer(), JsonElement.serializer()))
        .orEmpty()
        .mapNotNull { (address, element) -> optional("adapter $address", element, AdapterRecord.serializer())?.let { address to it } }
        .toMap()
    val introduced = optional("introduction", loose.introduced, Boolean.serializer().nullable, synced = true) ?: loose.cars.isNotEmpty()
    val user = optional("user name", loose.user, UserNameRecord.serializer().nullable)
    val marks = optional("sync marks", loose.sync, SyncMarks.serializer().nullable) ?: loose.sync.ownerOfUnreadableMarks()
    dropped += loose.cars.flatMap(CarRecord::dropped)
    return DecodedGarage(GarageRecord(loose.cars, selected, adapters, introduced, user, marks), dropped)
}

private fun JsonElement.ownerOfUnreadableMarks(): SyncMarks? {
    if (this is JsonNull) return null
    val account = (this as? JsonObject)?.get("account") as? JsonPrimitive
    return SyncMarks.ofOwner(account?.takeIf(JsonPrimitive::isString)?.content.orEmpty())
}

@Serializable
internal data class AdapterRecord(val identity: String?, val stnIdentity: String?, val replies: Map<String, String>) {
    fun profile() = AdapterProfile(
        identity,
        stnIdentity,
        AdapterSetting.entries.associateWith { setting ->
            SettingReply.entries.firstOrNull { it.name == replies[setting.name] } ?: SettingReply.Unclear
        },
    )

    companion object {
        fun of(profile: AdapterProfile) = AdapterRecord(
            profile.identity,
            profile.stnIdentity,
            profile.replies.entries.associate { (setting, reply) -> setting.name to reply.name },
        )
    }
}

@Serializable
internal data class CarRecord(
    val id: String,
    val name: String,
    val vin: String? = null,
    val scans: List<ScanRecord> = emptyList(),
    val decode: JsonElement? = null,
    val odometer: JsonElement? = null,
    val carOdometer: JsonElement? = null,
    val odometerConflictConfirmed: Boolean = false,
    val told: JsonElement? = null,
    val notKnown: JsonElement? = null,
    val maintenance: JsonElement? = null,
    val clears: JsonElement? = null,
    val diagnoses: JsonElement? = null,
    val syncedAs: String? = null,
    val nameByOtto: Boolean? = null,
    val counted: JsonElement? = null,
    val driven: JsonElement? = null,
    val buildFactsToldAt: Long? = null,
    val buildSheet: JsonElement? = null,
    val receivedAt: Long? = null,
    val sent: JsonElement? = null,
    val paint: String? = null,
    val photoInstead: Boolean = false,
) {
    fun car() = SavedCar(
        CarId(id),
        name,
        vin?.let(Vin::parse),
        scans.map(ScanRecord::scan),
        decode(),
        OdometerReadings.saved(toldOdometer()?.reading(), carOdometer.odometerReading(OdometerSource.Car), odometerConflictConfirmed, counted(), driven(), toldOdometer()?.beforeService()),
        told() ?: CarDetails.None,
        notKnown() ?: emptyMap(),
        maintenance() ?: MaintenanceLog(),
        clears().orEmpty(),
        diagnoses().orEmpty(),
        syncedAs?.let(::AccountCarId),
        buildFactsToldAt = buildFactsToldAt?.let(Instant::fromEpochMilliseconds),
        buildSheet = buildSheet(),
        receivedAt = receivedAt?.let(Instant::fromEpochMilliseconds),
        sent = sent.readOrNull(SentCarRecord.serializer())?.sent(),
        paint = paint?.let(CarPaint::named),
        photoInstead = photoInstead,
    ).let { it.named(name, byOtto = nameByOtto ?: it.nameFitsDetails) }

    fun problems(): List<GarageProblem> =
        listOfNotNull(vinNotRead(), odometer.odometerNotRead(ToldOdometerRecord.serializer()), carOdometer.odometerNotRead(OdometerRecord.serializer()), toldNotRead(), notKnownNotRead(), maintenanceNotRead(), clearsNotRead(), diagnosesNotRead(), buildSheetNotRead())

    fun dropped(): List<DroppedPart> = listOfNotNull(
        decode?.takeIf { decode() == null }?.let { DroppedPart("VIN decode of car $id") },
        counted?.takeIf { counted() == null }?.let { DroppedPart("counted distance of car $id") },
        driven?.takeIf { driven() == null }?.let { DroppedPart("driven distance of car $id") },
        sent?.takeIf { it.readOrNull(SentCarRecord.serializer())?.sent() == null }?.let { DroppedPart("transfer link of car $id") },
        paint?.takeIf { CarPaint.named(it) == null }?.let { DroppedPart("paint of car $id") },
    )

    fun losesSyncedParts(): Boolean = of(car()).synced() != synced()

    private fun synced() = copy(decode = null, nameByOtto = null, counted = null, driven = null, sent = null, paint = null, photoInstead = false)

    private fun toldOdometer(): ToldOdometerRecord? = odometer.readOrNull(ToldOdometerRecord.serializer())

    private fun counted(): CountedDistance? = counted.readOrNull(CountedDistanceRecord.serializer())?.counted()

    private fun driven(): DrivenDistance? = driven.readOrNull(DrivenDistanceRecord.serializer())?.driven()

    private fun decode(): VinDecode? = decode.readOrNull(DecodeRecord.serializer())?.decode()

    private fun vinNotRead(): GarageProblem.VinNotRead? =
        vin?.takeIf { Vin.parse(it) == null }?.let { GarageProblem.VinNotRead(name, it) }

    private fun told(): CarDetails? = told.readOrNull(ToldRecord.serializer())?.details()

    private fun toldNotRead(): GarageProblem.DetailsNotRead? =
        told?.takeIf { told() == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    private fun notKnown(): Map<CriticalDetail, Instant>? = notKnown.readOrNull(NotKnownRecord.serializer)?.let(NotKnownRecord::notKnown)

    private fun notKnownNotRead(): GarageProblem.DetailsNotRead? =
        notKnown?.takeIf { notKnown() == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    private fun maintenance(): MaintenanceLog? = maintenance.readOrNull(MaintenanceRecord.serializer())?.log()

    private fun maintenanceNotRead(): GarageProblem.DetailsNotRead? =
        maintenance?.takeIf { maintenance() == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    private fun clears(): List<CodeClear>? = clears.readOrNull(clearRecords)?.let(CodeClearRecord::clears)

    private fun clearsNotRead(): GarageProblem.DetailsNotRead? =
        clears?.takeIf { clears() == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    private fun diagnoses(): List<Diagnosis>? = diagnoses.readOrNull(diagnosisRecords)?.let(DiagnosisRecord::diagnoses)

    private fun diagnosesNotRead(): GarageProblem.DetailsNotRead? =
        diagnoses?.takeIf { diagnoses() == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    private fun buildSheet(): BuildSheet? = buildSheet.readOrNull(BuildSheetRecord.serializer())?.sheet()

    private fun buildSheetNotRead(): GarageProblem.DetailsNotRead? =
        buildSheet?.takeIf { buildSheet() == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    private fun JsonElement?.odometerNotRead(record: KSerializer<*>): GarageProblem.DetailsNotRead? =
        this?.takeIf { it.readOrNull(record) == null }?.let { GarageProblem.DetailsNotRead(name, it.toString()) }

    companion object {
        fun of(car: SavedCar) = CarRecord(
            car.id.value,
            car.name,
            car.vin?.value,
            car.scans.map(ScanRecord::of),
            car.decode?.let { recordJson.encodeToJsonElement(DecodeRecord.serializer(), DecodeRecord.of(it)) },
            car.odometers.told?.let { recordJson.encodeToJsonElement(ToldOdometerRecord.serializer(), ToldOdometerRecord.of(it, car.odometers.beforeService)) },
            car.odometers.car?.let(::odometerElement),
            car.odometers.conflictConfirmed,
            car.told.takeIf { it != CarDetails.None }?.let { recordJson.encodeToJsonElement(ToldRecord.serializer(), ToldRecord.of(it)) },
            car.notKnown.takeIf { it.isNotEmpty() }?.let { recordJson.encodeToJsonElement(NotKnownRecord.serializer, NotKnownRecord.of(it)) },
            car.maintenance.takeIf { it != MaintenanceLog() }?.let { recordJson.encodeToJsonElement(MaintenanceRecord.serializer(), MaintenanceRecord.of(it)) },
            car.clears.takeIf { it.isNotEmpty() }?.let { recordJson.encodeToJsonElement(clearRecords, it.map(CodeClearRecord::of)) },
            car.diagnoses.takeIf { it.isNotEmpty() }?.let { recordJson.encodeToJsonElement(diagnosisRecords, it.map(DiagnosisRecord::of)) },
            car.syncedAs?.value,
            car.nameByOtto.takeIf { car.name != UNNAMED_CAR },
            car.odometers.counted?.let { recordJson.encodeToJsonElement(CountedDistanceRecord.serializer(), CountedDistanceRecord.of(it)) },
            car.odometers.driven?.let { recordJson.encodeToJsonElement(DrivenDistanceRecord.serializer(), DrivenDistanceRecord.of(it)) },
            car.buildFactsToldAt?.toEpochMilliseconds(),
            car.buildSheet?.let { recordJson.encodeToJsonElement(BuildSheetRecord.serializer(), BuildSheetRecord.of(it)) },
            car.receivedAt?.toEpochMilliseconds(),
            car.sent?.let { recordJson.encodeToJsonElement(SentCarRecord.serializer(), SentCarRecord.of(it)) },
            car.paint?.name,
            car.photoInstead,
        )
    }
}

@Serializable
internal data class ScanRecord(
    val at: Long,
    val vin: ReadRecord<String>,
    val stored: ReadRecord<List<String>>,
    val pending: ReadRecord<List<String>>,
    val permanent: ReadRecord<List<String>>,
    val readiness: ReadRecord<ReadinessRecord>,
    val odometer: ReadRecord<CarOdometerRecord>? = null,
    val freezeFrame: ReadRecord<FreezeFrameRecord>? = null,
    val bmwEngine: ReadRecord<BmwFaultsRecord>? = null,
    val outside: OutsideAirRecord? = null,
) {
    fun scan() = Scan(
        Instant.fromEpochMilliseconds(at),
        CarScan(
            vin = vin.reading(Vin::parse),
            stored = stored.reading(::parseCodes),
            pending = pending.reading(::parseCodes),
            permanent = permanent.reading(::parseCodes),
            readiness = readiness.reading(ReadinessRecord::readiness),
            odometer = odometer?.reading(CarOdometerRecord::odometer),
            freezeFrame = freezeFrame?.reading(FreezeFrameRecord::frame),
            bmwEngine = bmwEngine?.reading(BmwFaultsRecord::faults),
            outside = outside?.air(),
        ),
    )

    companion object {
        fun of(scan: Scan) = with(scan.reads) {
            ScanRecord(
                at = scan.at.toEpochMilliseconds(),
                vin = ReadRecord.of(vin) { it.value },
                stored = ReadRecord.of(stored, ::codeTexts),
                pending = ReadRecord.of(pending, ::codeTexts),
                permanent = ReadRecord.of(permanent, ::codeTexts),
                readiness = ReadRecord.of(readiness, ReadinessRecord::of),
                odometer = odometer?.let { ReadRecord.of(it, CarOdometerRecord::of) },
                freezeFrame = freezeFrame?.let { ReadRecord.of(it, FreezeFrameRecord::of) },
                bmwEngine = bmwEngine?.let { ReadRecord.of(it, BmwFaultsRecord::of) },
                outside = outside?.let(OutsideAirRecord::of),
            )
        }
    }
}

@Serializable
internal data class ReadinessRecord(
    val checkEngineLightOn: Boolean,
    val storedCodeCount: Int,
    val monitors: Map<String, String>,
) {
    fun readiness(): Readiness? {
        val parsed = monitors.entries.map { (monitor, state) ->
            val known = Monitor.entries.firstOrNull { it.name == monitor } ?: return null
            known to (MonitorState.entries.firstOrNull { it.name == state } ?: return null)
        }
        return Readiness(checkEngineLightOn, storedCodeCount, parsed.toMap())
    }

    companion object {
        fun of(readiness: Readiness) = ReadinessRecord(
            readiness.checkEngineLightOn,
            readiness.storedCodeCount,
            readiness.monitors.entries.associate { (monitor, state) -> monitor.name to state.name },
        )
    }
}

@Serializable
internal data class CarOdometerRecord(val kilometres: Double? = null) {
    fun odometer(): CarOdometer = kilometres?.let(CarOdometer::Kilometres) ?: CarOdometer.NotSupported

    companion object {
        fun of(odometer: CarOdometer) = CarOdometerRecord((odometer as? CarOdometer.Kilometres)?.value)
    }
}

@Serializable
internal data class ReadRecord<T>(val value: T? = null, val failure: String? = null, val message: String? = null) {
    fun <R> reading(parse: (T) -> R?): Reading<R> {
        if (value != null) return parse(value)?.let { Reading.Read(it) } ?: Reading.NotRead.Garbled
        return when (failure) {
            "NoData" -> Reading.NotRead.NoData
            "Rejected" -> Reading.NotRead.Rejected
            "TimedOut" -> Reading.NotRead.TimedOut
            "ProtocolUnknown" -> Reading.NotRead.ProtocolUnknown
            "NotAsked" -> Reading.NotRead.NotAsked
            "AdapterError" -> Reading.NotRead.AdapterError(message.orEmpty())
            else -> Reading.NotRead.Garbled
        }
    }

    companion object {
        fun <R, T> of(reading: Reading<R>, record: (R) -> T): ReadRecord<T> = when (reading) {
            is Reading.Read -> ReadRecord(value = record(reading.value))
            Reading.NotRead.NoData -> ReadRecord(failure = "NoData")
            Reading.NotRead.Rejected -> ReadRecord(failure = "Rejected")
            Reading.NotRead.TimedOut -> ReadRecord(failure = "TimedOut")
            Reading.NotRead.Garbled -> ReadRecord(failure = "Garbled")
            Reading.NotRead.ProtocolUnknown -> ReadRecord(failure = "ProtocolUnknown")
            Reading.NotRead.NotAsked -> ReadRecord(failure = "NotAsked")
            is Reading.NotRead.AdapterError -> ReadRecord(failure = "AdapterError", message = reading.message)
        }
    }
}

internal fun codeTexts(codes: List<DtcCode>): List<String> = codes.map { it.value }

internal fun parseCodes(texts: List<String>): List<DtcCode>? =
    texts.map { DtcCode.parse(it) ?: return null }

private val clearRecords = ListSerializer(CodeClearRecord.serializer())

private val diagnosisRecords = ListSerializer(DiagnosisRecord.serializer())

private fun odometerElement(reading: OdometerReading): JsonElement = recordJson.encodeToJsonElement(OdometerRecord.serializer(), OdometerRecord.of(reading))

private fun JsonElement?.odometerReading(source: OdometerSource) = readOrNull(OdometerRecord.serializer())?.reading(source)
