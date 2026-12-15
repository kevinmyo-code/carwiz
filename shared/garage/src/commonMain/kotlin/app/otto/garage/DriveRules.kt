package app.otto.garage

import app.otto.obd.LivePid
import kotlin.time.ComparableTimeMark

class DriveRules(codes: CodeRule = CodeRule()) {
    private val rules: List<DriveRule> = listOf(HeatRule(), codes, TrimRule(), SilenceRule())
    private var lastLine: ComparableTimeMark? = null

    fun hear(reading: DriveReading, at: ComparableTimeMark): List<DriveAlert> = rules.mapNotNull { rule ->
        rule.hear(reading, at, mayAlert = rule.alwaysSays || paceAllows(at))?.also { lastLine = at }
    }

    private fun paceAllows(at: ComparableTimeMark): Boolean = lastLine?.let { at - it >= DriveLimits.ONE_LINE_EVERY } ?: true

    companion object {
        val WATCHED: Set<LivePid> = DriveRules().rules.flatMap { it.watches }.toSet()
    }
}
