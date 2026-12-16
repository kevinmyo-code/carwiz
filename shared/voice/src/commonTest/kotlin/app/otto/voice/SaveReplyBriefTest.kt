package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveReplyBriefTest {
    private val briefs = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode).map { OttoBrief.compose(BriefState(it, AdapterSeen.Never, Units.UsCustomary)).text }

    @Test
    fun everyBriefSaysNotToReadASaveBackAndNoLongerSaysTheSaveEndsTheTurn() {
        assertTrue(briefs.all { "do not read the saved values back" in it }, briefs.first())
        assertTrue(briefs.none { "say what you saved" in it || "no later turn" in it || "with no words" in it }, briefs.first())
    }

    @Test
    fun theSaveReplyRuleIsSaidOnce() {
        assertEquals(listOf(1, 1, 1), briefs.map { Regex("do not read the saved values back").findAll(it).count() })
    }
}
