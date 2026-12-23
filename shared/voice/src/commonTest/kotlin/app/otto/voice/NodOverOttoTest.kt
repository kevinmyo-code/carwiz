package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class NodOverOttoTest {
    private class Call(
        private val scope: TestScope,
        vararg said: Pair<LongRange, String>,
        question: String = QUESTION,
        reply: List<TimedPiece> = EXPLANATION.map { TimedPiece(300, it) },
        wordsAfterEnd: List<Pair<Long, String>> = emptyList(),
    ) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val marks = RecordedMarks()
        private val speechToText = FakeSpeechToText(clock, heard = listOf(question) + said.map { it.second }, wordsAfterEnd = wordsAfterEnd)
        val answerer = FakeAnswerer(clock, emptyList(), replies = listOf(reply, listOf(TimedPiece(300, NEXT_ANSWER))))
        val speechOut = FakeSpeechOut(clock, SENTENCE_MS.milliseconds, replyAudioPlays = true)
        val coordinator = CallCoordinator(
            ScriptedVoice(),
            OnsetTurns(listOf(1_000L..2_000L) + said.map { it.first }, endsAtMs = CALL_MS),
            speechToText,
            answerer,
            speechOut,
            TurnTimer(scope.testScheduler.timeSource, marks),
        )
        val stoppedAtMs get() = speechOut.stoppedAtMs.filter { it < CALL_MS }
        val letGo get() = marks.all<TurnMark.TurnLetGo>().map { it.why }
        val waited get() = marks.all<TurnMark.NodWaited>().map { it.took }
        val userLines get() = coordinator.transcript.value.filter { it.who == TranscriptLine.Who.User }.map { it.text }
        val ottoLines get() = coordinator.transcript.value.filter { it.who == TranscriptLine.Who.Otto }.map { it.text }
        val wholeSentences get() = speechOut.played.filter { it.endMs - it.startMs == SENTENCE_MS }.map { it.words }

        fun hears(atMs: Long, words: String) = at(atMs) { speechToText.heardSoFar.emit(words) }

        fun at(atMs: Long, action: suspend () -> Unit) = scope.launch {
            delay(atMs - clock.nowMs)
            action()
        }
    }

    @Test
    fun aNodWhileOttoExplainsNeverStopsHimAndTheModelIsNotAskedAboutIt() = runTest {
        val call = Call(this, 5_000L..5_200L to "Yeah.")
        call.coordinator.call()
        assertEquals(emptyList(), call.stoppedAtMs)
        assertEquals(EXPLANATION, call.speechOut.played.map { it.words })
        assertEquals(EXPLANATION, call.wholeSentences)
        assertEquals(listOf(QUESTION), call.answerer.asked)
        assertEquals(listOf(QUESTION, "Yeah."), call.userLines)
        assertEquals(EXPLANATION.joinToString(""), call.ottoLines.last())
        assertEquals(listOf<WhyLetGo>(WhyLetGo.OnlyANod), call.letGo)
        assertEquals(0, call.answerer.interruptions)
    }

    @Test
    fun afterTwoNodsARealInterruptionStillStopsHim() = runTest {
        val call = Call(this, 3_000L..3_200L to "Mm-hm.", 5_000L..5_200L to "Okay.", 7_000L..7_800L to SAFE)
        call.hears(7_300, "Is it")
        call.coordinator.call()
        assertEquals(listOf(7_000 + OnsetTurns.TALKED_OVER_MS), call.stoppedAtMs)
        assertEquals(listOf(QUESTION, SAFE), call.answerer.asked)
    }

    @Test
    fun aNodInTheLastSentenceIsAnsweredOnceHeHasFinishedItWithNoQuickSound() = runTest {
        val call = Call(this, 7_300L..7_500L to "Okay.")
        call.coordinator.call()
        assertEquals(emptyList(), call.stoppedAtMs)
        assertEquals(EXPLANATION + NEXT_ANSWER, call.wholeSentences)
        assertEquals(listOf(QUESTION, "Okay."), call.answerer.asked)
        assertEquals(LAST_SENTENCE_ENDS_MS, call.answerer.turnsAtMs.last())
        assertEquals(null, call.speechOut.heards.last())
        assertEquals(listOf((LAST_SENTENCE_ENDS_MS - 7_700).milliseconds), call.waited)
        assertEquals(1, call.answerer.interruptions)
    }

    @Test
    fun aNodAfterAQuestionInTheSameReplyStopsHimAtOnceAndIsAnswered() = runTest {
        val call = Call(this, 5_000L..5_200L to "Yeah.", reply = listOf("Does it shake at idle? ", "That narrows it down. ", "It's often a coil.").map { TimedPiece(300, it) })
        call.coordinator.call()
        assertEquals(listOf(5_000L), call.stoppedAtMs)
        assertEquals(listOf(QUESTION, "Yeah."), call.answerer.asked)
    }

    @Test
    fun wordsThatGrowPastANodStopHimAtTheWordThatRulesItOut() = runTest {
        val call = Call(this, 5_000L..5_900L to "Yeah, but why?")
        call.hears(5_050, "Yeah")
        call.hears(5_150, "Yeah, but")
        call.coordinator.call()
        assertEquals(listOf(5_150L), call.stoppedAtMs)
        assertEquals(listOf(QUESTION, "Yeah, but why?"), call.answerer.asked)
    }

    @Test
    fun wordsThatRuleOutANodAfterTheUserGoesQuietStopHimBeforeTheFinalTextComes() = runTest {
        val call = Call(this, 5_000L..5_200L to "Yeah, but why?", wordsAfterEnd = listOf(50L to "Yeah, but"))
        call.coordinator.call()
        assertEquals(listOf(5_250L), call.stoppedAtMs)
        assertEquals(listOf(QUESTION, "Yeah, but why?"), call.answerer.asked)
    }

    @Test
    fun aLongNodStopsHimThenHeSaysTheCutSentenceAgainAndGoesOn() = runTest {
        val call = Call(this, 5_000L..5_600L to "Yeah, that makes sense.")
        call.hears(5_300, "Yeah, that")
        call.coordinator.call()
        assertEquals(listOf(5_000 + OnsetTurns.TALKED_OVER_MS), call.stoppedAtMs)
        assertEquals(EXPLANATION, call.wholeSentences)
        assertEquals(listOf(QUESTION), call.answerer.asked)
        assertEquals(EXPLANATION.joinToString(""), call.ottoLines.last())
        assertEquals(listOf<WhyLetGo>(WhyLetGo.OnlyANod), call.letGo)
    }

    @Test
    fun aLongNodInTheLastSentenceIsAnsweredAtOnce() = runTest {
        val call = Call(this, 7_300L..7_900L to "Okay, that makes sense.")
        call.coordinator.call()
        assertEquals(listOf(QUESTION, "Okay, that makes sense."), call.answerer.asked)
        assertEquals(8_100L, call.answerer.turnsAtMs.last())
        assertEquals(emptyList(), call.waited)
    }

    @Test
    fun anOkayToOneSecLeavesTheAnswerOnItsWay() {
        for (okay in listOf(2_300L..2_450L, 2_600L..2_800L, 4_700L..4_900L)) {
            runTest {
                val call = Call(this, okay to "Okay.", reply = slowAnswer)
                call.coordinator.call()
                assertEquals(slowAnswer.map { it.words }, call.wholeSentences, "okay at $okay")
                assertEquals(listOf(QUESTION), call.answerer.asked, "okay at $okay")
            }
        }
    }

    @Test
    fun anOkayRightAfterAnUhIsTheUsersRealAnswer() {
        for (okay in listOf(2_300L..2_450L, 2_600L..2_800L)) {
            runTest {
                val call = Call(this, okay to "Okay.", question = "Uh", reply = slowAnswer)
                call.coordinator.call()
                assertEquals(listOf("Uh", "Okay."), call.answerer.asked, "okay at $okay")
            }
        }
    }

    @Test
    fun whatTheUserSaysWhileANodWaitsIsAnsweredTogetherWithItOnce() {
        for ((next, words) in listOf("Is it safe?" to "Okay. Is it safe?", "Yeah." to "Okay. Yeah.", "" to "Okay.")) {
            runTest {
                val call = Call(this, 7_200L..7_300L to "Okay.", 7_700L..7_850L to next)
                call.coordinator.call()
                assertEquals(listOf(QUESTION, words), call.answerer.asked)
                assertEquals(listOf(QUESTION, words), call.userLines)
            }
        }
    }

    @Test
    fun aHoldWhileANodIsOpenAnswersNothingAndHeGoesOnAfterIt() {
        for (heldAtMs in listOf(7_600L, 8_000L)) {
            runTest {
                val call = Call(this, 7_300L..7_500L to "Okay.")
                call.at(heldAtMs) { call.coordinator.hold() }
                call.at(10_000) { call.coordinator.resume() }
                call.coordinator.call()
                assertEquals(EXPLANATION, call.wholeSentences, "held at $heldAtMs")
                assertEquals(listOf(QUESTION), call.answerer.asked, "held at $heldAtMs")
                assertFalse(call.speechOut.lowered, "held at $heldAtMs")
            }
        }
    }

    @Test
    fun aTypedMessageWhileANodIsOpenIsTheOnlyThingAnswered() {
        for (typedAtMs in listOf(7_600L, 8_000L)) {
            runTest {
                val call = Call(this, 7_300L..7_500L to "Okay.")
                call.at(typedAtMs) { call.coordinator.type(SAFE) }
                call.coordinator.call()
                assertEquals(listOf(QUESTION, SAFE), call.answerer.asked, "typed at $typedAtMs")
                assertEquals(1, call.wholeSentences.count { it == NEXT_ANSWER }, "typed at $typedAtMs")
            }
        }
    }

    @Test
    fun hisVoiceIsLowFromTheUsersSoundUntilTheWordsAreKnownToBeANod() = runTest {
        val heardSoon = Call(this, 5_000L..5_200L to "Got it.")
        heardSoon.hears(5_060, "Got")
        heardSoon.hears(5_120, "Got it")
        heardSoon.coordinator.call()
        assertEquals(listOf(FakeSpeechOut.Lower(5_000, on = true), FakeSpeechOut.Lower(5_120, on = false)), heardSoon.speechOut.lowers)
    }

    @Test
    fun hisVoiceComesBackUpWithTheFinalWordsWhenNoneCameSooner() {
        for (words in listOf("Yeah.", "", SAFE)) {
            runTest {
                val call = Call(this, 5_000L..5_200L to words)
                call.coordinator.call()
                assertEquals(listOf(FakeSpeechOut.Lower(5_000, on = true), FakeSpeechOut.Lower(5_400, on = false)), call.speechOut.lowers, "\"$words\"")
            }
        }
    }

    @Test
    fun aSecondSoundWhileANodWaitsLowersHimAgainUntilItsWordsAreKnown() = runTest {
        val call = Call(this, 7_200L..7_300L to "Okay.", 7_700L..7_850L to "")
        call.coordinator.call()
        assertEquals(listOf(7_200L to true, 7_500L to false, 7_700L to true, 8_050L to false), call.speechOut.lowers.map { it.atMs to it.on })
    }

    @Test
    fun aCallThatEndsWhileTheUserTalksOverHimLeavesHimAtFullVolume() = runTest {
        val call = Call(this, 5_000L..5_200L to "Yeah.")
        val calling = launch { call.coordinator.call() }
        delay(5_100)
        calling.cancelAndJoin()
        assertFalse(call.speechOut.lowered)
    }

    private companion object {
        const val CALL_MS = 20_000L
        const val SENTENCE_MS = 2_000L
        const val LAST_SENTENCE_ENDS_MS = 8_500L
        const val QUESTION = "Why does it shake?"
        const val SAFE = "Is it safe to drive?"
        const val NEXT_ANSWER = "Good. Take it easy."
        val EXPLANATION = listOf("One coil is worn. ", "So one cylinder misses. ", "It's cheap to fix.")
        val slowAnswer = listOf(TimedPiece(300, "One sec. "), TimedPiece(3_500, "One coil is worn. "), TimedPiece(300, "It's cheap to fix."))
    }
}
