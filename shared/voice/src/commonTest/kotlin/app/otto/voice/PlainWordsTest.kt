package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class PlainWordsTest {
    private val cleaned = mapOf(
        "That's not my lane—I'm a car mechanic." to "That's not my lane, I'm a car mechanic.",
        "That's not my lane — I'm a car mechanic." to "That's not my lane, I'm a car mechanic.",
        "That's not my lane – I'm a car mechanic." to "That's not my lane, I'm a car mechanic.",
        "That's not my lane--I'm a car mechanic." to "That's not my lane, I'm a car mechanic.",
        "That's not my lane -- I'm a car mechanic." to "That's not my lane, I'm a car mechanic.",
        "The belt—the long one—is worn." to "The belt, the long one, is worn.",
        "Change it every 5,000–7,500 miles." to "Change it every 5,000 to 7,500 miles.",
        "Change it every 5,000 – 7,500 miles." to "Change it every 5,000 to 7,500 miles.",
        "Give it 10—15 minutes." to "Give it 10 to 15 minutes.",
        "It runs \$200–\$400." to "It runs \$200 to \$400.",
        "The gap is .030–.035 inches." to "The gap is .030 to .035 inches.",
        "It's at 203 — 8 degrees under the limit." to "It's at 203, 8 degrees under the limit.",
        "That's P0420—the catalyst." to "That's P0420, the catalyst.",
        "What?—no" to "What? no",
        "What? —no" to "What? no",
        "What?— no" to "What? no",
        "What? — no" to "What? no",
        "\"What?\"—no" to "\"What?\" no",
        "Well,—no; —yes: — maybe!—sure.—Done." to "Well, no; yes: maybe! sure. Done.",
        "You want the belt —, right?" to "You want the belt, right?",
        "—so it's the belt." to "so it's the belt.",
        " — So it's the belt." to " So it's the belt.",
        "One code.\n— Clear it." to "One code.\nClear it.",
        "One code —\nClear it." to "One code\nClear it.",
        "Let me look—" to "Let me look",
        "Let me look — " to "Let me look",
        "What *could* be going on" to "What could be going on",
        "**No**—it's `P0420`." to "No, it's P0420.",
        "*" to "",
        "—" to "",
    )
    private val untouched = listOf(
        "It's a long-term fix for a P0420-type code.",
        "It reads -12 - that's low.",
        "Clean it, then drive - carefully. ",
        "He said \"stop.\" (Really.)  Two spaces, one\ttab,\nand a new line. ",
        "Fair enough… it's 50% off, isn’t it? #1 & 2/3 of 4.5!",
        "Let me look ",
        "Let me look -",
        "",
    )
    private val cases = cleaned + untouched.associateWith { it }

    private fun plain(pieces: List<String>): String = PlainWords().let { words -> pieces.joinToString("") { words.feed(it) } + words.end() }

    @Test
    fun dashesStarsAndBackticksBecomeWordsAPersonWouldSay() {
        cleaned.forEach { (written, said) -> assertEquals(said, plain(listOf(written)), written) }
    }

    @Test
    fun wordsWithNothingToCleanPassUnchanged() {
        untouched.forEach { assertEquals(it, plain(listOf(it))) }
    }

    @Test
    fun everyCutOfTheStreamGivesTheSameWords() {
        cases.forEach { (written, said) ->
            for (at in 0..written.length) assertEquals(said, plain(listOf(written.take(at), written.drop(at))), "$written cut at $at")
            assertEquals(said, plain(written.map(Char::toString)), "$written one character at a time")
        }
    }

    @Test
    fun aWholeSentenceLeavesWithItsSpaceInTheSameCall() {
        listOf("The belt is worn. ", "Is it loud? ", "Stop! ", "It says \"check engine.\" ").forEach { sentence ->
            assertEquals(sentence, PlainWords().feed(sentence))
        }
    }

    @Test
    fun aWordLeavesAtOnceAndOnlyTheSpaceBehindItWaits() {
        val words = PlainWords()
        assertEquals("The", words.feed("The "))
        assertEquals(" belt", words.feed("belt"))
        assertEquals("", words.feed("-"))
        assertEquals("-driven pump", words.feed("driven pump"))
    }

    @Test
    fun theEndGivesBackAWaitingSpaceOnceAndTheNextWordsStartAfresh() {
        val words = PlainWords()
        assertEquals("Let me look", words.feed("Let me look "))
        assertEquals(listOf(" ", ""), listOf(words.end(), words.end()))
        assertEquals("one code", words.feed("— one code"))
    }
}
