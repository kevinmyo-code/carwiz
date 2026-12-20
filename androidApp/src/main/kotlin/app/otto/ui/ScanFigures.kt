package app.otto.ui

import app.otto.garage.ActiveCode
import app.otto.garage.MonitorCount
import app.otto.garage.activeCodeCount
import app.otto.garage.activeCodes
import app.otto.garage.monitorCount
import app.otto.obd.CarScan
import app.otto.obd.Reading

fun CarScan.codeCount(): Int? {
    val active = activeCodeCount()
    val read = listOf(stored, pending).all { it is Reading.Read }
    return active.takeIf { read || it > 0 }
}

fun CarScan.readyMonitors(): MonitorCount? = (readiness as? Reading.Read)?.value?.monitorCount()

fun CarScan.topCode(): ActiveCode? = activeCodes().firstOrNull()
