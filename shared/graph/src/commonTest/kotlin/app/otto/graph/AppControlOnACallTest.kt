package app.otto.graph

import app.otto.garage.LinkState
import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.AppSwitch
import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.AskedScreen
import app.otto.voice.OttoTool
import app.otto.voice.OttoVoice
import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk
import app.otto.voice.SettingChange
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AppControlOnACallTest {
    private val asked = mutableListOf<ScreenAsk>()
    private val hand = ScreenHand { ask ->
        asked += ask
        ScreenAnswer.Done
    }

    private fun TestScope.phone() = CallPhone(this, FakeCar(Vin.parse("19XFC2F59GE000002")!!, "03" to "43010301"))

    private fun CallPhone.open(screen: String) = toolAnswer(OttoTool.ControlApp, "action" to "open_screen", "screen" to screen)

    @Test
    fun aScreenOpensThroughTheAttachedScreenAndTheCallGoesOn() = runTest {
        val phone = phone()
        phone.call()
        phone.graph.screenDesk.attach(hand)
        assertContains(phone.open("home"), "is open")
        assertEquals(listOf<ScreenAsk>(ScreenAsk.Open(AskedScreen.Home)), asked)
        assertTrue(phone.graph.currentCall.onACall)
    }

    @Test
    fun withNoScreenAttachedOttoSaysNothingWasShown() = runTest {
        val phone = phone()
        phone.call()
        assertContains(phone.open("home"), "Not done")
        phone.graph.screenDesk.attach(hand)
        phone.graph.screenDesk.detach(hand)
        assertContains(phone.open("home"), "Not done")
        assertEquals(emptyList(), asked)
    }

    @Test
    fun anOldScreenThatLeavesDoesNotTakeTheNewOneWithIt() = runTest {
        val phone = phone()
        phone.call()
        phone.graph.screenDesk.attach { error("the old screen must not be asked") }
        phone.graph.screenDesk.attach(hand)
        phone.graph.screenDesk.detach { ScreenAnswer.Done }
        assertContains(phone.open("home"), "is open")
    }

    @Test
    fun aScanIsSharedOnlyOnceTheCarHasOne() = runTest {
        val phone = phone()
        phone.graph.garage.update { it.add(CarId("gti"), "GTI") }
        phone.call()
        phone.graph.screenDesk.attach(hand)
        assertContains(phone.open("share_scan"), "nothing to show yet")
        assertContains(phone.open("share_logbook"), "share page is open")
        assertEquals(listOf<ScreenAsk>(ScreenAsk.Open(AskedCarPage(CarId("gti"), AskedCarScreen.ShareLogbook))), asked)
    }

    @Test
    fun forgettingTheAdapterOnAYesLetsGoOfTheOneTheAppHolds() = runTest {
        val phone = phone()
        phone.connect()
        phone.call()
        assertContains(phone.toolAnswer(OttoTool.ControlApp, "action" to "forget_adapter"), "OBDLink CX")
        assertIs<LinkState.Connected>(phone.graph.carWatch.state.value)
        phone.toolAnswer(OttoTool.ControlApp, "action" to "forget_adapter", saying = "Yes.")
        assertEquals(LinkState.Idle, phone.graph.carWatch.state.value)
    }

    @Test
    fun turningOffRememberingOnAYesChangesTheSwitchTheAppReads() = runTest {
        val phone = phone()
        val off = arrayOf("action" to "set_setting", "setting" to "remember", "value" to "off")
        phone.call()
        phone.toolAnswer(OttoTool.ControlApp, *off)
        assertTrue(phone.remembers.value)
        assertContains(phone.toolAnswer(OttoTool.ControlApp, *off, saying = "Yes."), "is off")
        assertEquals(listOf<SettingChange>(SettingChange.Switched(AppSwitch.Remembers, on = false)), phone.changes)
    }

    @Test
    fun switchingTheVoiceOnACallChangesTheOneSettingsShows() = runTest {
        val phone = phone()
        phone.call()
        assertContains(phone.toolAnswer(OttoTool.ControlApp, "action" to "set_setting", "setting" to "voice", "value" to "singaporean"), "now speak in your Singaporean voice")
        assertEquals(OttoVoice.Singaporean, phone.voice.voice.value)
    }
}
