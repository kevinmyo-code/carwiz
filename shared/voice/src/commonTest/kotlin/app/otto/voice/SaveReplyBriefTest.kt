package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveReplyBriefTest {
    private val briefs = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode).map { OttoBrief.instructions(Units.UsCustomary, it) }

    @Test
    fun everyBriefSaysToSpeakAlongsideASaveAndNotToReadItBack() {
        assertTrue(briefs.all { "in the same reply as the save" in it && "do not read the saved values back" in it }, briefs.first())
        assertTrue(briefs.none { "say what you saved" in it })
    }

    @Test
    fun theSaveReplyRuleIsSaidOnce() {
        assertEquals(listOf(1, 1, 1), briefs.map { Regex("in the same reply as the save").findAll(it).count() })
    }
}
