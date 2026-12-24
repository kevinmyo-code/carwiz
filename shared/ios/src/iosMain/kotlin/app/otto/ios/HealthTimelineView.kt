package app.otto.ios

import app.otto.garage.CodeLane
import app.otto.garage.CodeSpan
import app.otto.garage.EarlierCode
import app.otto.garage.FixVerdict
import app.otto.garage.HealthHeadline
import app.otto.garage.HealthNote
import app.otto.garage.HealthRepair
import app.otto.garage.HealthSpan
import app.otto.garage.HealthTicks
import app.otto.garage.HealthTimeline
import app.otto.garage.LaneEnd
import app.otto.garage.LaneMark
import app.otto.garage.RepairName
import app.otto.garage.SavedCar
import app.otto.garage.healthTimeline
import app.otto.garage.shown
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number

class HealthTimelineView internal constructor(
    val windowFromSeconds: Double,
    val savedSinceSeconds: Double?,
    val headline: HealthHeadlineView,
    val note: HealthNoteView,
    val engineLight: List<HealthSpanView>,
    val engineLightOnNow: Boolean,
    val lanes: List<CodeLaneView>,
    val lanesOnCar: Int,
    val marks: List<LaneMarkView>,
    val scans: List<Double>,
    val ticks: List<HealthTickView>,
    val ticksAreDays: Boolean,
    val repairs: List<HealthRepairView>,
    val earlier: List<EarlierCodeView>,
    val fillsABlock: Boolean,
)

sealed class HealthHeadlineView

class NoCodesHeadlineView internal constructor(val sinceSeconds: Double) : HealthHeadlineView()

class CodesOnHeadlineView internal constructor(val count: Int, val sinceSeconds: Double?) : HealthHeadlineView()

object EngineLightHeadlineView : HealthHeadlineView()

object IncompleteHeadlineView : HealthHeadlineView()

sealed class HealthNoteView(val atSeconds: Double)

class AllClearNoteView internal constructor(atSeconds: Double) : HealthNoteView(atSeconds)

class StillCheckingNoteView internal constructor(atSeconds: Double, val ready: Int, val supported: Int) : HealthNoteView(atSeconds)

class NoMonitorsNoteView internal constructor(atSeconds: Double) : HealthNoteView(atSeconds)

class CodesFoundNoteView internal constructor(atSeconds: Double) : HealthNoteView(atSeconds)

class EngineLightNoteView internal constructor(atSeconds: Double) : HealthNoteView(atSeconds)

class NotAllReadNoteView internal constructor(atSeconds: Double) : HealthNoteView(atSeconds)

class ClearedNoteView internal constructor(atSeconds: Double, val confirmed: Boolean) : HealthNoteView(atSeconds)

enum class LaneMarkView { Stored, Pending, Repair }

class HealthSpanView internal constructor(val start: Double, val end: Double, val firstSeenSeconds: Double, val lastSeenSeconds: Double)

class CodeSpanView internal constructor(val mark: LaneMarkView, val span: HealthSpanView)

class RepairMarkView internal constructor(val at: Double, val done: DoneView)

sealed class LaneEndView

object OnNowEndView : LaneEndView()

class FixedEndView internal constructor(val done: DoneView) : LaneEndView()

class LastSeenEndView internal constructor(val atSeconds: Double) : LaneEndView()

class CodeLaneView internal constructor(
    val code: String,
    val meaning: CodeMeaningView,
    val spans: List<CodeSpanView>,
    val repairs: List<RepairMarkView>,
    val end: LaneEndView,
)

class HealthTickView internal constructor(val at: Double, val year: Int, val month: Int, val dayOfMonth: Int)

sealed class FixVerdictView

class StayedAwayView internal constructor(val codes: List<String>) : FixVerdictView()

class CameBackView internal constructor(val codes: List<String>, val atSeconds: Double) : FixVerdictView()

class CameBackLaterView internal constructor(val codes: List<String>, val atSeconds: Double) : FixVerdictView()

object DriverSaysWorkedView : FixVerdictView()

object DriverSaysFailedView : FixVerdictView()

class TooSoonView internal constructor(val scansCheckIt: Boolean) : FixVerdictView()

class HealthRepairView internal constructor(val done: DoneView, val work: WorkView?, val verdict: FixVerdictView)

class EarlierCodeView internal constructor(val code: String, val meaning: CodeMeaningView, val lastSeenSeconds: Double)

internal fun healthTimelineView(car: SavedCar, now: Instant): HealthTimelineView? =
    car.healthTimeline(now, TimeZone.currentSystemDefault())?.let { timelineView(it, car.details.make) }

