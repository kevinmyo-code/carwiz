package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class BmwCodeBriefTest {
    private val vanos = CarCode(
        "2A82",
        "intake VANOS failed the engine computer's cam timing test; named in a BMW bulletin, BMW SI B12 14 12",
        source = MeaningSource.MakerBulletin,
    )
    private val unlisted = CarCode("29E0", "BMW engine computer code, not in the app's list", source = MeaningSource.MakerUnknown)

    private fun briefLines(codes: BmwEngineCodes?): List<String> =
        OttoBrief.facts(gtiWithACatalystCode.copy(bmwCodes = codes), AdapterSeen.Before, issuesNotLookedUp, Recall.Known.Nothing, Units.UsCustomary, TimeZone.UTC).lines()

    private fun bmwLine(lines: List<String>): Int = lines.indexOfFirst { it.startsWith("- BMW engine computer (DME) codes") }

    @Test
    fun bmwCodesFollowTheTroubleCodesWithTheirMeaningsAndANoteForEachSource() {
        val lines = briefLines(BmwEngineCodes.Read(listOf(vanos, unlisted)))
        val bmw = bmwLine(lines)
        assertTrue(bmw > lines.indexOfFirst { it.startsWith("- Trouble codes") }, lines.joinToString("\n"))
        assertTrue("2A82 (intake VANOS failed the engine computer's cam timing test; named in a BMW bulletin, BMW SI B12 14 12)" in lines[bmw], lines[bmw])
        assertTrue("29E0 (BMW engine computer code, not in the app's list)" in lines[bmw], lines[bmw])
        assertTrue("never as a P code" in lines[bmw], lines[bmw])
        assertTrue(lines[bmw + 1].startsWith("- A maker-specific code is not in the app's generic list"), lines[bmw + 1])
        assertTrue(lines[bmw + 2].startsWith("- A meaning marked \"named in a BMW bulletin\""), lines[bmw + 2])
    }

    @Test
    fun anEngineComputerWithNoFaultsSaysNoneStored() {
        val lines = briefLines(BmwEngineCodes.Read(emptyList()))
        assertEquals("- BMW engine computer (DME) codes in that scan: none stored.", lines[bmwLine(lines)])
    }

    @Test
    fun aBmwReadThatFailedSaysWhy() {
        val lines = briefLines(BmwEngineCodes.NotRead("the adapter cannot use BMW's extended addressing"))
        assertEquals("- BMW engine computer (DME) codes: not read in that scan, because the adapter cannot use BMW's extended addressing.", lines[bmwLine(lines)])
    }

    @Test
    fun aCarWithNoBmwReadHasNoBmwLine() {
        assertEquals(-1, bmwLine(briefLines(null)))
    }
}
