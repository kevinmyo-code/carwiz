package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class CodeRule : DriveRule {
    override val alwaysSays = false
    override val watches = emptySet<LivePid>()
    private val kindsRead = mutableSetOf<CodeKind>()
    private val known = mutableSetOf<DtcCode>()

    override fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert? {
        if (reading !is DriveReading.Codes) return null
        val (firstRead, readBefore) = KINDS.filter { it in reading.found }.partition { it !in kindsRead }
        firstRead.forEach { kind -> known += reading.found.getValue(kind) }
        kindsRead += firstRead
        val fresh = readBefore.flatMap { kind -> reading.found.getValue(kind).map { NewCode(it, kind) } }
            .filter { it.code !in known }
            .distinctBy { it.code }
        if (fresh.isEmpty() || !mayAlert) return null
        known += fresh.map { it.code }
        return DriveAlert.NewCodes(fresh)
    }

    companion object {
        val KINDS = listOf(CodeKind.Stored, CodeKind.Pending)
    }
}
