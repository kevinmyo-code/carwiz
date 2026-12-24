package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuickSoundsTest {
    private fun takes(vararg words: String, each: Int = 2): List<Clip> = words.flatMap { line -> (0 until each).map { Clip("${line}_$it", line) } }

    private val recorded = mapOf(
        ClipKind.Ack to takes("Mm-hm.", "Mm.", "Yeah.", "Gotcha."),
        ClipKind.NotedAck to takes("Okay.", "Got it.", "Right."),
        ClipKind.QuestionAck to takes("Hmm.", "So,", "Well,", "Um,", "Uh,"),
        ClipKind.UpsetAck to takes("Oh man.", "Ugh."),
    )
    private val noted = listOf(AckSound.Okay, AckSound.GotIt, AckSound.Right)
    private val thinking = listOf(AckSound.Hmm, AckSound.So, AckSound.Well, AckSound.Um, AckSound.Uh)
    private val upset = listOf(AckSound.OhMan, AckSound.Ugh)
    private val told = listOf(AckSound.MmHm, AckSound.Mm, AckSound.Yeah, AckSound.Gotcha) + noted

    private fun picker(clips: Map<ClipKind, List<Clip>> = recorded, seed: Int = 7) = ClipPicker(FakeClipLibrary(clips), Random(seed))

    private fun ClipPicker.sounds(count: Int, fitting: List<AckSound>, said: String = "It shakes at idle"): List<QuickSound> =
        List(count) { checkNotNull(quickSound(fitting, said)) }

    @Test
    fun everyTakeOfEverySoundThatFitsPlaysAndNamesItsOwnKind() {
        val picked = picker().sounds(400, told)
        assertEquals((recorded.getValue(ClipKind.Ack) + recorded.getValue(ClipKind.NotedAck)).toSet(), picked.map { it.clip }.toSet())
        assertTrue(picked.all { it.clip in recorded.getValue(it.kind) })
    }

    @Test
    fun aRecordedSoundThatDoesNotFitNeverPlays() {
        assertEquals(setOf("Hmm.", "Oh man."), picker().sounds(200, listOf(AckSound.Hmm, AckSound.OhMan)).map { it.clip.words }.toSet())
    }

    @Test
    fun theSameWordsWaitUntilTwoOtherSoundsHavePlayedWhateverTheirKindOrTake() {
        val picker = picker()
        val picked = List(300) { checkNotNull(picker.quickSound(if (it % 2 == 0) told else noted + thinking, "It shakes at idle")).clip.words }
        assertEquals(emptyList(), picked.windowed(3).filter { it.toSet().size < 3 })
    }

    @Test
    fun aGroupTooSmallToWaitTakesTheWordsHeardLongestAgoAndTheirOtherTake() {
        val picked = picker().sounds(8, upset).map { it.clip }
        assertEquals(2, picked.take(2).map { it.words }.toSet().size)
        picked.zip(picked.drop(2)).forEach { (before, now) ->
            assertEquals(before.words, now.words)
            assertTrue(before != now, "$now twice in a row")
        }
    }

    @Test
    fun aSoundNeverRepeatsWordsTheUserJustSaid() {
        fun heardAfter(said: String, fitting: List<AckSound>) = picker().sounds(200, fitting, said).map { it.clip.words }.toSet()
        assertEquals(setOf("Right."), heardAfter("Okay, got it", noted))
        assertEquals(setOf("Hmm.", "So,", "Well,"), heardAfter("Um, is it serious?", thinking))
        assertEquals(setOf("Ugh."), heardAfter("Oh man, it died", upset))
        assertEquals(setOf("Okay.", "Got it.", "Right."), heardAfter("It brightens at night", noted))
    }

    @Test
    fun rightIsNoSoundForASideOfTheCar() = listOf("Left.", "It's the left one", "The driver's side", "Driver.", "Passenger.", "The rear one", "Front.").forEach { said ->
        assertEquals(setOf("Okay.", "Got it."), picker().sounds(100, noted, said).map { it.clip.words }.toSet())
    }

    @Test
    fun umAndUhAreTakesOfOneSound() {
        val picked = picker().sounds(400, thinking).map { it.clip }
        val sounds = picked.map { if (it.words == "Uh,") "Um," else it.words }
        assertEquals(recorded.getValue(ClipKind.QuestionAck).toSet(), picked.toSet())
        assertEquals(emptyList(), sounds.windowed(3).filter { it.toSet().size < 3 })
        assertTrue(sounds.count { it == "Um," } in 70..130, "one sound of four should play about a quarter of the time")
        listOf("Um, is it bad?", "Uh, is it bad?").forEach { said ->
            assertEquals(setOf("Hmm.", "So,", "Well,"), picker().sounds(200, thinking, said).map { it.clip.words }.toSet())
        }
    }

    @Test
    fun uhHuhIsNoTakeOfUh() {
        val clips = mapOf(ClipKind.Ack to takes("Uh huh.", "Mm-hm."), ClipKind.QuestionAck to takes("Uh,"))
        assertEquals(setOf("Uh huh.", "Mm-hm."), picker(clips).sounds(100, listOf(AckSound.UhHuh, AckSound.MmHm), "Uh, it shakes").map { it.clip.words }.toSet())
        val threeInARow = picker(clips).sounds(30, listOf(AckSound.UhHuh, AckSound.MmHm, AckSound.Uh)).map { it.clip.words }.windowed(3)
        assertEquals(emptyList(), threeInARow.filter { it.toSet().size < 3 })
    }

    @Test
    fun theQuestionSoundsPlayInNoFixedCircle() {
        val picked = picker().sounds(200, thinking).map { if (it.clip.words == "Uh,") "Um," else it.clip.words }
        val followers = picked.zipWithNext().groupBy({ it.first }, { it.second }).mapValues { (_, next) -> next.toSet().size }
        assertEquals(setOf("Hmm.", "So,", "Well,", "Um,"), followers.filterValues { it >= 2 }.keys)
    }

    @Test
    fun aUserWhoSaidEveryFittingSoundStillGetsOne() {
        val heard = picker().sounds(50, noted, "Okay, right, got it").map { it.clip.words }.toSet()
        assertEquals(setOf("Okay.", "Got it.", "Right."), heard)
    }

    @Test
    fun aSoundWithNoRecordingIsLeftOutAndNoneRecordedIsNoSound() {
        assertEquals(setOf(ClipKind.NotedAck), picker(recorded - ClipKind.Ack).sounds(50, told).map { it.kind }.toSet())
        assertNull(picker(recorded - ClipKind.UpsetAck).quickSound(upset, "It died"))
        assertNull(picker().quickSound(emptyList(), "Thanks"))
    }
}
