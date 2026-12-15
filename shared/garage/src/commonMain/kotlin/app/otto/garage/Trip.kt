package app.otto.garage

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration

class Trip(start: ComparableTimeMark, codes: CodeRule) {
    private val rules = DriveRules(codes)
    private var lastAnswer = start

    fun hear(reading: DriveReading, at: ComparableTimeMark): List<DriveAlert> {
        if (reading != DriveReading.NoAnswer) lastAnswer = maxOf(lastAnswer, at)
        return rules.hear(reading, at)
    }

    fun silentFor(at: ComparableTimeMark): Duration = at - lastAnswer

    fun isOver(at: ComparableTimeMark): Boolean = silentFor(at) >= DriveLimits.PARKED_AFTER_SILENT_FOR
}