internal fun timelineView(timeline: HealthTimeline, make: String?): HealthTimelineView = HealthTimelineView(
    windowFromSeconds = epochSeconds(timeline.window.from),
    savedSinceSeconds = timeline.window.since?.let(::epochSeconds),
    headline = headlineView(timeline.headline),
    note = noteView(timeline.note),
    engineLight = timeline.engineLight.map(::spanView),
    engineLightOnNow = timeline.engineLightOnNow,
    lanes = timeline.codes.map { laneView(it, make) },
    lanesOnCar = timeline.carLanes.size,
    marks = timeline.marks.sorted().map(::markView),
    scans = timeline.scans,
    ticks = timeline.ticks.ticks.map { HealthTickView(it.at, it.date.year, it.date.month.number, it.date.day) },
    ticksAreDays = timeline.ticks is HealthTicks.Days,
    repairs = timeline.repairs.map(::repairView),
    earlier = timeline.earlier.map { earlierView(it, make) },
    fillsABlock = timeline.fillsABlock,
)

private fun headlineView(headline: HealthHeadline): HealthHeadlineView = when (headline) {
    is HealthHeadline.NoCodesSince -> NoCodesHeadlineView(epochSeconds(headline.since))
    is HealthHeadline.CodesOnSince -> CodesOnHeadlineView(headline.count, headline.since?.let(::epochSeconds))
    HealthHeadline.EngineLightOnly -> EngineLightHeadlineView
    HealthHeadline.Incomplete -> IncompleteHeadlineView
}

private fun noteView(note: HealthNote): HealthNoteView {
    val at = epochSeconds(note.at)
    return when (note) {
        is HealthNote.AllClear -> AllClearNoteView(at)
        is HealthNote.StillChecking -> StillCheckingNoteView(at, note.monitors.complete, note.monitors.supported)
        is HealthNote.NoMonitors -> NoMonitorsNoteView(at)
        is HealthNote.CodesFound -> CodesFoundNoteView(at)
        is HealthNote.EngineLightNoCodes -> EngineLightNoteView(at)
        is HealthNote.NotAllRead -> NotAllReadNoteView(at)
        is HealthNote.Cleared -> ClearedNoteView(at, note.confirmed)
    }
}

private fun spanView(span: HealthSpan): HealthSpanView = HealthSpanView(span.from, span.until, epochSeconds(span.firstSeen), epochSeconds(span.lastSeen))

private fun codeSpanView(span: CodeSpan): CodeSpanView = CodeSpanView(markView(span.kind.mark), spanView(span.span))

private fun markView(mark: LaneMark): LaneMarkView = when (mark) {
    LaneMark.Stored -> LaneMarkView.Stored
    LaneMark.Pending -> LaneMarkView.Pending
    LaneMark.Repair -> LaneMarkView.Repair
}

private fun laneView(lane: CodeLane, make: String?): CodeLaneView = CodeLaneView(
    lane.code.value,
    codeMeaningView(lane.code, make),
    lane.spans.map(::codeSpanView),
    lane.repairs.map { RepairMarkView(it.at, doneView(it.done)) },
    endView(lane.end),
)

private fun endView(end: LaneEnd): LaneEndView = when (end) {
    LaneEnd.OnNow -> OnNowEndView
    is LaneEnd.Fixed -> FixedEndView(doneView(end.done))
    is LaneEnd.LastSeen -> LastSeenEndView(epochSeconds(end.at))
}

private fun repairView(repair: HealthRepair): HealthRepairView = HealthRepairView(doneView(repair.done), repairWork(repair.name), verdictView(repair.verdict))

private fun repairWork(name: RepairName): WorkView? = when (name) {
    is RepairName.Logged -> workView(name.work)
    is RepairName.Kind -> if (name.kind == RepairKind.Other) null else DescribedWorkView(name.kind.shown)
}

private fun verdictView(verdict: FixVerdict): FixVerdictView = when (verdict) {
    is FixVerdict.StayedAway -> StayedAwayView(values(verdict.codes))
    is FixVerdict.CameBack -> CameBackView(values(verdict.codes), epochSeconds(verdict.at))
    is FixVerdict.CameBackLater -> CameBackLaterView(values(verdict.codes), epochSeconds(verdict.at))
    FixVerdict.DriverSaysWorked -> DriverSaysWorkedView
    FixVerdict.DriverSaysFailed -> DriverSaysFailedView
    is FixVerdict.TooSoon -> TooSoonView(verdict.scansCheckIt)
}

private fun values(codes: List<DtcCode>): List<String> = codes.map { it.value }

private fun earlierView(earlier: EarlierCode, make: String?): EarlierCodeView = EarlierCodeView(earlier.code.value, codeMeaningView(earlier.code, make), epochSeconds(earlier.lastSeen))
