package app.otto.graph

import app.otto.cartools.toCarAlert
import app.otto.garage.DriveAlert
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.voice.AlertInCall
import app.otto.voice.AlertUnsaid
import app.otto.voice.RaisedAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class DriveAlerts internal constructor(
    private val raised: Flow<DriveAlert>,
    private val tellTheCall: (RaisedAlert) -> AlertInCall,
    private val makeOnAdapter: () -> String?,
    private val units: () -> Units,
    private val notifies: StateFlow<Boolean>,
    private val post: DriveAlertPost,
    private val log: DebugLog,
) {
    suspend fun run() = raised.collect(::route)

    private fun route(alert: DriveAlert) {
        val make = makeOnAdapter()
        val inCall = tellTheCall(RaisedAlert(alert.toCarAlert(units(), make), DriveAlertNotice(alert, ::postUnsaid)))
        if (notifies.value) post.post(alert, make, silent = inCall == AlertInCall.Spoken)
    }

    private fun postUnsaid(alert: DriveAlert, why: AlertUnsaid) {
        if (!notifies.value) return
        log.write(LogTopic.Live, "Otto did not speak the alert (${why.name}), so it shows again with sound")
        post.post(alert, makeOnAdapter(), silent = false)
    }
}
