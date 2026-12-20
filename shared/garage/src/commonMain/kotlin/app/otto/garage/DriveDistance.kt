package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.Duration.Companion.hours

private const val LONGEST_GAP_SECONDS = 30
private val SECONDS_PER_HOUR = 1.hours.inWholeSeconds.toDouble()

val RecordedDrive.kilometres: Double
    get() = readings[LivePid.VehicleSpeed].orEmpty().zipWithNext().sumOf { (before, after) ->
        val seconds = after.secondsIn - before.secondsIn
        if (seconds > LONGEST_GAP_SECONDS) 0.0 else (before.value + after.value) / 2 * seconds / SECONDS_PER_HOUR
    }
