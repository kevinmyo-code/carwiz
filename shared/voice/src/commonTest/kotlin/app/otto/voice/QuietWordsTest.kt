package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class QuietWordsTest {
    private class SoundsOverOtto(private val speaker: Speaker, private val sounds: Int) : VoiceActivity, Microphone {
        private val decoder = ScriptedVoice()

        override fun windows(): Flow<AudioWindow> = flow {
            while (speaker.playing) room()
            repeat(800 / AudioWindow.MS) { room() }
            sound(speech(800, level = 8_000))
            repeat(sounds) {
                var talkedMs = 0
                while (talkedMs < BETWEEN_SOUNDS_MS) {
                    if (speaker.playing) talkedMs += AudioWindow.MS
                    room()
                }
                sound(Heard(320, 0.9f, 4_000))
            }
            repeat(5_000 / AudioWindow.MS) { room() }
        }

        override suspend fun speechProbability(window: AudioWindow): Float = decoder.probabilityOf(window)

        private suspend fun FlowCollector<AudioWindow>.sound(heard: Heard) = repeat(heard.ms / AudioWindow.MS) { window(heard) }

        private suspend fun FlowCollector<AudioWindow>.room() = window(if (speaker.playing) CANCELLED_ECHO else silence)

        private suspend fun FlowCollector<AudioWindow>.window(heard: Heard) {
            delay(AudioWindow.MS.toLong())
            emit(ScriptedVoice.windowOf(heard, ScriptedVoice.capturedNow()))
        }
    }

    private class Call(scope: TestScope, overOtto: List<String>, answer: String = ANSWER) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        private val speaker = FakeSpeaker(clock, audioMs = REPLY_AUDIO_MS)
        private val room = SoundsOverOtto(speaker, overOtto.size)
        private val words = WordsSoFar()
        val answerer = FakeAnswerer(clock, listOf(answer))
        val stops get() = marks.all<TurnMark.BargeInStop>().size
        val switches get() = marks.all<TurnMark.BargeInSwitched>()
        val coordinator = CallCoordinator(
            room,
            TurnDetector(room, FakeTurnEndModel(), timer, words = words),
            FakeSpeechToText(clock, heard = listOf(QUESTION) + overOtto),
            answerer,
            SentenceSpeech(FakeTextToSpeech(clock), speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
            words = words,
        )
    }

    @Test
    fun aShortQuietWordStopsOttoHoweverManyCameBefore() = runTest {
        val words = listOf("Stop.", "Wait.", "Hold on.", "No.", "What?")
        val call = Call(this, words)
        call.coordinator.call()
        assertEquals(words.size, call.stops)
        assertEquals(listOf(QUESTION) + words, call.answerer.asked)
        assertEquals(emptyList(), call.switches)
    }

    @Test
    fun aShortNodNeverStopsOttoHoweverManyCameBefore() = runTest {
        val call = Call(this, listOf("Yeah.", "Mm-hm.", "Okay.", "Got it.", "I see."), answer = "$ANSWER The tires can wait.")
        call.coordinator.call()
        assertEquals(0, call.stops)
        assertEquals(listOf(QUESTION), call.answerer.asked)
        assertEquals(emptyList(), call.switches)
    }

    @Test
    fun ottosOwnWordsHeardBackStopHimTwiceAtMost() = runTest {
        val call = Call(this, List(5) { "tree is fine and" })
        call.coordinator.call()
        assertEquals(2, call.stops)
    }

    @Test
    fun aShortNoiseThatKeepsComingNeverStopsOttoAndTurnsBargeInOff() = runTest {
        val call = Call(this, List(5) { "" })
        call.coordinator.call()
        assertEquals(0, call.stops)
        assertEquals(listOf(TurnMark.BargeInSwitched(on = false, floor = CANCELLED_ECHO.level)), call.switches)
    }

    private companion object {
        const val REPLY_AUDIO_MS = 20_000L
        const val BETWEEN_SOUNDS_MS = 2_400
        const val QUESTION = "Any codes on my car?"
        const val ANSWER = "Your battery is fine and your brakes are good."
        val CANCELLED_ECHO = Heard(AudioWindow.MS, 0.1f, 600)
    }
}
