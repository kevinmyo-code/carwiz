package app.otto.garage

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.OdometerReading
import app.otto.model.OdometerTrend
import app.otto.model.ScanHistory
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.Reading

fun SavedCar.scanHistory(): ScanHistory<DtcCode>? {
    if (scans.isEmpty()) return null
    val codes = linkedMapOf<DtcCode, CodeHistory<DtcCode>>()
    for (scan in scans) {
        val present = scan.reads.activeCodes().map { it.code }.toSet()
        if (scan.reads.readsEveryCode()) codes.entries.filter { it.key !in present }.forEach { it.setValue(it.value.missing(scan)) }
        present.forEach { code -> codes[code] = codes[code]?.seen(scan) ?: firstSighting(code, scan) }
    }
    val readings = scans.mapNotNull { odometerOf(it) }
    return ScanHistory(scans.size, scans.first().at, scans.last().at, codes.values.sortedByDescending { it.lastSeen }, trend(readings))
}

private fun CarScan.readsEveryCode(): Boolean = stored is Reading.Read && pending is Reading.Read

private fun firstSighting(code: DtcCode, scan: Scan) = CodeHistory(code, scan.at, scan.at, cameBack = null, InLatestScan.Present)

private fun CodeHistory<DtcCode>.seen(scan: Scan): CodeHistory<DtcCode> = when (latest) {
    InLatestScan.Present -> copy(lastSeen = scan.at)
    is InLatestScan.NotPresent -> copy(lastSeen = scan.at, cameBack = scan.at, latest = InLatestScan.Present)
}

private fun CodeHistory<DtcCode>.missing(scan: Scan): CodeHistory<DtcCode> = when (latest) {
    InLatestScan.Present -> copy(latest = InLatestScan.NotPresent(since = scan.at))
    is InLatestScan.NotPresent -> this
}

private fun SavedCar.odometerOf(scan: Scan): OdometerReading? =
    scan.odometerFromCar()?.takeIf { it.vin == vin }?.let { carReading(it.odometer, scan.at) }

private fun trend(readings: List<OdometerReading>): OdometerTrend = when (readings.size) {
    0 -> OdometerTrend.NotRead
    1 -> OdometerTrend.Once(readings.single())
    else -> OdometerTrend.Across(readings.first(), readings.last(), readings.size)
}
