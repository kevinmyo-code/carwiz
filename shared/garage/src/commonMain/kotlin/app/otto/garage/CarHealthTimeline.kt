package app.otto.garage

import app.otto.model.InLatestScan
import app.otto.obd.CodeKind
import app.otto.obd.Reading
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

fun SavedCar.healthTimeline(now: Instant, zone: TimeZone): HealthTimeline? {
    if (scans.isEmpty()) return null
    val span = TimeSpan.over(scans.first().at, maxOf(now, scans.last().at), zone)
    val trails = codeTrails(scans, clears).sortedWith(compareByDescending(CodeTrail::lastSeen).thenBy { it.code.value })
    val (inWindow, earlier) = trails.partition { it.lastSeen >= span.from }
    return HealthTimeline(
        window = HealthWindow(span.from, span.until, since = scans.first().at.takeIf { it > span.sixMonthsAgo }),
        ticks = span.ticks(),
        headline = headline(trails),
        note = note(),
        engineLight = engineLightRuns().mapNotNull { (first, last) -> span.drawn(first, last) },
        engineLightOnNow = scans.mapNotNull { it.engineLight() }.lastOrNull() == true,
        codes = inWindow.map { lane(it, span) },
        scans = scans.map(Scan::at).filter { it >= span.from }.map(span::x),
        repairs = repairs(trails, span),
        earlier = earlier.map { EarlierCode(it.code, it.lastSeen) },
        fillsABlock = trails.isNotEmpty() || scans.size > 1,
    )
}

internal class TimeSpan private constructor(val from: Instant, val until: Instant, val sixMonthsAgo: Instant, val zone: TimeZone) {
    fun x(at: Instant): Double = ((at - from) / (until - from)).coerceIn(0.0, 1.0)

    fun drawn(first: Instant, last: Instant): HealthSpan? = if (last < from) null else HealthSpan(x(first), x(last), first, last)

    fun date(at: Instant): LocalDate = at.toLocalDateTime(zone).date

    fun ticks(): HealthTicks {
        if (until - from >= MONTHLY_FROM) return HealthTicks.Months(monthStarts().map { HealthTick(x(it.atStartOfDayIn(zone)), it) })
        return HealthTicks.Days(listOf(0.0, MIDDLE, 1.0).map { HealthTick(it, date(from + (until - from) * it)) })
    }

    private fun monthStarts(): List<LocalDate> {
        val first = date(from).let { LocalDate(it.year, it.month, 1) }
        return generateSequence(first) { it.plus(1, DateTimeUnit.MONTH) }.takeWhile { it <= date(until) }.filter { it.atStartOfDayIn(zone) >= from }.toList()
    }

    companion object {
        private val NARROWEST = 14.days
        private val MONTHLY_FROM = 90.days
        private const val MIDDLE = 0.5

        fun over(firstScan: Instant, until: Instant, zone: TimeZone): TimeSpan {
            val sixMonthsAgo = until.minus(DatePeriod(months = HealthTimeline.MONTHS), zone)
            return TimeSpan(minOf(maxOf(firstScan, sixMonthsAgo), until - NARROWEST), until, sixMonthsAgo, zone)
        }
    }
}

private fun SavedCar.headline(trails: List<CodeTrail>): HealthHeadline = when (val health = health()) {
    is Health.Trouble -> if (health.activeCodes == 0) HealthHeadline.EngineLightOnly else HealthHeadline.CodesOnSince(health.activeCodes, oldestStillOn(trails))
    is Health.Clear, is Health.NoMonitors, is Health.StillChecking -> noCodesSince()?.let(HealthHeadline::NoCodesSince) ?: HealthHeadline.Incomplete
    is Health.Incomplete, Health.NotScanned -> HealthHeadline.Incomplete
}

private fun SavedCar.oldestStillOn(trails: List<CodeTrail>): Instant? {
    val lastScan = scans.last().at
    return trails.flatMap(CodeTrail::runs).filter { run -> run.sightings.any { it.at == lastScan } }.minOfOrNull(CodeRun::firstSeen)
}

