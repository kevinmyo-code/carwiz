package app.otto.garage

import app.otto.model.ServiceEntry
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.days

object FixCheck {
    val CLEAN_FOR = 14.days
}

internal fun Diagnosis.linked(fix: Fix): Diagnosis = if (state == DiagnosisState.Open) copy(state = DiagnosisState.Fixed(fix)) else this

internal fun SavedCar.judged(scan: Scan): SavedCar = copy(diagnoses = diagnoses.map { it.judged(scan, this) })

internal fun SavedCar.entryMoved(was: ServiceEntry, now: ServiceEntry?): SavedCar = copy(diagnoses = diagnoses.map { it.entryMoved(was, now) }.underOwnRules())

private fun Diagnosis.judged(scan: Scan, car: SavedCar): Diagnosis {
    val fixed = state as? DiagnosisState.Fixed ?: return this
    val since = fixed.fix.at
    if (scan.at <= since) return this
    val back = scan.reads.found(codes)
    val clears = car.clears.filter { it.at > since }
    val goneSince = clears.any { it.end == ClearEnd.Cleared } || car.scans.any { it.at > since && it.at < scan.at && it.reads.cleanOf(codes) }
    return when {
        back.isNotEmpty() && goneSince -> copy(state = DiagnosisState.Failed(fixed.fix, scan.at, back))
        scan.reads.cleanOf(codes) && scan.at - (clears.maxOfOrNull { it.at } ?: since) >= FixCheck.CLEAN_FOR -> copy(state = DiagnosisState.Confirmed(fixed.fix, scan.at))
        else -> this
    }
}

private fun Diagnosis.entryMoved(was: ServiceEntry, now: ServiceEntry?): Diagnosis {
    val linked = state as? DiagnosisState.Linked ?: return this
    if (!linked.fix.entry.savesAs(was) || now == was) return this
    val fix = now?.let { linked.fix.copy(entry = it) } ?: return copy(state = DiagnosisState.Open)
    return copy(
        state = when (linked) {
            is DiagnosisState.Fixed -> linked.copy(fix = fix)
            is DiagnosisState.Confirmed -> linked.copy(fix = fix)
            is DiagnosisState.Failed -> linked.copy(fix = fix)
        },
    )
}

private fun CarScan.found(codes: Set<DtcCode>): Set<DtcCode> = listOf(stored, pending).flatMap { (it as? Reading.Read)?.value.orEmpty() }.toSet() intersect codes

private fun CarScan.cleanOf(codes: Set<DtcCode>): Boolean = stored is Reading.Read && pending is Reading.Read && found(codes).isEmpty()
