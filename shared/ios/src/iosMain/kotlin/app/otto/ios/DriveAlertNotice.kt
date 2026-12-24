package app.otto.ios

import app.otto.garage.DriveAlert
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic

class DriveAlertNotice internal constructor(private val alert: DriveAlert, val view: DriveAlertView, val car: String?, val silent: Boolean, private val log: DebugLog) {
    fun shown() = log.write(LogTopic.Live, "alert shown${if (silent) " silently, because Otto speaks it in the call" else ""}: $alert")

    fun notShown(why: String) = log.write(LogTopic.Live, "alert not shown: $why: $alert")
}
