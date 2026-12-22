package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class LengthStopTest {
    private val thirty = "The part is cheap and easy to find, and most people swap it at home in about half an hour with one wrench and a rag to catch the drips."
    private val ten = "Put the new one in and snug the clamp down."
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
    fun aWarningAfterTheLimitIsStillSaid() {
        listOf(
            "Don't open the cap yet.",
            "Don\u2019t open the cap yet.",
            "Do not open the cap yet.",
            "Never open the cap on a full tank.",
            "Be careful with the clip.",
            "Pull the clip out carefully.",
            "Watch out for the fan.",
            "Make sure the car is in park.",
            "It can burn you.",
            "That pipe burns.",
            "People get burned that way.",
            "Steam can scald you.",
            "The water is scalding.",
            "That pipe is hot.",
            "Let it cool down first.",
            "Let it cool off first.",
            "Put it on a jack stand.",
            "Use two jack stands.",
            "The fumes can make you sick.",
            "It gives off carbon monoxide.",
            "You could get a shock.",
            "That orange cable is high voltage.",
            "That orange cable is high-voltage.",
            "The airbag can go off.",
            "The airbags can go off.",
            "Turn off the engine before that.",
            "Turn it off before that.",
            "Turn the engine off before that.",
            "Shut off the car before that.",
            "Shut the car off before that.",
            "Switch off the ignition before that.",
            "Switch the ignition off before that.",
        ).forEach { warning ->
            val inTheMiddle = said("$thirty $ten $warning $five")
            assertEquals("$thirty $ten $warning ", inTheMiddle.words)
            assertEquals(5, inTheMiddle.dropped, warning)
            val last = said("$thirty $ten $five $warning")
            assertEquals("$thirty $ten $warning", last.words)
            assertEquals(5, last.dropped, warning)
        }
    }

    @Test
    fun aPlainSentenceBetweenTwoWarningsIsStillDropped() {
        val said = said("$thirty $ten Don't open the cap while it's hot. $five Let it cool down first.")
        assertEquals("$thirty $ten Don't open the cap while it's hot. Let it cool down first.", said.words)
        assertEquals(5, said.dropped)
    }

    @Test
    fun ottoTalkingAboutHimselfIsNoWarning() {
        listOf("I don't see any other codes.", "I don\u2019t see any other codes.", "I do not see any other codes.", "I never saw any other codes.").forEach {
            val said = said("$thirty $ten $it")
            assertEquals("$thirty $ten ", said.words)
            assertEquals(it.split(' ').size, said.dropped)
        }
        assertEquals("$thirty $ten I don't see a leak, but don't open the cap yet.", said("$thirty $ten I don't see a leak, but don't open the cap yet.").words)
    }

    @Test
    fun aWarningWordInsideAnotherWordIsNoWarning() {
        listOf("You can get one at the shop on the corner.", "The photo shows the hotel lot.", "They come in a pack of two.", "The light turns off by itself.").forEach {
            assertEquals("$thirty $ten ", said("$thirty $ten $it").words)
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
