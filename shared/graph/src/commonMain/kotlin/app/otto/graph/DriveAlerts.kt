package app.otto.graph

import app.otto.cartools.toCarAlert
import app.otto.garage.DriveAlert
import app.otto.garage.EngineHeat
import app.otto.model.Units
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import app.otto.voice.AlertInCall
import app.otto.voice.AlertUnsaid
import app.otto.voice.RaisedAlert
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class DriveAlerts internal constructor(
    private val raised: Flow<DriveAlert>,
    private val tellTheCall: (RaisedAlert) -> AlertInCall,
    private val heat: StateFlow<EngineHeat>,
    private val carOnAdapter: () -> AlertedCar?,
    private val units: () -> Units,
    private val notifies: StateFlow<Boolean>,
    private val post: DriveAlertPost,
    private val log: DebugLog,
) {
    suspend fun run() = coroutineScope {
        launch { takeDownOldHeat() }
        raised.collect(::route)
    }

    private suspend fun takeDownOldHeat() {
        var wasHot = false
        heat.collect { now ->
            val hot = now is EngineHeat.Hot
            if (now == EngineHeat.Cool || wasHot && !hot) post.heatIsOver()
            wasHot = hot
        }
    }

    private fun route(alert: DriveAlert) {
        val car = carOnAdapter()
        val inCall = tellTheCall(RaisedAlert(alert.toCarAlert(units(), car?.make), DriveAlertNotice(alert, ::postUnsaid)))
        if (notifies.value) post.post(alert, car, silent = inCall == AlertInCall.Spoken)
    }

    private fun postUnsaid(alert: DriveAlert, why: AlertUnsaid) {
        if (!notifies.value) return
        if (alert is DriveAlert.Overheating && heat.value !is EngineHeat.Hot) return log.write(LogTopic.Live, "the engine cooled before Otto could say it ran hot, so nothing shows again")
        log.write(LogTopic.Live, "Otto did not speak the alert (${why.name}), so it shows again with sound")
        post.post(alert, carOnAdapter(), silent = false)
    }
}
