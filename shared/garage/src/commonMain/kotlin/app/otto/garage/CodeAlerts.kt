package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode

class CodeAlerts {
    private var known: Set<DtcCode>? = null

    fun hear(read: Map<CodeKind, List<DtcCode>>): DriveAlert.NewCodes? {
        val before = known
        val found = WATCHED.flatMap { kind -> read[kind].orEmpty().map { NewCode(it, kind) } }.distinctBy { it.code }
        known = before.orEmpty() + found.map { it.code }
        if (before == null) return null
        return found.filter { it.code !in before }.takeIf { it.isNotEmpty() }?.let(DriveAlert::NewCodes)
    }

    companion object {
        val WATCHED = listOf(CodeKind.Stored, CodeKind.Pending)
    }
}
