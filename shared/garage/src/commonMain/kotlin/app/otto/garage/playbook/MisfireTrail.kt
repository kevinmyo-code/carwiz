package app.otto.garage.playbook

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.MisfireSpot
import app.otto.model.ScanHistory
import app.otto.obd.DtcCode
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

val DtcCode.misfireCylinder: Int?
    get() = value.takeIf { it.startsWith(ONE_CYLINDER_MISFIRE) }?.drop(ONE_CYLINDER_MISFIRE.length)?.toIntOrNull()?.takeIf { it in 1..MOST_CYLINDERS }

fun misfireSpot(code: DtcCode, counts: MisfireCounts, history: ScanHistory<DtcCode>?): MisfireSpot? {
    val named = code.misfireCylinder
    val seen = history?.let(::cylinderCodes).orEmpty()
    if (named != null && seen.none { it.code == named }) return MisfireSpot.One(named)
    val counted = MisfireTally.thisDrive(counts)?.misfiring.orEmpty()
    val now = counted.ifEmpty { seen.filter { it.latest == InLatestScan.Present }.map { it.code }.sorted() }.ifEmpty { listOfNotNull(named) }
    if (now.size != 1) return now.takeIf { it.isNotEmpty() }?.let(MisfireSpot::Several)
    val to = now.single()
    val before = seen.filter { it.code != to && movedOn(it, seen.firstOrNull { other -> other.code == to }, history?.last) }
    return before.singleOrNull()?.let { MisfireSpot.Moved(it.code, to) } ?: MisfireSpot.One(to, cameBack = seen.any { it.code == to && it.cameBack != null })
}

private fun cylinderCodes(history: ScanHistory<DtcCode>): List<CodeHistory<Int>> =
    history.codes.mapNotNull { seen -> seen.code.misfireCylinder?.let(seen::withCode) }

private fun movedOn(from: CodeHistory<Int>, to: CodeHistory<Int>?, lastScan: Instant?): Boolean {
    if (from.latest == InLatestScan.Present) return true
    val recent = lastScan != null && lastScan - from.lastSeen <= SAME_REPAIR
    return recent && (to == null || (to.cameBack ?: to.firstSeen) > from.lastSeen)
}

private const val ONE_CYLINDER_MISFIRE = "P03"
private const val MOST_CYLINDERS = 12
private val SAME_REPAIR = 14.days
