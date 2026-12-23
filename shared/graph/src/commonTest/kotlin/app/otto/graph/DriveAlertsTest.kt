package app.otto.graph

import app.otto.garage.DriveAlert
import app.otto.garage.NewCode
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.voice.AlertInCall
import app.otto.voice.AlertUnsaid
import app.otto.voice.CarAlert
import app.otto.voice.RaisedAlert
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class DriveAlertsTest {
    private data class Posted(val alert: DriveAlert, val make: String?, val silent: Boolean)

    private val overheating = DriveAlert.Overheating(116.0)
    private val posted = mutableListOf<Posted>()
    private val told = mutableListOf<RaisedAlert>()
    private var inCall = AlertInCall.NotSpoken
    private var make: String? = "Ford"
    private val carAlerts = MutableStateFlow(true)

    private suspend fun raise(vararg alerts: DriveAlert) {
        val tellTheCall = { raised: RaisedAlert ->
            told += raised
            inCall
        }
        DriveAlerts(flowOf(*alerts), tellTheCall, { make }, { Units.UsCustomary }, carAlerts, { alert, make, silent -> posted += Posted(alert, make, silent) }, DebugLog.Off).run()
    }

    @Test
    fun anAlertOttoDoesNotSpeakIsPostedWithSound() = runTest {
        raise(overheating)
        assertEquals(listOf(Posted(overheating, "Ford", silent = false)), posted)
    }

    @Test
    fun anAlertOttoSpeaksIsPostedSilently() = runTest {
        inCall = AlertInCall.Spoken
        raise(overheating)
        assertEquals(listOf(Posted(overheating, "Ford", silent = true)), posted)
        assertEquals(241, assertIs<CarAlert.HotEngine>(told.single().alert).coolant)
    }

    @Test
    fun anAlertTheCallNeverSpokeIsPostedAgainWithSoundForTheCarOwnedNow() = runTest {
        inCall = AlertInCall.Spoken
        raise(overheating)
        make = null
        told.single().notice.repost(AlertUnsaid.CallEnded)
        assertEquals(Posted(overheating, null, silent = false), posted.last())
    }

    @Test
    fun newCodesTheCallNeverSpokeArePostedAgainTogether() = runTest {
        inCall = AlertInCall.Spoken
        val older = NewCode(DtcCode.parse("P0171")!!, CodeKind.Stored)
        val newer = NewCode(DtcCode.parse("P0301")!!, CodeKind.Stored)
        raise(DriveAlert.NewCodes(listOf(older)), DriveAlert.NewCodes(listOf(newer)))
        told[0].notice.joined(told[1].notice).repost(AlertUnsaid.Failed)
        assertEquals(Posted(DriveAlert.NewCodes(listOf(older, newer)), "Ford", silent = false), posted.last())
    }

    @Test
    fun withCarAlertsOffOttoIsStillToldButNothingIsPosted() = runTest {
        carAlerts.value = false
        raise(overheating)
        inCall = AlertInCall.Spoken
        raise(overheating)
        assertEquals(2, told.size)
        assertEquals(emptyList(), posted)
    }

    @Test
    fun turningCarAlertsOffDuringTheCallAlsoStopsTheAlertTheCallNeverSpoke() = runTest {
        inCall = AlertInCall.Spoken
        raise(overheating)
        carAlerts.value = false
        told.single().notice.repost(AlertUnsaid.CallEnded)
        assertEquals(listOf(Posted(overheating, "Ford", silent = true)), posted)
    }
}
