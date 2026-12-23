package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.ServiceEntry
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal fun SavedCar.loggedFix(entry: ServiceEntry, codes: Set<DtcCode>, now: Instant, zone: TimeZone): FixSource.Logged = when (val done = entry.done) {
    is DoneWhen.About -> FixSource.Logged(entry)
    is DoneWhen.On -> FixSource.Logged(entry, if (now < done.span(zone).endInclusive) now else startOfRepair(done, codes, now, zone))
}

internal fun SavedCar.awaitsFirstScanAfterAFix(): Boolean {
    val lastScan = scans.lastOrNull()?.at ?: return true
    return diagnoses.any { (it.state as? DiagnosisState.Fixed)?.fix?.at?.let { fixedAt -> fixedAt > lastScan } == true }
}

internal fun Garage.timingOldFixes(zone: TimeZone): Garage =
    requeueing { garage -> garage.copy(cars = garage.cars.map { car -> car.copy(diagnoses = car.diagnoses.map { it.timed(car, zone) }) }) }

private fun SavedCar.startOfRepair(day: DoneWhen.On, codes: Set<DtcCode>, before: Instant, zone: TimeZone): Instant {
    val span = day.span(zone)
    return scans.lastOrNull { it.at in span && it.at < before && it.reads.found(codes).isNotEmpty() }?.at ?: span.start
}

private fun Diagnosis.timed(car: SavedCar, zone: TimeZone): Diagnosis {
    val linked = state as? DiagnosisState.Linked ?: return this
    val source = (linked.fix.source as? FixSource.Logged)?.takeIf { it.countedFrom == null } ?: return this
    val day = source.entry.done as? DoneWhen.On ?: return this
    fun fixBefore(end: Instant) = linked.fix.copy(source = source.copy(countedFrom = car.startOfRepair(day, codes, end, zone)))
    return when (linked) {
        is DiagnosisState.Fixed -> copy(state = linked.copy(fix = fixBefore(Instant.DISTANT_FUTURE)))
        is DiagnosisState.Failed -> if (linked.proof == FixProof.Scan) judgedAgain(linked.copy(fix = fixBefore(linked.at)), car) else this
        is DiagnosisState.Confirmed -> this
    }
}

private fun Diagnosis.judgedAgain(failed: DiagnosisState.Failed, car: SavedCar): Diagnosis {
    if (car.sawGone(codes, failed.fix.at, failed.at)) return copy(state = failed)
    val notFailed = copy(state = DiagnosisState.Fixed(failed.fix, failed.answer), evidence = evidence?.copy(after = null))
    return car.scans.filter { it.at > failed.at }.fold(notFailed) { diagnosis, scan -> diagnosis.judged(scan, car.asOf(scan.at)) }
}

private fun SavedCar.asOf(at: Instant): SavedCar = copy(scans = scans.filter { it.at <= at }, clears = clears.filter { it.at <= at })
