package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultPhrasesTest {
    private enum class Heard { AsksForADeeperLook, PushesBack, SaysYes, Neither }

    private val said = listOf(
        "Can you take a deeper look?" to Heard.AsksForADeeperLook,
        "I'd like a second opinion on that." to Heard.AsksForADeeperLook,
        "I want a second opinion." to Heard.AsksForADeeperLook,
        "Please look into it properly." to Heard.AsksForADeeperLook,
        "Could you look into this properly" to Heard.AsksForADeeperLook,
        "Dig deeper into it." to Heard.AsksForADeeperLook,
        "Take a closer look at the codes." to Heard.AsksForADeeperLook,
        "Hey Otto, can you do a deep dive on this?" to Heard.AsksForADeeperLook,
        "Deeper look, please." to Heard.AsksForADeeperLook,
        "Yes, take a deeper look." to Heard.AsksForADeeperLook,
        "DEEPER LOOK" to Heard.AsksForADeeperLook,
        "Are you sure?" to Heard.PushesBack,
        "You sure about that?" to Heard.PushesBack,
        "I don't think that's right." to Heard.PushesBack,
        "That doesn't sound right." to Heard.PushesBack,
        "I doubt it's the battery." to Heard.PushesBack,
        "Yes please." to Heard.SaysYes,
        "Yeah, go ahead." to Heard.SaysYes,
        "Sure." to Heard.SaysYes,
        "OK, do it." to Heard.SaysYes,
        "Hmm, okay." to Heard.SaysYes,
        "What does P0301 mean?" to Heard.Neither,
        "Is it safe to drive?" to Heard.Neither,
        "I don't need a deeper look." to Heard.Neither,
        "No second opinion, thanks." to Heard.Neither,
        "A deeper look? No thanks." to Heard.Neither,
        "Can you take a deeper look? Actually, no." to Heard.Neither,
        "I cleared the codes, can you check again?" to Heard.Neither,
        "Can you check it again?" to Heard.Neither,
        "double check the tire pressure" to Heard.Neither,
        "I'll double check the gas cap" to Heard.Neither,
        "Have another look." to Heard.Neither,
        "I already got a second opinion from the dealer" to Heard.Neither,
        "The dealer took a closer look last week." to Heard.Neither,
        "Look at the dashboard, it's on." to Heard.Neither,
        "It's really loud." to Heard.Neither,
        "The lookout mirror is cracked." to Heard.Neither,
        "No thanks." to Heard.Neither,
        "Not now." to Heard.Neither,
        "Sure, but not now." to Heard.Neither,
        "Yeah, no." to Heard.Neither,
        "Nah." to Heard.Neither,
        "Maybe later." to Heard.Neither,
        "" to Heard.Neither,
    )

    private fun heard(words: String): Heard = when {
        ConsultPhrases.asksForADeeperLook(words) -> Heard.AsksForADeeperLook
        ConsultPhrases.pushesBack(words) -> Heard.PushesBack
        ConsultPhrases.saysYes(words) -> Heard.SaysYes
        else -> Heard.Neither
    }

    @Test
    fun codeHearsAnAskAPushbackOrAYesOnlyInTheUsersOwnWords() {
        val wrong = said.mapNotNull { (words, expected) -> "\"$words\": expected $expected, got ${heard(words)}".takeIf { heard(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun aPushbackIsNeverAYes() {
        assertEquals(false, ConsultPhrases.saysYes("Are you sure?"))
        assertEquals(false, ConsultPhrases.saysYes("You sure?"))
    }

    @Test
    fun noWordsHeardIsNeitherAnAskAPushbackNorAYes() {
        assertEquals(false, ConsultPhrases.asksForADeeperLook(null))
        assertEquals(false, ConsultPhrases.pushesBack(null))
        assertEquals(false, ConsultPhrases.saysYes(null))
    }
}
