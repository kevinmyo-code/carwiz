package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class ConsultPhrasesTest {
    private enum class Heard { MentionsADeeperLook, PushesBack, Neither }

    private val grounds = listOf(
        "Can you take a deeper look?" to Heard.MentionsADeeperLook,
        "Can you take a deeper look? I'm not sure what's wrong." to Heard.MentionsADeeperLook,
        "I'd like a second opinion on that." to Heard.MentionsADeeperLook,
        "Do I need a second opinion?" to Heard.MentionsADeeperLook,
        "Please look into it properly." to Heard.MentionsADeeperLook,
        "Dig deeper into it." to Heard.MentionsADeeperLook,
        "Take a closer look at the codes." to Heard.MentionsADeeperLook,
        "DEEPER LOOK" to Heard.MentionsADeeperLook,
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

    private val asks = listOf(
        "Can you take a deeper look?" to DeeperLookAsk.Direct,
        "Please dig deeper." to DeeperLookAsk.Direct,
        "Deeper look." to DeeperLookAsk.Direct,
        "Get me a second opinion" to DeeperLookAsk.Direct,
        "Yes, take a closer look" to DeeperLookAsk.Direct,
        "Let's do a deep dive." to DeeperLookAsk.Direct,
        "Could you look into this properly?" to DeeperLookAsk.Direct,
        "I'd like a second opinion on that." to DeeperLookAsk.Direct,
        "I want a second opinion." to DeeperLookAsk.Direct,
        "Okay, look deeper." to DeeperLookAsk.Direct,
        "Would you take a proper look at it?" to DeeperLookAsk.Direct,
        "Go ahead and dig deeper." to DeeperLookAsk.Direct,
        "Run a deep dive on it." to DeeperLookAsk.Direct,
        "Are you sure? Take a deeper look." to DeeperLookAsk.Direct,
        "Second opinion. Yes. Go ahead." to DeeperLookAsk.Direct,
        "DEEPER LOOK" to DeeperLookAsk.Direct,
        "Do I need a second opinion?" to DeeperLookAsk.Mention,
        "Is a deeper look worth it?" to DeeperLookAsk.Mention,
        "What would a deeper look cost?" to DeeperLookAsk.Mention,
        "How long does a deeper look take?" to DeeperLookAsk.Mention,
        "Should I get a second opinion?" to DeeperLookAsk.Mention,
        "Does it need a closer look?" to DeeperLookAsk.Mention,
        "I took a closer look under the hood" to DeeperLookAsk.Mention,
        "I'll dig deeper myself later" to DeeperLookAsk.Mention,
        "The last shop never had a proper look" to null,
        "No thanks, no second opinion." to null,
        "No, I don't need a deeper look." to null,
        "I don't want a second opinion." to null,
        "Don't dig deeper." to null,
        "Not now, maybe a deeper look later." to null,
        "Nah, skip the deep dive." to null,
        "My mechanic gave me a second opinion last week." to DeeperLookAsk.Mention,
        "Can you check the codes again?" to null,
        "Yes please." to null,
    )

    @Test
    fun aSentenceThatRequestsAnAskPhraseIsADirectAskAndADeclineIsNeitherAnAskNorAMention() {
        val wrong = asks.mapNotNull { (words, expected) -> "\"$words\": expected $expected, got ${ConsultPhrases.deeperLookAsk(words)}".takeIf { ConsultPhrases.deeperLookAsk(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    private fun heard(words: String): Heard = when {
        ConsultPhrases.mentionsADeeperLook(words) -> Heard.MentionsADeeperLook
        ConsultPhrases.pushesBack(words) -> Heard.PushesBack
        else -> Heard.Neither
    }

    @Test
    fun anAskPhraseOrAPushbackIsHeardAnywhereInTheUsersWords() {
        val wrong = grounds.mapNotNull { (words, expected) -> "\"$words\": expected $expected, got ${heard(words)}".takeIf { heard(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun onlyAWholeTurnInTheYesSetSaysYesToAnOffer() {
        val wrong = answers.mapNotNull { (words, expected) -> "\"$words\": expected $expected".takeIf { ConsultPhrases.isPlainYes(words) != expected } }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun onlyAClosingQuestionThatOffersADeeperLookIsAnOffer() {
        val offers = listOf(
            "Next I'd check the fuel filter. Want me to take that deeper look?",
            "I can get a deeper look at this one, want me to run it?",
            "Want a deeper look on this one?",
            "Would you like a second opinion on that?",
            "I can take a deeper look. Want me to go ahead?",
        )
        val notOffers = listOf(
            "I can get a deeper look if you want one.",
            "Want me to take a deeper look? First, tell me the mileage.",
            "I took a deeper look. Want me to pull up the leak check?",
            "Did the shop take a closer look?",
            "Want a deeper look, or should we read the codes first?",
            "I can't take a deeper look. Want me to try?",
            "Want me to read the codes?",
            "",
        )
        assertEquals(offers, (offers + notOffers).filter(ConsultPhrases::offersADeeperLook))
    }

    @Test
    fun noWordsHeardIsNeitherGroundsNorAYes() {
        assertEquals(false, ConsultPhrases.mentionsADeeperLook(null))
        assertEquals(null, ConsultPhrases.deeperLookAsk(null))
        assertEquals(false, ConsultPhrases.pushesBack(null))
        assertEquals(false, ConsultPhrases.isPlainYes(null))
    }
}
