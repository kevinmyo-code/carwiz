package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OkayWhileHeThinksTest {
    private data class Sound(val atMs: Long, val what: String)

    private class Call(private val scope: TestScope, said: Pair<LongRange, String>?, vararg reply: TimedPiece) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val speaker = FakeSpeaker(clock)
        private val voiced = mutableListOf<String>()
        private val textToSpeech = object : TextToSpeech {
            override suspend fun warmUp() = Unit

            override fun close() = Unit

            override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = flow {
                sentences.collect {
                    delay(VOICE_COMES_MS)
                    voiced += it
                    emit(SpeechSound.Audio(ReplyAudio(ShortArray(0))))
                    emit(SpeechSound.SentenceEnd)
                }
            }
        }
        private val timer = TurnTimer(scope.testScheduler.timeSource, RecordedMarks())
        val answerer = FakeAnswerer(clock, emptyList(), replies = listOf(reply.toList(), listOf(TimedPiece(300, NEXT_ANSWER))))
        val coordinator = CallCoordinator(
            ScriptedVoice(),
            OnsetTurns(listOfNotNull(1_000L..2_000L, said?.first), endsAtMs = CALL_MS),
            FakeSpeechToText(clock, heard = listOfNotNull(QUESTION, said?.second)),
            answerer,
            SentenceSpeech(textToSpeech, speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )
        val sentences get() = speaker.played.filter { it.what == "audio" }.zip(voiced)
            .filter { (sound, _) -> speaker.stoppedAtMs.none { it in sound.atMs until sound.heardAtMs } }
            .map { (sound, words) -> Sound(sound.heardAtMs, words) }
        val clips get() = speaker.played.filter { it.what != "audio" && it.atMs > 2_000 }.map { Sound(it.heardAtMs, it.what) }
        val oneSecAt get() = clips.filter { sound -> FakeClipLibrary.recorded.getValue(ClipKind.Filler).any { it.id == sound.what } }.map { it.atMs }

        fun at(atMs: Long, action: CallCoordinator.() -> Unit) = scope.launch {
            delay(atMs - clock.nowMs)
            coordinator.action()
        }
    }

    private fun afterCall(said: Pair<LongRange, String>?, vararg reply: TimedPiece, before: Call.() -> Unit = {}, check: Call.() -> Unit) = runTest {
        val call = Call(this, said, *reply)
        call.before()
        call.coordinator.call()
        call.check()
    }

    @Test
    fun anOkayOrANoiseWhileHeLooksSomethingUpChangesNothingHeSays() {
        var undisturbed = emptyList<Sound>()
        afterCall(null, *lookUp) { undisturbed = clips + sentences }
        for (words in listOf("Okay.", "")) {
            for (at in listOf(3_600L..3_800L, 4_700L..4_900L, 7_300L..7_500L)) {
                afterCall(at to words, *lookUp) {
                    assertEquals(undisturbed, clips + sentences, "\"$words\" at $at")
                    assertEquals(listOf(QUESTION), answerer.asked, "\"$words\" at $at")
                }
            }
        }
    }

    @Test
    fun oneSecWaitsUntilTheUserIsDone() {
        for ((at, oneSec) in listOf(3_100L..3_300L to 4_000L, 3_900L..4_100L to 4_300L, 5_000L..5_200L to 4_000L)) {
            afterCall(at to "Okay.", TimedPiece(4_000, ANSWER)) {
                assertEquals(listOf(oneSec), oneSecAt, "okay at $at")
                assertEquals(listOf(Sound(6_450, ANSWER)), sentences, "okay at $at")
            }
        }
    }

    @Test
    fun anAnswerWrittenWhileTheUserSaysOkayIsSaidRightAfterItWithNoOneSec() {
        for ((at, writtenAfterMs) in listOf(3_500L..3_700L to 1_500L, 3_900L..4_100L to 1_800L)) {
            afterCall(at to "Okay.", TimedPiece(writtenAfterMs, ANSWER)) {
                assertEquals(listOf(Sound(at.last + WORDS_COME_MS + VOICE_COMES_MS, ANSWER)), sentences, "okay at $at")
                assertEquals(emptyList(), oneSecAt, "okay at $at")
            }
        }
    }

    @Test
    fun aSentenceAlreadyOnItsWayToTheVoiceIsNeverSaidOverTheUserAndIsSaidOnce() = afterCall(6_250L..6_450L to "Okay.", TimedPiece(4_000, ANSWER)) {
        assertEquals(listOf(Sound(6_450 + WORDS_COME_MS + VOICE_COMES_MS, ANSWER)), sentences)
    }

    @Test
    fun whatHeHeldBackIsNeverSaidWhenTheUserSaysMoreThanOkay() = afterCall(4_700L..5_500L to "It shakes when it's cold.", TimedPiece(2_700, ANSWER)) {
        assertEquals(listOf(QUESTION, "It shakes when it's cold."), answerer.asked)
        assertEquals(listOf(NEXT_ANSWER), sentences.map { it.what })
    }

    @Test
    fun hisAnswerWaitsForAUserWhoStartedOverHisQuickSoundToo() {
        afterCall(2_600L..2_800L to "Okay.", TimedPiece(500, ANSWER)) {
            assertEquals(listOf(Sound(2_800 + WORDS_COME_MS + VOICE_COMES_MS, ANSWER)), sentences)
        }
        for (writtenAfterMs in listOf(300L, 600L, 700L)) {
            afterCall(2_850L..3_850L to "It shakes when it's cold.", TimedPiece(writtenAfterMs, ANSWER)) {
                assertEquals(listOf(NEXT_ANSWER), sentences.map { it.what }, "written after $writtenAfterMs")
            }
        }
    }

    @Test
    fun aPhoneCallWhileHeHoldsBackLeavesTheAnswerForAfterIt() {
        for (atMs in listOf(4_800L, 5_000L)) {
            afterCall(4_700L..4_900L to "Okay.", TimedPiece(2_600, ANSWER), before = { at(atMs) { hold() }; at(8_000) { resume() } }) {
                assertEquals(listOf(Sound(8_000 + VOICE_COMES_MS, ANSWER)), sentences, "held at $atMs")
                assertEquals(listOf(QUESTION), answerer.asked, "held at $atMs")
            }
        }
    }

    @Test
    fun aTypedMessageWhileHeHoldsBackIsTheOnlyThingAnswered() {
        for (atMs in listOf(4_800L, 5_000L)) {
            afterCall(4_700L..4_900L to "Okay.", TimedPiece(2_600, ANSWER), before = { at(atMs) { type(NEXT_QUESTION) } }) {
                assertEquals(listOf(NEXT_ANSWER), sentences.map { it.what }, "typed at $atMs")
                assertEquals(listOf(QUESTION, NEXT_QUESTION), answerer.asked, "typed at $atMs")
            }
        }
    }

    private companion object {
        const val CALL_MS = 20_000L
        const val WORDS_COME_MS = 200L
        const val VOICE_COMES_MS = 250L
        const val QUESTION = "Why does it shake?"
        const val NEXT_QUESTION = "Is it safe to drive?"
        const val ANSWER = "One coil is worn."
        const val NEXT_ANSWER = "It's fine to drive."
        val lookUp = arrayOf(TimedPiece(300, "Let me look. "), TimedPiece(4_000, "One coil is worn. "), TimedPiece(3_000, "It's cheap to fix."))
    }
}
