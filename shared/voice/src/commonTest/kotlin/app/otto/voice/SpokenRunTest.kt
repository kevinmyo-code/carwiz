package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SpokenRunTest {
    private class Parts(scope: TestScope, firstAudioMs: Long = 100, sounds: (suspend FlowCollector<SpeechSound>.() -> Unit)? = null) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val voice = FakeWrittenSpeech(clock, FakeTextToSpeech(clock), firstAudioMs)
        val speech = SentenceSpeech(sounds?.let { VoiceThatSounds(it) } ?: voice, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(scope.testScheduler.timeSource, marks))
        val count = TalkCount()
        val spokenAs = mutableListOf<SpokenSentence>()
        val chars get() = spokenAs.map { it.chars }
        val counted get() = listOf(count.spokenChars, count.heardChars)

        suspend fun speak(reply: Flow<ReplyText>) = speech.speak(reply, onSpoken = {
            spokenAs += it
            count.spoken(it)
        }, asker = TurnAsker.Drive) {}
    }

    private class VoiceThatSounds(private val sounds: suspend FlowCollector<SpeechSound>.() -> Unit) : TextToSpeech {
        override suspend fun warmUp() = Unit

        override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = flow {
            sentences.toList()
            sounds()
        }

        override fun close() = Unit
    }

    private suspend fun FlowCollector<SpeechSound>.audio() = emit(SpeechSound.Audio(ReplyAudio(ShortArray(0))))

    @Test
    fun aSentenceEndClosesOneSentenceAndTheNextAudioStartsTheNextWithItsOwnChars() = runTest {
        val parts = Parts(this)
        val speaking = launch { parts.speak(replyOf("One. Two now. Three.")) }
        delay(50)
        assertEquals(listOf(listOf("One.", "Two now.", "Three.")), parts.voice.runs)
        assertEquals(listOf(0, 0), parts.counted)
        delay(100)
        assertEquals(listOf(4, 0), parts.counted)
        speaking.join()
        assertEquals(listOf(4, 9, 7), parts.chars)
        delay(299)
        assertEquals(listOf(4, 0), parts.counted)
        delay(1)
        assertEquals(listOf(13, 4), parts.counted)
        delay(500)
        assertEquals(listOf(20, 13), parts.counted)
        delay(500)
        assertEquals(listOf(20, 20), parts.counted)
    }

    @Test
    fun cuttingInDuringTheSecondOfThreeSentencesCountsTheFirstAsHeardAndCancelsTheRun() = runTest {
        val parts = Parts(this, firstAudioMs = 400)
        val speaking = launch { parts.speak(replyOf("One. Two now. Three.")) }
        delay(1_000)
        parts.count.freeze()
        speaking.cancel()
        parts.speech.stop()
        delay(5_000)
        assertEquals(listOf("One. Two now.".length, "One.".length), parts.counted)
        assertEquals(1, parts.voice.cancelled)
        assertEquals(1, parts.voice.runs.size)
    }

    @Test
    fun theCountGoesOnAcrossANewToneAGuardDropAStallAndAPauseInsideASentence() = runTest {
        val replies = mapOf(
            "tone" to flowOf(ReplyText("One. ", Tone.Concerned), ReplyText("Two.", Tone.Advisor)),
            "guard" to flowOf(ReplyText("One. ", Tone.Relaxed), ReplyText("Pull over.", Tone.Relaxed)),
            "stall" to flow {
                emit(ReplyText("One. ", Tone.Advisor))
                delay(ReplySentences.WRITING_STALL * 2)
                emit(ReplyText("Two.", Tone.Advisor))
            },
            "pause" to flow {
                emit(ReplyText("One. Two ", Tone.Advisor))
                delay(ReplySentences.WRITING_STALL * 2)
                emit(ReplyText("now.", Tone.Advisor))
            },
        )
        val text = mapOf("tone" to "One. Two.", "guard" to "One. Pull over.", "stall" to "One. Two.", "pause" to "One. Two now.")
        replies.forEach { (why, reply) ->
            val parts = Parts(this)
            parts.speak(reply)
            delay(2_000)
            assertEquals(2, parts.voice.runs.size, why)
            assertEquals(text.getValue(why), parts.voice.runs.flatten().joinToString(" "), why)
            assertEquals(listOf(4, text.getValue(why).length - 4), parts.chars, why)
            assertEquals(List(2) { text.getValue(why).length }, parts.counted, why)
        }
    }

    @Test
    fun aRelaxedAnswerIsOneRunInItsOwnTone() = runTest {
        val parts = Parts(this)
        parts.speak(replyOf("Nice ", "one. ", "It runs ", "fine.", tone = Tone.Relaxed))
        assertEquals(listOf(listOf("Nice one.", "It runs fine.")), parts.voice.runs)
        assertEquals(listOf(Tone.Relaxed), parts.voice.tones)
    }

    @Test
    fun aLineTheAppSaysIsOneRun() = runTest {
        val parts = Parts(this)
        parts.speech.say(OttoLine.Spoken("Hey, it's Otto. What's up?", Tone.Advisor), onSpoken = { parts.spokenAs += it }) {}
        assertEquals(listOf(listOf("Hey, it's Otto.", "What's up?")), parts.voice.runs)
        assertEquals(listOf(15, 11), parts.chars)
    }

    @Test
    fun aVoiceThatIsOffWhileTheFirstWordsAreStillComingSaysAndCountsNothing() = runTest {
        val off = object : TextToSpeech by FakeTextToSpeech(TestClock(testScheduler.timeSource)) {
            override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = emptyFlow()
        }
        val speech = SentenceSpeech(off, FakeSpeaker(TestClock(testScheduler.timeSource)), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, RecordedMarks()))
        val count = TalkCount()
        val slow = flow {
            emit(ReplyText("Your ", Tone.Advisor))
            delay(200)
            emit(ReplyText("car has one code. It is P0420.", Tone.Advisor))
        }
        speech.speak(slow, onSpoken = count::spoken, asker = TurnAsker.Drive) {}
        assertEquals(0, count.handedChars)
    }

    @Test
    fun anErrorInTheMiddleOfARunFailsTheAnswerAndKeepsWhatWasHeard() = runTest {
        val parts = Parts(this) {
            audio()
            emit(SpeechSound.SentenceEnd)
            delay(100)
            throw IllegalStateException("refused")
        }
        assertFailsWith<VendorFailure> { parts.speak(replyOf("One. Two. Three.")) }
        assertEquals(VendorWait.TextToSpeechNextAudio, parts.marks.all<TurnMark.VendorFailed>().single().wait)
        delay(2_000)
        assertEquals(listOf(4, 4), parts.counted)
    }

    @Test
    fun aRunThatEndsWithASentenceEndMissingCountsTheSentencesWhoseAudioCame() = runTest {
        val parts = Parts(this) {
            audio()
            emit(SpeechSound.SentenceEnd)
            audio()
        }
        parts.speak(replyOf("One. Two. Three."))
        delay(2_000)
        assertEquals(listOf(4, 5), parts.chars)
        assertTrue(parts.spokenAs.all { it.heard })
        assertEquals(listOf(9, 9), parts.counted)
    }
}
