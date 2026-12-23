package app.otto.garage

import app.otto.obd.BmwFaults
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.MonitorState
import app.otto.obd.Readiness
import app.otto.obd.Reading
import kotlin.time.Instant

sealed interface Health {
    data object NotScanned : Health
    data class Clear(val at: Instant) : Health
    data class NoMonitors(val at: Instant) : Health
    data class StillChecking(val at: Instant, val monitors: MonitorCount) : Health
    data class Trouble(val at: Instant, val engineLightOn: Boolean, val activeCodes: Int) : Health
    data class Incomplete(val at: Instant) : Health
}

data class ActiveCode(val code: DtcCode, val kinds: Set<CodeKind>)

data class CodesNotRead(val kind: CodeKind, val why: Reading.NotRead)

data class MonitorCount(val complete: Int, val supported: Int) {
    val enoughToJudge: Boolean get() = supported - complete <= NOT_READY_ALLOWED

    private companion object {
        const val NOT_READY_ALLOWED = 1
    }
}

fun SavedCar.health(): Health {
    val last = scans.lastOrNull() ?: return Health.NotScanned
    val reads = last.reads
    val active = reads.activeCodeCount()
    val readiness = (reads.readiness as? Reading.Read)?.value
    val engineLightOn = readiness?.checkEngineLightOn == true
    val monitors = readiness?.monitorCount()
    return when {
        active > 0 || engineLightOn -> Health.Trouble(last.at, engineLightOn, active)
        reads.stored !is Reading.Read || reads.pending !is Reading.Read || monitors == null -> Health.Incomplete(last.at)
        monitors.supported == 0 -> Health.NoMonitors(last.at)
        monitors.enoughToJudge -> Health.Clear(last.at)
        else -> Health.StillChecking(last.at, monitors)
    }
}

fun CarScan.activeCodes(): List<ActiveCode> {
    val kinds = linkedMapOf<DtcCode, MutableSet<CodeKind>>()
    for ((kind, reading) in codeReads()) {
        val read = reading as? Reading.Read ?: continue
        read.value.forEach { kinds.getOrPut(it) { mutableSetOf() } += kind }
    }
    return kinds.map { (code, seenAs) -> ActiveCode(code, seenAs) }
}

fun CarScan.codesNotRead(): List<CodesNotRead> = codeReads().mapNotNull { (kind, reading) -> (reading as? Reading.NotRead)?.let { CodesNotRead(kind, it) } }

fun noCodes(active: List<ActiveCode>, notRead: List<CodesNotRead>): Boolean = active.isEmpty() && notRead.none { it.kind != CodeKind.Permanent }

fun CarScan.activeCodeCount(): Int = activeCodes().size + bmwEngineCodeCount()

private fun CarScan.bmwEngineCodeCount(): Int = ((bmwEngine as? Reading.Read)?.value as? BmwFaults.Read)?.faults?.size ?: 0

fun Readiness.monitorCount(): MonitorCount =
    MonitorCount(complete = monitors.values.count { it == MonitorState.Complete }, supported = monitors.size)

fun MonitorCount.litTicks(ticks: Int): Int = when {
    supported == 0 || complete == 0 -> 0
    complete >= supported -> ticks
    else -> (complete * ticks / supported).coerceIn(1, ticks - 1)
}

internal fun CarScan.codeReads(): List<Pair<CodeKind, Reading<List<DtcCode>>>> =
    listOf(CodeKind.Stored to stored, CodeKind.Pending to pending, CodeKind.Permanent to permanent)
