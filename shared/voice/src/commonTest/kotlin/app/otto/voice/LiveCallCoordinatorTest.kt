package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class LiveCallCoordinatorTest {
    private val aTurn = ScriptedTurns(1_000L to TurnEvent.UserStarted(preRollWindows = 4), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    private fun reply(atMs: Long) = atMs to LiveEvent.Audio(ReplyAudio(ShortArray(ReplyAudio.SAMPLE_RATE_HZ)))

    @Test
    fun theMicIsSentOnlyDuringTheUsersTurnWithItsPreRoll() = runTest {
        val call = LiveCall(this, aTurn)
        call.runFor(3_000)
        val start = call.voice.said(FakeSpeechToSpeech.START).single()
        val end = call.voice.said(FakeSpeechToSpeech.FINISH).single()
        val audio = call.voice.said(FakeSpeechToSpeech.AUDIO)
        assertEquals(1_000L, start)
        assertEquals(2_000L, end)
        assertTrue(audio.all { it in start..end })
        assertEquals(4 + 1_000 / AudioWindow.MS, audio.size)
    }

    @Test
    fun theCallOpensWithTheSpeechBriefAndAsksTheModelToGreet() = runTest {
        val call = LiveCall(this, aTurn)
        call.runFor(500)
        val setup = call.voice.setups.single()
        assertFalse("[tone:" in setup.brief)
        assertTrue(gtiWithACatalystCode.name!! in setup.facts)
        assertEquals(OttoTool.entries, setup.tools)
        assertTrue(call.voice.asks().single().startsWith("(The call just connected."))
    }

    @Test
    fun aToolCallIsAnsweredThroughTheSharedCarTools() = runTest {
        val asked = LiveEvent.ToolCall("call-1", OttoTool.SummarizeLiveData.toolName, emptyMap())
        val call = LiveCall(this, aTurn, 2_300L to asked)
        call.runFor(3_000)
        assertEquals(listOf(ModelEvent.ToolCall(asked.name, asked.arguments)), call.tools.ran)
        assertEquals(listOf("call-1" to ToolReply("Coolant 90 C.")), call.voice.answers)
    }

    @Test
    fun aBargeInStopsOttosAudioAndStartsANewActivity() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            2_400L to TurnEvent.BargeIn,
            2_400L to TurnEvent.UserStarted(),
        )
        val call = LiveCall(this, turns, reply(2_200))
        call.runFor(2_500)
        assertFalse(call.speaker.playing)
        assertEquals(listOf(1_000L, 2_400L), call.voice.said(FakeSpeechToSpeech.START))
    }

    @Test
    fun replyAudioThatArrivesWhileTheUserTalksIsNotPlayed() = runTest {
        val call = LiveCall(this, aTurn, reply(1_500), reply(2_200))
        call.runFor(3_000)
        assertEquals(listOf(2_200L), call.speaker.played.filter { it.what == "audio" }.map { it.atMs })
    }

    @Test
    fun bothSidesOfTheTurnReachTheTranscriptWithoutTags() = runTest {
        val call = LiveCall(
            this,
            aTurn,
            1_500L to LiveEvent.UserWords("Any codes"),
            1_900L to LiveEvent.UserWords(" on my car?"),
            2_200L to LiveEvent.OttoWords("[tone:calm] You have"),
            2_300L to LiveEvent.OttoWords(" one code."),
            2_400L to LiveEvent.TurnDone,
        )
        call.runFor(3_000)
        assertEquals(
            listOf(TranscriptLine.Who.User to "Any codes on my car?", TranscriptLine.Who.Otto to "You have one code."),
            call.coordinator.transcript.value.map { it.who to it.text },
        )
    }

    @Test
    fun usageIsLoggedWithTheCachedTokens() = runTest {
        val call = LiveCall(this, aTurn, 2_400L to LiveEvent.Usage(input = 5_000, cached = 4_800, output = 90))
        call.runFor(3_000)
        assertTrue("live_usage in=5000 cached=4800 out=90" in call.log)
    }

    @Test
    fun carFactsThatChangeMidCallGoOutBeforeTheNextTurn() = runTest {
        val call = LiveCall(this, aTurn)
        launch {
            delay(500)
            call.tools.adapter = AdapterSeen.Before
        }
        call.runFor(3_000)
        val note = call.voice.notes().single()
        assertTrue(note.startsWith("(The car facts changed."))
        assertTrue("one has connected before" in note)
    }

    @Test
    fun aConnectionThatEndsDropsTheCall() = runTest {
        val call = LiveCall(this, aTurn, endsAtMs = 1_500)
        assertTrue(runCatching { call.coordinator.call() }.isFailure)
        assertEquals(1_500L, call.clock.nowMs)
        assertEquals(CallState.Dropped, call.coordinator.state.value)
        assertEquals(1, call.voice.closes)
    }
}
