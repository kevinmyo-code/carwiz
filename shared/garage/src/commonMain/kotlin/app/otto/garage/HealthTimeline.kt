package app.otto.garage

import app.otto.model.DoneWhen
import app.otto.model.RepairKind
import app.otto.model.ServiceWork
import app.otto.obd.DtcCode
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

data class HealthTimeline(
    val window: HealthWindow,
    val ticks: HealthTicks,
    val headline: HealthHeadline,
    val note: HealthNote,
    val engineLight: List<HealthSpan>,
    val engineLightOnNow: Boolean,
    val codes: List<CodeLane>,
    val scans: List<Double>,
    val repairs: List<HealthRepair>,
    val earlier: List<EarlierCode>,
    val fillsABlock: Boolean,
) {
    val carLanes: List<CodeLane> get() = codes.take(MOST_CAR_LANES)
    val lanesLeftOut: Int get() = codes.size - carLanes.size
    val marks: Set<LaneMark>
        get() = codes.flatMap { lane -> lane.spans.map { it.kind.mark } + lane.repairs.map { LaneMark.Repair } }.toSet()

    companion object {
        const val MONTHS = 6
        const val MOST_CAR_LANES = 3
    }
}

data class HealthWindow(val from: Instant, val until: Instant, val since: Instant?)

data class HealthTick(val at: Double, val date: LocalDate)

sealed interface HealthTicks {
    val ticks: List<HealthTick>

    data class Months(override val ticks: List<HealthTick>) : HealthTicks

    data class Days(override val ticks: List<HealthTick>) : HealthTicks
}

sealed interface HealthHeadline {
    data class NoCodesSince(val since: Instant) : HealthHeadline

    data class CodesOnSince(val count: Int, val since: Instant?) : HealthHeadline

    data object EngineLightOnly : HealthHeadline

    data object Incomplete : HealthHeadline
}

sealed interface HealthNote {
    val at: Instant

    data class AllClear(override val at: Instant) : HealthNote

    data class StillChecking(override val at: Instant, val monitors: MonitorCount) : HealthNote

    data class NoMonitors(override val at: Instant) : HealthNote

    data class CodesFound(override val at: Instant) : HealthNote

    data class EngineLightNoCodes(override val at: Instant) : HealthNote

    data class NotAllRead(override val at: Instant) : HealthNote

    data class Cleared(override val at: Instant, val confirmed: Boolean) : HealthNote
}

enum class LaneMark { Stored, Pending, Repair }

enum class SpanKind(val mark: LaneMark) {
    Stored(LaneMark.Stored),
    Pending(LaneMark.Pending),
}

data class HealthSpan(val from: Double, val until: Double, val firstSeen: Instant, val lastSeen: Instant)

data class CodeSpan(val kind: SpanKind, val span: HealthSpan)

data class RepairMark(val at: Double, val done: DoneWhen)

sealed interface LaneEnd {
    data object OnNow : LaneEnd

    data class Fixed(val done: DoneWhen) : LaneEnd

    data class LastSeen(val at: Instant) : LaneEnd
}

data class CodeLane(val code: DtcCode, val spans: List<CodeSpan>, val repairs: List<RepairMark>, val end: LaneEnd)

data class EarlierCode(val code: DtcCode, val lastSeen: Instant)

sealed interface RepairName {
    data class Logged(val work: ServiceWork) : RepairName

    data class Kind(val kind: RepairKind) : RepairName
}

sealed interface FixVerdict {
    data class StayedAway(val codes: List<DtcCode>) : FixVerdict

    data class CameBack(val codes: List<DtcCode>, val at: Instant) : FixVerdict

    data class CameBackLater(val codes: List<DtcCode>, val at: Instant) : FixVerdict

    data object DriverSaysWorked : FixVerdict

    data object DriverSaysFailed : FixVerdict

    data class TooSoon(val scansCheckIt: Boolean) : FixVerdict
}

data class HealthRepair(val done: DoneWhen, val name: RepairName, val verdict: FixVerdict)
