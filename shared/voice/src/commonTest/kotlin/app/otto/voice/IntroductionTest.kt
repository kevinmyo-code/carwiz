package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class IntroductionTest {
    private class Install(var introduced: Boolean = false, val saveRefusal: Exception? = null) : IntroBook {
        override suspend fun due(): Boolean = !introduced

        override suspend fun introduced() {
            saveRefusal?.let { throw it }
            introduced = true
        }
    }

    private class Call(scope: TestScope, install: IntroBook, clips: ClipLibrary = ringOnly, car: CarSnapshot = CarSnapshot.NoCar) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val textToSpeech = FakeTextToSpeech(clock)
        val speaker = FakeSpeaker(clock)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(REPLY))))
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(5_000)),
            ScriptedTurns(2_000L to TurnEvent.UserStarted(), 3_000L to TurnEvent.UserFinished(TurnEndReason.Early)),
            FakeSpeechToText(clock, heard = listOf(ANSWER)),
            ModelAndTools(model, FakeCarTools(snapshot = car), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(textToSpeech, speaker, ClipPicker(clips, Random(1)), timer),
            timer,
            intro = install,
        )

        val said: List<String> get() = coordinator.transcript.value.filter { it.who == TranscriptLine.Who.Otto }.map { it.text }
    }

    @Test
    fun theFirstCallOnAnInstallOpensWithTheIntroductionAndThenTheSetupQuestion() = runTest {
        val install = Install()
        val call = Call(this, install)
        call.coordinator.call()
        assertEquals(listOf(SpokenGreetings.INTRODUCTION, SETUP_QUESTION, REPLY), call.said)
        assertTrue(install.introduced)
        assertEquals(listOf<TurnMark>(TurnMark.Introduced), call.marks.all<TurnMark.Introduced>())
    }

    @Test
    fun theModelHearsTheIntroductionBeforeTheSetupQuestionSoItDoesNotIntroduceOttoAgain() = runTest {
        val call = Call(this, Install())
        call.coordinator.call()
        assertEquals(
            listOf(ModelMessage.OttoSaid(SpokenGreetings.INTRODUCTION), ModelMessage.OttoSaid(SETUP_QUESTION), ModelMessage.UserSaid(ANSWER)),
            call.model.asked.single().conversation,
        )
    }

    @Test
    fun theSecondCallOpensWithAnOrdinaryPickup() = runTest {
        val install = Install()
        Call(this, install).coordinator.call()
        val second = Call(this, install)
        second.coordinator.call()
        assertTrue(second.said.first() in SpokenGreetings.pickups(followUpComing = true), "greeted with ${second.said.first()}")
        assertEquals(listOf(ModelMessage.OttoSaid(SETUP_QUESTION), ModelMessage.UserSaid(ANSWER)), second.model.asked.single().conversation)
    }

    @Test
    fun aCallKilledBeforeTheIntroductionIsHeardLeavesItDueForTheNextCall() = runTest {
        val install = Install()
        val first = Call(this, install)
        val calling = launch { first.coordinator.call() }
        delay(RING_MS - 100)
        assertEquals("audio", first.speaker.played.last().what)
        calling.cancel()
        calling.join()
        assertFalse(install.introduced)
        val second = Call(this, install)
        second.coordinator.call()
        assertEquals(SpokenGreetings.INTRODUCTION, second.said.first())
        assertTrue(install.introduced)
    }

    @Test
    fun aCallWithACarStillIntroducesOttoOnceAndAsksAboutTheCar() = runTest {
        val call = Call(this, Install(), car = gtiWithACatalystCode)
        call.coordinator.call()
        assertEquals(SpokenGreetings.INTRODUCTION, call.said[0])
        assertTrue(call.said[1] in SpokenGreetings.followUps(Opening.UserLeads(car = "GTI")).map { it.words }, "followed with ${call.said[1]}")
        assertEquals(setOf(Tone.Relaxed), call.textToSpeech.said.takeWhile { it.first != REPLY }.map { it.second }.toSet())
    }

    @Test
    fun anIntroductionThatCannotBeSavedIsLoggedAndTheCallCarriesOn() = runTest {
        val install = Install(saveRefusal = IllegalStateException("disk full"))
        val call = Call(this, install)
        call.coordinator.call()
        assertEquals(listOf(SpokenGreetings.INTRODUCTION, SETUP_QUESTION, REPLY), call.said)
        assertEquals(listOf(TurnMark.IntroductionFailed(IntroStep.Save, "IllegalStateException")), call.marks.all<TurnMark.IntroductionFailed>())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aRecordedIntroductionPlaysAfterTheRingInPlaceOfTheSpokenOne() = runTest {
        val call = Call(this, Install(), clips = recordedIntro)
        call.coordinator.call()
        assertEquals(listOf(0L to "ring_1", RING_MS to "intro_1"), call.speaker.played.take(2).map { it.heardAtMs to it.what })
        assertEquals(listOf(introClip.words, SETUP_QUESTION, REPLY), call.said)
        assertTrue(introClip.words !in call.textToSpeech.spoken, "spoke ${call.textToSpeech.spoken}")
    }

    @Test
    fun hangingUpWhileTheRecordedIntroductionWaitsBehindTheRingLeavesItDue() = runTest {
        val install = Install()
        val first = Call(this, install, clips = recordedIntro)
        val calling = launch { first.coordinator.call() }
        delay(RING_MS - 100)
        assertEquals("intro_1", first.speaker.played.last().what)
        calling.cancel()
        calling.join()
        assertFalse(install.introduced)
        assertEquals(emptyList(), first.marks.all<TurnMark.Introduced>())
        val second = Call(this, install, clips = recordedIntro)
        second.coordinator.call()
        assertEquals(introClip.words, second.said.first())
        assertTrue(install.introduced)
    }

    @Test
    fun hangingUpOnceTheIntroductionIsHeardDoesNotPlayItAgain() = runTest {
        val install = Install()
        val first = Call(this, install, clips = recordedIntro)
        val calling = launch { first.coordinator.call() }
        delay(RING_MS + 100)
        calling.cancel()
        calling.join()
        assertTrue(install.introduced)
        val second = Call(this, install, clips = recordedIntro)
        second.coordinator.call()
        assertTrue(second.said.first() in SpokenGreetings.pickups, "greeted with ${second.said.first()}")
    }

    private companion object {
        const val RING_MS = 800L
        const val SETUP_QUESTION = "Let's set up your car. What do you drive?"
        const val ANSWER = "A Golf GTI."
        const val REPLY = "Got it, what year is it?"
        val ringOnly = FakeClipLibrary(mapOf(ClipKind.Ring to listOf(clip("ring_1"))))
        val introClip = Clip("intro_1", SpokenGreetings.INTRODUCTION)
        val recordedIntro = FakeClipLibrary(mapOf(ClipKind.Ring to listOf(clip("ring_1")), ClipKind.Intro to listOf(introClip)))
    }
}
