package app.otto.ui

import app.otto.garage.MonitorCount
import app.otto.garage.activeCodeCount
import app.otto.garage.monitorCount
import app.otto.obd.CarScan
import app.otto.obd.Reading

fun CarScan.codeCount(): Int? {
    val active = activeCodeCount()
    val read = listOf(stored, pending).all { it is Reading.Read }
    return active.takeIf { read || it > 0 }
}

fun CarScan.storesCodes(): Boolean = (stored as? Reading.Read)?.value?.isNotEmpty() == true

fun CarScan.readyMonitors(): MonitorCount? = (readiness as? Reading.Read)?.value?.monitorCount()
