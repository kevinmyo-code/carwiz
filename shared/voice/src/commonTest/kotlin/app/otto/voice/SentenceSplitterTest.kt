package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SentenceSplitterTest {
    private fun splitAll(text: String, step: Int = 3): List<String> {
        val splitter = SentenceSplitter()
        val out = text.chunked(step).flatMap { splitter.feed(it) }.toMutableList()
        splitter.flush()?.let { out += it }
        return out
    }

    @Test
    fun sentencesComeOutWholeHoweverTheStreamIsChunked() {
        val text = "Got it. Your car has one code! Want the details? Okay."
        for (step in listOf(1, 2, 5, 64)) {
            assertEquals(listOf("Got it.", "Your car has one code!", "Want the details?", "Okay."), splitAll(text, step))
        }
    }

    @Test
    fun aSentenceIsNotEmittedUntilWhatFollowsTheStopIsKnown() {
        val splitter = SentenceSplitter()
        assertEquals(emptyList(), splitter.feed("It reads 14."))
        assertEquals(emptyList(), splitter.feed("2 volts"))
        assertEquals(listOf("It reads 14.2 volts."), splitter.feed(". Next"))
    }

    @Test
    fun decimalsMoneyTimesAndAbbreviationsDoNotSplit() {
        assertEquals(
            listOf("Dr. Example quoted \$1,284.17 at 4:45 p.m. today.", "That is about 3.5 percent, e.g. a small rise."),
            splitAll("Dr. Example quoted \$1,284.17 at 4:45 p.m. today. That is about 3.5 percent, e.g. a small rise."),
        )
    }

    @Test
    fun anInitialIsNotASentenceEnd() {
        assertEquals(listOf("Ask J. Doe about it."), splitAll("Ask J. Doe about it."))
    }

    @Test
    fun aLongFirstSentenceIsCutAtAClauseSoTheFirstAudioIsNotHeldBack() {
        val out = splitAll(
            "Your catalytic converter code usually means the downstream sensor is reading high, so there is " +
                "no rush this week. Second sentence, with a comma, stays whole.",
        )
        assertEquals(
            listOf(
                "Your catalytic converter code usually means the downstream sensor is reading high,",
                "so there is no rush this week.",
                "Second sentence, with a comma, stays whole.",
            ),
            out,
        )
    }

    @Test
    fun aShortLeadInStaysWithItsSentence() {
        assertEquals(listOf("Sure, I can read the codes now."), splitAll("Sure, I can read the codes now."))
    }

    @Test
    fun aLineBreakEndsASentenceAndFlushReturnsTheTail() {
        val splitter = SentenceSplitter()
        assertEquals(listOf("Let me check"), splitter.feed("Let me check\nsecond"))
        assertEquals("second", splitter.flush())
        assertNull(splitter.flush())
    }
}
