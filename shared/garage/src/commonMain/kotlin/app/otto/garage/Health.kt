package app.otto.garage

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
    data class Trouble(val at: Instant, val engineLightOn: Boolean, val activeCodes: Int) : Health
    data class Incomplete(val at: Instant) : Health
}

data class ActiveCode(val code: DtcCode, val kinds: Set<CodeKind>)

data class CodeSighting(val code: DtcCode, val firstSeen: Instant, val lastSeen: Instant)

data class MonitorCount(val complete: Int, val supported: Int)

fun SavedCar.health(): Health {
    val last = scans.lastOrNull() ?: return Health.NotScanned
    val reads = last.reads
    val active = reads.activeCodes().size
    val engineLightOn = (reads.readiness as? Reading.Read)?.value?.checkEngineLightOn == true
    return when {
        active > 0 || engineLightOn -> Health.Trouble(last.at, engineLightOn, active)
        reads.stored is Reading.Read && reads.pending is Reading.Read && reads.readiness is Reading.Read -> Health.Clear(last.at)
        else -> Health.Incomplete(last.at)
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

fun SavedCar.codeHistory(): List<CodeSighting> {
    val sightings = linkedMapOf<DtcCode, CodeSighting>()
    for (scan in scans) {
        for (active in scan.reads.activeCodes()) {
            val earlier = sightings[active.code]
            sightings[active.code] = CodeSighting(active.code, earlier?.firstSeen ?: scan.at, scan.at)
        }
    }
    return sightings.values.sortedByDescending { it.lastSeen }
}

fun Readiness.monitorCount(): MonitorCount =
    MonitorCount(complete = monitors.values.count { it == MonitorState.Complete }, supported = monitors.size)

private fun CarScan.codeReads(): List<Pair<CodeKind, Reading<List<DtcCode>>>> =
    listOf(CodeKind.Stored to stored, CodeKind.Pending to pending, CodeKind.Permanent to permanent)
