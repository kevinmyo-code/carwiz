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
        turns: TurnDetection = OnsetTurns(listOf(1_000L..2_000L) + said.map { it.first }, endsAtMs = CALL_MS),
    ) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val marks = RecordedMarks()
        private val speechToText = FakeSpeechToText(clock, heard = listOf(question) + said.map { it.second }, wordsAfterEnd = wordsAfterEnd)
        val answerer = FakeAnswerer(clock, emptyList(), replies = listOf(reply, listOf(TimedPiece(300, NEXT_ANSWER))))
        val speechOut = FakeSpeechOut(clock, SENTENCE_MS.milliseconds, replyAudioPlays = true)
        val coordinator = CallCoordinator(
            ScriptedVoice(),
            turns,
            speechToText,
            answerer,
            speechOut,
            TurnTimer(scope.testScheduler.timeSource, marks),
        )
        val stoppedAtMs get() = speechOut.stoppedAtMs.filter { it < CALL_MS }
        val letGo get() = marks.all<TurnMark.TurnLetGo>().map { it.why }
        val waited get() = marks.all<TurnMark.NodWaited>().map { it.took }
        val lowers get() = speechOut.lowers.map { it.atMs to it.on }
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
    fun aNodAsHisLastQuestionBeginsAnswersItWhenTheUserSaysNothingMore() = runTest {
        val call = Call(this, 4_800L..5_000L to "Yeah.", reply = endsInAQuestion)
        call.coordinator.call()
        assertEquals(emptyList(), call.stoppedAtMs)
        assertEquals(endsInAQuestion.map { it.words } + NEXT_ANSWER, call.wholeSentences)
        assertEquals(listOf(QUESTION, "Yeah."), call.answerer.asked)
        assertEquals(6_500 + TIME_TO_ANSWER.inWholeMilliseconds, call.answerer.turnsAtMs.last())
        assertEquals(1, call.answerer.interruptions)
    }

    @Test
    fun aNodAsHisLastQuestionBeginsGoesByOnceTheUserAnswersIt() {
        for (answer in listOf(6_600L..7_200L, 7_900L..8_500L)) {
            runTest {
                val call = Call(this, 4_800L..5_000L to "Yeah.", answer to "Only when it's cold.", reply = endsInAQuestion)
                call.coordinator.call()
                assertEquals(listOf(QUESTION, "Only when it's cold."), call.answerer.asked, "answered at $answer")
                assertEquals(listOf(QUESTION, "Yeah.", "Only when it's cold."), call.userLines, "answered at $answer")
                assertEquals(0, call.answerer.interruptions, "answered at $answer")
            }
        }
    }

    @Test
    fun aNodAsHisLastQuestionBeginsIsNotAnsweredAfterATypedMessageOrAHold() {
        for (atMs in listOf(5_800L, 7_000L)) {
            runTest {
                val call = Call(this, 4_800L..5_000L to "Yeah.", reply = endsInAQuestion)
                call.at(atMs) { call.coordinator.type(SAFE) }
                call.coordinator.call()
                assertEquals(listOf(QUESTION, SAFE), call.answerer.asked, "typed at $atMs")
            }
            runTest {
                val call = Call(this, 4_800L..5_000L to "Yeah.", reply = endsInAQuestion)
                call.at(atMs) { call.coordinator.hold() }
                call.at(10_000) { call.coordinator.resume() }
                call.coordinator.call()
                assertEquals(listOf(QUESTION), call.answerer.asked, "held at $atMs")
            }
        }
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
    fun aSecondYeahWhileHeThinksAboutTheFirstLeavesHisAnswerOnItsWay() = runTest {
        val call = Call(this, 2_600L..2_800L to "Yeah.", question = "Yes.", reply = slowAnswer)
        call.coordinator.call()
        assertEquals(slowAnswer.map { it.words }, call.wholeSentences)
        assertEquals(listOf("Yes."), call.answerer.asked)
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
    fun aHoldWhileANodOrANoiseIsOpenAnswersNothingAndHeGoesOnAfterIt() {
        for ((said, heldAtMs) in listOf(7_300L..7_500L to 7_400L, 7_300L..7_500L to 7_600L, 7_300L..7_500L to 8_000L, 5_000L..5_200L to 5_100L)) {
            for (words in listOf("Okay.", "")) {
                runTest {
                    val call = Call(this, said to words)
                    call.at(heldAtMs) { call.coordinator.hold() }
                    call.at(10_000) { call.coordinator.resume() }
                    call.coordinator.call()
                    assertEquals(EXPLANATION, call.wholeSentences, "\"$words\" at $said, held at $heldAtMs")
                    assertEquals(listOf(QUESTION), call.answerer.asked, "\"$words\" at $said, held at $heldAtMs")
                    assertFalse(call.speechOut.lowered, "\"$words\" at $said, held at $heldAtMs")
                }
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
    fun wordsBegunBeforeATypedMessageStillCountAsTalkOverItsAnswer() {
        for ((words, answeredAtMs) in listOf(SAFE to 2_200L, "Okay." to 3_200L)) {
            runTest {
                val leftOpen = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Short), openUntilMs = CALL_MS)
                val call = Call(this, question = words, reply = listOf(TimedPiece(100, "One coil is worn.")), turns = leftOpen)
                call.at(1_100) { call.coordinator.type(QUESTION) }
                call.coordinator.call()
                assertEquals(listOf(QUESTION, words), call.answerer.asked)
                assertEquals(answeredAtMs, call.answerer.turnsAtMs.last(), words)
                assertEquals(answeredAtMs, call.speechOut.played.first { it.words == "One coil is worn." }.endMs, words)
            }
        }
    }

    @Test
    fun hisVoiceComesBackUpWhenTheUserGoesQuietAfterANodAndDropsAgainWhenTheyTalkOn() = runTest {
        val call = Call(
            this,
            5_000L..6_200L to "Yeah. Got it.",
            turns = ScriptedTurns(
                1_000L to TurnEvent.UserStarted(),
                2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
                5_000L to TurnEvent.UserStarted(via = TurnStartVia.Gate),
                5_400L to TurnEvent.UserPaused,
                5_600L to TurnEvent.UserKeptTalking,
                5_900L to TurnEvent.UserPaused,
                6_200L to TurnEvent.UserFinished(TurnEndReason.Early),
                openUntilMs = CALL_MS,
            ),
        )
        call.hears(5_200, "Yeah")
        call.coordinator.call()
        assertEquals(listOf(5_000L to true, 5_400L to false, 5_600L to true, 5_900L to false), call.lowers)
        assertEquals(emptyList(), call.stoppedAtMs)
    }

    @Test
    fun hisVoiceStaysLowThroughAYeahThatTurnsIntoAQuestion() = runTest {
        val call = Call(this, 5_000L..5_900L to "Yeah, but why?")
        call.hears(5_050, "Yeah")
        call.hears(5_150, "Yeah, but")
        call.coordinator.call()
        assertEquals(listOf(5_150L), call.stoppedAtMs)
        assertEquals(listOf(5_000L to true, 5_150L to false), call.lowers)
    }

    @Test
    fun hisVoiceComesBackUpWithTheFinalWordsWhenNoneCameSooner() {
        for (words in listOf("Yeah.", "", SAFE)) {
            runTest {
                val call = Call(this, 5_000L..5_200L to words)
                call.coordinator.call()
                assertEquals(listOf(5_000L to true, 5_400L to false), call.lowers, "\"$words\"")
            }
        }
    }

    @Test
    fun aSecondSoundWhileANodWaitsLowersHimAgainUntilItsWordsAreKnown() = runTest {
        val call = Call(this, 7_200L..7_300L to "Okay.", 7_700L..7_850L to "")
        call.coordinator.call()
        assertEquals(listOf(7_200L to true, 7_500L to false, 7_700L to true, 8_050L to false), call.lowers)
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
        val endsInAQuestion = listOf("It could be the coil. ", "Does it shake at idle?").map { TimedPiece(300, it) }
        val slowAnswer = listOf(TimedPiece(300, "One sec. "), TimedPiece(3_500, "One coil is worn. "), TimedPiece(300, "It's cheap to fix."))
    }
}
