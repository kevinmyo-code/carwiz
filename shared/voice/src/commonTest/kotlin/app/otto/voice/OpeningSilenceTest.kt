package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OpeningSilenceTest {
    private class Parts(scope: TestScope, clips: ClipLibrary = FakeClipLibrary(), sounds: suspend FlowCollector<SpeechSound>.() -> Unit) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val speaker = FakeSpeaker(clock)
        val speech = SentenceSpeech(VoiceThatSounds(sounds), speaker, ClipPicker(clips, Random(1)), timer)
        val spoken = mutableListOf<SpokenSentence>()
        val audioAtMs: List<Long> get() = speaker.played.filter { it.what == "audio" }.map { it.atMs }
        val cutsMs: List<Long> get() = marks.all<TurnMark.SilenceCut>().map { it.length.inWholeMilliseconds }

        suspend fun speak(reply: Flow<ReplyText> = replyOf("You have one code.")) = speech.speak(reply, onSpoken = { spoken += it }, asker = TurnAsker.Drive) {}

        suspend fun speakAfterAQuickSound() = speech.speak(
            flow {
                delay(TEXT_AFTER_QUICK_SOUND_MS)
                emit(ReplyText("You have one code.", Tone.Advisor))
            },
            heard = CompletableDeferred(HeardWords("Why is the car shaking at idle?")),
        ) {}
    }

    private fun level(ms: Int, sample: Int) = ShortArray(ms * SAMPLES_IN_TEN_MS / 10) { if (it % 2 == 0) sample.toShort() else (-sample).toShort() }

    private fun silence(ms: Int) = level(ms, 3)

    private fun sound(ms: Int) = level(ms, 4_000)

    private suspend fun FlowCollector<SpeechSound>.audio(vararg parts: ShortArray) = emit(SpeechSound.Audio(ReplyAudio(parts.reduce(ShortArray::plus))))

    private suspend fun FlowCollector<SpeechSound>.sentenceEnd() = emit(SpeechSound.SentenceEnd)

    private fun ShortArray.lastTenMs() = copyOfRange(size - KEPT_SAMPLES, size)

    @Test
    fun theFirstWordPlaysWithoutTheSilenceBeforeItAndTheMarksSaySo() = runTest {
        val parts = Parts(this) {
            delay(100)
            audio(silence(125), sound(300))
        }
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        parts.speak()
        assertEquals(listOf(100L), parts.audioAtMs)
        assertContentEquals(silence(125).lastTenMs() + sound(300), parts.speaker.audio.single().pcm)
        assertEquals(
            listOf(TurnMark.SilenceCut(Playback.lasts(silence(125).size - KEPT_SAMPLES)), TurnMark.FirstAudio(400.milliseconds, Duration.ZERO)),
            parts.marks.marks.filter { it is TurnMark.SilenceCut || it is TurnMark.FirstAudio },
        )
        assertEquals(listOf(115L), parts.cutsMs)
    }

    @Test
    fun aFirstPieceOfOnlySilenceIsNotPlayedAloneAndNoSentenceIsSpokenUntilTheSoundComes() = runTest {
        val parts = Parts(this) {
            audio(silence(100))
            delay(50)
            audio(sound(250))
        }
        val speaking = launch { parts.speak() }
        delay(40)
        assertEquals(emptyList(), parts.audioAtMs)
        assertEquals(0, parts.spoken.size)
        speaking.join()
        assertEquals(listOf(50L), parts.audioAtMs)
        assertContentEquals(silence(100).lastTenMs() + sound(250), parts.speaker.audio.single().pcm)
        assertEquals(1, parts.spoken.size)
    }

    @Test
    fun theSoundWaitsUntilTwoHundredMillisecondsOfItAreInHandAndTheRestPlaysAsItComes() = runTest {
        val parts = Parts(this) {
            audio(silence(50), sound(100))
            repeat(3) {
                delay(20)
                audio(sound(60))
            }
        }
        parts.speak()
        assertEquals(listOf(40L, 60L), parts.audioAtMs)
        assertContentEquals(silence(50).lastTenMs() + sound(100) + sound(60) + sound(60), parts.speaker.audio.first().pcm)
        assertContentEquals(sound(60), parts.speaker.audio.last().pcm)
    }

    @Test
    fun theEndOfAShortSentenceLetsItsSoundGo() = runTest {
        val parts = Parts(this) {
            audio(silence(50), sound(80))
            delay(30)
            sentenceEnd()
            delay(500)
        }
        parts.speak()
        assertEquals(listOf(30L), parts.audioAtMs)
        assertContentEquals(silence(50).lastTenMs() + sound(80), parts.speaker.audio.single().pcm)
    }

    @Test
    fun theEndOfTheVoicesSoundLetsAShortSentenceGoToo() = runTest {
        val parts = Parts(this) {
            audio(silence(50), sound(80))
            delay(30)
        }
        parts.speak()
        assertEquals(listOf(30L), parts.audioAtMs)
        assertEquals(1, parts.spoken.size)
    }

    @Test
    fun aVoiceThatStartsWithSoundPlaysAtOnceAndMarksNoCut() = runTest {
        val parts = Parts(this) {
            audio(sound(40))
            delay(100)
            audio(sound(40))
        }
        parts.speak()
        assertEquals(listOf(0L, 100L), parts.audioAtMs)
        assertEquals(emptyList(), parts.cutsMs)
    }

    @Test
    fun behindAQuickSoundThatStillPlaysNothingIsCutAndTheFirstPieceGoesAtOnce() = runTest {
        val parts = Parts(this) {
            delay(100)
            audio(silence(125))
            delay(50)
            audio(sound(300))
        }
        parts.speakAfterAQuickSound()
        assertEquals(1, parts.marks.all<TurnMark.AckPlayed>().size)
        assertEquals(listOf(TEXT_AFTER_QUICK_SOUND_MS + 100, TEXT_AFTER_QUICK_SOUND_MS + 150), parts.audioAtMs)
        assertContentEquals(silence(125), parts.speaker.audio.first().pcm)
        assertEquals(emptyList(), parts.cutsMs)
    }

    @Test
    fun thirtyMillisecondsAfterAQuickSoundEndedThirtyAreCut() = runTest {
        val parts = Parts(this) {
            delay(QUICK_SOUND_MS - TEXT_AFTER_QUICK_SOUND_MS + 30)
            audio(silence(125), sound(300))
        }
        parts.speakAfterAQuickSound()
        assertEquals(1, parts.marks.all<TurnMark.AckPlayed>().size)
        assertContentEquals(silence(95) + sound(300), parts.speaker.audio.single().pcm)
        assertEquals(listOf(30L), parts.cutsMs)
    }

    @Test
    fun aSoftStartJustOverTheLevelStaysAndTheNoiseAtTheLevelGoes() = runTest {
        val parts = Parts(this) { audio(level(50, 100), level(60, 101), sound(200)) }
        parts.speak()
        assertContentEquals(level(50, 100).lastTenMs() + level(60, 101) + sound(200), parts.speaker.audio.single().pcm)
    }

    @Test
    fun aSentenceOfPureSilencePlaysWholeAndCounts() = runTest {
        val parts = Parts(this) {
            audio(silence(200))
            delay(20)
            audio(silence(200))
            sentenceEnd()
        }
        parts.speak()
        assertEquals(listOf(20L), parts.audioAtMs)
        assertContentEquals(silence(400), parts.speaker.audio.single().pcm)
        assertEquals("You have one code.".length, parts.spoken.single().chars)
        assertEquals(emptyList(), parts.cutsMs)
    }

    @Test
    fun theSilenceBeforeALaterSentenceStaysThoughNothingPlaysByThen() = runTest {
        val parts = Parts(this) {
            audio(silence(125), sound(300))
            sentenceEnd()
            delay(1_000)
            audio(silence(125), sound(300))
            sentenceEnd()
        }
        parts.speak(replyOf("One. Two."))
        assertContentEquals(silence(125) + sound(300), parts.speaker.audio.last().pcm)
        assertEquals(listOf(115L), parts.cutsMs)
    }

    @Test
    fun afterALookUpTheNextWordsStartWithoutTheirSilenceToo() = runTest {
        val parts = Parts(this) {
            audio(silence(125), sound(300))
            sentenceEnd()
        }
        parts.speak(
            flow {
                emit(ReplyText("Let me check.\n", Tone.Advisor))
                delay(5_000)
                emit(ReplyText("You have one code.", Tone.Advisor))
            },
        )
        assertEquals(2, parts.spoken.size)
        assertEquals(listOf(115L, 115L), parts.cutsMs)
    }

    @Test
    fun aSpokenGreetingAndALineTheAppSaysStartWithoutTheirSilenceToo() = runTest {
        val parts = Parts(this, FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup)) {
            audio(silence(125), sound(300))
            sentenceEnd()
        }
        parts.speech.say(parts.speech.greeting(Opening.UserLeads(car = null)).pickup) {}
        delay(2_000)
        parts.speech.say(OttoLine.Spoken("Want the details?", Tone.Advisor)) {}
        assertEquals(listOf(115L, 115L), parts.cutsMs)
        assertContentEquals(silence(125).lastTenMs() + sound(300), parts.speaker.audio.last().pcm)
    }

    @Test
    fun afterABargeInStopTheQuietCountsFromTheStop() = runTest {
        val parts = Parts(this) {
            delay(40)
            audio(silence(125), sound(2_000))
        }
        parts.speak()
        delay(500)
        parts.speech.stop()
        parts.speak()
        assertEquals(listOf(115L, 40L), parts.cutsMs)
    }

    @Test
    fun aStopWhileNothingPlaysDoesNotStartTheQuietAgain() = runTest {
        val parts = Parts(this) {
            delay(40)
            audio(silence(125), sound(300))
        }
        parts.speech.stop()
        parts.speak()
        delay(2_000)
        parts.speech.stop()
        parts.speak()
        assertEquals(listOf(115L, 115L), parts.cutsMs)
    }

    private companion object {
        const val SAMPLES_IN_TEN_MS = 252
        const val KEPT_SAMPLES = 240
        const val QUICK_SOUND_MS = 800L
        const val TEXT_AFTER_QUICK_SOUND_MS = 10L
    }
}
