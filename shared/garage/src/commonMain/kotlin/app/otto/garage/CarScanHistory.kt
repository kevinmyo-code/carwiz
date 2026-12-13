package app.otto.garage

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.OdometerReading
import app.otto.model.OdometerTrend
import app.otto.model.ScanHistory
import app.otto.obd.CarScan
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.Reading

fun SavedCar.scanHistory(): ScanHistory<DtcCode>? {
    if (scans.isEmpty()) return null
    val tracks = linkedMapOf<DtcCode, CodeTrack>()
    for (scan in scans) {
        val seen = scan.reads.activeCodes().associate { it.code to it.kinds }
        val read = scan.reads.kindsRead()
        tracks.entries.filter { it.key !in seen }.forEach { it.setValue(it.value.missing(scan, read)) }
        seen.forEach { (code, kinds) -> tracks[code] = tracks[code]?.seen(scan, kinds, read) ?: CodeTrack.first(code, scan, kinds) }
    }
    val readings = scans.mapNotNull { odometerOf(it) }
    val codes = tracks.values.map { it.history }.sortedByDescending { it.lastSeen }
    return ScanHistory(scans.size, scans.first().at, scans.last().at, codes, trend(readings))
}

private data class CodeTrack(val history: CodeHistory<DtcCode>, val seenAs: Set<CodeKind>, val monitorsWhenSeen: Int?) {
    fun seen(scan: Scan, kinds: Set<CodeKind>, read: Set<CodeKind>): CodeTrack {
        val cameBack = if (history.latest is InLatestScan.NotPresent) scan.at else history.cameBack
        val seenNow = history.copy(lastSeen = scan.at, cameBack = cameBack, latest = InLatestScan.Present)
        return CodeTrack(seenNow, seenAs - read + kinds, scan.reads.monitorsComplete())
    }

    fun missing(scan: Scan, read: Set<CodeKind>): CodeTrack {
        if (history.latest is InLatestScan.NotPresent) return this
        val unread = seenAs - read
        val latest = if (unread.isEmpty()) InLatestScan.NotPresent(since = scan.at, monitorsReset(scan)) else InLatestScan.NotChecked
        return copy(history = history.copy(latest = latest), seenAs = unread)
    }

    private fun monitorsReset(scan: Scan): Boolean {
        val before = monitorsWhenSeen ?: return false
        val after = scan.reads.monitorsComplete() ?: return false
        return after < before
    }

    companion object {
        fun first(code: DtcCode, scan: Scan, kinds: Set<CodeKind>) =
            CodeTrack(CodeHistory(code, scan.at, scan.at, cameBack = null, InLatestScan.Present), kinds, scan.reads.monitorsComplete())
    }
}

private fun CarScan.kindsRead(): Set<CodeKind> = codeReads().filter { it.second is Reading.Read }.map { it.first }.toSet()

private fun CarScan.monitorsComplete(): Int? = (readiness as? Reading.Read)?.value?.monitorCount()?.complete

private fun SavedCar.odometerOf(scan: Scan): OdometerReading? =
    scan.odometerFromCar()?.takeIf { it.vin == vin }?.let { carReading(it.odometer, scan.at) }

private fun trend(readings: List<OdometerReading>): OdometerTrend = when (readings.size) {
    0 -> OdometerTrend.NotRead
    1 -> OdometerTrend.Once(readings.single())
    else -> OdometerTrend.Across(readings.first(), readings.last(), readings.size)
}
