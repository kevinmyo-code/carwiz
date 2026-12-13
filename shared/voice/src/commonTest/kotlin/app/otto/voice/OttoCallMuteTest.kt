package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class OttoCallMuteTest {
    @Test
    fun aMutedCallHearsNoTurnAndOttoStillSpeaksHisAnswerToATypedMessage() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)))
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.mute(true)
        delay(9_000)
        assertEquals(emptyList(), parts.model.asked)
        parts.call.type("Any codes?")
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals(listOf("Any codes?", "You have one code, P0420."), parts.call.transcript.value.drop(2).map { it.text })
        assertEquals("You have one code, P0420.", parts.textToSpeech.spoken.last())
        assertEquals(listOf("mute_on"), parts.log.filter { it.startsWith("mute_") })
    }

    @Test
    fun unmutingLetsOttoHearTheUserAgain() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)))
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.mute(true)
        delay(400)
        parts.call.mute(false)
        delay(12_000)
        calling.cancel()
        calling.join()
        assertEquals(1, parts.model.asked.size)
        assertEquals(TranscriptLine(Who.User, "Any codes on my car?"), parts.call.transcript.value.untimed()[2])
        assertEquals(listOf("mute_on", "mute_off"), parts.log.filter { it.startsWith("mute_") })
    }

    @Test
    fun mutingRightAfterAQuestionStillGetsItAnswered() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)))
        val calling = launch { parts.call.run() }
        delay(5_174)
        parts.call.mute(true)
        delay(5_000)
        calling.cancel()
        calling.join()
        assertEquals(1, parts.model.asked.size)
        assertEquals(TranscriptLine(Who.User, "Any codes on my car?"), parts.call.transcript.value.untimed()[2])
        assertEquals("You have one code, P0420.", parts.textToSpeech.spoken.last())
    }

    @Test
    fun typingWhileMutedMidQuestionAndThenUnmutingNeverStartsASecondReply() = runTest {
        val parts = OttoCallParts(
            this,
            AudioMode.Speaker,
            rounds = listOf(listOf(ModelEvent.Text("You have one code, P0420."))),
            microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)),
        )
        val calling = launch { parts.call.run() }
        delay(4_500)
        parts.call.mute(true)
        delay(1_500)
        parts.call.type("Any codes?")
        delay(100)
        parts.call.mute(false)
        delay(3_000)
        calling.cancel()
        calling.join()
        val lines = parts.call.transcript.value.drop(2)
        assertEquals(listOf("Any codes on my car?", "Any codes?"), lines.filter { it.who == Who.User }.map { it.text })
        assertEquals(Who.Otto, lines.last().who)
        assertEquals(2, parts.model.asked.size)
    }
}
