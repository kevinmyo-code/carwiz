package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals

class MakerCodeMeaningsTest {
    private fun meaningOf(code: String, make: String?) = CodeMeanings.of(DtcCode.parse(code)!!, make)

    private val fordP1450 = CodeMeaning.MakerKnown("Inability of Evaporative Emission Control System to Bleed Fuel Tank", MakerFamily.Ford)

    @Test
    fun aFordMakerCodeReadsFromTheFordList() {
        assertEquals(fordP1450, meaningOf("P1450", "FORD"))
    }

    @Test
    fun aMakeMatchesInAnyCaseWithSpacesAroundIt() {
        assertEquals(fordP1450, meaningOf("P1450", "Ford"))
        assertEquals(fordP1450, meaningOf("P1450", " ford "))
    }

    @Test
    fun aLincolnReadsTheFordFamilyList() {
        assertEquals(fordP1450, meaningOf("P1450", "Lincoln"))
    }

    @Test
    fun eachMakeReadsItsOwnFamilysTitleForTheSameCode() {
        assertEquals(CodeMeaning.MakerKnown("Barometric Pressure Sensor Too Low Or Too High", MakerFamily.Suzuki), meaningOf("P1450", "SUZUKI"))
        assertEquals(CodeMeaning.MakerKnown("Barometric Pressure Sensor Circuit", MakerFamily.Chrysler), meaningOf("P1450", "JEEP"))
    }

    @Test
    fun aJeepReadsTheChryslerTitlesNotTheGmTitlesTheSourceCopiedIntoTheChryslerFile() {
        assertEquals(CodeMeaning.MakerKnown("Engine Operating Temp Below Acceptable Range", MakerFamily.Chrysler), meaningOf("P1281", "JEEP"))
        assertEquals(CodeMeaning.MakerKnown("Fuel Pump Relay Control Circuit Open Or Shorted", MakerFamily.Chrysler), meaningOf("P1282", "JEEP"))
        assertEquals(CodeMeaning.MakerKnown("Accelerator Pedal Position (APP) Sensor 2 Performance", MakerFamily.Gm), meaningOf("P1281", "CHEVROLET"))
    }

    @Test
    fun aMitsubishiCodeReadsTheMitsubishiList() {
        assertEquals(CodeMeaning.MakerKnown("Timing Belt Skipped One Tooth Or More", MakerFamily.Mitsubishi), meaningOf("P1390", "MITSUBISHI"))
    }

    @Test
    fun aCodeTheFamilyListsWithTwoSpellingsOfOneTitleKeepsTheFullerOne() {
        assertEquals(CodeMeaning.MakerKnown("BARO Sensor Circuit Malfunction", MakerFamily.Toyota), meaningOf("P1100", "Lexus"))
    }

    @Test
    fun aCodeTheFamilyListsWithTwoDifferentTitlesOffersBoth() {
        assertEquals(
            CodeMeaning.MakerKnown("PCM ECT Level Signal To TCM Circuit Fault; or Engine Coolant Temperature Level Input Circuit", MakerFamily.Mitsubishi),
            meaningOf("P1791", "Mitsubishi"),
        )
    }

    @Test
    fun aMakeWithNoListOrNoMakeFallsBackToTheGroupTheNumberNames() {
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.AuxiliaryEmissions), meaningOf("P1450", "TESLA"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.AuxiliaryEmissions), meaningOf("P1450", null))
    }

    @Test
    fun aMakerCodeMissingFromItsFamilysListFallsBackToTheGroup() {
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.ComputerAndOutputs), meaningOf("P1699", "MITSUBISHI"))
    }

    @Test
    fun aGenericCodeKeepsItsGenericMeaningWhateverTheMake() {
        val catalyst = CodeMeaning.Known("Catalyst System Efficiency Below Threshold Bank 1")
        assertEquals(catalyst, meaningOf("P0420", "FORD"))
        assertEquals(catalyst, meaningOf("P0420", null))
    }
}
