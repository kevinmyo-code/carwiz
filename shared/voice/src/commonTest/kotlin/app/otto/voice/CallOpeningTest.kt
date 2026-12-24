package app.otto.voice

import app.otto.model.CriticalGap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CallOpeningTest {
    private class Call(
        val scope: TestScope,
        car: CarSnapshot,
        turns: TurnDetection = ScriptedTurns(),
        clips: ClipLibrary = unrecorded,
        firstAudioMs: List<Long> = listOf(250),
        interims: List<String> = emptyList(),
        refusal: Exception? = null,
        speechToTextRefusal: Exception? = null,
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val textToSpeech = FakeTextToSpeech(clock, firstAudioMs = firstAudioMs, refusal = refusal)
        val speaker = FakeSpeaker(clock)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(REPLY))))
        val speechToText = FakeSpeechToText(clock, heard = listOf(ANSWER), interims = interims, warmUpRefusal = speechToTextRefusal)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(5_000)),
            turns,
            speechToText,
            ModelAndTools(model, FakeCarTools(snapshot = car), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(textToSpeech, speaker, ClipPicker(clips, Random(1)), timer),
            timer,
        )

        val greeting: String get() = coordinator.transcript.value.first().text

        fun at(atMs: Long, check: () -> Unit) {
            scope.launch {
                delay(atMs - clock.nowMs)
                check()
            }
        }
    }

    private val anAnswer = ScriptedTurns(2_000L to TurnEvent.UserStarted(), 3_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    @Test
    fun theRingPlaysFirstWhileTheGreetingIsFetchedAndAGreetingReadyEarlyWaitsForTheRingToEnd() = runTest {
        val call = Call(this, gtiWithACatalystCode)
        call.coordinator.call()
        assertEquals(
            listOf(FakeSpeaker.Played(0, "ring_1", 0), FakeSpeaker.Played(250, "audio", RING_MS)),
            call.speaker.played.take(2),
        )
    }

    @Test
    fun aGreetingSlowerThanTheRingStartsTheMomentItsAudioArrives() = runTest {
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(1_200))
        call.coordinator.call()
        assertEquals(FakeSpeaker.Played(1_200, "audio", 1_200), call.speaker.played[1])
    }

    @Test
    fun aRecordedPickupFollowsTheRing() = runTest {
        val call = Call(this, gtiWithACatalystCode, clips = FakeClipLibrary())
        call.coordinator.call()
        assertEquals(listOf(0L to "ring", RING_MS to "pickup"), call.speaker.played.take(2).map { it.heardAtMs to it.what.substringBefore('_') })
    }

    @Test
    fun withNoRecordedRingOttoPlaysAShortToneOfHisOwnAndTheGreetingFollowsIt() = runTest {
        val call = Call(this, gtiWithACatalystCode, clips = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup - ClipKind.Ring))
        call.coordinator.call()
        assertEquals(listOf(0L to 0L, 250L to RingTone.LENGTH_MS.toLong()), call.speaker.played.take(2).map { it.atMs to it.heardAtMs })
    }

    @Test
    fun hangingUpDuringTheRingEndsTheCallAndOttoNeverPicksUp() = runTest {
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(1_000))
        val calling = launch { call.coordinator.call() }
        delay(400)
        calling.cancel()
        calling.join()
        assertFalse(call.speaker.playing)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        delay(5_000)
        assertEquals(emptyList(), call.marks.all<TurnMark.Pickup>())
        assertEquals(listOf("ring_1"), call.speaker.played.map { it.what })
    }

    @Test
    fun withNoRecordedPickupOttoSpeaksHisGreetingAtPickupBeforeTheUserSaysAnything() = runTest {
        val call = Call(this, gtiWithACatalystCode)
        call.coordinator.call()
        assertTrue(call.greeting in SpokenGreetings.pickups(followUpComing = true), "greeted with ${call.greeting}")
        assertEquals(call.greeting, call.textToSpeech.spoken.first())
        assertEquals(250L, call.speaker.played.first { it.what == "audio" }.atMs)
        assertEquals(otto(call.greeting), call.coordinator.transcript.value.untimed().first())
    }

    @Test
    fun aRecordedPickupIsHandedOverAtOnceInPlaceOfTheSpokenGreeting() = runTest {
        val call = Call(this, gtiWithACatalystCode, clips = FakeClipLibrary())
        call.coordinator.call()
        val played = call.speaker.played.single { it.what.startsWith("pickup") }
        assertEquals(0L, played.atMs)
        assertEquals(clip(played.what).words, call.greeting)
        assertTrue(call.greeting !in call.textToSpeech.spoken, "spoke ${call.textToSpeech.spoken}")
        assertEquals(listOf(TurnMark.Pickup(0.milliseconds)), call.marks.all<TurnMark.Pickup>())
    }

    @Test
    fun thePickupMarkIsTheMomentTheSpokenGreetingsAudioArrivesNotTheRing() = runTest {
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(640))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.Pickup(640.milliseconds)), call.marks.all<TurnMark.Pickup>())
    }

    @Test
    fun theSpeechConnectionIsWarmedOnceTheMomentTheCallOpens() = runTest {
        val call = Call(this, gtiWithACatalystCode, anAnswer)
        call.coordinator.call()
        assertEquals(listOf(0L), call.textToSpeech.warmUpsAtMs)
    }

    @Test
    fun aGreetingReadyBeforeTheRingEndsIsHeardWhenTheRingEnds() = runTest {
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(250))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.Pickup(250.milliseconds)), call.marks.all<TurnMark.Pickup>())
        assertEquals(listOf(TurnMark.GreetingHeard(RING_MS.milliseconds)), call.marks.all<TurnMark.GreetingHeard>())
    }

    @Test
    fun aGreetingSlowerThanTheRingIsHeardTheMomentItsAudioArrives() = runTest {
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(1_200))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.GreetingHeard(1_200.milliseconds)), call.marks.all<TurnMark.GreetingHeard>())
    }

    @Test
    fun aRecordedPickupHandedOverAtOnceIsHeardWhenTheRingEnds() = runTest {
        val call = Call(this, gtiWithACatalystCode, clips = FakeClipLibrary())
        call.coordinator.call()
        assertEquals(listOf(TurnMark.GreetingHeard(RING_MS.milliseconds)), call.marks.all<TurnMark.GreetingHeard>())
    }

    @Test
    fun aUserAtTheDailyLimitHearsTheLimitLineAfterTheRingAndTheCallEndsWithNoModelCall() = runTest {
        val call = Call(this, gtiWithACatalystCode, anAnswer, firstAudioMs = listOf(300), refusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf(0L to "ring", RING_MS to "limitreached"), call.speaker.played.map { it.heardAtMs to it.what.substringBefore('_') })
        val limitLine = clip(call.speaker.played.last().what).words
        assertEquals(listOf(otto(limitLine)), call.coordinator.transcript.value.untimed())
        assertEquals(emptyList(), call.model.asked)
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(RING_MS + 800, call.clock.nowMs)
    }

    @Test
    fun aUserAtTheDailyLimitWhoseSpeechToTextIsRefusedHearsTheLimitLineAndNoApology() = runTest {
        val call = Call(this, gtiWithACatalystCode, anAnswer, firstAudioMs = listOf(1_200), speechToTextRefusal = DailyLimitReached())
        call.coordinator.call()
        assertEquals(listOf("ring", "limitreached"), call.speaker.played.map { it.what.substringBefore('_') })
        assertEquals(listOf(otto(clip(call.speaker.played.last().what).words)), call.coordinator.transcript.value.untimed())
        assertEquals(emptyList(), call.model.asked)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aUserWhoseVoiceServiceIsOutOfCreditsHearsTheRecordedCannotTalkLineAfterTheRing() = runTest {
        val outOfCredits = AccountRefused(AccountStop.CartesiaCredits, IllegalStateException("refused"))
        val call = Call(this, gtiWithACatalystCode, anAnswer, firstAudioMs = listOf(300), refusal = outOfCredits)
        call.coordinator.call()
        assertEquals(listOf(0L to "ring", RING_MS to "cannottalk"), call.speaker.played.map { it.heardAtMs to it.what.substringBefore('_') })
        assertEquals(listOf(otto(clip(call.speaker.played.last().what).words)), call.coordinator.transcript.value.untimed())
        assertEquals(CallState.Ended, call.coordinator.state.value)
        assertEquals(RING_MS + FakeSpeaker.CLIP_MS, call.clock.nowMs)
    }

    @Test
    fun aCarMissingDetailsHearsTheFirstQuestionRightAfterTheGreetingAndTheAnswerGoesOnFromIt() = runTest {
        val call = Call(this, gtiNotSetUp, anAnswer)
        call.coordinator.call()
        val question = "Before we start, what make and model is the car?"
        assertTrue("?" !in call.greeting, "greeted with ${call.greeting}")
        assertEquals(listOf(call.greeting, question, REPLY.removePrefix("Got it, ")), call.textToSpeech.spoken)
        assertEquals(listOf(0L, 250L, 500L), call.speaker.played.take(3).map { it.atMs })
        assertEquals(listOf(otto(call.greeting), otto(question), user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
        assertEquals(listOf(ModelMessage.OttoSaid(question), ModelMessage.UserSaid(ANSWER)), call.model.asked.single().conversation)
    }

    @Test
    fun aFirstCallWithNoCarOpensTheSetup() = runTest {
        val call = Call(this, CarSnapshot.NoCar, anAnswer)
        call.coordinator.call()
        val question = "Let's set up your car. What do you drive?"
        assertTrue("?" !in call.greeting, "greeted with ${call.greeting}")
        assertEquals(listOf(otto(call.greeting), otto(question), user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
        assertEquals(listOf(ModelMessage.OttoSaid(question), ModelMessage.UserSaid(ANSWER)), call.model.asked.single().conversation)
    }

    @Test
    fun anOldOdometerReadingIsAskedForAgain() = runTest {
        val lastReading = checkNotNull(gtiWithACatalystCode.setup.odometer?.readings?.current)
        val stale = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(gaps = listOf(CriticalGap.StaleOdometer(lastReading))))
        val call = Call(this, stale)
        call.coordinator.call()
        assertEquals(otto("Before we start, what's the odometer at now?"), call.coordinator.transcript.value.untimed().last())
    }

    @Test
    fun aCarWithEveryDetailGetsAPlainGreetingThenAQuestionAboutTheCarAndTheUsersAnswerGoesOnFromIt() = runTest {
        val call = Call(this, gtiWithACatalystCode, anAnswer)
        call.coordinator.call()
        assertTrue(!call.greeting.endsWith("?"), "greeted with ${call.greeting}")
        val followUp = call.coordinator.transcript.value[1].text
        assertTrue(followUp in SpokenGreetings.followUps(Opening.UserLeads(car = "GTI")).map { it.words }, "followed with $followUp")
        assertEquals(listOf(otto(call.greeting), otto(followUp), user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
        assertEquals(listOf(ModelMessage.OttoSaid(followUp), ModelMessage.UserSaid(ANSWER)), call.model.asked.single().conversation)
    }

    @Test
    fun theOpeningQuestionCostsNoModelRequest() = runTest {
        val call = Call(this, gtiNotSetUp)
        call.coordinator.call()
        assertEquals(2, call.coordinator.transcript.value.size)
        assertEquals(emptyList(), call.model.asked)
    }

    @Test
    fun theUserTalkingOverTheGreetingStopsItAndOttoNeverAsksTheQuestion() = runTest {
        val turns = ScriptedTurns(
            400L to TurnEvent.BargeIn,
            400L to TurnEvent.UserStarted(),
            1_400L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val call = Call(this, gtiNotSetUp, turns)
        call.at(420) { call.speechToText.heardSoFar.tryEmit(ANSWER) }
        call.at(450) {
            assertFalse(call.speaker.playing)
            assertEquals(CallState.Listening, call.coordinator.state.value)
        }
        call.coordinator.call()
        assertEquals(listOf(0L, 250L, 1_400L + 200, 1_400L + 350 + 250), call.speaker.played.map { it.atMs })
        assertTrue(call.speaker.played[2].what in listOf(ClipKind.Ack, ClipKind.NotedAck).flatMap(FakeClipLibrary.recorded::getValue).map { it.id }, "played ${call.speaker.played}")
        assertEquals(listOf(user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
        assertEquals(listOf<ModelMessage>(ModelMessage.UserSaid(ANSWER)), call.model.asked.single().conversation)
    }

    @Test
    fun theUserTalkingOverTheQuestionStopsItAndTheModelStillKnowsItWasAsked() = runTest {
        val turns = ScriptedTurns(
            900L to TurnEvent.BargeIn,
            900L to TurnEvent.UserStarted(),
            1_900L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val call = Call(this, gtiNotSetUp, turns)
        call.at(950) { assertFalse(call.speaker.playing) }
        call.coordinator.call()
        val question = "Before we start, what make and model is the car?"
        assertEquals(listOf(otto(call.greeting), otto(question), user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
        assertEquals(listOf(ModelMessage.OttoSaid(question), ModelMessage.UserSaid(ANSWER)), call.model.asked.single().conversation)
    }

    @Test
    fun aGuessStartedOnTheUsersInterimWordsAfterTheQuestionIsKept() = runTest {
        val call = Call(this, gtiNotSetUp, anAnswer, interims = listOf("a golf gti"))
        call.coordinator.call()
        assertEquals(1, call.marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(1, call.model.asked.size)
        assertEquals(REPLY, call.coordinator.transcript.value.last().text)
    }

    @Test
    fun aGreetingTheVoiceCannotSpeakInTimeIsSkippedQuietlyAndOttoListens() = runTest {
        val call = Call(this, gtiNotSetUp, firstAudioMs = listOf(TEXT_TO_SPEECH_FIRST_AUDIO_TIMEOUT_MS + 1_000))
        call.at(3_100) { assertEquals(CallState.Listening, call.coordinator.state.value) }
        call.coordinator.call()
        assertEquals(listOf(TurnMark.OpeningSkipped(VendorWait.TextToSpeechFirstAudio)), call.marks.all<TurnMark.OpeningSkipped>())
        assertEquals(emptyList(), call.coordinator.transcript.value.untimed())
        assertEquals(listOf("ring_1"), call.speaker.played.map { it.what })
    }

    @Test
    fun aRecordedPickupPlaysAtOnceAndTheCarGreetingFollowsWhenReadyInTime() = runTest {
        val call = Call(this, gtiWithACatalystCode, anAnswer, clips = FakeClipLibrary())
        call.coordinator.call()
        val (pickup, followUp) = call.coordinator.transcript.value.untimed().take(2).map { it.text }
        assertEquals(listOf("ring", "pickup", "audio"), call.speaker.played.take(3).map { it.what.substringBefore('_') })
        assertTrue(followUp in SpokenGreetings.followUps(Opening.UserLeads(car = "GTI")).map { it.words }, "followed with $followUp")
        assertTrue("GTI" in followUp && !pickup.endsWith("?"), "$pickup then $followUp")
        assertEquals(listOf(ModelMessage.OttoSaid(followUp), ModelMessage.UserSaid(ANSWER)), call.model.asked.single().conversation)
        assertEquals(emptyList(), call.marks.all<TurnMark.FollowUpMissed>())
    }

    @Test
    fun aCarGreetingNotReadyWithinTheWindowOfThePickupIsSkippedAndOttoListens() = runTest {
        val late = FOLLOW_UP_PICKUP_MS + CallLines.FOLLOW_UP_WINDOW.inWholeMilliseconds + 100
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(FOLLOW_UP_PICKUP_MS, late - FOLLOW_UP_PICKUP_MS))
        call.coordinator.call()
        assertEquals(listOf(otto(call.greeting)), call.coordinator.transcript.value.untimed())
        assertEquals(listOf("ring_1", "audio"), call.speaker.played.map { it.what })
        assertEquals(listOf(TurnMark.FollowUpMissed(CallLines.FOLLOW_UP_WINDOW)), call.marks.all<TurnMark.FollowUpMissed>())
        assertEquals(emptyList(), call.marks.all<TurnMark.OpeningSkipped>())
    }

    @Test
    fun aCarGreetingReadyJustInsideTheWindowIsSpoken() = runTest {
        val inTime = FOLLOW_UP_PICKUP_MS + CallLines.FOLLOW_UP_WINDOW.inWholeMilliseconds - 100
        val call = Call(this, gtiWithACatalystCode, firstAudioMs = listOf(FOLLOW_UP_PICKUP_MS, inTime - FOLLOW_UP_PICKUP_MS))
        call.coordinator.call()
        assertEquals(2, call.coordinator.transcript.value.size)
        assertEquals(emptyList(), call.marks.all<TurnMark.FollowUpMissed>())
    }

    @Test
    fun theSetupOpensWithAPlainRecordedPickupAndThenTheQuestion() = runTest {
        val hello = Clip("pickup_hello", "Otto here.")
        val offer = Clip("pickup_offer", "Otto here. How can I help?")
        val clips = FakeClipLibrary(FakeClipLibrary.recorded + (ClipKind.Pickup to listOf(hello, offer)))
        val call = Call(this, gtiNotSetUp, anAnswer, clips = clips)
        call.coordinator.call()
        val question = "Before we start, what make and model is the car?"
        assertEquals(listOf(otto(hello.words), otto(question), user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
    }

    @Test
    fun withNoCarNamedAndNothingToAskOttoMayPickUpWithAQuestionAndSaysNothingMore() = runTest {
        val offer = Clip("pickup_offer", "Otto here. How can I help?")
        val clips = FakeClipLibrary(FakeClipLibrary.recorded + (ClipKind.Pickup to listOf(offer)))
        val call = Call(this, gtiWithACatalystCode.copy(called = null), anAnswer, clips = clips)
        call.coordinator.call()
        assertEquals(listOf(otto(offer.words), user(ANSWER), otto(REPLY)), call.coordinator.transcript.value.untimed())
    }

    private fun user(text: String) = TranscriptLine(TranscriptLine.Who.User, text)

    private fun otto(text: String) = TranscriptLine(TranscriptLine.Who.Otto, text)

    private companion object {
        const val RING_MS = 800L
        const val FOLLOW_UP_PICKUP_MS = 1_000L
        const val ANSWER = "A Golf GTI."
        const val REPLY = "Got it, what year is it?"
        val unrecorded = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup - ClipKind.Ack - ClipKind.QuestionAck)
    }
}
