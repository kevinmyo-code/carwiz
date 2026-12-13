package app.otto.voice

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.OdometerTrend
import app.otto.model.ScanHistory
import app.otto.model.Units
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal object ScanHistoryFacts {
    const val MOST_CODES = 6

    fun lines(history: ScanHistory<CarCode>, units: Units): List<String> {
        if (history.scans < 2) return emptyList()
        val listed = history.codes.take(MOST_CODES)
        val left = history.codes.size - listed.size
        return listOf(headerLine(history)) +
            listed.map(::codeLine) +
            listOfNotNull(notListedLine(left)) +
            odometerLine(history, units)
    }

    private fun notListedLine(left: Int): String? = when (left) {
        0 -> null
        1 -> "- 1 older code from the scan history is not listed."
        else -> "- $left older codes from the scan history are not listed."
    }

    private fun headerLine(history: ScanHistory<CarCode>): String =
        "- Scan history: ${history.scans} scans from ${day(history.first)} to ${day(history.last)}. A code no longer present " +
            "may come back, so never say it is fixed."

    private fun codeLine(code: CodeHistory<CarCode>): String {
        val seen = "- ${code.code.code} (${code.code.meaning}): first seen ${day(code.firstSeen)}"
        val back = code.cameBack?.let { ", came back ${day(it)} after a scan without it" }.orEmpty()
        val latest = when (val now = code.latest) {
            InLatestScan.Present -> ", present in the latest scan"
            InLatestScan.NotChecked -> ", last seen ${day(code.lastSeen)}, not checked in the latest scan"
            is InLatestScan.NotPresent -> ", last seen ${day(code.lastSeen)}, not present in the latest scan or any scan since ${day(now.since)}${cleared(now)}"
        }
        return "$seen$back$latest."
    }

    private fun cleared(gone: InLatestScan.NotPresent): String =
        if (gone.monitorsReset) ", and the readiness monitors reset then, so it may have been cleared" else ""

    private fun odometerLine(history: ScanHistory<CarCode>, units: Units): String {
        val start = "- Odometer across scans:"
        return when (val trend = history.odometer) {
            OdometerTrend.NotRead -> "$start not read in any of the ${history.scans} scans."
            is OdometerTrend.Once -> "$start read in 1 of ${history.scans} scans, ${spokenReading(trend.reading, units)}, so there is no trend yet."
            is OdometerTrend.Across ->
                "$start read in ${trend.readings} of ${history.scans} scans, from ${spokenReading(trend.first, units)} to " +
                    "${spokenReading(trend.last, units)}${perDay(trend, units)}."
        }
    }

    private fun perDay(trend: OdometerTrend.Across, units: Units): String {
        val days = trend.span / 1.days
        if (days < 1 || trend.driven.value < 0) return ""
        val tenths = (units.distance.fromMiles(trend.driven) / days * 10).roundToInt()
        return ", about ${tenths / 10}.${tenths % 10} ${units.distance.spoken} a day"
    }

    private fun day(at: Instant): String = at.toString().substringBefore('T')
}
