package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OttosEchoTailTest {
    private class Call<V>(
        scope: TestScope,
        heard: List<String>,
        voiceIn: (Speaker) -> V,
        finalTextMs: Long = 200,
        firstAudioMs: Long = 250,
    ) where V : VoiceActivity, V : Microphone {
        private val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val speaker = FakeSpeaker(clock, audioMs = REPLY_AUDIO_MS)
        private val voice = voiceIn(speaker)
        private val speechToText = FakeSpeechToText(clock, heard = heard, finalTextMs = listOf(finalTextMs))
        val answerer = FakeAnswerer(clock, listOf("You have one code."))
        val coordinator = CallCoordinator(
            voice,
            TurnDetector(voice, FakeTurnEndModel(), timer),
            speechToText,
            answerer,
            SentenceSpeech(FakeTextToSpeech(clock, firstAudioMs = listOf(firstAudioMs)), speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )

        fun windowsSentAt(level: Int) = speechToText.sent.count { it.pcm[0].toInt() == level }

        fun leadInBefore(level: Int, turn: Int) = speechToText.sentPerTurn[turn].indexOfFirst { it.pcm[0].toInt() == level }
    }

    private fun scripted(vararg heard: Heard): (Speaker) -> ScriptedVoice = { ScriptedVoice(*heard) }

    private fun afterTheReply(waitMs: Int, answer: Heard): (Speaker) -> EchoRoom = { speaker ->
        EchoRoom(
            speaker,
            EchoRoom.Cue(afterOttoStops = 1, waitMs = 800, heard = speech(800, level = 8_000)),
            EchoRoom.Cue(afterOttoStops = 2, waitMs = waitMs, heard = answer),
        )
    }

    private val ringAndPickup = echo(RING_AND_PICKUP_MS)

    @Test
    fun ottosLastWordHeardBackJustAfterHeGoesQuietIsNotAnswered() = runTest {
        val call = Call(this, listOf("I"), scripted(ringAndPickup, Heard(320, 0.9f, 4_000), quiet(3_000)))
        call.coordinator.call()
        assertEquals(emptyList(), call.answerer.asked)
    }

    @Test
    fun theUserSpeakingOnceOttosEchoHasDiedAwayIsAnswered() = runTest {
        val call = Call(this, listOf(QUESTION), scripted(ringAndPickup, quiet(960), speech(800, level = 8_000), quiet(3_000)))
        call.coordinator.call()
        assertEquals(listOf(QUESTION), call.answerer.asked)
    }

    @Test
    fun ottosGreetingHeardBackBeforeTheUserSpeaksNeverReachesSpeechToText() = runTest {
        val call = Call(this, listOf(QUESTION), scripted(ringAndPickup, quiet(960), speech(800, level = 8_000), quiet(3_000)))
        call.coordinator.call()
        assertEquals(listOf(QUESTION), call.answerer.asked)
        assertEquals(0, call.windowsSentAt(ringAndPickup.level))
        assertEquals(800 / AudioWindow.MS, call.windowsSentAt(8_000))
    }

    @Test
    fun aLoudAnswerTheMomentOttosReplyStopsIsAnsweredWithAllItsAudio() = runTest {
        val answer = speech(800, level = LOUD_ANSWER_LEVEL)
        val call = Call(this, listOf(QUESTION, ANSWER), afterTheReply(waitMs = 0, answer))
        call.coordinator.call()
        assertEquals(listOf(QUESTION, ANSWER), call.answerer.asked)
        assertEquals(answer.ms / AudioWindow.MS, call.windowsSentAt(LOUD_ANSWER_LEVEL))
        val started = call.marks.all<TurnMark.TurnStart>().last()
        assertEquals(TurnStartVia.Gate, started.via)
        assertTrue(checkNotNull(started.quiet) < TurnDetector.ECHO_TAIL_MS.milliseconds)
    }

    @Test
    fun anAnswerAtNormalVolumeThatStartsInOttosEchoTailIsAnsweredWithItsWholeStart() = runTest {
        val answer = Heard(800, 0.6f, ANSWER_LEVEL)
        val call = Call(this, listOf(QUESTION, ANSWER), afterTheReply(waitMs = 96, answer))
        call.coordinator.call()
        assertEquals(listOf(QUESTION, ANSWER), call.answerer.asked)
        assertEquals(answer.ms / AudioWindow.MS, call.windowsSentAt(ANSWER_LEVEL))
        assertEquals(TurnStartVia.Vad, call.marks.all<TurnMark.TurnStart>().last().via)
    }

    @Test
    fun anAnswerAtNormalVolumeFromTheMomentOttoStopsReachesSpeechToTextWholeAndWithALeadIn() = runTest {
        val answer = Heard(800, 0.6f, ANSWER_LEVEL)
        val call = Call(this, listOf(QUESTION, ANSWER), afterTheReply(waitMs = 0, answer))
        call.coordinator.call()
        assertEquals(listOf(QUESTION, ANSWER), call.answerer.asked)
        assertEquals(answer.ms / AudioWindow.MS, call.windowsSentAt(ANSWER_LEVEL))
        assertEquals(TurnDetector.LEAD_IN_WINDOWS, call.leadInBefore(ANSWER_LEVEL, turn = 1))
    }

    @Test
    fun aCoughThatOttoTalksOnFromInsideHisEchoTailLeavesTheUserAbleToStopHim() = runTest {
        val coughThenWords = { speaker: Speaker ->
            EchoRoom(
                speaker,
                EchoRoom.Cue(afterOttoStops = 1, waitMs = 800, heard = speech(800, level = 8_000)),
                EchoRoom.Cue(afterOttoStops = 1, waitMs = 1_600, heard = speech(576)),
                EchoRoom.Cue(afterOttoStops = 2, waitMs = 1_600, heard = speech(1_504)),
            )
        }
        val call = Call(this, listOf(QUESTION, "", STOP), coughThenWords, finalTextMs = 100, firstAudioMs = 130)
        call.coordinator.call()
        val coughedAtMs = call.speaker.stoppedAtMs.first()
        val talkedOnAtMs = call.speaker.played.first { it.atMs > coughedAtMs }.heardAtMs
        assertTrue(talkedOnAtMs - coughedAtMs < TurnDetector.ECHO_TAIL_MS, "he talked on after ${talkedOnAtMs - coughedAtMs} ms")
        assertEquals(listOf(QUESTION, STOP), call.answerer.asked)
    }

    private companion object {
        const val RING_AND_PICKUP_MS = 1_600
        const val REPLY_AUDIO_MS = 2_000L
        const val ANSWER_LEVEL = 5_001
        const val LOUD_ANSWER_LEVEL = 25_001
        const val QUESTION = "Any codes on my car?"
        const val ANSWER = "Yes, the light came on today."
        const val STOP = "Stop, that's wrong."
    }
}
