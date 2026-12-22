package app.otto.ios

import app.otto.garage.MonitorCount
import app.otto.garage.SavedCar
import app.otto.garage.activeCodeCount
import app.otto.garage.monitorCount
import app.otto.obd.CarScan
import app.otto.obd.MonitorState
import app.otto.obd.Reading
import app.otto.obd.Readiness

class LastScanView internal constructor(val scannedSeconds: Double, val activeCodes: Int, val codesRead: Boolean, val monitors: MonitorsView?)

class MonitorsView internal constructor(private val count: MonitorCount, val rows: List<MonitorRowView>) {
    val complete: Int get() = count.complete
    val supported: Int get() = count.supported
}

class MonitorRowView internal constructor(val monitor: String, val ready: Boolean)

internal fun lastScanView(car: SavedCar): LastScanView? = car.scans.lastOrNull()?.let { scan ->
    LastScanView(epochSeconds(scan.at), scan.reads.activeCodeCount(), codesRead(scan.reads), (scan.reads.readiness as? Reading.Read)?.value?.let(::monitorsView))
}

private fun codesRead(reads: CarScan): Boolean = listOf(reads.stored, reads.pending).all { it is Reading.Read }

private fun monitorsView(readiness: Readiness): MonitorsView = MonitorsView(
    readiness.monitorCount(),
    monitorRows(readiness),
)

internal fun monitorRows(readiness: Readiness): List<MonitorRowView> =
    readiness.monitors.entries.sortedBy { it.key.ordinal }.map { (monitor, state) -> MonitorRowView(monitor.name, state == MonitorState.Complete) }
