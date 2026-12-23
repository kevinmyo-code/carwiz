package app.otto.garage

import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

object FixCheck {
    val CLEAN_FOR = 14.days
}

internal fun Diagnosis.linked(fix: Fix): Diagnosis = if (state == DiagnosisState.Open) copy(state = DiagnosisState.Fixed(fix)) else this

internal fun Diagnosis.answered(kind: RepairKind, answer: DriverAnswer, scans: List<Scan>): Diagnosis {
    val told = Fix(FixSource.Told(answer.at), kind)
    val fixed = when (val state = state) {
        DiagnosisState.Open -> DiagnosisState.Fixed(told)
        is DiagnosisState.Fixed -> if (state.fix.kind == kind) state else state.copy(fix = told).takeIf { answer.worked == RepairWorked.Yes }
        is DiagnosisState.Judged -> null
    } ?: return this
    val answered = copy(
        state = when {
            answer.worked == RepairWorked.No -> DiagnosisState.Failed(fixed.fix, answer.at, emptySet(), FixProof.Driver, answer)
            answer.worked == RepairWorked.Yes && codes.isEmpty() -> DiagnosisState.Confirmed(fixed.fix, answer.at, FixProof.Driver, answer)
            else -> fixed.copy(answer = answer)
        },
    )
    if (answered.state !is DiagnosisState.Judged) return answered
    return answered.after(scans.lastOrNull { it.at > fixed.fix.at && it.at <= answer.at }, answer.at)
}

internal fun Diagnosis.asked(at: Instant): Diagnosis = (state as? DiagnosisState.Fixed)?.let { copy(state = it.copy(asks = (it.asks + at).distinct())) } ?: this

internal fun SavedCar.judged(scan: Scan): SavedCar = requeueing { car -> car.copy(diagnoses = car.diagnoses.map { it.judged(scan, car) }) }

internal fun SavedCar.entryEdited(was: ServiceEntry, entry: ServiceEntry, now: Instant, zone: TimeZone): SavedCar = entryMoved(was) { source, codes ->
    if (entry.done == was.done) source.copy(entry = entry) else loggedFix(entry, codes, now, zone)
}

internal fun SavedCar.entryDeleted(was: ServiceEntry): SavedCar = entryMoved(was) { _, _ -> null }

private fun SavedCar.entryMoved(was: ServiceEntry, moved: (FixSource.Logged, Set<DtcCode>) -> FixSource.Logged?): SavedCar =
    copy(diagnoses = diagnoses.map { it.entryMoved(was, moved) }.underOwnRules())

internal fun Diagnosis.judged(scan: Scan, car: SavedCar): Diagnosis {
    val next = when (val state = state) {
        DiagnosisState.Open -> state
        is DiagnosisState.Fixed -> judged(state, scan, car)
        is DiagnosisState.Confirmed -> raised(state, scan, car)
        is DiagnosisState.Failed -> doubted(state, scan, car)
    }
    return if (next == state) this else copy(state = next).after(scan, scan.at)
}

private fun Diagnosis.judged(fixed: DiagnosisState.Fixed, scan: Scan, car: SavedCar): DiagnosisState {
    val since = fixed.fix.at
    if (scan.at <= since) return fixed
    val back = scan.reads.found(codes)
    return when {
        back.isNotEmpty() && car.sawGone(codes, since, scan.at) -> DiagnosisState.Failed(fixed.fix, scan.at, back, FixProof.Scan, fixed.answer)
        staysClean(fixed.fix, scan, car) -> DiagnosisState.Confirmed(fixed.fix, scan.at, FixProof.Scan, fixed.answer, scan.reads.monitorsFinished())
        else -> fixed
    }
}

internal fun SavedCar.sawGone(codes: Set<DtcCode>, since: Instant, until: Instant): Boolean =
    clears.any { it.at > since && it.at < until && it.end == ClearEnd.Cleared } || scans.any { it.at > since && it.at < until && it.reads.cleanOf(codes) }

private fun Diagnosis.raised(confirmed: DiagnosisState.Confirmed, scan: Scan, car: SavedCar): DiagnosisState {
    val stillClean = confirmed.proof == FixProof.Scan && scan.at > confirmed.at && scan.reads.cleanOf(codes) && !foundSince(confirmed.at, car)
    return if (stillClean && scan.reads.monitorsFinished()) confirmed.copy(monitorsFinished = true) else confirmed
}

private fun Diagnosis.doubted(failed: DiagnosisState.Failed, scan: Scan, car: SavedCar): DiagnosisState = when {
    failed.proof == FixProof.Scan || scan.at <= failed.fix.at -> failed
    scan.reads.found(codes).isNotEmpty() -> failed.copy(scansStayClean = false)
    staysClean(failed.fix, scan, car) && !foundSince(failed.fix.at + FixCheck.CLEAN_FOR, car) -> failed.copy(scansStayClean = true)
    else -> failed
}

private fun Diagnosis.staysClean(fix: Fix, scan: Scan, car: SavedCar): Boolean {
    val lastTouched = car.clears.map { it.at }.filter { it > fix.at }.maxOrNull() ?: fix.at
    return scan.reads.cleanOf(codes) && scan.at - lastTouched >= FixCheck.CLEAN_FOR
}

private fun Diagnosis.foundSince(at: Instant, car: SavedCar): Boolean = car.scans.any { it.at >= at && it.reads.found(codes).isNotEmpty() }

private fun Diagnosis.entryMoved(was: ServiceEntry, moved: (FixSource.Logged, Set<DtcCode>) -> FixSource.Logged?): Diagnosis {
    val linked = state as? DiagnosisState.Linked ?: return this
    val source = (linked.fix.source as? FixSource.Logged)?.takeIf { it.entry.savesAs(was) } ?: return this
    val fix = moved(source, codes)?.let { linked.fix.copy(source = it) } ?: return copy(state = DiagnosisState.Open, evidence = evidence?.copy(after = null))
    return copy(
        state = when (linked) {
            is DiagnosisState.Fixed -> linked.copy(fix = fix)
            is DiagnosisState.Confirmed -> linked.copy(fix = fix)
            is DiagnosisState.Failed -> linked.copy(fix = fix)
        },
        evidence = if (fix.at == linked.fix.at) evidence else evidence?.copy(after = evidence.after?.copy(readings = null)),
    )
}

internal fun CarScan.found(codes: Set<DtcCode>): Set<DtcCode> = listOf(stored, pending).flatMap { (it as? Reading.Read)?.value.orEmpty() }.toSet() intersect codes

private fun CarScan.cleanOf(codes: Set<DtcCode>): Boolean =
    codes.isNotEmpty() && stored is Reading.Read && pending is Reading.Read && found(codes).isEmpty()

private fun CarScan.monitorsFinished(): Boolean {
    val monitors = (readiness as? Reading.Read)?.value?.monitors.orEmpty()
    return monitors.isNotEmpty() && monitors.values.all { it == MonitorState.Complete }
}
