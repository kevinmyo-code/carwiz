package app.otto.garage

import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

object FixCheck {
    val CLEAN_FOR = 14.days
}

internal fun Diagnosis.linked(fix: Fix): Diagnosis = if (state == DiagnosisState.Open) moved(DiagnosisState.Fixed(fix)) else this

internal fun Diagnosis.answered(kind: RepairKind, answer: DriverAnswer): Diagnosis {
    val told = Fix(FixSource.Told(answer.at), kind)
    val fixed = when (val state = state) {
        DiagnosisState.Open -> DiagnosisState.Fixed(told)
        is DiagnosisState.Fixed -> if (state.fix.kind == kind) state else state.copy(fix = told).takeIf { answer.worked == RepairWorked.Yes }
        is DiagnosisState.Judged -> null
    } ?: return this
    return moved(
        when {
            answer.worked == RepairWorked.No -> DiagnosisState.Failed(fixed.fix, answer.at, emptySet(), FixProof.Driver, answer)
            answer.worked == RepairWorked.Yes && codes.isEmpty() -> DiagnosisState.Confirmed(fixed.fix, answer.at, FixProof.Driver, answer)
            else -> fixed.copy(answer = answer)
        },
    )
}

internal fun Diagnosis.asked(at: Instant): Diagnosis = (state as? DiagnosisState.Fixed)?.let { moved(it.copy(asks = (it.asks + at).distinct())) } ?: this

internal fun SavedCar.judged(scan: Scan): SavedCar = copy(diagnoses = diagnoses.map { it.judged(scan, this) })

internal fun SavedCar.entryMoved(was: ServiceEntry, now: ServiceEntry?): SavedCar = copy(diagnoses = diagnoses.map { it.entryMoved(was, now) })

private fun Diagnosis.moved(to: DiagnosisState): Diagnosis = copy(state = to, upload = if (to.outcomeStage() == state.outcomeStage()) upload else upload.changed())

private fun Diagnosis.judged(scan: Scan, car: SavedCar): Diagnosis {
    val fixed = state as? DiagnosisState.Fixed ?: return this
    val since = fixed.fix.at
    if (scan.at <= since) return this
    val back = scan.reads.found(codes)
    val clears = car.clears.filter { it.at > since }
    val goneSince = clears.any { it.end == ClearEnd.Cleared } || car.scans.any { it.at > since && it.at < scan.at && it.reads.cleanOf(codes) }
    return when {
        back.isNotEmpty() && goneSince -> moved(DiagnosisState.Failed(fixed.fix, scan.at, back, FixProof.Scan, fixed.answer))
        scan.reads.cleanOf(codes) && scan.at - (clears.maxOfOrNull { it.at } ?: since) >= FixCheck.CLEAN_FOR ->
            moved(DiagnosisState.Confirmed(fixed.fix, scan.at, FixProof.Scan, fixed.answer))
        else -> this
    }
}

private fun Diagnosis.entryMoved(was: ServiceEntry, now: ServiceEntry?): Diagnosis {
    val linked = state as? DiagnosisState.Linked ?: return this
    if ((linked.fix.source as? FixSource.Logged)?.entry != was) return this
    val fix = now?.let { linked.fix.copy(source = FixSource.Logged(it)) } ?: return moved(DiagnosisState.Open)
    return moved(
        when (linked) {
            is DiagnosisState.Fixed -> linked.copy(fix = fix)
            is DiagnosisState.Confirmed -> linked.copy(fix = fix)
            is DiagnosisState.Failed -> linked.copy(fix = fix)
        },
    )
}

private fun CarScan.found(codes: Set<DtcCode>): Set<DtcCode> = listOf(stored, pending).flatMap { (it as? Reading.Read)?.value.orEmpty() }.toSet() intersect codes

private fun CarScan.cleanOf(codes: Set<DtcCode>): Boolean =
    codes.isNotEmpty() && stored is Reading.Read && pending is Reading.Read && found(codes).isEmpty()
