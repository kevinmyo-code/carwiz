package app.otto.graph

import app.otto.garage.DriveAlert
import app.otto.garage.EngineHeat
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DriveAlertsTest {
    private data class Posted(val alert: DriveAlert, val car: AlertedCar?, val silent: Boolean)

    private val overheating = DriveAlert.Overheating(116.0)
    private val posted = mutableListOf<Posted>()
    private val told = mutableListOf<RaisedAlert>()
    private var inCall = AlertInCall.NotSpoken
    private val truck = AlertedCar("Truck", "Ford")
    private var car: AlertedCar? = truck
    private val heat = MutableStateFlow<EngineHeat>(EngineHeat.Hot(116.0))
    private var takenDown = 0
    private val carAlerts = MutableStateFlow(true)

    private fun TestScope.raise(vararg alerts: DriveAlert) {
        val tellTheCall = { raised: RaisedAlert ->
            told += raised
            inCall
        }
        backgroundScope.launch {
            DriveAlerts(flowOf(*alerts), tellTheCall, heat, { car }, { Units.UsCustomary }, carAlerts, post, DebugLog.Off).run()
        }
        runCurrent()
    }

    private val post = object : DriveAlertPost {
        override fun post(alert: DriveAlert, car: AlertedCar?, silent: Boolean) {
            posted += Posted(alert, car, silent)
        }

        override fun heatIsOver() {
            takenDown++
        }
    }

    @Test
    fun theHotAlertIsTakenDownOnceTheEngineCools() = runTest {
        raise(overheating)
        heat.value = EngineHeat.Hot(112.0)
        runCurrent()
        assertEquals(0, takenDown)
        heat.value = EngineHeat.Cool
        runCurrent()
        assertEquals(1, takenDown)
    }

    @Test
    fun theHotAlertIsTakenDownWhenTheAdapterMovesToAnotherCar() = runTest {
        raise(overheating)
        heat.value = EngineHeat.NotRead
        runCurrent()
        assertEquals(1, takenDown)
    }

    @Test
    fun anAlertThatWasUpBeforeTheAppRestartedStaysUntilAReadingSaysCool() = runTest {
        heat.value = EngineHeat.NotRead
        raise()
        assertEquals(0, takenDown)
        heat.value = EngineHeat.Cool
        runCurrent()
        assertEquals(1, takenDown)
    }

    @Test
    fun aHotAlertTheCallNeverSpokeStaysDownOnceTheEngineCooled() = runTest {
        inCall = AlertInCall.Spoken
        raise(overheating)
        heat.value = EngineHeat.Cool
        told.single().notice.repost(AlertUnsaid.CallEnded)
        assertEquals(1, posted.size)
    }

    @Test
    fun anAlertOttoDoesNotSpeakIsPostedWithSound() = runTest {
        raise(overheating)
        assertEquals(listOf(Posted(overheating, truck, silent = false)), posted)
    }

    @Test
    fun anAlertOttoSpeaksIsPostedSilently() = runTest {
        inCall = AlertInCall.Spoken
        raise(overheating)
        assertEquals(listOf(Posted(overheating, truck, silent = true)), posted)
        assertEquals(241, assertIs<CarAlert.HotEngine>(told.single().alert).coolant)
    }

    @Test
    fun anAlertTheCallNeverSpokeIsPostedAgainWithSoundForTheCarOwnedNow() = runTest {
        inCall = AlertInCall.Spoken
        raise(overheating)
        car = null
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
        assertEquals(Posted(DriveAlert.NewCodes(listOf(older, newer)), truck, silent = false), posted.last())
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
        assertEquals(listOf(Posted(overheating, truck, silent = true)), posted)
    }
}
