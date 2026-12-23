package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SoundsBeforeAnswerTest {
    private val marks = RecordedMarks()
    private val quickSoundEndsAtMs = 800L
    private val fillerAtMs = quickSoundEndsAtMs + SoundsBeforeAnswer.SILENCE_AFTER_QUICK_SOUND.inWholeMilliseconds

    private data class Heard(val atMs: Long, val kind: ClipKind?)

    private suspend fun TestScope.heardWhen(said: String?, textAtMs: Long, saidAtMs: Long = 0, firstAudioMs: Long = 250, asker: TurnAsker = TurnAsker.User, answer: String = "One.", guessReady: Boolean = false): List<Heard> {
        val clock = TestClock(testScheduler.timeSource)
        val speaker = FakeSpeaker(clock)
        val speech = SentenceSpeech(FakeTextToSpeech(clock, firstAudioMs = listOf(firstAudioMs)), speaker, ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val heard = CompletableDeferred<FinalWords>()
        if (said != null) {
            launch {
                delay(saidAtMs)
                heard.complete(FinalWords(said, guessReady))
            }
        }
        speech.speak(flow { delay(textAtMs); emit(ReplyText(answer, Tone.Advisor)) }, asker = asker, heard = heard) {}
        assertEquals(emptyList(), speaker.stoppedAtMs)
        return speaker.played.map { played -> Heard(played.heardAtMs, ClipKind.entries.find { kind -> FakeClipLibrary.recorded.getValue(kind).any { it.id == played.what } }) }
    }

    @Test
    fun aSecondOfSilenceAfterTheQuickSoundBringsOneFiller() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = 9_000)
        assertEquals(listOf(Heard(0, ClipKind.QuestionAck), Heard(fillerAtMs, ClipKind.Filler), Heard(9_250, null)), heard)
        assertEquals(listOf(TurnMark.FillerPlayed(fillerAtMs.milliseconds)), marks.all<TurnMark.FillerPlayed>())
        assertEquals(emptyList(), marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun theFillerIsTimedFromTheEndOfALateQuickSoundNotFromTheStartOfTheReply() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = 9_000, saidAtMs = 1_400)
        assertEquals(listOf(Heard(1_400, ClipKind.QuestionAck), Heard(1_400 + fillerAtMs, ClipKind.Filler)), heard.take(2))
    }

    @Test
    fun answerTextBeforeTheSecondIsOverSkipsTheFillerThoughItsAudioComesAfter() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = fillerAtMs - 100, firstAudioMs = 700)
        assertEquals(listOf(Heard(0, ClipKind.QuestionAck), Heard(fillerAtMs + 600, null)), heard)
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstText)), marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun anAnswerDuringTheQuickSoundWaitsForItAndSkipsTheFiller() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = 100)
        assertEquals(listOf(Heard(0, ClipKind.QuestionAck), Heard(quickSoundEndsAtMs, null)), heard)
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstAudio)), marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun anAnswerOfOnlyAnOpenerGetsNoFillerBeforeItOnceItIsWhole() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = 100, firstAudioMs = fillerAtMs, answer = "Well.")
        assertEquals(listOf(Heard(0, ClipKind.QuestionAck), Heard(100 + fillerAtMs, null)), heard)
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstText)), marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun wordsThatGetNoQuickSoundGetTheFillerOnItsUsualClock() = runTest {
        val heard = heardWhen("Okay thanks a lot", textAtMs = 9_000)
        assertEquals(listOf(Heard(SoundsBeforeAnswer.FILLER_AFTER_TURN_END.inWholeMilliseconds, ClipKind.Filler), Heard(9_250, null)), heard)
    }

    @Test
    fun someoneHurtOrGoneGetsNoFillerEither() = runTest {
        assertEquals(listOf(Heard(9_250, null)), heardWhen("My dad passed away and left me his truck", textAtMs = 9_000))
        assertEquals(emptyList(), marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun aGuessThatIsReadyWhenTheWordsAreFinalPlaysWithNoSoundInFrontOfIt() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = 120, guessReady = true)
        assertEquals(listOf(Heard(370, null)), heard)
        assertEquals(emptyList(), marks.all<TurnMark.AckPlayed>())
    }

    @Test
    fun aReadyGuessWhoseTextDoesNotComeGetsTheQuickSoundTwoHundredMillisecondsLater() = runTest {
        val heard = heardWhen("Why is the car shaking at idle?", textAtMs = 9_000, guessReady = true)
        assertEquals(listOf(Heard(200, ClipKind.QuestionAck), Heard(200 + fillerAtMs, ClipKind.Filler), Heard(9_250, null)), heard)
    }

    @Test
    fun aReadyGuessWhoseTextDoesNotComeKeepsTheFillersClockWhenTheWordsGetNoQuickSound() = runTest {
        val heard = heardWhen("Okay thanks a lot", textAtMs = 9_000, guessReady = true)
        assertEquals(listOf(Heard(SoundsBeforeAnswer.FILLER_AFTER_TURN_END.inWholeMilliseconds, ClipKind.Filler), Heard(9_250, null)), heard)
    }

    @Test
    fun someoneHurtOrGoneGetsNoSoundWhileAReadyGuessIsAwaitedEither() = runTest {
        assertEquals(listOf(Heard(9_250, null)), heardWhen("My dad passed away and left me his truck", textAtMs = 9_000, guessReady = true))
    }

    @Test
    fun aDriveAlertGetsNoSoundAtAll() = runTest {
        assertEquals(listOf(Heard(9_250, null)), heardWhen("Why is the car shaking at idle?", textAtMs = 9_000, asker = TurnAsker.Drive))
        assertEquals(emptyList(), marks.all<TurnMark.FillerSkipped>())
    }

    private class Said(val words: List<String>, val chars: Int, val playedAtMs: List<Long>)

    private suspend fun TestScope.sayTo(clips: ClipLibrary, vararg reply: Pair<Long, String>): Said {
        val clock = TestClock(testScheduler.timeSource)
        val speaker = FakeSpeaker(clock)
        val voice = FakeTextToSpeech(clock)
        val speech = SentenceSpeech(voice, speaker, ClipPicker(clips, Random(1)), TurnTimer(testScheduler.timeSource, marks))
        var chars = 0
        val answer = flow {
            reply.forEach { (afterMs, words) ->
                delay(afterMs)
                emit(ReplyText(words, Tone.Advisor))
            }
        }
        speech.speak(answer, onSpoken = { chars += it.chars }, heard = CompletableDeferred(FinalWords("Can you scan it?", guessReady = false))) {}
        return Said(voice.spoken, chars, speaker.played.map { it.heardAtMs })
    }

    private val okayAndOneSec = FakeClipLibrary(mapOf(ClipKind.NotedAck to listOf(Clip("okay", "Okay.")), ClipKind.Filler to listOf(Clip("one_sec", "One sec."))))
    private val oneSec = FakeClipLibrary(mapOf(ClipKind.Filler to listOf(Clip("one_sec", "One sec."))))

    @Test
    fun theVoiceLeavesOutTheOpenerThatTheQuickSoundSaidAndTheCharsCountItAsSaid() = runTest {
        val said = sayTo(okayAndOneSec, 100L to "Okay, so the big thing is P0420.")
        assertEquals(listOf("the big thing is P0420."), said.words)
        assertEquals("Okay, so the big thing is P0420.".length, said.chars)
    }

    @Test
    fun withNoQuickSoundTheVoiceSaysTheWholeAnswer() = runTest {
        assertEquals(listOf("Okay, so the big thing is P0420."), sayTo(oneSec, 100L to "Okay, so the big thing is P0420.").words)
    }

    @Test
    fun anOpenerAloneIsNoAnswerSoTheFillerStillCoversTheSilenceAfterIt() = runTest {
        val said = sayTo(okayAndOneSec, 100L to "Got it.\n", 5_000L to "The scan is clean.")
        assertEquals(listOf("The scan is clean."), said.words)
        assertEquals(listOf(0L, fillerAtMs, 5_350L), said.playedAtMs)
    }

    @Test
    fun anOpenerThatComesInPiecesIsNoAnswerEither() = runTest {
        val said = sayTo(okayAndOneSec, 100L to "Got", 20L to " it", 20L to ".", 5_000L to " The scan is clean.")
        assertEquals(listOf("The scan is clean."), said.words)
        assertEquals(listOf(0L, fillerAtMs, 5_390L), said.playedAtMs)
    }

    @Test
    fun afterTheFillerTheLineThatSaysHeIsCheckingIsNotSaidButCountsAsSaid() = runTest {
        OttoBrief.CHECKING_THE_CAR.forEach { checking ->
            val said = sayTo(okayAndOneSec, 2_000L to checking, 0L to "\n", 3_000L to "Okay, the scan is clean.")
            assertEquals(listOf("the scan is clean."), said.words)
            assertEquals("$checking\nOkay, the scan is clean.".length, said.chars)
            assertEquals(3, said.playedAtMs.size)
        }
    }

    @Test
    fun withNoFillerBeforeItTheLineThatSaysHeIsCheckingIsSaid() = runTest {
        val said = sayTo(okayAndOneSec, 1_000L to OttoBrief.CHECKING_THE_CAR.first(), 0L to "\n", 3_000L to "The scan is clean.")
        assertEquals(listOf(OttoBrief.CHECKING_THE_CAR.first(), "The scan is clean."), said.words)
        assertEquals(emptyList(), marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun aFirstPieceThatTurnsOutToBeTheAnswerSkipsTheFiller() = runTest {
        val said = sayTo(okayAndOneSec, 100L to "Right", 20L to " now", 5_000L to " it's at 198.")
        assertEquals(listOf("Right now it's at 198."), said.words)
        assertEquals(listOf(0L, 5_370L), said.playedAtMs)
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstText)), marks.all<TurnMark.FillerSkipped>())
    }
}
