package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

interface DriveRule {
    val alwaysSays: Boolean
    val watches: Set<LivePid>

    fun hear(reading: DriveReading, at: ComparableTimeMark, mayAlert: Boolean): DriveAlert?
}
