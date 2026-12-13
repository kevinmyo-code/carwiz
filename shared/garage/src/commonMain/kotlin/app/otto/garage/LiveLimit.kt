package app.otto.garage

import app.otto.obd.LivePid

enum class LiveLimit(val pid: LivePid, val tooHighFrom: Double, val clearBelow: Double) {
    CoolantTemperature(LivePid.CoolantTemperature, tooHighFrom = 115.0, clearBelow = 105.0),
}
