package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class NodWordsTest {
    @Test
    fun wordsThatOnlySayTheUserIsListeningAreANod() {
        val nods = listOf(
            "Yeah.", "Mm-hm.", "Mm-hmm.", "Uh-huh.", "Okay.", "OK", "Got it.", "I got it.", "I see.", "That's right.", "That’s right.", "All right.",
            "Yeah, okay.", "Oh, okay, got it.", "Yeah, that makes sense.", "Mhm, mhm.", "Yeah, yeah, okay.", "Good to know.", "Go on.", "Okay lah.", "Um", "Haha.",
        )
        assertEquals(emptyList(), nods.filterNot(NodWords::isNod))
    }

    @Test
    fun wordsThatAskRefuseOrdersOrGoOnAreNoNod() {
        val nearMisses = listOf(
            "", "...", "Yeah, but why", "Yeah but", "No.", "Nope.", "Uh-uh.", "Mm-mm.", "Right?", "Okay?", "Yeah, yeah, yeah.", "Yeah, okay, right, sure.", "Okay, so", "Go ahead.",
            "Do it.", "Thanks.", "Thank you.", "Bye.", "Please.", "What", "Really", "Stop.", "Wait.", "Hold on.", "I know.", "Oh no.", "Damn.", "That makes", "I", "Yeah, my brakes", "Уже",
        )
        assertEquals(emptyList(), nearMisses.filter(NodWords::isNod))
    }

    @Test
    fun wordsThatMayStillGrowIntoANodAreNotRuledOut() {
        val beginnings = listOf("", "...", "Yeah", "Mm", "I", "I got", "Got", "That", "That makes", "Makes", "Yeah, that makes", "Okay, I", "Fair", "Good to", "Keep", "Yeah, okay, got")
        assertEquals(emptyList(), beginnings.filterNot(NodWords::mayBecomeNod))
    }

    @Test
    fun wordsThatCanNoLongerBecomeANodAreRuledOut() {
        val others = listOf("Yeah, but", "Okay, so", "No", "Mm-mm", "Uh-uh", "Right?", "Yeah, yeah, yeah", "That makes no", "I think", "I yeah", "Got my", "Go ahead", "Wait", "Yeah, okay, right, I", "Уже")
        assertEquals(emptyList(), others.filter(NodWords::mayBecomeNod))
    }

    @Test
    fun everyNodMayBecomeANodAtEachOfItsWords() {
        val nods = listOf("Oh, that makes sense.", "Yeah, I got it.", "Mm-hm, good to know.", "All right, keep going.", "Uh-huh, of course.")
        val ruledOut = nods.flatMap { nod -> spokenWords(nod).let { words -> words.indices.map { words.take(it + 1).joinToString(" ") } } }.filterNot(NodWords::mayBecomeNod)
        assertEquals(emptyList(), ruledOut)
    }
}
