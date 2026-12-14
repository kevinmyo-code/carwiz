package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class CodeRule : DriveRule {
    override val alwaysSays = false
    override val watches = emptySet<LivePid>()
    private var known: Set<DtcCode>? = null

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? {
        if (reading !is DriveReading.Codes) return null
        val found = KINDS.flatMap { kind -> reading.found[kind].orEmpty().map { NewCode(it, kind) } }.distinctBy { it.code }
        val before = known
        if (before == null) {
            known = found.map { it.code }.toSet()
            return null
        }
        val fresh = found.filter { it.code !in before }
        if (fresh.isEmpty() || !mayAlert) return null
        known = before + fresh.map { it.code }
        return DriveAlert.NewCodes(fresh)
    }

    companion object {
        val KINDS = listOf(CodeKind.Stored, CodeKind.Pending)
    }
}
