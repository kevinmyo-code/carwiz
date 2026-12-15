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

    private fun TestScope.parts(mode: AudioMode = AudioMode.Speaker, rounds: List<List<ModelEvent>> = listOf(listOf(ModelEvent.Text("Your engine's running hot.")))): Pair<OttoCallParts, FakeCarTools> {
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        return OttoCallParts(this, mode, tools = tools, rounds = rounds, microphone = ScriptedVoice(quiet(40_000))) to tools
    }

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
        val (parts, tools) = parts()
        during(parts) { tools.raised.emit(heat) }
        val asked = parts.model.asked.single()
        assertEquals(ModelMessage.AppNoticed.Drive(listOf(heat)), asked.conversation.last())
        assertFalse(asked.toolsAllowed)
        assertEquals("Your engine's running hot.", parts.textToSpeech.spoken.last())
        assertTrue(parts.call.transcript.value.none { it.who == Who.User }, "lines ${parts.call.transcript.value}")
    }

    @Test
    fun aNewCodeIsNotSpokenUntilTheUserAsksOttoToWatch() = runTest {
        val (parts, tools) = parts()
        during(parts) { tools.raised.emit(misfire) }
        assertEquals(emptyList(), parts.model.asked)
    }

    @Test
    fun aNewCodeIsSpokenOnceTheUserAsksOttoToWatch() = runTest {
        val (parts, tools) = parts(rounds = listOf(listOf(watchOn), listOf(ModelEvent.Text("I'll keep an eye on it.")), listOf(ModelEvent.Text("A misfire code just set."))))
        during(parts) {
            parts.call.type("Keep an eye on it while I drive.")
            delay(5_000)
            tools.raised.emit(misfire)
        }
        assertEquals(ModelMessage.AppNoticed.Drive(listOf(misfire)), parts.model.asked.last().conversation.last())
        assertEquals("A misfire code just set.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun anAlertIsSpokenWhileMuted() = runTest {
        val (parts, tools) = parts()
        during(parts) {
            parts.call.mute(true)
            tools.raised.emit(heat)
        }
        assertEquals("Your engine's running hot.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun inChatOnlyTheAlertReplyIsTextAndTheCallSaysItWillNotSpeakIt() = runTest {
        val (parts, tools) = parts(AudioMode.ChatOnly)
        during(parts) {
            assertFalse(parts.call.speaks(heat))
            tools.raised.emit(heat)
        }
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        assertEquals(TranscriptLine(Who.Otto, "Your engine's running hot."), parts.call.transcript.value.untimed().last())
    }

    @Test
    fun theCallSaysItWillNotSpeakAnAlertWhileOnHold() = runTest {
        val (parts, _) = parts()
        during(parts) {
            parts.holds.value = CallHold.Held(HoldCause.LossTransient)
            delay(100)
            assertFalse(parts.call.speaks(heat))
            parts.holds.value = CallHold.Released
            delay(100)
            assertTrue(parts.call.speaks(heat))
        }
    }

    @Test
    fun theCallSpeaksOverheatingAlwaysAndOtherAlertsOnlyWhileWatching() = runTest {
        val (parts, _) = parts(rounds = listOf(listOf(watchOn), listOf(ModelEvent.Text("I'll keep an eye on it."))))
        during(parts) {
            assertTrue(parts.call.speaks(heat))
            assertFalse(parts.call.speaks(misfire))
            parts.call.type("Watch the drive for me.")
            delay(5_000)
            assertTrue(parts.call.speaks(misfire))
        }
    }
}
