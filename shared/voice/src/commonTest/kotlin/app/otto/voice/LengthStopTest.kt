package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class LengthStopTest {
    private val thirty = "The part is cheap and easy to find, and most people swap it at home in about half an hour with one wrench and a rag to catch the drips."
    private val ten = "Let the engine cool down first so nothing burns you."
    private val five = "Then check it again tomorrow."

    private class Said(val words: String, val dropped: Int)

    private fun said(reply: String, length: ReplyLength? = ReplyLength.Short, step: Int = 3): Said {
        val stop = LengthStop(length)
        val words = reply.chunked(step).joinToString("") { stop.feed(it) } + stop.end()
        return Said(words, stop.droppedWords)
    }

    @Test
    fun aReplyUnderTheLimitIsUntouchedByteForByteHoweverItIsChunked() {
        listOf("Yeah,  that's normal.\n\nIt cools down. ", thirty, "$five $ten", "It reads 14.", "").forEach { reply ->
            listOf(1, 2, 7, 500).forEach { step ->
                val said = said(reply, step = step)
                assertEquals(reply, said.words)
                assertEquals(0, said.dropped)
            }
        }
    }

    @Test
    fun theSentenceThatReachesTheLimitIsFinishedAndTheRestIsDropped() {
        listOf(1, 2, 7, 500).forEach { step ->
            val said = said("$thirty $ten $five $five", step = step)
            assertEquals("$thirty $ten ", said.words)
            assertEquals(10, said.dropped)
        }
    }

    @Test
    fun theLimitCountsTheWordsOfWholeSentencesSoASentenceMoreFitsUntilItIsReached() {
        assertEquals("$thirty $five ", said("$thirty $five $ten").words)
        assertEquals("$ten $five $ten $five $five ", said("$ten $five $ten $five $five $ten").words)
    }

    @Test
    fun whatAToolAnsweredMayRunLongerAndTheFullAnswerNeverStops() {
        val long = List(7) { ten }.joinToString(" ")
        assertEquals(List(6) { ten }.joinToString(" ", postfix = " "), said(long, ReplyLength.Told).words)
        assertEquals(long, said(long, ReplyLength.Full).words)
        assertEquals(long, said(long, null).words)
    }

    @Test
    fun aDangerNamedAfterTheLimitIsStillSaid() {
        listOf("If it overheats, pull over.", "The oil pressure could drop.", "It could start a fire.").forEach { danger ->
            val between = said("$thirty $ten $five $danger $five")
            assertEquals("$thirty $ten $danger ", between.words)
            assertEquals(10, between.dropped)
            assertEquals("$thirty $ten $danger", said("$thirty $ten $five $danger").words)
        }
    }

    @Test
    fun theReplyNeverEndsAtACommaAnAbbreviationOrADecimalPoint() {
        val pastTheLimit = "$thirty Call Dr. Example before 5 p.m. today, since the shop on St. James charges 14.5 percent more, or so they say."
        assertEquals("$pastTheLimit ", said("$pastTheLimit $five").words)
    }

    @Test
    fun theSpaceAfterTheLastKeptSentenceGoesOutAtOnce() {
        val stop = LengthStop(ReplyLength.Short)
        assertEquals("$thirty $ten", stop.feed("$thirty $ten"))
        assertEquals(" ", stop.feed(" Then"))
        assertEquals("", stop.feed(" check it."))
    }
}
