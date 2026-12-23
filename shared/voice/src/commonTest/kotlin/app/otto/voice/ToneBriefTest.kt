package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertTrue

class ToneBriefTest {
    @Test
    fun theBriefAsksForOneToneTagAndListsEveryTone() {
        Units.entries.forEach { units ->
            val brief = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, units)).text
            val rule = "Begin every reply with exactly one tone tag, such as [tone:concerned]. It sets only how your words sound, and it is never read out."
            assertTrue(rule in brief, brief)
            Tone.entries.forEach { assertTrue("[tone:${it.word}] ${it.use}." in brief, it.name) }
            assertTrue("Never write a laugh in words, such as haha." in brief, brief)
        }
    }

    @Test
    fun theBriefLetsOttoPauseTheWayPeopleDoButNotEveryTime() {
        val brief = OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, Units.UsCustomary)).text
        val rule = "Never start two answers in a row the same way. Now and then, open or pause with an \"oh\", a \"hmm\", or an \"uh\", " +
            "the way people do, but not in two answers in a row."
        assertTrue(rule in brief, brief)
    }
}
