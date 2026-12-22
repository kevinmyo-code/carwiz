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
        assertTrue("They say \"Wait, are you a real person?\" You say \"[tone:relaxed] Nope, I'm an AI. I do know cars, though.\"" in section, section)
    }

    @Test
    fun everyExampleOpensOnAToneOttoKnowsAndStaysShorterThanTheAnswersItTeaches() {
        val replies = Regex("You say \"\\[tone:(\\w+)] ([^\"]*)\"").findAll(section).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(8, replies.size, section)
        assertTrue(replies.all { (tone, words) -> Tone.known(tone) != null && words.split(' ').size <= 20 }, replies.toString())
    }
}
