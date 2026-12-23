package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class VoiceHangUpTest {
    private val goodbye = "Okay, bye for now."
    private val goodbyeAfterAQuickSound = "bye for now."
    private val hangUp = listOf(ModelEvent.ToolCall("control_app", mapOf("action" to "hang_up")))
    private val more = listOf(ModelEvent.Text("Sure, go on."))

    private fun TestScope.parts(mode: AudioMode, heard: List<String> = listOf("Hang up."), vararg voice: Heard) =
        OttoCallParts(this, mode, rounds = listOf(hangUp, more), microphone = ScriptedVoice(*voice), heard = heard)

    private fun OttoCallParts.saidLast() = call.transcript.value.last().text

    private suspend fun Job.stop() {
        cancel()
        join()
    }

    @Test
    fun theCallEndsOnceTheGoodbyeHasPlayedToItsEnd() = runTest {
        val parts = parts(AudioMode.Speaker, voice = arrayOf(quiet(4_000), speech(1_024), quiet(60_000)))
        val calling = launch { parts.call.run() }
        while (!calling.isCompleted) delay(10)
        val bye = parts.speaker.played.last()
        assertEquals(goodbyeAfterAQuickSound, parts.textToSpeech.spoken.last())
        assertTrue(parts.clock.nowMs in bye.heardAtMs + 500 + 600 - AudioWindow.MS..bye.heardAtMs + 500 + 1_000, "ended at ${parts.clock.nowMs}, goodbye heard from ${bye.heardAtMs}")
        assertEquals(CallState.Ended, parts.call.state.value)
        assertTrue(parts.call.hungUp.value)
        assertEquals(goodbye, parts.saidLast())
        assertEquals(emptyList(), parts.speaker.stoppedAtMs.filter { it >= bye.heardAtMs })
    }

    @Test
    fun aTypedCallShowsTheGoodbyeAndEnds() = runTest {
        val parts = parts(AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("Hang up.")
        delay(5_000)
        assertTrue(calling.isCompleted)
        assertEquals(CallState.Ended, parts.call.state.value)
        assertEquals(goodbye, parts.saidLast())
    }

    @Test
    fun wordsOverTheGoodbyeKeepTheCallAndGetAnAnswer() = runTest {
        val parts = parts(AudioMode.Speaker, listOf("Hang up.", "Wait, one more thing."), quiet(4_000), speech(1_024), quiet(1_600), speech(1_024), quiet(60_000))
        val calling = launch { parts.call.run() }
        delay(30_000)
        assertFalse(calling.isCompleted)
        assertFalse(parts.call.hungUp.value)
        assertEquals("Sure, go on.", parts.saidLast())
        calling.stop()
    }

    @Test
    fun wordsRightAfterTheGoodbyeKeepTheCallToo() = runTest {
        val parts = parts(AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("Hang up.")
        while (parts.saidLast() != goodbye) delay(10)
        delay(300)
        parts.call.type("Wait, one more thing.")
        delay(30_000)
        assertFalse(calling.isCompleted)
        assertEquals("Sure, go on.", parts.saidLast())
        calling.stop()
    }

    @Test
    fun noiseOverTheGoodbyeOnlyDelaysTheEnd() = runTest {
        val parts = parts(AudioMode.Speaker, listOf("Hang up.", ""), quiet(4_000), speech(1_024), quiet(1_600), speech(1_024), quiet(60_000))
        val calling = launch { parts.call.run() }
        delay(30_000)
        assertTrue(calling.isCompleted)
        assertTrue(parts.call.hungUp.value)
        assertEquals(1, parts.model.asked.size)
    }

    @Test
    fun aCallOnHoldEndsOnlyAfterItResumes() = runTest {
        val parts = parts(AudioMode.Speaker, voice = arrayOf(quiet(4_000), speech(1_024), quiet(60_000)))
        val calling = launch { parts.call.run() }
        while (goodbyeAfterAQuickSound !in parts.textToSpeech.spoken) delay(10)
        parts.holds.value = CallHold.Held(HoldCause.Loss)
        delay(20_000)
        assertFalse(calling.isCompleted)
        parts.holds.value = CallHold.Released
        delay(10_000)
        assertTrue(calling.isCompleted)
    }

    @Test
    fun aCallThatEndsAnyOtherWayDoesNotReportAVoiceHangUp() = runTest {
        val parts = parts(AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.stop()
        assertEquals(CallState.Ended, parts.call.state.value)
        assertFalse(parts.call.hungUp.value)
    }

    @Test
    fun aMuteByVoiceStopsTheMicOfThisCall() = runTest {
        val parts = OttoCallParts(
            this, AudioMode.Speaker, rounds = listOf(listOf(ModelEvent.ToolCall("control_app", mapOf("action" to "mute"))), more),
            microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(6_000), speech(1_024), quiet(9_000)), heard = listOf("Mute me."),
        )
        val calling = launch { parts.call.run() }
        delay(25_000)
        assertTrue(parts.call.muted.value)
        assertEquals(1, parts.call.transcript.value.count { it.who == Who.User })
        calling.stop()
    }
}
