package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.obd.CodeKind
import kotlin.time.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant

internal data class LinkedFix(val diagnosis: Diagnosis, val linked: DiagnosisState.Linked)

internal fun SavedCar.fixes(): List<LinkedFix> = diagnoses.mapNotNull { diagnosis -> (diagnosis.state as? DiagnosisState.Linked)?.let { LinkedFix(diagnosis, it) } }

internal fun SavedCar.repairs(trails: List<CodeTrail>, span: TimeSpan): List<HealthRepair> =
    fixes().filter { (_, linked) -> span.mark(linked.fix) != null }
        .sortedByDescending { (_, linked) -> linked.fix.at }
        .map { (diagnosis, linked) -> HealthRepair(span.done(linked.fix), linked.fix.name(), diagnosis.verdict(linked, trails)) }

internal fun DiagnosisState.Linked.isProvedByScans(): Boolean = this is DiagnosisState.Confirmed && proof == FixProof.Scan

internal fun CodeTrail.backAfter(linked: DiagnosisState.Linked): Instant? {
    val provedAt = (linked as? DiagnosisState.Confirmed)?.at ?: return null
    return runs.flatMap(CodeRun::sightings).firstOrNull { it.at > provedAt && it.kinds.any { kind -> kind != CodeKind.Permanent } }?.at
}

internal fun TimeSpan.done(fix: Fix): DoneWhen = when (val source = fix.source) {
    is FixSource.Logged -> source.entry.done
    is FixSource.Told -> DoneWhen.On(date(source.at))
}

internal fun TimeSpan.mark(fix: Fix): RepairMark? {
    val done = done(fix)
    return when (done) {
        is DoneWhen.On -> x(done.day.atTime(NOON).toInstant(zone)).takeIf { done.day in date(from)..date(until) }
        is DoneWhen.About -> x(done.roughly).takeIf { done.roughly in from..until }
    }?.let { RepairMark(it, done) }
}

private val NOON = LocalTime(12, 0)

private fun Fix.name(): RepairName = when (val source = source) {
    is FixSource.Logged -> RepairName.Logged(source.entry.work)
    is FixSource.Told -> RepairName.Kind(kind)
}

private fun Diagnosis.verdict(linked: DiagnosisState.Linked, trails: List<CodeTrail>): FixVerdict = when (linked) {
    is DiagnosisState.Fixed -> if (linked.driverSaysItWorked) FixVerdict.DriverSaysWorked else FixVerdict.TooSoon(scansCheckIt = codes.isNotEmpty())
    is DiagnosisState.Confirmed -> when (linked.proof) {
        FixProof.Scan -> backLater(linked, trails) ?: FixVerdict.StayedAway(codes.sortedBy { it.value })
        FixProof.Driver -> FixVerdict.DriverSaysWorked
    }
    is DiagnosisState.Failed -> when (linked.proof) {
        FixProof.Scan -> FixVerdict.CameBack(linked.codesBack.sortedBy { it.value }, linked.at)
        FixProof.Driver -> FixVerdict.DriverSaysFailed
    }
}

private fun Diagnosis.backLater(linked: DiagnosisState.Confirmed, trails: List<CodeTrail>): FixVerdict.CameBackLater? {
    val back = trails.filter { it.code in codes }.mapNotNull { trail -> trail.backAfter(linked)?.let { trail.code to it } }
    val at = back.minOfOrNull { it.second } ?: return null
    return FixVerdict.CameBackLater(back.filter { it.second == at }.map { it.first }.sortedBy { it.value }, at)
}
