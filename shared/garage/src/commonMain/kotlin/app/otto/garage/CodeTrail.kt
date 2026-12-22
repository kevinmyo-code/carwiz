package app.otto.garage

import app.otto.model.InLatestScan
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Reading
import kotlin.time.Instant

internal data class Sighting(val at: Instant, val kinds: Set<CodeKind>, val standsAs: Set<CodeKind>)

internal data class CodeRun(val sightings: List<Sighting>, val latest: InLatestScan, private val standsAs: Set<CodeKind>, private val monitorsWhenSeen: Int?) {
    val firstSeen: Instant get() = sightings.first().at
    val lastSeen: Instant get() = sightings.last().at
    val gone: Boolean get() = latest is InLatestScan.NotPresent

    fun seen(look: CodeLook, kinds: Set<CodeKind>): CodeRun {
        val standsNow = standsAs - look.read + kinds
        return CodeRun(sightings + Sighting(look.at, kinds, standsNow), InLatestScan.Present, standsNow, look.monitorsComplete)
    }

    fun missing(look: CodeLook): CodeRun {
        val stillUnread = standsAs - look.read
        val latest = if (stillUnread.isEmpty()) InLatestScan.NotPresent(since = look.at, monitorsReset(look)) else InLatestScan.NotChecked
        return copy(latest = latest, standsAs = stillUnread)
    }

    private fun monitorsReset(look: CodeLook): Boolean {
        val before = monitorsWhenSeen ?: return false
        val after = look.monitorsComplete ?: return false
        return after < before
    }

    companion object {
        fun starting(look: CodeLook, kinds: Set<CodeKind>) = CodeRun(emptyList(), InLatestScan.Present, emptySet(), null).seen(look, kinds)
    }
}

internal class CodeLook(val at: Instant, val read: Set<CodeKind>, val monitorsComplete: Int? = null)

internal data class CodeTrail(val code: DtcCode, val runs: List<CodeRun>) {
    val firstSeen: Instant get() = runs.first().firstSeen
    val lastSeen: Instant get() = runs.last().lastSeen
    val latest: InLatestScan get() = runs.last().latest

    fun seen(look: CodeLook, kinds: Set<CodeKind>): CodeTrail {
        val last = runs.lastOrNull()?.takeUnless { it.gone } ?: return copy(runs = runs + CodeRun.starting(look, kinds))
        return copy(runs = runs.dropLast(1) + last.seen(look, kinds))
    }

    fun missing(look: CodeLook): CodeTrail {
        val last = runs.last()
        return if (last.gone) this else copy(runs = runs.dropLast(1) + last.missing(look))
    }
}

internal fun codeTrails(scans: List<Scan>, clears: List<CodeClear> = emptyList()): List<CodeTrail> {
    val trails = linkedMapOf<DtcCode, CodeTrail>()
    fun see(code: DtcCode, look: CodeLook, kinds: Set<CodeKind>) {
        trails[code] = (trails[code] ?: CodeTrail(code, emptyList())).seen(look, kinds)
    }

    fun follow(scan: Scan) {
        val look = CodeLook(scan.at, scan.reads.kindsRead(), scan.reads.monitorsComplete())
        val seen = scan.reads.activeCodes()
        val codes = seen.map { it.code }.toSet()
        trails.entries.filter { it.key !in codes }.forEach { it.setValue(it.value.missing(look)) }
        seen.forEach { see(it.code, look, it.kinds) }
    }

    fun follow(clear: CodeClear) = clear.before.distinct().forEach { code ->
        see(code, CodeLook(clear.at, setOf(CodeKind.Stored)), setOf(CodeKind.Stored))
        trails[code] = trails.getValue(code).missing(CodeLook(clear.at, KINDS_A_CLEAR_ERASES))
    }

    val steps = scans.map { it.at to { follow(it) } } + clears.filter { it.end == ClearEnd.Cleared }.map { it.at to { follow(it) } }
    steps.sortedBy { (at) -> at }.forEach { (_, step) -> step() }
    return trails.values.toList()
}

private val KINDS_A_CLEAR_ERASES = setOf(CodeKind.Stored, CodeKind.Pending)

private fun CarScan.kindsRead(): Set<CodeKind> = codeReads().filter { it.second is Reading.Read }.map { it.first }.toSet()

private fun CarScan.monitorsComplete(): Int? = (readiness as? Reading.Read)?.value?.monitorCount()?.complete
