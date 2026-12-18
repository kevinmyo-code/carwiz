package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class MakerCodeBriefTest {
    private companion object {
        const val LIST_NOTE =
            "- A meaning marked \"from a public list\" comes from a free public list of maker codes, not the maker's manual: give it as " +
                "the likely meaning, and suggest a dealer or a scan tool that reads maker codes to confirm."
    }

    private val unlisted = CarCode("P1450", "Maker-specific code, not in the generic list, in the auxiliary emission controls group", source = MeaningSource.MakerUnknown)
    private val listed = CarCode("P1450", "Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list)", source = MeaningSource.MakerList)

    private fun briefLines(codes: List<CarCode>, adapter: AdapterSeen): List<String> {
        val car = gtiWithACatalystCode.copy(codes = gtiWithACatalystCode.codes.orEmpty() + codes, notRead = listOf("VIN (no answer)"))
        return OttoBrief.facts(car, adapter, issuesNotLookedUp, Recall.Known.Nothing, Units.UsCustomary, TimeZone.UTC).lines()
    }

    private val adapters = listOf(AdapterSeen.ConnectedNow("OBDLink CX"), AdapterSeen.Before)

    @Test
    fun aMakerCodeAddsOneLineAfterTheCodesAskingOttoToIdentifyItForTheMake() {
        for (adapter in adapters) {
            val lines = briefLines(listOf(unlisted), adapter)
            val codes = lines.indexOfFirst { it.startsWith("- Trouble codes") }
            assertTrue("P1450 (Maker-specific code, not in the generic list, in the auxiliary emission controls group)" in lines[codes], lines[codes])
            val advice = lines[codes + 1]
            assertTrue(advice.startsWith("- A maker-specific code is not in the app's generic list: name the car's make"), advice)
            assertTrue("not a checked meaning" in advice && "or a dealer, to confirm" in advice && "never invent a reading" in advice, advice)
            assertEquals("- Not read in that scan: VIN (no answer).", lines[codes + 2])
        }
    }

    @Test
    fun aCodeFromThePublicMakerListGivesItsTitleAndOneLineSayingWhereItCameFrom() {
        for (adapter in adapters) {
            val lines = briefLines(listOf(listed), adapter)
            val codes = lines.indexOfFirst { it.startsWith("- Trouble codes") }
            assertTrue("P1450 (Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list))" in lines[codes], lines[codes])
            assertEquals(LIST_NOTE, lines[codes + 1])
            assertEquals("- Not read in that scan: VIN (no answer).", lines[codes + 2])
        }
    }

    @Test
    fun listedAndUnlistedMakerCodesEachAddTheirLineOnce() {
        val anotherListed = CarCode("P1390", "Timing Belt Skipped One Tooth Or More (Mitsubishi maker code, from a public list)", source = MeaningSource.MakerList)
        val lines = briefLines(listOf(listed, unlisted.copy(code = "P1A00"), anotherListed), AdapterSeen.ConnectedNow("OBDLink CX"))
        val codes = lines.indexOfFirst { it.startsWith("- Trouble codes") }
        assertEquals(LIST_NOTE, lines[codes + 1])
        assertTrue(lines[codes + 2].startsWith("- A maker-specific code is not in the app's generic list"), lines[codes + 2])
        assertEquals("- Not read in that scan: VIN (no answer).", lines[codes + 3])
    }
}
