package app.otto.voice

import app.otto.model.TemperatureUnit
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DriveAlertCallTest {
    private val heat = CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)
    private val misfire = CarAlert.NewCodes(listOf(NewCarCode(CarCode("P0301", "Cylinder 1 misfire detected"), pending = true)))
    private val watchOn = ModelEvent.ToolCall(OttoTool.WatchDrive.toolName, mapOf(DriveCallWatch.ARGUMENT to DriveCallWatch.ON))
    private val unsaid = mutableListOf<Pair<CarAlert, AlertUnsaid>>()

    private val alertTurns = CountedAlerts()

    private fun TestScope.parts(
        mode: AudioMode = AudioMode.Speaker,
        rounds: List<List<ModelEvent>> = listOf(listOf(ModelEvent.Text("Your engine's running hot."))),
        alertCap: AlertCap? = null,
    ) = OttoCallParts(this, mode, tools = FakeCarTools(snapshot = gtiWithACatalystCode), rounds = rounds, microphone = ScriptedVoice(quiet(40_000)), alertCap = alertCap)

    private fun OttoCallParts.alerted(alert: CarAlert): AlertInCall = call.alerted(RaisedAlert(alert) { unsaid += alert to it })

    private suspend fun TestScope.during(parts: OttoCallParts, act: suspend () -> Unit) {
        val calling = launch { parts.call.run() }
        delay(3_000)
        act()
        delay(10_000)
        calling.cancel()
        calling.join()
    }

    @Test
    fun overheatingIsSpokenUnaskedWithNoUserLineAndNoTools() = runTest {
        val parts = parts()
        during(parts) { assertEquals(AlertInCall.Spoken, parts.alerted(heat)) }
        val asked = parts.model.asked.single()
        assertEquals(ModelMessage.AppNoticed.Drive(listOf(heat)), asked.conversation.last())
        assertFalse(asked.toolsAllowed)
        assertEquals("Your engine's running hot.", parts.textToSpeech.spoken.last())
        assertTrue(parts.call.transcript.value.none { it.who == Who.User }, "lines ${parts.call.transcript.value}")
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aSpokenAlertCountsOneTurnAgainstTheAlertCap() = runTest {
        val parts = parts(alertCap = AlertCap(alertTurns, this))
        during(parts) { assertEquals(AlertInCall.Spoken, parts.alerted(heat)) }
        testScheduler.advanceUntilIdle()
        assertEquals(1, alertTurns.turns.size)
        assertEquals("Your engine's running hot.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun atTheAlertCapAnAlertIsNotSpokenSoItsNotificationKeepsItsSound() = runTest {
        alertTurns.answer(AlertTally.Spent)
        val cap = AlertCap(alertTurns, this)
        cap.said {}
        testScheduler.advanceUntilIdle()
        val parts = parts(alertCap = cap)
        during(parts) { assertEquals(AlertInCall.NotSpoken, parts.alerted(heat)) }
        assertEquals(emptyList(), parts.model.asked)
        assertEquals(1, alertTurns.turns.size)
    }

    @Test
    fun aNewCodeIsNotSpokenUntilTheUserAsksOttoToWatch() = runTest {
        val parts = parts()
        during(parts) { assertEquals(AlertInCall.NotSpoken, parts.alerted(misfire)) }
        assertEquals(emptyList(), parts.model.asked)
    }

    @Test
    fun aNewCodeIsSpokenOnceTheUserAsksOttoToWatch() = runTest {
        val parts = parts(rounds = listOf(listOf(watchOn), listOf(ModelEvent.Text("I'll keep an eye on it.")), listOf(ModelEvent.Text("A misfire code just set."))))
        during(parts) {
            parts.call.type("Keep an eye on it while I drive.")
            delay(5_000)
            assertEquals(AlertInCall.Spoken, parts.alerted(misfire))
        }
        assertEquals(ModelMessage.AppNoticed.Drive(listOf(misfire)), parts.model.asked.last().conversation.last())
        assertEquals("A misfire code just set.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun anAlertIsSpokenWhileMuted() = runTest {
        val parts = parts()
        during(parts) {
            parts.call.mute(true)
            assertEquals(AlertInCall.Spoken, parts.alerted(heat))
        }
        assertEquals("Your engine's running hot.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun inChatOnlyTheAlertReplyIsTextAndTheCallSaysItWillNotSpeakIt() = runTest {
        val parts = parts(AudioMode.ChatOnly)
        during(parts) { assertEquals(AlertInCall.NotSpoken, parts.alerted(heat)) }
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        assertEquals(TranscriptLine(Who.Otto, "Your engine's running hot."), parts.call.transcript.value.untimed().last())
    }

    @Test
    fun anAlertOnHoldIsNotSpokenNowButIsSaidOnResume() = runTest {
        val parts = parts()
        during(parts) {
            parts.holds.value = CallHold.Held(HoldCause.LossTransient)
            delay(100)
            assertEquals(AlertInCall.NotSpoken, parts.alerted(heat))
            delay(1_000)
            parts.holds.value = CallHold.Released
        }
        assertEquals(ModelMessage.AppNoticed.Drive(listOf(heat)), parts.model.asked.single().conversation.last())
        assertEquals(emptyList(), unsaid)
    }

    @Test
    fun aCallAboutAGuestCarTakesNoAlert() = runTest {
        val guest = ModelEvent.ToolCall("use_another_car", mapOf("make" to "Chrysler", "reason" to "friend"))
        val parts = parts(rounds = listOf(listOf(guest), listOf(ModelEvent.Text("Okay, the Chrysler."))))
        during(parts) {
            parts.call.type("I'm in my friend's Chrysler.")
            delay(5_000)
            assertEquals(AlertInCall.NotSpoken, parts.alerted(heat))
        }
        assertEquals(2, parts.model.asked.size)
    }
}
