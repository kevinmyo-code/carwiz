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
        ClipKind.QuestionAck to takes("Hmm.", "So,", "Um,"),
        ClipKind.UpsetAck to takes("Oh, man.", "Ugh."),
    )
    private val told = listOf(ClipKind.Ack, ClipKind.NotedAck)

    private fun picker(clips: Map<ClipKind, List<Clip>> = recorded, seed: Int = 7) = ClipPicker(FakeClipLibrary(clips), Random(seed))

    private fun ClipPicker.sounds(count: Int, kinds: List<ClipKind>, said: String = "It shakes at idle"): List<QuickSound> =
        List(count) { checkNotNull(quickSound(kinds, said)) }

    @Test
    fun everyTakeOfEveryKindThatFitsPlaysAndNamesItsOwnKind() {
        val picked = picker().sounds(400, told)
        assertEquals(told.flatMap { recorded.getValue(it) }.toSet(), picked.map { it.clip }.toSet())
        assertTrue(picked.all { it.clip in recorded.getValue(it.kind) })
    }

    @Test
    fun theSameWordsWaitUntilThreeOtherSoundsHavePlayedWhateverTheirKindOrTake() {
        val picker = picker()
        val picked = List(300) { checkNotNull(picker.quickSound(if (it % 2 == 0) told else listOf(ClipKind.NotedAck, ClipKind.QuestionAck), "It shakes at idle")).clip.words }
        assertEquals(emptyList(), picked.windowed(4).filter { it.toSet().size < 4 })
    }

    @Test
    fun aGroupTooSmallToWaitTakesTheWordsHeardLongestAgoAndTheirOtherTake() {
        val picked = picker().sounds(8, listOf(ClipKind.UpsetAck)).map { it.clip }
        assertEquals(2, picked.take(2).map { it.words }.toSet().size)
        picked.zip(picked.drop(2)).forEach { (before, now) ->
            assertEquals(before.words, now.words)
            assertTrue(before != now, "$now twice in a row")
        }
    }

    @Test
    fun aSoundNeverRepeatsWordsTheUserJustSaid() {
        fun heardAfter(said: String, kinds: List<ClipKind>) = picker().sounds(200, kinds, said).map { it.clip.words }.toSet()
        assertEquals(setOf("Right."), heardAfter("Okay, got it", listOf(ClipKind.NotedAck)))
        assertEquals(setOf("Hmm.", "So,"), heardAfter("Um, is it serious?", listOf(ClipKind.QuestionAck)))
        assertEquals(setOf("Ugh."), heardAfter("Oh man, it died", listOf(ClipKind.UpsetAck)))
        assertEquals(setOf("Okay.", "Got it.", "Right."), heardAfter("It brightens at night", listOf(ClipKind.NotedAck)))
    }

    @Test
    fun aUserWhoSaidEveryFittingSoundStillGetsOne() {
        val heard = picker().sounds(50, listOf(ClipKind.NotedAck), "Okay, right, got it").map { it.clip.words }.toSet()
        assertEquals(setOf("Okay.", "Got it.", "Right."), heard)
    }

    @Test
    fun aKindWithNoRecordingIsLeftOutAndNoneRecordedIsNoSound() {
        val noted = picker(recorded - ClipKind.Ack)
        assertEquals(setOf(ClipKind.NotedAck), noted.sounds(50, told).map { it.kind }.toSet())
        assertNull(picker(recorded - ClipKind.UpsetAck).quickSound(listOf(ClipKind.UpsetAck), "It died"))
        assertNull(picker().quickSound(emptyList(), "Thanks"))
    }
}
