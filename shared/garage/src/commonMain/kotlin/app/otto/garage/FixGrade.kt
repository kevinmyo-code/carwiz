package app.otto.garage

import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

enum class FixGrade(val wire: String) {
    Gold("gold"),
    Silver("silver"),
    Bronze("bronze"),
    SetAside("set_aside"),
}

object OtherRepair {
    val NEAR_THE_FIX = 7.days
}

internal fun Diagnosis.grade(log: List<ServiceEntry>): FixGrade? {
    val proven = proven() ?: return null
    return if (otherRepairExplainsIt(log)) FixGrade.SetAside else proven
}

private fun Diagnosis.proven(): FixGrade? = when (val state = state) {
    DiagnosisState.Open -> null
    is DiagnosisState.Fixed -> FixGrade.Bronze.takeIf { state.driverSaysItWorked }
    is DiagnosisState.Confirmed -> when (state.proof) {
        FixProof.Scan -> if (state.monitorsFinished) FixGrade.Gold else FixGrade.Silver
        FixProof.Driver -> if (codes.isEmpty() && state.at - state.fix.at >= FixCheck.CLEAN_FOR) FixGrade.Silver else FixGrade.Bronze
    }
    is DiagnosisState.Failed -> when (state.proof) {
        FixProof.Scan -> FixGrade.Gold
        FixProof.Driver -> if (state.scansStayClean) FixGrade.SetAside else FixGrade.Bronze
    }
}

private fun Diagnosis.otherRepairExplainsIt(log: List<ServiceEntry>): Boolean {
    val linked = state as? DiagnosisState.Linked ?: return false
    val resultAt = linked.resultAt() ?: return false
    val own = (linked.fix.source as? FixSource.Logged)?.let { source -> log.firstOrNull(source.entry::savesAs) }
    val others = if (own == null) log else log - own
    return others.any { it.couldCure() && it.done.roughly <= resultAt && (it.done.roughly - linked.fix.at).absoluteValue <= OtherRepair.NEAR_THE_FIX }
}

private fun DiagnosisState.Linked.resultAt(): Instant? = when (this) {
    is DiagnosisState.Fixed -> answer?.at
    is DiagnosisState.Judged -> at
}

private fun ServiceEntry.couldCure(): Boolean = when (val work = work) {
    is ServiceWork.Described -> true
    is ServiceWork.Listed -> work.item.canCureAnEngineProblem
}
