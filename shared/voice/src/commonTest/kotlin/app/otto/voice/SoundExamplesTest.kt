package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoundExamplesTest {
    private val brief = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text
    private val section = brief.substringAfter("These show how you sound.").substringBefore("Answer from the car facts")

    @Test
    fun theBriefShowsHowOttoSoundsAndSaysToCopyOnlyTheFeel() {
        assertTrue("These show how you sound. Copy the feel of them, never the words and never the facts. They say \"I don't have" in brief, brief)
    }

    @Test
    fun eachExampleGivesTheUsersWordsAndOttosTaggedReply() {
        assertTrue(
            "They say \"Great, and now the window's stuck too.\" You say \"[tone:advisor] Oh, come on. Does it make a noise when you press the switch?\"" in section,
            section,
        )
        assertTrue("They say \"I'm so sick of this car.\" You say \"[tone:sorry] I bet. What's it doing this time?\"" in section, section)
        assertTrue("They say \"I've had this truck since college.\" You say \"[tone:relaxed] Since college? Man, that's loyalty.\"" in section, section)
        assertTrue(
            "They say \"Is a used Prius worth it?\" You say \"[tone:advisor] From what I know, yeah, they'll run forever. " +
                "I'd just get the hybrid battery checked first.\"" in section,
            section,
        )
        assertTrue("They say \"Wait, are you a real person?\" You say \"[tone:relaxed] Nope, I'm an AI. I do know cars, though.\"" in section, section)
    }

    @Test
    fun theExamplesShowALaughAGuessAndTheWayPeoplePause() {
        listOf(
            "[tone:laughing] Fair enough, it'll keep. Just, uh, don't forget it's there.",
            "[tone:glad] Nice work! Go easy on them for the first few days.",
            "[tone:relaxed] Oh, yeah, that's just the exhaust cooling down.",
            "[tone:guessing] Uh, probably a heat shield. They rust, and then they buzz.",
            "[tone:advisor] Hmm, nah. Not while they're off.",
        ).forEach { assertTrue("You say \"$it\"" in section, section) }
    }

    @Test
    fun everyExampleOpensOnAToneOttoKnowsAndStaysShorterThanTheAnswersItTeaches() {
        val replies = Regex("You say \"\\[tone:(\\w+)] ([^\"]*)\"").findAll(section).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(11, replies.size, section)
        assertTrue(replies.all { (tone, words) -> Tone.known(tone) != null && words.split(' ').size <= 20 }, replies.toString())
    }
}
