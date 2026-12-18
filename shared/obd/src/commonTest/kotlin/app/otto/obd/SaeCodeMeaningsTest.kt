package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class SaeCodeMeaningsTest {
    private val rows = saeGenericCodesCsv.lines().filter(String::isNotBlank)

    private fun meaningOf(code: String) = CodeMeanings.of(DtcCode.parse(code)!!, null)

    private fun textOf(code: String): String = when (val meaning = meaningOf(code)) {
        is CodeMeaning.Known -> meaning.text
        is CodeMeaning.MakerKnown, is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> fail("$code has no meaning")
    }

    private fun assertTextContains(code: String, vararg parts: String) {
        val text = textOf(code)
        for (part in parts) assertTrue(Regex("\\b${Regex.escape(part)}\\b").containsMatchIn(text), "$code: $text lacks $part")
    }

    private fun code(prefix: String, number: Int) = "$prefix${number.toString().padStart(3, '0')}"

    @Test
    fun catalystBank1() {
        assertEquals(CodeMeaning.Known("Catalyst System Efficiency Below Threshold Bank 1"), meaningOf("P0420"))
    }

    @Test
    fun randomMisfire() {
        assertEquals(CodeMeaning.Known("Random/Multiple Cylinder Misfire Detected"), meaningOf("P0300"))
    }

    @Test
    fun cylinder1Misfire() {
        assertEquals(CodeMeaning.Known("Cylinder 1 Misfire Detected"), meaningOf("P0301"))
    }

    @Test
    fun leanBank1() {
        assertEquals(CodeMeaning.Known("System Too Lean Bank 1"), meaningOf("P0171"))
    }

    @Test
    fun thermostatBelowRegulatingTemperature() {
        assertEquals(
            CodeMeaning.Known("Coolant Thermostat (Coolant Temperature Below Thermostat Regulating Temperature)"),
            meaningOf("P0128"),
        )
    }

    @Test
    fun evapSmallLeak() {
        assertEquals(CodeMeaning.Known("EVAP System Leak Detected (small leak)"), meaningOf("P0442"))
    }

    @Test
    fun lostCommunicationWithEngineModule() {
        assertEquals(CodeMeaning.Known("Lost Communication With ECM/PCM A"), meaningOf("U0100"))
    }

    @Test
    fun quotedDescriptionKeepsItsInnerQuotes() {
        assertEquals(CodeMeaning.Known("\"A\" Camshaft Position Actuator Circuit (Bank 1)"), meaningOf("P0010"))
    }

    @Test
    fun quotedDescriptionKeepsItsComma() {
        assertEquals(CodeMeaning.Known("O2 Sensor Signal Biased/Stuck Lean (Bank 1, Sensor 1)"), meaningOf("P2195"))
    }

    @Test
    fun listHoldsEveryGenericCodeFromTheSource() {
        assertEquals(9533, rows.size)
    }

    @Test
    fun eachCylinderMisfireCodeNamesItsCylinder() {
        for (cylinder in 1..12) assertTextContains(code("P0", 300 + cylinder), "Cylinder $cylinder Misfire Detected")
    }

    @Test
    fun misfireTitleAppearsOnlyAtItsOwnCode() {
        val misfire = Regex("Cylinder (\\d+) Misfire Detected")
        for (row in rows) {
            val cylinder = misfire.find(row)?.groupValues?.get(1)?.toInt() ?: continue
            assertEquals(code("P0", 300 + cylinder), row.substringBefore(','), row)
        }
    }

    @Test
    fun eachInjectorCircuitCodeNamesItsCylinder() {
        for (cylinder in 1..12) assertTextContains(code("P0", 200 + cylinder), "Cylinder $cylinder Injector")
    }

    @Test
    fun eachCylinderInjectorTripletNamesItsCylinder() {
        for (cylinder in 1..12) {
            val first = 261 + 3 * (cylinder - 1)
            assertTextContains(code("P0", first), "Cylinder $cylinder Injector", "Low")
            assertTextContains(code("P0", first + 1), "Cylinder $cylinder Injector", "High")
            assertTextContains(code("P0", first + 2), "Cylinder $cylinder Contribution/Balance")
        }
    }

    @Test
    fun eachIgnitionCoilCodeNamesItsCoil() {
        for (coil in 0 until 12) assertTextContains(code("P0", 351 + coil), "Ignition Coil ${'A' + coil}")
    }

    @Test
    fun eachOxygenSensorCodeNamesItsBankAndSensor() {
        val groups = listOf(130 to (1 to 1), 136 to (1 to 2), 142 to (1 to 3), 150 to (2 to 1), 156 to (2 to 2), 162 to (2 to 3))
        for ((first, place) in groups) {
            val (bank, sensor) = place
            for (number in first until first + 6) assertTextContains(code("P0", number), "O2 Sensor", "Bank $bank Sensor $sensor")
        }
    }

    @Test
    fun catalystCodesNameTheirBank() {
        for (number in 420..424) assertTextContains(code("P0", number), "Catalyst", "Bank 1")
        for (number in 430..434) assertTextContains(code("P0", number), "Catalyst", "Bank 2")
    }

    @Test
    fun fuelTrimCodesNameTheirMixtureAndBank() {
        assertTextContains("P0171", "Too Lean", "Bank 1")
        assertTextContains("P0172", "Too Rich", "Bank 1")
        assertTextContains("P0174", "Too Lean", "Bank 2")
        assertTextContains("P0175", "Too Rich", "Bank 2")
    }

    @Test
    fun everyRowIsAValidUniqueCodeWithATrimmedTitle() {
        val codes = rows.map { it.substringBefore(',') }
        for (row in rows) {
            val code = row.substringBefore(',')
            assertTrue(DtcCode.parse(code) != null, row)
            val text = textOf(code)
            assertTrue(text.isNotBlank() && text == text.trim(), row)
        }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun aP1CodeIsMakerSpecificInTheGroupItsThirdCharacterNames() {
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.FuelAirAndEmissions), meaningOf("P1000"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.FuelAndAir), meaningOf("P1101"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.FuelAndAir), meaningOf("P1234"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.IgnitionOrMisfire), meaningOf("P1345"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.AuxiliaryEmissions), meaningOf("P1450"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.SpeedIdleAndInputs), meaningOf("P1500"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.ComputerAndOutputs), meaningOf("P1604"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.Transmission), meaningOf("P1700"))
        assertEquals(CodeMeaning.MakerSpecific(CodeArea.Transmission), meaningOf("P1955"))
    }

    @Test
    fun aP1CodeWithALetterThirdCharacterIsMakerSpecificWithNoGroup() {
        assertEquals(CodeMeaning.MakerSpecific(null), meaningOf("P1A00"))
    }

    @Test
    fun theOtherMakerRangesAreMakerSpecificWithNoGroup() {
        for (code in listOf("P3000", "P33FF", "B1000", "B2AFF", "C1201", "C2000", "U1000", "U2100")) {
            assertEquals(CodeMeaning.MakerSpecific(null), meaningOf(code), code)
        }
    }

    @Test
    fun theSaeRangesNextToTheMakerRangesStayUnknownWhenUnlisted() {
        for (code in listOf("P0000", "P3400", "B3000", "C3000", "U3FFF")) {
            assertTrue(meaningOf(code) !is CodeMeaning.MakerSpecific, code)
        }
    }

    @Test
    fun unassignedGenericCodeIsUnknown() {
        assertEquals(CodeMeaning.Unknown, meaningOf("P0000"))
    }
}
