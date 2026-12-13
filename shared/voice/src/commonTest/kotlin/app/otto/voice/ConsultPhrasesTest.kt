package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultPhrasesTest {
    private enum class Heard { AsksForADeeperLook, PushesBack, Neither }

    private val grounds = listOf(
        "Can you take a deeper look?" to Heard.AsksForADeeperLook,
        "Can you take a deeper look? I'm not sure what's wrong." to Heard.AsksForADeeperLook,
        "I'd like a second opinion on that." to Heard.AsksForADeeperLook,
        "Do I need a second opinion?" to Heard.AsksForADeeperLook,
        "Please look into it properly." to Heard.AsksForADeeperLook,
        "Dig deeper into it." to Heard.AsksForADeeperLook,
        "Take a closer look at the codes." to Heard.AsksForADeeperLook,
        "DEEPER LOOK" to Heard.AsksForADeeperLook,
        "Are you sure?" to Heard.PushesBack,
        "You sure about that?" to Heard.PushesBack,
        "I don't think that's right." to Heard.PushesBack,
        "That doesn't sound right." to Heard.PushesBack,
        "I doubt it's the battery." to Heard.PushesBack,
        "What does P0301 mean?" to Heard.Neither,
        "I cleared the codes, can you check again?" to Heard.Neither,
        "double check the tire pressure" to Heard.Neither,
        "Have another look." to Heard.Neither,
        "The lookout mirror is cracked." to Heard.Neither,
        "Yes please." to Heard.Neither,
        "" to Heard.Neither,
    )

    private val answers = listOf(
        "Yes." to true,
        "Yeah!" to true,
        "yep" to true,
        "Yes, please." to true,
        "Sure." to true,
        "Go ahead." to true,
        "Do it." to true,
        "Please do." to true,
        "OK, go ahead." to true,
        "  YES  " to true,
        "Okay, maybe later." to false,
        "Sure, later." to false,
        "OK, but what does P0300 mean?" to false,
        "please tell me what P0171 means" to false,
        "Do I need a second opinion?" to false,
        "Yes, take a deeper look." to false,
        "Okay." to false,
        "Hmm, okay." to false,
        "Are you sure?" to false,
        "No thanks." to false,
        "Not now." to false,
        "" to false,
    )

    private fun heard(words: String): Heard = when {
        ConsultPhrases.asksForADeeperLook(words) -> Heard.AsksForADeeperLook
        ConsultPhrases.pushesBack(words) -> Heard.PushesBack
        else -> Heard.Neither
    }

    @Test
    fun anAskOrAPushbackInTheUsersWordsIsGroundsForAnOffer() {
        val wrong = grounds.mapNotNull { (words, expected) -> "\"$words\": expected $expected, got ${heard(words)}".takeIf { heard(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun onlyAWholeTurnInTheYesSetSaysYesToAnOffer() {
        val wrong = answers.mapNotNull { (words, expected) -> "\"$words\": expected $expected".takeIf { ConsultPhrases.isPlainYes(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun noWordsHeardIsNeitherGroundsNorAYes() {
        assertEquals(false, ConsultPhrases.asksForADeeperLook(null))
        assertEquals(false, ConsultPhrases.pushesBack(null))
        assertEquals(false, ConsultPhrases.isPlainYes(null))
    }
}