private fun SavedCar.noCodesSince(): Instant? {
    val clear = lastClear
    val clean = scans.filter { clear == null || it.at > clear.at }.takeLastWhile(Scan::foundNothing)
    return clean.firstOrNull()?.at ?: clear?.takeIf { it.end == ClearEnd.Cleared }?.at
}

private fun Scan.foundNothing(): Boolean =
    reads.stored is Reading.Read && reads.pending is Reading.Read && reads.activeCodeCount() == 0 && engineLight() != true

private fun Scan.engineLight(): Boolean? = (reads.readiness as? Reading.Read)?.value?.checkEngineLightOn

private fun SavedCar.note(): HealthNote {
    val last = scans.last()
    lastClear?.takeIf { it.at > last.at }?.let { return HealthNote.Cleared(it.at, confirmed = it.end == ClearEnd.Cleared) }
    return when (val health = health()) {
        is Health.Clear -> HealthNote.AllClear(last.at)
        is Health.NoMonitors -> HealthNote.NoMonitors(last.at)
        is Health.StillChecking -> HealthNote.StillChecking(last.at, health.monitors)
        is Health.Trouble -> when {
            health.activeCodes > 0 -> HealthNote.CodesFound(last.at)
            last.reads.stored is Reading.Read && last.reads.pending is Reading.Read -> HealthNote.EngineLightNoCodes(last.at)
            else -> HealthNote.NotAllRead(last.at)
        }
        is Health.Incomplete, Health.NotScanned -> HealthNote.NotAllRead(last.at)
    }
}

private fun SavedCar.engineLightRuns(): List<Pair<Instant, Instant>> {
    val reads = scans.mapNotNull { scan -> scan.engineLight()?.let { scan.at to it } }
    val lit = reads.indices.filter { reads[it].second }
    val starts = lit.filter { it - 1 !in lit }
    val ends = lit.filter { it + 1 !in lit }
    return starts.zip(ends) { start, end -> reads[start].first to reads[end].first }
}

private fun SavedCar.lane(trail: CodeTrail, span: TimeSpan): CodeLane = CodeLane(
    trail.code,
    trail.runs.flatMap(CodeRun::stretches).mapNotNull { (kind, first, last) -> span.drawn(first, last)?.let { CodeSpan(kind, it) } },
    fixes().filter { (diagnosis) -> trail.code in diagnosis.codes }.mapNotNull { (_, linked) -> span.mark(linked.fix) }.sortedBy(RepairMark::at),
    laneEnd(trail, span),
)

private fun SavedCar.laneEnd(trail: CodeTrail, span: TimeSpan): LaneEnd {
    if (trail.latest == InLatestScan.Present) return LaneEnd.OnNow
    val fix = fixes().filter { (diagnosis, linked) -> trail.code in diagnosis.codes && linked.isProvedByScans() && trail.backAfter(linked) == null }
        .maxByOrNull { (_, linked) -> linked.fix.at }?.linked?.fix
    return fix?.let { LaneEnd.Fixed(span.done(it)) } ?: LaneEnd.LastSeen(trail.lastSeen)
}

private data class Stretch(val kind: SpanKind, val first: Instant, val last: Instant)

private fun CodeRun.stretches(): List<Stretch> {
    val points = sightings.map { Stretch(it.kind(), it.at, it.at) }
    val between = points.zipWithNext { a, b -> Stretch(if (a.kind == b.kind) a.kind else SpanKind.Pending, a.first, b.first) }
    val ordered = listOf(points.first()) + points.drop(1).zip(between).flatMap { (point, gap) -> listOf(gap, point) }
    return ordered.fold(emptyList()) { joined, next ->
        val last = joined.lastOrNull()
        if (last?.kind == next.kind) joined.dropLast(1) + last.copy(last = next.last) else joined + next
    }
}

private fun Sighting.kind(): SpanKind = if (standsAs == setOf(CodeKind.Pending)) SpanKind.Pending else SpanKind.Stored
