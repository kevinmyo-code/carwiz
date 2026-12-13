package app.otto.voice

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.OdometerReading
import app.otto.model.OdometerSpan
import app.otto.model.ScanHistory
import app.otto.model.Units
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal object ScanHistoryFacts {
    const val MOST_CODES = 3
    const val MOST_CHARS = 700

    fun lines(history: ScanHistory<CarCode>, units: Units): List<String> {
        if (history.scans < 2) return emptyList()
        return (minOf(MOST_CODES, history.codes.size) downTo 0)
            .map { listed -> block(history, listed, units) }
            .first { block -> block.sumOf { it.length } <= MOST_CHARS }
    }

    private fun block(history: ScanHistory<CarCode>, listed: Int, units: Units): List<String> =
        listOf(headerLine(history, history.codes.size - listed)) +
            history.codes.take(listed).map(::codeLine) +
            listOfNotNull(history.odometer?.let { odometerLine(it, units) })

    private fun headerLine(history: ScanHistory<CarCode>, left: Int): String {
        val leftOut = when (left) {
            0 -> ""
            1 -> ", 1 older code left out"
            else -> ", $left older codes left out"
        }
        return "- Scan history: ${history.scans} scans, ${day(history.first)} to ${day(history.last)}$leftOut. " +
            "A code that went away can come back, so never call one fixed."
    }

    private fun codeLine(code: CodeHistory<CarCode>): String {
        val named = when (code.latest) {
            InLatestScan.Present -> code.code.code
            else -> "${code.code.code} (${code.code.meaning})"
        }
        val back = code.cameBack?.let { ", came back ${day(it)}" }.orEmpty()
        val latest = when (val now = code.latest) {
            InLatestScan.Present -> ", in the latest scan"
            InLatestScan.NotChecked -> ", not checked in the latest scan"
            is InLatestScan.NotPresent -> ", not present since ${day(now.since)}${cleared(now)}"
        }
        return "- $named: first seen ${day(code.firstSeen)}$back$latest."
    }

    private fun cleared(gone: InLatestScan.NotPresent): String =
        if (gone.monitorsReset) ", monitors reset then, so it may have been cleared" else ""

    private fun odometerLine(span: OdometerSpan, units: Units): String =
        "- Odometer across scans: ${distance(span.first, units)} to ${distance(span.last, units)}${perDay(span, units)}."

    private fun distance(reading: OdometerReading, units: Units): String =
        "${units.distance.fromMiles(reading.miles)} ${units.distance.spoken} on ${day(reading.at)}"

    private fun perDay(span: OdometerSpan, units: Units): String {
        val days = span.span / 1.days
        if (days < 1 || span.driven.value < 0) return ""
        val tenths = (units.distance.fromMiles(span.driven) / days * 10).roundToInt()
        return ", about ${tenths / 10}.${tenths % 10} ${units.distance.spoken} a day"
    }

    private fun day(at: Instant): String = at.toString().substringBefore('T')
}
