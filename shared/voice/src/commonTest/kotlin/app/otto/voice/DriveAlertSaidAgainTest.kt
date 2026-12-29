package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DriveAlertSaidAgainTest {
    private val heat = CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)
    private val unsaid = mutableListOf<AlertUnsaid>()

    private fun TestScope.callWithANoiseOverTheAlert() = CoordinatedCall(
        this,
        ScriptedTurns(
            11_000L to TurnEvent.UserStarted(via = TurnStartVia.Gate),
            11_256L to TurnEvent.BargeIn,
            11_400L to TurnEvent.UserFinished(TurnEndReason.Early),
            100_000L to TurnEvent.MicCut,
        ),
        reply = listOf("Your engine is too hot. ", "Pull over and switch it off."),
        heard = listOf(""),
        sentenceAudio = 2_000.milliseconds,
        replyAudioPlays = true,
    )

    private fun TestScope.alertsAtTenSeconds(call: CoordinatedCall) = launch {
        delay(10_000)
        call.coordinator.alerted(RaisedAlert(heat) { unsaid += it }, promised = true)
    }

    @Test
    fun anAlertSaidAgainAfterANoiseIsRaisedOnceMoreWhenAPhoneCallCutsIt() = runTest {
        val call = callWithANoiseOverTheAlert()
        alertsAtTenSeconds(call)
        launch {
            delay(12_900)
            call.coordinator.hold()
            delay(5_000)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(List<ModelMessage.FromUser>(2) { ModelMessage.AppNoticed.Drive(listOf(heat)) }, call.answerer.turns)
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun anAlertSaidAgainAfterANoiseIsReportedUnsaidWhenTheUserHangsUp() = runTest {
        val call = callWithANoiseOverTheAlert()
        alertsAtTenSeconds(call)
        val calling = launch { call.coordinator.call() }
        delay(12_900)
        calling.cancel()
        calling.join()
        assertEquals(1, unsaid.size)
    }

    @Test
    fun anAlertSaidAgainToItsEndIsNotRaisedOnceMore() = runTest {
        val call = callWithANoiseOverTheAlert()
        alertsAtTenSeconds(call)
        launch {
            delay(30_000)
            call.coordinator.hold()
            delay(5_000)
            call.coordinator.resume()
        }
        call.coordinator.call()
        assertEquals(1, call.answerer.turns.size)
        assertEquals(emptyList(), unsaid)
    }
}
