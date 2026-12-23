package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class NodMeaningTest {
    private val clock = TestTimeSource()
    private val asked = ModelMessage.UserSaid("Why does it shake?")

    private inner class Reply(turn: ModelMessage.FromUser? = asked, canResume: Boolean = true) {
        private val job = Job()
        private val count = TalkCount()
        val talk = OttoTalk(job, count, TurnAsker.User, { _, _, _, _ -> }, canResume, answering = { turn })
        val meaning get() = NodMeaning.of(talk)

        fun says(words: String, beganMsAgo: Int, lastsMs: Int = 3_000) {
            count.shown(ReplyText(words, Tone.Advisor))
            val began = clock.markNow() - beganMsAgo.milliseconds
            count.spoken(SpokenSentence(words.length, began, began + lastsMs.milliseconds))
        }

        fun writes(words: String) = count.shown(ReplyText(words, Tone.Advisor))

        fun writtenOut() = count.allWritten()

        fun finished() {
            count.allWritten()
            job.complete()
        }
    }

    private fun reply(turn: ModelMessage.FromUser? = asked, canResume: Boolean = true, tell: Reply.() -> Unit = {}) = Reply(turn, canResume).apply(tell)

    @Test
    fun withNoReplyANodAnswers() {
        assertEquals(NodMeaning.Answers, NodMeaning.of(null))
    }

    @Test
    fun overTheGreetingANodAnswers() {
        assertEquals(NodMeaning.Answers, reply(canResume = false) { says("Hey, I'm listening. ", beganMsAgo = 700) }.meaning)
    }

    @Test
    fun aNodAnswersAQuestionTheUserHasHadTimeToTakeIn() {
        assertEquals(NodMeaning.Answers, reply { says("Does it shake at idle? ", beganMsAgo = 700) }.meaning)
    }

    @Test
    fun aNodAnswersAQuestionHeardToItsEndEarlierInTheReply() {
        val reply = reply {
            says("Cold start? ", beganMsAgo = 550, lastsMs = 500)
            says("That's often a coil. ", beganMsAgo = 50)
            writes("They wear out.")
        }
        assertEquals(NodMeaning.Answers, reply.meaning)
    }

    @Test
    fun aNodGoesByAQuestionThatBeganTooRecentlyToAnswer() {
        val reply = reply {
            says("It's a worn coil. ", beganMsAgo = 2_500, lastsMs = 2_000)
            says("Want the part number? ", beganMsAgo = 500)
            writes("It's cheap.")
            writtenOut()
        }
        assertEquals(NodMeaning.GoesBy, reply.meaning)
    }

    @Test
    fun aNodBeforeTheAnswerToARealQuestionGoesBy() {
        assertEquals(NodMeaning.GoesBy, reply().meaning)
        assertEquals(NodMeaning.GoesBy, reply { writes("It's a worn coil.") }.meaning)
        assertEquals(NodMeaning.GoesBy, reply(ModelMessage.UserShowed(aCoolantLeak)).meaning)
    }

    @Test
    fun aNodAnswersWhenOttoHasSaidNothingYetToAHesitation() {
        for (said in listOf("Uh", "Erm.")) assertEquals(NodMeaning.Answers, reply(ModelMessage.UserSaid(said)).meaning, said)
    }

    @Test
    fun aSecondYesWhileOttoThinksAboutTheFirstGoesBy() {
        for (said in listOf("Yes.", "Okay.")) assertEquals(NodMeaning.GoesBy, reply(ModelMessage.UserSaid(said)).meaning, said)
    }

    @Test
    fun aNodGoesByOnceOttoTalksOnAfterAHesitation() {
        assertEquals(NodMeaning.GoesBy, reply(ModelMessage.UserSaid("Uh")) { says("Take your time. ", beganMsAgo = 700) }.meaning)
    }

    @Test
    fun aNodAnswersWhenOttoHasSaidNothingYetOfAnAlertOrANotice() {
        val alert = ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)))
        for (turn in listOf(alert, ModelMessage.AppNoticed.ToolsBack)) assertEquals(NodMeaning.Answers, reply(turn) { says("Pull over. ", beganMsAgo = 500) }.meaning)
    }

    @Test
    fun aNodGoesByWhileTheModelStillWrites() {
        assertEquals(NodMeaning.GoesBy, reply { says("It's a worn coil. ", beganMsAgo = 700) }.meaning)
    }

    @Test
    fun aNodGoesByWhileMoreIsWrittenThanTheUserHasTakenIn() {
        val reply = reply {
            says("It's a worn coil. ", beganMsAgo = 700)
            writes("It's cheap to fix.")
            finished()
        }
        assertEquals(NodMeaning.GoesBy, reply.meaning)
    }

    @Test
    fun aNodInTheLastSentenceWaitsForItsEnd() {
        val beganMsAgo = listOf(500 to NodMeaning.GoesBy, 700 to NodMeaning.WaitsForTheEnd)
        for ((ago, meaning) in beganMsAgo) {
            val reply = reply {
                says("It's a worn coil. ", beganMsAgo = 3_000, lastsMs = 2_000)
                says("It's cheap to fix.\n", beganMsAgo = ago)
                writtenOut()
            }
            assertEquals(meaning, reply.meaning, "$ago ms into it")
        }
    }

    @Test
    fun whatTheUserHadTakenInStaysFixedOnceOttoIsStopped() {
        val reply = reply {
            says("It's a worn coil. ", beganMsAgo = 3_000, lastsMs = 2_000)
            says("Want the part number?", beganMsAgo = 500)
            finished()
        }
        reply.talk.pause(clock.markNow())
        clock += 5_000.milliseconds
        assertEquals(NodMeaning.GoesBy, reply.meaning)
    }

    @Test
    fun whatTheUserHeardBeforeAResayCountsAsSaid() = runTest {
        assertEquals(NodMeaning.Answers, meaningInAResayOf("Does it shake at idle? ", "That's often a coil."))
        assertEquals(NodMeaning.GoesBy, meaningInAResayOf("It's a worn coil. ", "It's cheap to fix."))
    }

    private suspend fun TestScope.meaningInAResayOf(heard: String, cut: String): NodMeaning {
        val reply = reply {
            says(heard, beganMsAgo = 2_000, lastsMs = 1_500)
            says(cut, beganMsAgo = 500)
            finished()
        }
        reply.talk.pause(testScheduler.timeSource.markNow())
        val callClock = TestClock(testScheduler.timeSource)
        val said = CompletableDeferred<Unit>()
        val resays = ResayAfterHold(TurnTimer(testScheduler.timeSource, RecordedMarks()), FakeAnswerer(callClock, emptyList()), within = 2.minutes) { _, _, _, _ -> said.await() }
        val again = checkNotNull(resays.start(this, reply.talk))
        delay(100)
        return NodMeaning.of(again).also { said.complete(Unit) }
    }
}
