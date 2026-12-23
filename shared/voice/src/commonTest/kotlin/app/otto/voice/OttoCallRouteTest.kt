package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OttoCallRouteTest {
    private val slowReply = listOf("The belt is worn.", "The coolant is low.", "The battery is weak.", "The tires are fine.", "The oil is clean.")

    private suspend fun TestScope.saidOfTheSlowReply(first: AudioMode, vararg taps: Pair<Long, AudioMode>, tag: String = ""): List<Pair<String, Tone>> {
        val written = slowReply.mapIndexed { at, sentence -> ModelEvent.Text(if (at == 0) "$tag$sentence " else "$sentence ") }
        val parts = OttoCallParts(this, first, rounds = listOf(written), nextTokenMs = 300)
        val calling = launch { parts.call.run() }
        delay(3_000)
        val before = parts.textToSpeech.said.size
        parts.call.type("How is my car?")
        taps.forEach { (waitMs, mode) ->
            delay(waitMs)
            parts.call.switchTo(mode)
        }
        delay(5_000)
        calling.cancel()
        return parts.textToSpeech.said.drop(before)
    }

    @Test
    fun theCallRoutesItsAudioAtTheStartFollowsTheModeAndReleasesItAtTheEnd() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.switchTo(AudioMode.Handset)
        delay(100)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Speaker, AudioMode.Handset, null), parts.routing.routed)
        assertEquals(AudioMode.Handset, parts.call.mode.value)
        assertEquals(CallState.Ended, parts.call.state.value)
        assertEquals(listOf("ring", "pickup"), parts.speaker.played.map { it.what.substringBefore('_') })
        assertEquals(listOf("pickup after_call_start_ms=0", "greeting_heard after_call_start_ms=800"), parts.log.filterNot { it.startsWith("known_issues") })
    }

    @Test
    fun aRouteThatThrowsAtTheStartStillReleasesTheAudio() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, routing = FakeAudioRouting(broken = setOf(AudioMode.Speaker)))
        val failure = assertFailsWith<IllegalStateException> { parts.call.run() }
        assertEquals("route Speaker failed", failure.message)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
    }

    @Test
    fun aCarConnectedAtTheStartTakesTheCallAndOneThatDropsHandsItToTheSpeaker() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, bluetooth = MutableStateFlow(true))
        val calling = launch { parts.call.run() }
        delay(100)
        assertEquals(AudioMode.Handset, parts.call.mode.value)
        parts.bluetooth.value = false
        delay(1)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Handset, AudioMode.Speaker, null), parts.routing.routed)
        assertEquals(AudioMode.Speaker, parts.call.voiceMode.value)
    }

    @Test
    fun aCarThatRefusesTheCallAgainAfterSpeakerOffTurnsTheSpeakerBackOn() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, bluetooth = MutableStateFlow(true))
        val calling = launch { parts.call.run() }
        delay(100)
        parts.refusals.emit(Unit)
        delay(1)
        assertEquals(AudioMode.Speaker, parts.call.mode.value)
        parts.call.switchTo(AudioMode.Handset)
        parts.refusals.emit(Unit)
        delay(1)
        assertEquals(AudioMode.Speaker, parts.call.mode.value)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Handset, AudioMode.Speaker, AudioMode.Handset, AudioMode.Speaker, null), parts.routing.routed)
    }

    @Test
    fun aReplyBegunInChatOnlyIsSpokenFromTheNextSentenceOnceTheSpeakerIsOn() = runTest {
        val said = saidOfTheSlowReply(AudioMode.ChatOnly, 500L to AudioMode.Speaker)
        assertEquals(slowReply.drop(1), said.map { it.first })
    }

    @Test
    fun aReplyThatGoesToChatOnlyAndBackIsSpokenAgainFromTheNextSentence() = runTest {
        val said = saidOfTheSlowReply(AudioMode.Speaker, 550L to AudioMode.ChatOnly, 350L to AudioMode.Speaker)
        assertEquals(slowReply - "The coolant is low.", said.map { it.first })
    }

    @Test
    fun aLaughOpensAReplyOnceAndNeverComesLateAfterChatOnly() = runTest {
        val back = saidOfTheSlowReply(AudioMode.Speaker, 550L to AudioMode.ChatOnly, 350L to AudioMode.Speaker, tag = "[tone:laughing]")
        assertEquals(listOf(Tone.Laughing, Tone.Relaxed, Tone.Relaxed, Tone.Relaxed), back.map { it.second })
        val late = saidOfTheSlowReply(AudioMode.ChatOnly, 500L to AudioMode.Speaker, tag = "[tone:laughing]")
        assertEquals(List(4) { Tone.Relaxed }, late.map { it.second })
    }

    @Test
    fun aLongReplyInChatOnlyToASpokenQuestionLogsNoWaitForTheVoice() = runTest {
        val reply = List(12) { "Part ${it + 1} is fine. " }
        val parts = OttoCallParts(
            this,
            AudioMode.Speaker,
            rounds = listOf(reply.map { ModelEvent.Text(it) }),
            microphone = ScriptedVoice(quiet(4_000), speech(1_024), quiet(3_000)),
            firstTokenMs = listOf(1_500),
            nextTokenMs = 400,
        )
        val calling = launch { parts.call.run() }
        delay(6_000)
        val before = parts.textToSpeech.spoken.size
        parts.call.switchTo(AudioMode.ChatOnly)
        delay(9_000)
        calling.cancel()
        assertEquals(before, parts.textToSpeech.spoken.size)
        assertEquals(reply.joinToString("").trim(), parts.call.transcript.value.last().text.trim())
        assertEquals(emptyList(), parts.log.filter { line -> listOf("tts_first_text", "timed_out", "vendor_failed").any(line::startsWith) })
    }
}
