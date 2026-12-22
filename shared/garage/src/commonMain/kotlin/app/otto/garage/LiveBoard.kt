package app.otto.garage

import app.otto.model.LiveFreshness
import app.otto.model.Units
import app.otto.model.rounded
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.obd.ShownUnit
import kotlin.time.ComparableTimeMark

sealed interface BoardStatus {
    data object Starting : BoardStatus
    data object NoAdapter : BoardStatus
    data object CarSilent : BoardStatus
    data object NothingSupported : BoardStatus
    data class Reading(val values: Int, val place: AdapterPlace = AdapterPlace.PickedCar) : BoardStatus
}

data class TracePoint(val x: Double, val y: Double?)

data class ValueStats(val low: String, val high: String, val average: String)

data class LiveValue(val pid: LivePid, val name: String, val unit: String, val newest: String?, val stats: ValueStats?, val trace: List<TracePoint>)

data class LiveBoard(val status: BoardStatus, val values: List<LiveValue>) {
    fun focus(chosen: LivePid?): LiveValue? =
        values.firstOrNull { it.pid == chosen } ?: values.firstOrNull { it.pid == LivePid.EngineSpeed } ?: values.firstOrNull()

    fun others(chosen: LivePid?): List<LiveValue> = focus(chosen).let { focus -> values.filter { it != focus } }

    companion object {
        val Starting = LiveBoard(BoardStatus.Starting, emptyList())

        fun of(live: CallLive, now: ComparableTimeMark, units: Units, place: AdapterPlace = AdapterPlace.PickedCar): LiveBoard = LiveBoard(
            status(live.status, place),
            live.samples.entries.sortedBy { it.key.ordinal }.map { (pid, samples) ->
                val value = value(pid, pid.shortLabelIn(live.oxygenSensors), pid.unit.shownIn(units), samples.filter { now - it.at <= LiveRecorder.KEEP_FOR }, now)
                val current = live.status is LiveStatus.Sampling && samples.lastOrNull()?.let { LiveFreshness.isFresh(now - it.at, live.sweepTook) } == true
                if (current) value else value.copy(newest = null)
            },
        )
    }
}

private const val FLAT = 0.5

private fun status(status: LiveStatus, place: AdapterPlace): BoardStatus = when (status) {
    LiveStatus.Off, LiveStatus.Asking -> BoardStatus.Starting
    LiveStatus.NoAdapter -> BoardStatus.NoAdapter
    is LiveStatus.CarSilent -> BoardStatus.CarSilent
    LiveStatus.NothingSupported -> BoardStatus.NothingSupported
    is LiveStatus.Sampling -> BoardStatus.Reading(status.supported.size, place)
}

private fun value(pid: LivePid, label: String, shown: ShownUnit, samples: List<LiveSample>, now: ComparableTimeMark): LiveValue {
    val values = samples.map { (it.reading as? Reading.Read)?.value?.let(shown::of) }
    val read = values.filterNotNull()
    val range = read.minOrNull()?.let { it..read.max() }
    fun figure(value: Double) = value.rounded(shown.decimals, shown.signed, grouped = true)
    return LiveValue(
        pid = pid,
        name = label.replaceFirstChar { it.uppercase() },
        unit = shown.short,
        newest = values.lastOrNull()?.let(::figure),
        stats = range?.let { ValueStats(figure(it.start), figure(it.endInclusive), figure(read.average())) },
        trace = samples.zip(values) { sample, value -> TracePoint(1 - (now - sample.at) / LiveRecorder.KEEP_FOR, value?.let { range?.place(it) }) },
    )
}

private fun ClosedFloatingPointRange<Double>.place(value: Double): Double =
    if (endInclusive == start) FLAT else (value - start) / (endInclusive - start)
