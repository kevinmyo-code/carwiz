package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertTrue

class ToneBriefTest {
    @Test
    fun theBriefAsksForOneToneTagAndListsEveryTone() {
        Units.entries.forEach { units ->
            val brief = OttoBrief.instructions(units, CarSnapshot.NoCar)
            val rule = "Begin every reply with exactly one tone tag, such as [tone:concerned]. It sets only how your words sound, and it is never read out."
            assertTrue(rule in brief, brief)
            Tone.entries.forEach { assertTrue("[tone:${it.word}] ${it.use}." in brief, it.name) }
        }
    }
}
