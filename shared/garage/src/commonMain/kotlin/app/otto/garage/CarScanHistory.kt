package app.otto.garage

import app.otto.model.CodeHistory
import app.otto.model.OdometerReading
import app.otto.model.OdometerSpan
import app.otto.model.ScanHistory
import app.otto.obd.DtcCode

fun SavedCar.scanHistory(): ScanHistory<DtcCode>? {
    if (scans.isEmpty()) return null
    val fromScans = scans.mapNotNull { odometerOf(it) }
    val current = odometers.car?.takeIf { it.newerThan(fromScans) }
    val codes = codeTrails(scans).map { it.history() }.sortedByDescending { it.lastSeen }
    return ScanHistory(scans.size, scans.first().at, scans.last().at, codes, span(fromScans + listOfNotNull(current)))
}

private fun CodeTrail.history(): CodeHistory<DtcCode> =
    CodeHistory(code, firstSeen, lastSeen, cameBack = runs.drop(1).lastOrNull()?.firstSeen, latest)

internal fun SavedCar.odometerOf(scan: Scan): OdometerReading? =
    scan.odometerFromCar()?.takeIf { it.vin == vin }?.let { carReading(it.odometer, scan.at) }

private fun OdometerReading.newerThan(readings: List<OdometerReading>): Boolean = readings.lastOrNull()?.let { at > it.at } ?: true

private fun span(readings: List<OdometerReading>): OdometerSpan? =
    if (readings.size < 2) null else OdometerSpan(readings.first(), readings.last())
