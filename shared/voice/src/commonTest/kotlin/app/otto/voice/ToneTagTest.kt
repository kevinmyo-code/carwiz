package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToneTagTest {
    private class Case(val reply: String, val spoken: String, val head: ToneRead)

    private val model = { tone: Tone -> ToneRead(tone, ToneSource.Model) }
    private val byDefault = ToneRead(Tone.Advisor, ToneSource.Default)

    private val cases = listOf(
        Case("Your car has one code.", "Your car has one code.", byDefault),
        Case("[tone:concerned] Your check engine light is on.", " Your check engine light is on.", model(Tone.Concerned)),
        Case("[tone:advisor]Sure.", "Sure.", model(Tone.Advisor)),
        Case("[Tone:Concerned] It is low.", " It is low.", model(Tone.Concerned)),
        Case("[tone:gleeful] Hi.", " Hi.", model(Tone.Advisor)),
        Case("[tone:concer", "[tone:concer", byDefault),
        Case("[P0420] means the catalyst is weak.", "[P0420] means the catalyst is weak.", byDefault),
        Case("[tone:concerned] It costs \$42.17 to fix.", " It costs \$42.17 to fix.", model(Tone.Concerned)),
        Case("Okay. [tone:concerned] That code is P0420.", "Okay.  That code is P0420.", byDefault),
        Case("[tone:concerned] One. [tone:advisor] Two.", " One.  Two.", model(Tone.Concerned)),
        Case("[tone:averyveryverylongword] Hi.", "[tone:averyveryverylongword] Hi.", byDefault),
        Case("[[tone:concerned] Hi.", "[ Hi.", byDefault),
        Case("[", "[", byDefault),
        Case("", "", byDefault),
        Case("A [tone:concerned", "A [tone:concerned", byDefault),
    )

    private fun scan(pieces: List<String>): Pair<String, ToneRead?> {
        val tag = ToneTag()
        val spoken = pieces.joinToString("") { tag.feed(it) } + tag.end()
        return spoken to tag.head
    }

    @Test
    fun eachHeadIsReadAndEachClosedTagIsRemoved() {
        for (case in cases) {
            assertEquals(case.spoken to case.head, scan(listOf(case.reply)), case.reply)
        }
    }

    @Test
    fun everySplitOfTheStreamSpeaksTheSameWords() {
        for (case in cases) {
            for (at in 0..case.reply.length) {
                val pieces = listOf(case.reply.take(at), case.reply.drop(at))
                assertEquals(case.spoken to case.head, scan(pieces), "${case.reply} split at $at")
            }
            assertEquals(case.spoken to case.head, scan(case.reply.map(Char::toString)), "${case.reply} one char at a time")
        }
    }

    @Test
    fun noClosedTagSurvivesAndEveryCharacterOutsideOneDoes() {
        val closedTag = Regex("\\[tone:[A-Za-z _-]{0,17}]", RegexOption.IGNORE_CASE)
        for (case in cases) {
            for (at in 0..case.reply.length) {
                val (spoken) = scan(listOf(case.reply.take(at), case.reply.drop(at)))
                assertEquals(case.reply.replace(closedTag, ""), spoken, "${case.reply} split at $at")
                assertTrue(!closedTag.containsMatchIn(spoken), spoken)
            }
        }
    }

    @Test
    fun aReplyThatDoesNotOpenWithABracketWaitsForNothing() {
        val tag = ToneTag()
        assertEquals("Y", tag.feed("Y"))
        assertEquals(byDefault, tag.head)
    }

    @Test
    fun anOpenTagAtTheHeadHoldsItsTextAndLeavesTheToneUnread() {
        val tag = ToneTag()
        assertEquals("", tag.feed("[tone:conc"))
        assertNull(tag.head)
        assertEquals(" It", tag.feed("erned] It"))
        assertEquals(model(Tone.Concerned), tag.head)
    }

    @Test
    fun aForeignBracketIsLetGoAsSoonAsItCannotBeATag() {
        val tag = ToneTag()
        assertEquals("[P", tag.feed("[P"))
        assertEquals(byDefault, tag.head)
    }

    @Test
    fun anUnknownWordIsTheDefaultTone() {
        assertEquals(Tone.Advisor, Tone.of("gleeful"))
        assertEquals(Tone.Concerned, Tone.of(" Concerned "))
    }
}
