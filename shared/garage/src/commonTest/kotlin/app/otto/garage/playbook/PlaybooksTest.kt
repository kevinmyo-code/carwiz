package app.otto.garage.playbook

import app.otto.model.RepairKind
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class PlaybooksTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    @Test
    fun eachCodeHasAtMostOnePlaybook() {
        val codes = Playbooks.all.flatMap { it.codes }
        assertEquals(codes, codes.distinct())
    }

    @Test
    fun everyPlaybookCodeIsAGenericSaeCode() {
        Playbooks.all.flatMap { it.codes }.forEach { assertTrue(CodeMeanings.of(it, null) is CodeMeaning.Known, it.value) }
    }

    @Test
    fun everyMakerPlaybookCodeIsListedForItsFamilyAndHasOnePlaybook() {
        Playbooks.makers.forEach { (family, playbooks) ->
            val codes = playbooks.flatMap { it.codes }
            assertEquals(codes, codes.distinct())
            codes.forEach { code ->
                when (val meaning = CodeMeanings.of(code, family.name)) {
                    is CodeMeaning.MakerKnown -> assertEquals(family, meaning.family, code.value)
                    is CodeMeaning.Known -> Unit
                    is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> fail("${code.value} has no listed meaning for $family")
                }
            }
        }
    }

    @Test
    fun aPlaybookNamesEachCarFromAnotherMakerWhereItsCodeMeansSomethingElse() {
        val fromAnotherMaker =
            listOf("Passport", "SLX", "626", "Tribute", "B-Series", "Raider", "Verona", "Equator", "Routan", "Sprinter", "Vibe", "Prizm")
        val unnamed = Playbooks.makers.flatMap { (family, playbooks) ->
            playbooks.flatMap { playbook ->
                playbook.codes.flatMap { code ->
                    val title = (CodeMeanings.of(code, family.said) as? CodeMeaning.MakerKnown)?.text.orEmpty()
                    fromAnotherMaker.filter { it in title && it !in playbook.fix }.map { "${code.value} on the $it" }
                }
            }
        }
        assertEquals(emptyList(), unnamed)
    }

    @Test
    fun leanAndRichCodesUseTheFuelTrimTestAndCatalystCodesTheCatalystTest() {
        listOf("P0170", "P0171", "P0172", "P0173", "P0174", "P0175").forEach { assertEquals(FuelTrims, Playbooks.of(code(it))?.test, it) }
        listOf("P0420", "P0430").forEach { assertEquals(Catalyst, Playbooks.of(code(it))?.test, it) }
    }

    @Test
    fun misfireCodesUseTheMisfireTestAndP0125AndP0128TheThermostatTest() {
        (listOf("P0300") + (1..12).map { "P03" + it.toString().padStart(2, '0') }).forEach { assertEquals(Misfire, Playbooks.of(code(it))?.test, it) }
        listOf("P0125", "P0128").forEach { assertEquals(Thermostat, Playbooks.of(code(it))?.test, it) }
    }

    @Test
    fun egrCodesHaveAPlaybookWithNoLiveTest() {
        (400..409).map { "P0$it" }.forEach { assertNull(Playbooks.of(code(it))?.test, it); assertTrue(Playbooks.of(code(it)) != null, it) }
    }

    @Test
    fun evapCodesHaveAPlaybookWithNoLiveTest() {
        (440..457).map { "P0$it" }.filter { it != "P0454" }.forEach { assertNull(Playbooks.of(code(it))?.test, it); assertTrue(Playbooks.of(code(it)) != null, it) }
    }

    @Test
    fun engineSensorCodesCheckTheSensorTheyNameAndMapCodesHaveNoTest() {
        val sensors = mapOf(100 to Sensor.MassAirFlow, 110 to Sensor.IntakeAirTemperature, 115 to Sensor.CoolantTemperature, 120 to Sensor.Throttle)
        sensors.forEach { (first, sensor) -> (first..first + 4).forEach { assertEquals(SensorReadingCheck(sensor), Playbooks.of(code("P0$it"))?.test, "P0$it") } }
        (105..109).forEach { assertTrue(Playbooks.of(code("P0$it")) != null, "P0$it"); assertNull(Playbooks.of(code("P0$it"))?.test, "P0$it") }
    }

    @Test
    fun camTimingAndPositionSensorCodesHaveAPlaybookWithNoLiveTest() {
        ((10..17) + (335..344)).map { "P0" + it.toString().padStart(3, '0') }.forEach {
            assertTrue(Playbooks.of(code(it)) != null, it)
            assertNull(Playbooks.of(code(it))?.test, it)
        }
    }

    @Test
    fun positionSensorCircuitCodesShareAPlaybookApartFromTheirRangeCode() {
        val crank = Playbooks.of(code("P0335"))
        val cam = Playbooks.of(code("P0340"))
        listOf("P0337", "P0338", "P0339").forEach { assertEquals(crank, Playbooks.of(code(it)), it) }
        listOf("P0342", "P0343", "P0344").forEach { assertEquals(cam, Playbooks.of(code(it)), it) }
        assertTrue(Playbooks.of(code("P0336")) != crank)
        assertTrue(Playbooks.of(code("P0341")) != cam)
    }

    @Test
    fun idleSpeedCodesUseTheIdleSpeedTestAndIdleCircuitCodesShareAPlaybookWithNoTest() {
        listOf("P0505", "P0506", "P0507").forEach { assertEquals(IdleSpeed, Playbooks.of(code(it))?.test, it) }
        val circuit = assertNotNull(Playbooks.of(code("P0508")))
        assertNull(circuit.test)
        assertEquals(circuit, Playbooks.of(code("P0509")))
    }

    @Test
    fun knockSensorCircuitCodesShareAPlaybookApartFromTheRangeCodesAndNoneHasATest() {
        val circuit = assertNotNull(Playbooks.of(code("P0325")))
        val range = assertNotNull(Playbooks.of(code("P0326")))
        listOf("P0327", "P0328", "P0329", "P0330", "P0332", "P0333", "P0334").forEach { assertEquals(circuit, Playbooks.of(code(it)), it) }
        assertEquals(range, Playbooks.of(code("P0331")))
        assertTrue(circuit != range)
        assertNull(circuit.test)
        assertNull(range.test)
    }

    @Test
    fun transmissionCodesShareAPlaybookPerComponentAndNoneHasATest() {
        val groups = listOf(
            listOf("P0700"),
            (715..718).map { "P0$it" },
            listOf("P0719", "P0724"),
            (720..723).map { "P0$it" },
            (730..736).map { "P0$it" },
            (740..744).map { "P0$it" },
            (750..754).map { "P0$it" },
        )
        val playbooks = groups.map { group ->
            val first = assertNotNull(Playbooks.of(code(group.first())), group.first())
            group.forEach { assertEquals(first, Playbooks.of(code(it)), it) }
            assertNull(first.test, group.first())
            first
        }
        assertEquals(playbooks, playbooks.distinct())
    }

    @Test
    fun codesWithNoLiveTestStillPointToTheirLikelyRepair() {
        assertTrue(assertNotNull(Playbooks.of(code("P0016"))).causes.any { RepairKind.TimingChain in it.kinds })
        assertTrue(assertNotNull(Playbooks.of(code("P0325"))).causes.any { RepairKind.KnockSensor in it.kinds })
        assertTrue("a scan tool that reads the transmission module" in assertNotNull(Playbooks.of(code("P0700"))).fix)
    }

    @Test
    fun aCodeWithoutAPlaybookFindsNone() {
        assertNull(Playbooks.of(code("P0500")))
    }
}
