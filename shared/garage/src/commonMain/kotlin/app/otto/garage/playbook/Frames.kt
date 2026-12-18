package app.otto.garage.playbook

import app.otto.garage.LiveSample
import app.otto.obd.LivePid
import app.otto.obd.Reading
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal data class Frame(val at: ComparableTimeMark, val values: Map<LivePid, Double>) {
    operator fun get(pid: LivePid): Double = values.getValue(pid)
}

private class Point(val at: ComparableTimeMark, val value: Double)

private val SAME_SWEEP = 1_500.milliseconds
private val LONGEST_GAP = 5.seconds
private const val FEWEST_FRAMES = 5

internal fun frames(samples: Map<LivePid, List<LiveSample>>, pids: Set<LivePid>): List<Frame> {
    val read = pids.associateWith { pid -> samples[pid].orEmpty().mapNotNull { sample -> (sample.reading as? Reading.Read)?.let { Point(sample.at, it.value) } } }
    return read.getValue(LivePid.EngineSpeed).map { anchor ->
        Frame(anchor.at, read.mapNotNull { (pid, points) -> points.nearest(anchor.at)?.let { pid to it } }.toMap())
    }
}

private fun List<Point>.nearest(at: ComparableTimeMark): Double? =
    minByOrNull { (it.at - at).absoluteValue }?.takeIf { (it.at - at).absoluteValue <= SAME_SWEEP }?.value

internal fun List<Frame>.lastRun(segment: Segment, needed: Set<LivePid>, warmFloor: Double?): List<Frame>? =
    runs { frame -> frame.values.keys.containsAll(needed) && (warmFloor == null || frame[LivePid.CoolantTemperature] >= warmFloor) && segment.accepts(frame) }
        .lastOrNull { it.size >= FEWEST_FRAMES && it.last().at - it.first().at >= segment.holdFor }

private fun List<Frame>.runs(fits: (Frame) -> Boolean): List<List<Frame>> {
    val runs = mutableListOf<MutableList<Frame>>()
    var previous: Frame? = null
    for (frame in this) {
        if (!fits(frame)) {
            previous = null
            continue
        }
        val joins = previous?.let { frame.at - it.at <= LONGEST_GAP } ?: false
        if (joins) runs.last().add(frame) else runs.add(mutableListOf(frame))
        previous = frame
    }
    return runs
}
