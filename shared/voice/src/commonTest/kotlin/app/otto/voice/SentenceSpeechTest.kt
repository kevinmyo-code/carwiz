package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.random.Random
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SentenceSpeechTest {
    private val marks = RecordedMarks()

    private class Parts(val timer: TurnTimer, val tts: FakeTextToSpeech, val speaker: FakeSpeaker) {
        val speech = SentenceSpeech(tts, speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer)
    }

    private fun TestScope.parts(firstAudioMs: Long = 250): Parts {
        val clock = TestClock(testScheduler.timeSource)
        return Parts(TurnTimer(testScheduler.timeSource, marks), FakeTextToSpeech(clock, firstAudioMs = listOf(firstAudioMs)), FakeSpeaker(clock))
    }

    @Test
    fun aRecordedGreetingPlaysAtOnce() = runTest {
        val parts = parts()
        val greeting = parts.speech.greeting(Opening.UserLeads(car = null)).pickup
        var startedAtMs: Long? = null
        parts.speech.say(greeting) { startedAtMs = parts.speaker.played.last().atMs }
        val played = parts.speaker.played.single()
        assertTrue(clip(played.what) in FakeClipLibrary.recorded.getValue(ClipKind.Pickup), "played $played")
        assertEquals(OttoLine.Recorded(clip(played.what)), greeting)
        assertEquals(0L, startedAtMs)
        assertEquals(emptyList(), parts.tts.spoken)
    }

    @Test
    fun theNextGreetingIsADifferentVariant() = runTest {
        val parts = parts()
        repeat(2) { parts.speech.say(parts.speech.greeting(Opening.UserLeads(car = null)).pickup) {} }
        val (first, second) = parts.speaker.played.map { it.what }
        assertNotEquals(first, second)
    }

    @Test
    fun withNoRecordedPickupTheGreetingIsSpokenAndStartsWithItsFirstAudio() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val tts = FakeTextToSpeech(clock)
        val speaker = FakeSpeaker(clock)
        val unrecorded = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup)
        val speech = SentenceSpeech(tts, speaker, ClipPicker(unrecorded, Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val greeting = speech.greeting(Opening.UserLeads(car = null)).pickup
        var startedAtMs: Long? = null
        speech.say(greeting) { startedAtMs = clock.nowMs }
        assertEquals(greeting.words, tts.spoken.joinToString(" "))
        assertEquals(FakeSpeaker.Played(250, "audio", 250), speaker.played.first())
        assertEquals(250L, startedAtMs)
    }

    @Test
    fun eachSentenceIsSpokenAsSoonAsItIsWhole() = runTest {
        val parts = parts()
        parts.speech.speak(replyOf("You have one co", "de. It is P0420. Want the", " details?")) {}
        assertEquals(listOf("You have one code.", "It is P0420.", "Want the details?"), parts.tts.spoken)
        assertEquals(listOf(250L, 500L, 750L), parts.speaker.played.map { it.atMs })
    }

    @Test
    fun eachPieceOfReplyAudioIsReportedAsItReachesTheSpeaker() = runTest {
        val parts = parts()
        val reportedAtMs = mutableListOf<Long>()
        parts.speech.speak(replyOf("One. Two.")) { reportedAtMs += parts.speaker.played.last().atMs }
        assertEquals(listOf(250L, 500L), reportedAtMs)
    }

    @Test
    fun theFirstAnswerAudioIsMarkedOnceFromTheUsersLastWord() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        parts.speech.speak(replyOf("One. Two.")) {}
        assertEquals(listOf(TurnMark.FirstAudio(550.milliseconds)), marks.all<TurnMark.FirstAudio>())
    }

    @Test
    fun theFirstTextHandedToAVoiceThatTakesWholeSentencesIsMarkedOnce() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        val reply = flow {
            delay(100)
            emit(ReplyText("One. Two.", Tone.Advisor))
        }
        parts.speech.speak(reply) {}
        assertEquals(listOf(TurnMark.TtsFirstText(400.milliseconds)), marks.all<TurnMark.TtsFirstText>())
    }

    @Test
    fun theFirstPieceHandedToAVoiceThatTakesWrittenTextIsMarkedOnce() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val speech = SentenceSpeech(FakeWrittenSpeech(clock, FakeTextToSpeech(clock)), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer)
        timer.turnEnded(TurnEndReason.Finished, 352.milliseconds)
        val reply = flow {
            emit(ReplyText("Your car ", Tone.Advisor))
            delay(60)
            emit(ReplyText("has one code. It is P0420.", Tone.Advisor))
        }
        speech.speak(reply, asker = TurnAsker.Drive) {}
        assertEquals(listOf(TurnMark.TtsFirstText(412.milliseconds)), marks.all<TurnMark.TtsFirstText>())
    }

    @Test
    fun aLateAnswerGetsOneRecordedFillerAndTheClockStillWaitsForTheAnswer() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        var answerAudio = 0
        parts.speech.speak(flow { delay(2_000); emit(ReplyText("One. Two.", Tone.Advisor)) }) { answerAudio++ }
        val filler = parts.speaker.played.first()
        assertEquals(SentenceSpeech.FILLER_AFTER_TURN_END_MS, filler.atMs)
        assertTrue(clip(filler.what) in FakeClipLibrary.recorded.getValue(ClipKind.Filler), "played $filler")
        assertEquals(listOf(2_250L, 2_500L), parts.speaker.played.drop(1).map { it.atMs })
        assertEquals(2, answerAudio)
        assertEquals(listOf(TurnMark.FirstAudio(2_550.milliseconds)), marks.all<TurnMark.FirstAudio>())
    }

    @Test
    fun theUsersFinalWordsBringAQuickAcknowledgementBeforeTheAnswer() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        val heard = CompletableDeferred<String>()
        launch {
            delay(350)
            heard.complete("My check engine light came on")
        }
        parts.speech.speak(flow { delay(400); emit(ReplyText("One.", Tone.Advisor)) }, heard = heard) {}
        val ack = parts.speaker.played.first()
        assertEquals(350L, ack.atMs)
        assertTrue(clip(ack.what) in FakeClipLibrary.recorded.getValue(ClipKind.Ack), "played $ack")
        assertEquals(listOf(TurnMark.AckPlayed(ClipKind.Ack, 650.milliseconds)), marks.all<TurnMark.AckPlayed>())
        assertEquals(listOf(FakeSpeaker.Played(650, "audio", ack.heardAtMs + 800)), parts.speaker.played.drop(1))
    }

    @Test
    fun anAcknowledgedTurnGetsNoFillerToo() = runTest {
        val parts = parts()
        val heard = CompletableDeferred("Why is the car shaking at idle?")
        parts.speech.speak(flow { delay(3_000); emit(ReplyText("One.", Tone.Advisor)) }, heard = heard) {}
        assertEquals(listOf(0L, 3_250L), parts.speaker.played.map { it.atMs })
        assertTrue(clip(parts.speaker.played.first().what) in FakeClipLibrary.recorded.getValue(ClipKind.QuestionAck))
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.Acked)), marks.all<TurnMark.FillerSkipped>())
        assertEquals(emptyList(), marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun answerTextThatCameBeforeTheWordsWereFinalSkipsTheAcknowledgement() = runTest {
        val parts = parts(firstAudioMs = 700)
        val heard = CompletableDeferred<String>()
        launch {
            delay(500)
            heard.complete("My check engine light came on")
        }
        parts.speech.speak(flow { delay(200); emit(ReplyText("One.", Tone.Advisor)) }, heard = heard) {}
        assertEquals(listOf(900L), parts.speaker.played.map { it.atMs })
        assertEquals(emptyList(), marks.all<TurnMark.AckPlayed>())
    }

    @Test
    fun wordsThatNeverCameBringNoAcknowledgementAndTheFillerStillCoversALateAnswer() = runTest {
        val parts = parts()
        parts.speech.speak(flow { delay(2_000); emit(ReplyText("One.", Tone.Advisor)) }, heard = CompletableDeferred()) {}
        assertEquals(listOf(SentenceSpeech.FILLER_AFTER_TURN_END_MS, 2_250L), parts.speaker.played.map { it.atMs })
        assertEquals(emptyList(), marks.all<TurnMark.AckPlayed>())
    }

    @Test
    fun aLateDriveAlertReplyGetsNoFiller() = runTest {
        val parts = parts()
        parts.speech.speak(flow { delay(2_000); emit(ReplyText("Engine's hot.", Tone.Steady)) }, asker = TurnAsker.Drive) {}
        assertEquals(listOf(2_250L), parts.speaker.played.map { it.atMs })
        assertEquals(emptyList(), marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun aVerySlowAnswerStillGetsOnlyOneFiller() = runTest {
        val parts = parts()
        parts.speech.speak(flow { delay(9_000); emit(ReplyText("One.", Tone.Advisor)) }) {}
        assertEquals(listOf(SentenceSpeech.FILLER_AFTER_TURN_END_MS, 9_250L), parts.speaker.played.map { it.atMs })
    }

    @Test
    fun anAnswerThatStartsInTimeGetsNoFiller() = runTest {
        val parts = parts()
        val audioAtMs = SentenceSpeech.FILLER_AFTER_TURN_END_MS - 1
        parts.speech.speak(flow { delay(audioAtMs - 250); emit(ReplyText("One.", Tone.Advisor)) }) {}
        assertEquals(listOf(FakeSpeaker.Played(audioAtMs, "audio", audioAtMs)), parts.speaker.played)
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstAudio)), marks.all<TurnMark.FillerSkipped>())
    }

    @Test
    fun answerTextThatCameBeforeTheFillerIsDueSkipsTheFillerThoughItsAudioComesAfter() = runTest {
        val parts = parts(firstAudioMs = 700)
        val textAtMs = SentenceSpeech.FILLER_AFTER_TURN_END_MS - 300
        parts.speech.speak(flow { delay(textAtMs); emit(ReplyText("One.", Tone.Advisor)) }) {}
        assertEquals(listOf(FakeSpeaker.Played(textAtMs + 700, "audio", textAtMs + 700)), parts.speaker.played)
        assertEquals(listOf(TurnMark.FillerSkipped(FillerSkip.FirstText)), marks.all<TurnMark.FillerSkipped>())
        assertEquals(emptyList(), marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun answerTextJustAfterTheFillerStartsCutsTheFillerSoTheAnswerIsHeardWhenMarked() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        val textAtMs = SentenceSpeech.FILLER_AFTER_TURN_END_MS + 1
        val audioAtMs = textAtMs + 250
        parts.speech.speak(flow { delay(textAtMs); emit(ReplyText("One. Two.", Tone.Advisor)) }) {}
        val (filler, first, second) = parts.speaker.played
        assertEquals(SentenceSpeech.FILLER_AFTER_TURN_END_MS, filler.atMs)
        assertEquals(audioAtMs, first.heardAtMs)
        assertEquals(listOf(TurnMark.FirstAudio((first.heardAtMs + 300).milliseconds)), marks.all<TurnMark.FirstAudio>())
        assertEquals(first.heardAtMs + 500, second.heardAtMs)
    }

    @Test
    fun aReplyThatEndsBeforeTheFillerIsDueLeavesNoFillerBehind() = runTest {
        val parts = parts()
        parts.speech.speak(replyOf()) {}
        delay(10_000)
        assertEquals(emptyList(), parts.speaker.played)
    }

    @Test
    fun anApologyIsARecordedVariantAndNeverTheAnswersFirstWord() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        parts.speech.apologise(TurnAsker.User)
        parts.speech.apologise(TurnAsker.User)
        val (first, second) = parts.speaker.played.map { it.what }
        assertNotEquals(first, second)
        val apologies = FakeClipLibrary.recorded.getValue(ClipKind.Apology)
        assertTrue(clip(first) in apologies && clip(second) in apologies, "played $first, $second")
        assertEquals(emptyList(), marks.all<TurnMark.FirstAudio>())
    }

    @Test
    fun anAppTurnsApologyIsTheAppTurnLineAndAUserTurnsIsTheApology() = runTest {
        val parts = parts()
        parts.speech.apologise(TurnAsker.App)
        parts.speech.apologise(TurnAsker.User)
        val (app, user) = parts.speaker.played.map { clip(it.what) }
        assertTrue(app in FakeClipLibrary.recorded.getValue(ClipKind.AppTurnApology), "played $app")
        assertTrue(user in FakeClipLibrary.recorded.getValue(ClipKind.Apology), "played $user")
    }

    @Test
    fun stoppingAfterABargeInSilencesTheSpeakerAndMarksTheStop() = runTest {
        val parts = parts()
        parts.speaker.play(clip("pickup_1"))
        parts.timer.bargeInHeard()
        parts.speech.stop()
        assertFalse(parts.speech.playing)
        assertEquals(listOf<TurnMark>(TurnMark.BargeInStop(0.milliseconds)), marks.marks)
    }

    @Test
    fun eachSentenceCountsAsSpokenOnceAllItsAudioReachesTheSpeaker() = runTest {
        val parts = parts()
        var spokenChars = 0
        val spoken = mutableListOf<Pair<Long, String>>()
        parts.speech.speak(replyOf("One. Tw", "o."), onSpoken = {
            spokenChars += it.chars
            spoken += parts.speaker.played.size.toLong() to "One. Two.".take(spokenChars)
        }) {}
        assertEquals(listOf(1L to "One.", 2L to "One. Two."), spoken)
    }

    @Test
    fun eachSentenceIsSpokenWhenItsAudioStartsAndHeardWhenItEndsBehindWhatIsQueued() = runTest {
        val parts = parts()
        val count = TalkCount()
        parts.speech.speak(replyOf("One. Two."), onSpoken = count::spoken) {}
        assertEquals(listOf(4, 0), listOf(count.spokenChars, count.heardChars))
        delay(250)
        assertEquals(listOf(9, 4), listOf(count.spokenChars, count.heardChars))
        delay(500)
        assertEquals(listOf(9, 9), listOf(count.spokenChars, count.heardChars))
    }

    @Test
    fun stoppingTheSpeechVoidsSentencesThatHadNotStartedOrEnded() = runTest {
        val parts = parts()
        val count = TalkCount()
        parts.speech.speak(replyOf("One. Two."), onSpoken = count::spoken) {}
        delay(100)
        parts.speech.stop()
        delay(2_000)
        assertEquals(listOf(4, 0), listOf(count.spokenChars, count.heardChars))
    }

    @Test
    fun aSentenceWithNoAudioLeavesNoGapInTheCountOfTheSentencesAfterIt() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val tts = FakeTextToSpeech(clock, silent = setOf("Two."))
        val speech = SentenceSpeech(tts, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val count = TalkCount()
        speech.speak(replyOf("One. Two. Three."), onSpoken = count::spoken) {}
        delay(2_000)
        assertEquals("One. Two. Three.".length, count.heardChars)
    }

    @Test
    fun aSentenceInSeveralChunksIsSpokenFromItsFirstAudioAndHeardAfterItsLast() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val tts = FakeTextToSpeech(clock, laterAudioMs = listOf(1_000))
        val speech = SentenceSpeech(tts, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val count = TalkCount()
        val speaking = launch { speech.speak(replyOf("One."), onSpoken = count::spoken) {} }
        delay(500)
        assertEquals(listOf(4, 0), listOf(count.spokenChars, count.heardChars))
        delay(1_000)
        assertEquals(listOf(4, 0), listOf(count.spokenChars, count.heardChars))
        speaking.join()
        delay(500)
        assertEquals(listOf(4, 4), listOf(count.spokenChars, count.heardChars))
    }

    @Test
    fun aSentenceTheVoiceGivesNoAudioForDoesNotCountAsSpoken() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val silent = object : TextToSpeech {
            override suspend fun warmUp() = Unit

            override fun speak(run: Flow<SpeechPiece>, tone: Tone): Flow<SpeechSound> = emptyFlow()

            override fun close() = Unit
        }
        val speech = SentenceSpeech(silent, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val spoken = mutableListOf<Int>()
        speech.speak(replyOf("One. Two."), onSpoken = { spoken += it.chars }) {}
        assertEquals(emptyList(), spoken)
    }

    @Test
    fun aRecordedLineCountsAsSpokenWhenItIsPlayed() = runTest {
        val parts = parts()
        val line = OttoLine.Recorded(clip("pickup_1"))
        var spoken = 0
        parts.speech.say(line, onSpoken = { spoken += it.chars }) {}
        assertEquals(line.words.length, spoken)
    }

    @Test
    fun aRecordedLineTheSpeakerDropsDoesNotCountAsSpoken() = runTest {
        val dropping = object : Speaker {
            override val playing = false
            override val untilQuiet = Duration.ZERO

            override fun play(clip: Clip) = Unit

            override fun play(audio: ReplyAudio) = Unit

            override fun stop() = Unit
        }
        val speech = SentenceSpeech(FakeTextToSpeech(TestClock(testScheduler.timeSource)), dropping, ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        var spoken = 0
        speech.say(OttoLine.Recorded(clip("pickup_1")), onSpoken = { spoken += it.chars }) {}
        assertEquals(0, spoken)
    }

    @Test
    fun aLateAnswersFillerIsMarkedFromWhenTheReplyStarted() = runTest {
        val parts = parts()
        parts.speech.speak(flow { delay(2_000); emit(ReplyText("One.", Tone.Advisor)) }) {}
        assertEquals(listOf(TurnMark.FillerPlayed(SentenceSpeech.FILLER_AFTER_TURN_END_MS.milliseconds)), marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun anAnswerInTimeMarksNoFiller() = runTest {
        val parts = parts()
        parts.speech.speak(replyOf("One.")) {}
        delay(10_000)
        assertEquals(emptyList(), marks.all<TurnMark.FillerPlayed>())
    }

    @Test
    fun withAVoiceThatTakesWrittenTextTheFirstSentenceIsHeardBeforeItIsWhole() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val writer = FakeWrittenSpeech(clock, FakeTextToSpeech(clock), firstAudioMs = 100)
        val speaker = FakeSpeaker(clock)
        val speech = SentenceSpeech(writer, speaker, ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val reply = flow {
            emit(ReplyText("Your car has one ", Tone.Advisor))
            delay(400)
            emit(ReplyText("code. It is P0420.", Tone.Advisor))
        }
        speech.speak(reply, asker = TurnAsker.Drive) {}
        assertEquals(100L, speaker.played.first().atMs)
        val pieces = listOf("Your car has one ", "code.", null, " It is ", "P0420.", null)
        assertEquals(listOf(listOf(0L, 400L, 400L, 400L, 400L, 400L).zip(pieces) { at, words -> at to (words?.let(SpeechPiece::Words) ?: SpeechPiece.SentenceEnd) }), writer.written)
    }

    @Test
    fun aWrittenSentenceCountsAllItsCharsOnceItsTextIsWhole() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val writer = FakeWrittenSpeech(clock, FakeTextToSpeech(clock))
        val speech = SentenceSpeech(writer, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(testScheduler.timeSource, marks))
        val spoken = mutableListOf<SpokenSentence>()
        speech.speak(replyOf("Your car ", "has one code. ", "It is P0420."), onSpoken = { spoken += it }, asker = TurnAsker.Drive) {}
        assertEquals(listOf("Your car has one code.".length, " It is P0420.".length), spoken.map { it.chars })
    }
}
