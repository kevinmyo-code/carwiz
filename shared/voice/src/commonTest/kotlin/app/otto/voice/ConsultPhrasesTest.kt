package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultPhrasesTest {
    private enum class Heard { AsksForADeeperLook, PushesBack, Neither }

    private val said = listOf(
        "Can you take a deeper look?" to Heard.AsksForADeeperLook,
        "I'd like a second opinion on that." to Heard.AsksForADeeperLook,
        "Please look into it properly." to Heard.AsksForADeeperLook,
        "Could you look into this properly" to Heard.AsksForADeeperLook,
        "Check again, please." to Heard.AsksForADeeperLook,
        "Can you double-check that?" to Heard.AsksForADeeperLook,
        "Dig deeper into it." to Heard.AsksForADeeperLook,
        "Take a closer look at the codes." to Heard.AsksForADeeperLook,
        "Have another look." to Heard.AsksForADeeperLook,
        "DEEPER LOOK" to Heard.AsksForADeeperLook,
        "Are you sure?" to Heard.PushesBack,
        "You sure about that?" to Heard.PushesBack,
        "I don't think that's right." to Heard.PushesBack,
        "That doesn't sound right." to Heard.PushesBack,
        "I doubt it's the battery." to Heard.PushesBack,
        "What does P0301 mean?" to Heard.Neither,
        "Is it safe to drive?" to Heard.Neither,
        "Yes please." to Heard.Neither,
        "I don't need a deeper look." to Heard.Neither,
        "No second opinion, thanks." to Heard.Neither,
        "Never mind checking again." to Heard.Neither,
        "Look at the dashboard, it's on." to Heard.Neither,
        "It's really loud." to Heard.Neither,
        "The lookout mirror is cracked." to Heard.Neither,
        "" to Heard.Neither,
    )

    private fun heard(words: String): Heard = when {
        ConsultPhrases.asksForADeeperLook(words) -> Heard.AsksForADeeperLook
        ConsultPhrases.pushesBack(words) -> Heard.PushesBack
        else -> Heard.Neither
    }

    @Test
    fun codeHearsAnAskForADeeperLookOrAPushbackOnlyInTheUsersOwnWords() {
        val wrong = said.mapNotNull { (words, expected) -> "\"$words\": expected $expected, got ${heard(words)}".takeIf { heard(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun noWordsHeardIsNeitherAnAskNorAPushback() {
        assertEquals(false, ConsultPhrases.asksForADeeperLook(null))
        assertEquals(false, ConsultPhrases.pushesBack(null))
    }
}
