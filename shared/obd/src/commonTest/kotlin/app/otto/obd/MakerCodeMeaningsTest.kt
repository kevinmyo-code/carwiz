package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
        assertEquals(CodeMeaning.MakerKnown("Barometric Pressure Sensor Circuit", MakerFamily.Gm), meaningOf("P1450", "CHEVROLET"))
    }

    @Test
    fun aJeepReadsTheChryslerTitlesNotTheGmTitlesTheSourceCopiedIntoTheChryslerFile() {
        assertEquals(CodeMeaning.MakerKnown("Engine Operating Temp Below Acceptable Range", MakerFamily.Chrysler), meaningOf("P1281", "JEEP"))
        assertEquals(CodeMeaning.MakerKnown("Fuel Pump Relay Control Circuit Open Or Shorted", MakerFamily.Chrysler), meaningOf("P1282", "JEEP"))
        assertEquals(CodeMeaning.MakerKnown("Accelerator Pedal Position (APP) Sensor 2 Performance", MakerFamily.Gm), meaningOf("P1281", "CHEVROLET"))
    }

    @Test
    fun aJeepDoesNotReadTheGmTitlesTheSourceCopiedIntoThePlymouthFile() {
        val copied = listOf("P1405", "P1406", "P1407", "P1408", "P1409", "P1410", "P1415", "P1416", "P1418", "P1420", "P1421", "P1423", "P1431", "P1432", "P1433", "P1441", "P1442", "P1450", "P1460")
        copied.forEach { code -> assertEquals(CodeMeaning.MakerSpecific(CodeArea.AuxiliaryEmissions), meaningOf(code, "JEEP"), code) }
    }

    @Test
    fun aJeepReadsTheTitlesOfChryslersOwnBulletins() {
        assertEquals(CodeMeaning.MakerKnown("EGR Valve Closed Position Performance", MakerFamily.Chrysler), meaningOf("P1404", "JEEP"))
        assertEquals(CodeMeaning.MakerKnown("Diesel Particulate Filter System Performance", MakerFamily.Chrysler), meaningOf("P1451", "RAM"))
    }

    @Test
    fun aNissanOrInfinitiDoesNotReadHondasOrMazdasTitles() {
        listOf("NISSAN", "INFINITI").forEach { make ->
            assertEquals(CodeMeaning.MakerSpecific(CodeArea.FuelAndAir), meaningOf("P1259", make), make)
            assertEquals(CodeMeaning.MakerSpecific(CodeArea.Transmission), meaningOf("P1795", make), make)
            assertEquals(CodeMeaning.MakerKnown("Closed Loop Control Bank 2", MakerFamily.Nissan), meaningOf("P1168", make), make)
        }
    }

    @Test
    fun aFordReadsFordsOwnTitleWhereThePublicListHadAnotherMakersOrTheOppositeSense() {
        assertEquals(CodeMeaning.MakerKnown("Evaporative Emission System Control Leak Detected", MakerFamily.Ford), meaningOf("P1442", "FORD"))
        assertEquals(CodeMeaning.MakerKnown("Camshaft Position Timing Over Retarded (Bank 1)", MakerFamily.Ford), meaningOf("P1383", "FORD"))
        assertEquals(CodeMeaning.MakerKnown("A/C Pressure Sensor Circuit High", MakerFamily.Ford), meaningOf("P1461", "FORD"))
        assertEquals(CodeMeaning.MakerKnown("A/C Pressure Sensor Circuit Low", MakerFamily.Ford), meaningOf("P1462", "FORD"))
    }

    @Test
    fun aToyotaSecondBankCodeNamesTheSecondBank() {
        listOf("P1150", "P1153", "P1155").forEach { code ->
            val meaning = meaningOf(code, "TOYOTA") as CodeMeaning.MakerKnown
            assertTrue(meaning.text.endsWith("(Bank 2 Sensor 1)"), "$code ${meaning.text}")
        }
    }

    @Test
    fun aCodeReadsTheMakersOwnTitleWhereThePublicListNamedAnotherPartOrTheOppositeSense() {
        assertEquals(CodeMeaning.MakerKnown("Misfire Detected (High Temperature Exhaust Gas)", MakerFamily.Subaru), meaningOf("P1301", "SUBARU"))
        assertEquals(CodeMeaning.MakerKnown("Bank 1 Long Term Fuel Trim Range 1 Rich Limit Exceeded", MakerFamily.Volkswagen), meaningOf("P1165", "AUDI"))
        assertEquals(CodeMeaning.MakerKnown("Transmission Control Module (TCM) Hardware Failure", MakerFamily.Jaguar), meaningOf("P1608", "JAGUAR"))
        assertEquals(CodeMeaning.MakerKnown("Secondary Air Injection (AIR) System Bank 2", MakerFamily.Gm), meaningOf("P1416", "CHEVROLET"))
        assertEquals(CodeMeaning.MakerKnown("Transmission Control Module (TCM) Power Up Temperature Sensor Performance", MakerFamily.Gm), meaningOf("P1684", "CHEVROLET"))
        assertEquals(CodeMeaning.MakerKnown("Shiftlock Solenoid Malfunction", MakerFamily.Bmw), meaningOf("P1761", "BMW"))
        assertEquals(CodeMeaning.MakerKnown("Transmission Fluid Too Hot (Above 270 F or 132 C)", MakerFamily.Mazda), meaningOf("P1783", "MAZDA"))
        assertEquals(CodeMeaning.MakerKnown("Transmission Control Module (TCM) Power Supply", MakerFamily.Nissan), meaningOf("P1701", "NISSAN"))
        assertEquals(CodeMeaning.MakerKnown("No Change in MAP From Start to Run", MakerFamily.Mitsubishi), meaningOf("P1297", "MITSUBISHI"))
    }

    @Test
    fun aCodeThatMeansTwoFaultsOnTwoModelsNamesBoth() {
        assertEquals(
            CodeMeaning.MakerKnown("TCM to PCM MIL Request Signal Circuit Fault, or Cooling Fan Relay Circuit Low Input (Optima V6 and Sedona)", MakerFamily.Kia),
            meaningOf("P1624", "KIA"),
        )
        assertEquals(CodeMeaning.MakerKnown("IFI Control Module N3/7, or Fuel Pump Switched Off (2010 C 63 AMG)", MakerFamily.Mercedes), meaningOf("P1611", "MERCEDES-BENZ"))
        assertEquals(
            CodeMeaning.MakerKnown("Cruise Control System Vehicle Acceleration Too High, or ECM Battery Voltage Loss (Cadillac Catera)", MakerFamily.Gm),
            meaningOf("P1564", "CADILLAC"),
        )
        assertEquals(
            CodeMeaning.MakerKnown("Change Engine Oil Lamp Circuit, or Generator Lamp Circuit (1997 V6 and 1998 Camaro V6)", MakerFamily.Gm),
            meaningOf("P1663", "BUICK"),
        )
        assertEquals(
            CodeMeaning.MakerKnown("Metering Oil Pump Oil Pressure Too Low (2009 and newer RX-8), or Metering Oil Pump Position Sensor Circuit", MakerFamily.Mazda),
            meaningOf("P1684", "MAZDA"),
        )
        assertEquals(
            CodeMeaning.MakerKnown("Accelerator Pedal Position Sensor Range Performance, or Coolant Flow Control Valve Position Sensor Circuit Stuck (2004 to 2009 Prius)", MakerFamily.Toyota),
            meaningOf("P1121", "TOYOTA"),
        )
        assertEquals(
            CodeMeaning.MakerKnown("Battery Current Sensor (2005 and newer), or Torque Converter Clutch Solenoid Valve (1990s cars)", MakerFamily.Nissan),
            meaningOf("P1550", "NISSAN"),
        )
    }

    @Test
    fun aToyotaHybridCodeThePublicListFiledUnderVolkswagenReadsForToyotaOnly() {
        assertEquals(CodeMeaning.MakerKnown("Hybrid Battery Control System Malfunction", MakerFamily.Toyota), meaningOf("P3000", "TOYOTA"))
        assertEquals(CodeMeaning.MakerKnown("Hybrid Vehicle Control Computer (HV ECU) Malfunction", MakerFamily.Toyota), meaningOf("P3100", "LEXUS"))
        listOf("P3000", "P3100").forEach { code -> assertEquals(CodeMeaning.MakerSpecific(null), meaningOf(code, "VOLKSWAGEN"), code) }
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

    @Test
    fun aCheckedTitleReplacesThePublicListsTitleAndAddsCodesTheListMisses() {
        assertEquals(CodeMeaning.MakerKnown("Air/Fuel Ratio (A/F) Sensor (Sensor 1) Circuit Malfunction", MakerFamily.Honda), meaningOf("P1162", "HONDA"))
        assertEquals(CodeMeaning.MakerKnown("Air/Fuel Ratio (A/F) Sensor (Sensor 1) Slow Response", MakerFamily.Honda), meaningOf("P1163", "HONDA"))
        assertEquals(CodeMeaning.MakerKnown("Intake Manifold Runner Control (IMRC) System Malfunction (Low rpm)", MakerFamily.Honda), meaningOf("P1077", "ACURA"))
    }

    @Test
    fun aCodeWithNoCheckedTitleKeepsThePublicListsTitle() {
        assertEquals(CodeMeaning.MakerKnown("Traction Control System STB Line Failure", MakerFamily.Honda), meaningOf("P1690", "HONDA"))
    }

    @Test
    fun everyCheckedCodeIsAMakerCodeListedOnceWithItsSource() {
        val rows = checkedMakerCodesCsv.lineSequence().filter(String::isNotEmpty).map { it.split(',', limit = 4) }.toList()
        assertEquals(emptyList(), rows.groupBy { it.take(2) }.filterValues { it.size > 1 }.keys.toList())
        rows.forEach { (family, code, source, title) ->
            assertTrue(source.startsWith("https://"), "$family $code links $source")
            assertTrue(title.isNotBlank(), "$family $code has no title")
            assertEquals(MakerFamily.valueOf(family), (meaningOf(code, family) as? CodeMeaning.MakerKnown)?.family, "$family $code is generic, so its row is never read")
        }
    }
}
