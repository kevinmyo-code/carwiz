package app.otto.garage

import app.otto.model.RepairKind
import app.otto.model.ServiceDue
import app.otto.obd.DtcCode
import kotlin.time.Instant

sealed interface OttosTake {
    data object NeedsScan : OttosTake

    data object AllClear : OttosTake

    data object StillChecking : OttosTake

    data class Steps(val steps: List<TakeStep>) : OttosTake {
        init {
            require(steps.size in 1..MOST_STEPS) { "a take has one to $MOST_STEPS steps" }
        }
    }

    companion object {
        const val MOST_STEPS = 3
    }
}

sealed interface TakeStep {
    data class CodeCameBack(val codes: List<DtcCode>, val fix: RepairKind?) : TakeStep

    data class FixFirst(val codes: List<DtcCode>, val first: RepairKind, val then: RepairKind?) : TakeStep

    data class ServiceOverdue(val due: ServiceDue.Overdue) : TakeStep

    data class UnexplainedCode(val codes: List<DtcCode>) : TakeStep

    data class ConfirmFix(val codes: List<DtcCode>, val fix: RepairKind?) : TakeStep

    data class OpenIssue(val text: String) : TakeStep

    data class ServiceSoon(val due: ServiceDue) : TakeStep
}

fun SavedCar.ottosTake(now: Instant, openIssues: List<String>): OttosTake {
    val onNow = scans.lastOrNull()?.reads?.activeCodes()?.map { it.code }?.toSet().orEmpty()
    val onCard = repairToTap(now)?.diagnosis
    val diagnosed = newestPerCode().mapNotNull { diagnosis -> diagnosis.step(onNow)?.let { diagnosis to it } }
    val explained = diagnosed.flatMap { (diagnosis) -> diagnosis.codes }.toSet()
    val unexplained = onNow.filterNot { it in explained }.sortedBy { it.value }
    val due = serviceDue(now).mostUrgentFirst()
    val steps = diagnosed.filterNot { (diagnosis) -> diagnosis === onCard }.map { (_, step) -> step } +
        due.filterIsInstance<ServiceDue.Overdue>().map(TakeStep::ServiceOverdue) +
        listOfNotNull(unexplained.takeIf { it.isNotEmpty() }?.let(TakeStep::UnexplainedCode)) +
        openIssues.map(TakeStep::OpenIssue) +
        listOfNotNull(due.firstOrNull { it is ServiceDue.DueSoon || it is ServiceDue.NotDue }?.let(TakeStep::ServiceSoon))
    val ranked = steps.sortedBy(::rank).take(OttosTake.MOST_STEPS)
    if (ranked.isNotEmpty()) return OttosTake.Steps(ranked)
    return when (health()) {
        is Health.Clear -> OttosTake.AllClear
        is Health.NoMonitors, is Health.StillChecking -> OttosTake.StillChecking
        Health.NotScanned, is Health.Incomplete, is Health.Trouble -> OttosTake.NeedsScan
    }
}

private fun SavedCar.newestPerCode(): List<Diagnosis> {
    val coded = diagnoses.filter { it.codes.isNotEmpty() }
    return coded.withIndex().filter { (at, diagnosis) -> coded.drop(at + 1).none { later -> later.codes.any(diagnosis.codes::contains) } }.map { it.value }.reversed()
}

private fun Diagnosis.step(onNow: Set<DtcCode>): TakeStep? {
    val shown = codes.sortedBy { it.value }
    return when (val state = state) {
        DiagnosisState.Open -> named(kinds).takeIf { it.isNotEmpty() && codes.any(onNow::contains) }?.let { TakeStep.FixFirst(shown, it.first(), it.getOrNull(1)) }
        is DiagnosisState.Fixed -> TakeStep.ConfirmFix(shown, named(state.fix.kind))
        is DiagnosisState.Failed -> state.codesBack.filter(onNow::contains).sortedBy { it.value }.takeIf { it.isNotEmpty() }?.let { TakeStep.CodeCameBack(it, named(state.fix.kind)) }
        is DiagnosisState.Confirmed -> null
    }
}

private fun named(kinds: List<RepairKind>): List<RepairKind> = kinds.filterNot { it == RepairKind.Other }

private fun named(kind: RepairKind): RepairKind? = kind.takeUnless { it == RepairKind.Other }

private fun rank(step: TakeStep): Int = when (step) {
    is TakeStep.CodeCameBack -> 0
    is TakeStep.FixFirst -> 1
    is TakeStep.ServiceOverdue -> 2
    is TakeStep.UnexplainedCode -> 3
    is TakeStep.ConfirmFix -> 4
    is TakeStep.OpenIssue -> 5
    is TakeStep.ServiceSoon -> 6
}
