package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.activeCodes
import app.otto.garage.buildFactsToTell
import app.otto.garage.criticalGaps
import app.otto.garage.decodePending
import app.otto.garage.lastClear
import app.otto.garage.newestFrame
import app.otto.garage.notKnownDetails
import app.otto.garage.openCodedDiagnoses
import app.otto.garage.ownDecode
import app.otto.garage.readFirst
import app.otto.garage.repairToAsk
import app.otto.garage.scanHistory
import app.otto.garage.serviceDue
import app.otto.garage.spokenName
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.obd.CarScan
import app.otto.obd.CodeArea
import app.otto.obd.CodeKind
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import app.otto.voice.CarCode
import app.otto.voice.CarSetup
import app.otto.voice.CarSnapshot
import app.otto.voice.RepairDone
import app.otto.voice.MeaningSource
import app.otto.voice.OdometerFacts
import app.otto.voice.SavedFrame
import app.otto.voice.ScanPart
import kotlin.time.Instant

fun carSnapshot(garage: Garage?, now: Instant, units: Units): CarSnapshot {
    val car = garage?.ownCar?.let(garage::car) ?: return CarSnapshot.NoCar
    val odometer = car.odometers.current?.let { OdometerFacts(car.odometers, now) }
    val readFirst = car.readFirst(now)
    val setup = CarSetup(
        car.details,
        odometer,
        car.criticalGaps(now).filterNot { it.detail in readFirst },
        car.notKnownDetails(now),
        car.maintenance.entries,
        car.maintenance.quickCheck(now),
        decodeWarnings = car.ownDecode?.warnings.orEmpty(),
        quickCheckOfferDue = car.maintenance.offerDue(),
        vinDecodePending = car.decodePending,
        lastClear = car.lastClear?.let(::lastClear),
        due = car.serviceDue(now),
        readFirst = readFirst,
        intervals = ServiceItem.entries.associateWith(car.maintenance::interval),
        openCodedDiagnoses = car.openCodedDiagnoses.map(::callDiagnosis),
        repairToAsk = car.repairToAsk(now)?.let { due -> due.repair?.let { RepairDone(it, due.symptom) } },
        buildToTell = car.buildFactsToTell(),
        factoryOptions = car.buildSheet?.options.orEmpty(),
    )
    val history = car.scanHistory() ?: return CarSnapshot.NotScanned(car.name, setup, car.id, car.spokenName)
    val latest = car.scans.last()
    return CarSnapshot.Scanned(
        car = car.name,
        at = latest.at,
        asOf = now,
        codes = latest.reads.codesForOtto(car.details.make),
        notRead = latest.reads.notRead(),
        setup = setup,
        history = history.withCodes { carCode(it, car.details.make) },
        id = car.id,
        savedFrame = car.newestFrame()?.let { SavedFrame(storedFrame(it.frame, units, car.details.make), it.readAt, codeGone = latest.reads.cleared(it.frame.code)) },
        called = car.spokenName,
        bmwCodes = latest.reads.bmwCodesForOtto(car.details),
        monitors = latest.reads.smogMonitors(),
    )
}

internal fun carCode(code: DtcCode, make: String?): CarCode = when (val meaning = CodeMeanings.of(code, make)) {
    is CodeMeaning.Known -> CarCode(code.value, meaning.text)
    is CodeMeaning.MakerKnown -> CarCode(code.value, makerListed(meaning), source = MeaningSource.MakerList)
    is CodeMeaning.MakerSpecific -> CarCode(code.value, makerSpecific(meaning.area), source = MeaningSource.MakerUnknown)
    CodeMeaning.Unknown -> CarCode(code.value, "Meaning not known")
}

internal fun makerListed(meaning: CodeMeaning.MakerKnown): String = "${meaning.text} (${meaning.family.said} maker code, from a public list)"

private fun makerSpecific(area: CodeArea?): String =
    "Maker-specific code, not in the generic list" + area?.let { ", in the ${it.said} group" }.orEmpty()

internal fun CarScan.codesForOtto(make: String?): List<CarCode>? =
    activeCodes().map { carCode(it.code, make).copy(pendingOnly = it.kinds == setOf(CodeKind.Pending)) }.takeIf { it.isNotEmpty() || stored is Reading.Read }

private fun CarScan.cleared(code: DtcCode): Boolean = stored is Reading.Read && activeCodes().none { it.code == code }

internal fun CarScan.notRead(): List<String> = listOf(
    "VIN" to vin,
    ScanPart.STORED_CODES to stored,
    ScanPart.PENDING_CODES to pending,
    "permanent codes" to permanent,
    "readiness monitors" to readiness,
).mapNotNull { (name, reading) -> (reading as? Reading.NotRead)?.let { name to reason(it) } }
    .groupBy({ (_, why) -> why }, { (name, _) -> name })
    .map { (why, names) -> "${names.joinToString()} ($why)" }
