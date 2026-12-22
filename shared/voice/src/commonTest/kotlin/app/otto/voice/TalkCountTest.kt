package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class TalkCountTest {
    private val clock = TestTimeSource()
    private val count = TalkCount()

    private fun sentence(chars: Int, startsMs: Long, endsMs: Long) =
        count.spoken(SpokenSentence(chars, clock.markNow() + startsMs.milliseconds, clock.markNow() + endsMs.milliseconds))

    @Test
    fun aSentenceCountsAsSpokenOnceItStartsPlayingAndAsHeardOnceItEnds() {
        sentence(4, startsMs = 0, endsMs = 500)
        sentence(5, startsMs = 500, endsMs = 750)
        assertEquals(4, count.spokenChars)
        assertEquals(0, count.heardChars)
        clock += 500.milliseconds
        assertEquals(9, count.spokenChars)
        assertEquals(4, count.heardChars)
        clock += 250.milliseconds
        assertEquals(9, count.heardChars)
    }

    @Test
    fun aSentenceQueuedBehindOneStillPlayingIsNeitherSpokenNorHeard() {
        sentence(4, startsMs = 0, endsMs = 500)
        sentence(5, startsMs = 500, endsMs = 750)
        clock += 100.milliseconds
        assertEquals(4, count.spokenChars)
        assertEquals(0, count.heardChars)
    }

    @Test
    fun aLaughingAnswerSaidAgainFromPastItsStartIsRelaxed() {
        count.shown(ReplyText("Fair enough. It can wait.", Tone.Laughing))
        assertEquals(listOf(ReplyText("Fair enough. It can wait.", Tone.Laughing)), count.shownFrom(0))
        assertEquals(listOf(ReplyText(" It can wait.", Tone.Relaxed)), count.shownFrom("Fair enough.".length))
    }
}
