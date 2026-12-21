package app.otto.garage.playbook

import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BmwPlaybooksTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    private fun onBmw(text: String): CodePlaybook = assertNotNull(Playbooks.forCar(code(text), "BMW"), text)

    private fun assertSameJob(generic: String, vararg bmw: String) {
        val shared = assertNotNull(Playbooks.of(code(generic)))
        bmw.forEach { own ->
            val playbook = onBmw(own)
            assertEquals(shared.causes, playbook.causes, own)
            assertEquals(shared.test, playbook.test, own)
            assertEquals(shared.cost, playbook.cost, own)
            assertTrue(playbook.fix.startsWith(shared.fix), own)
        }
    }

    @Test
    fun aBmwCodeForAGenericFaultGetsTheGenericJob() {
        assertSameJob("P0171", "P1083", "P1085")
        assertSameJob("P0172", "P1084", "P1086")
        assertSameJob("P0300", "P1340", "P1341")
        assertSameJob("P0301", "P1342", "P1343", "P1352", "P1353")
        assertSameJob("P0336", "P1396")
        assertSameJob("P0341", "P1313", "P1317")
        assertSameJob("P0443", "P1438", "P1439", "P1440")
    }

    @Test
    fun onlyAMisfireThatCutTheFuelSaysSo() {
        listOf("P1341", "P1343", "P1353").forEach { assertTrue("shut off fuel" in onBmw(it).fix, it) }
        listOf("P1340", "P1342", "P1352").forEach { assertTrue("shut off fuel" !in onBmw(it).fix, it) }
    }

    @Test
    fun aFuelCorrectionCodeWithNoDirectionUsesTheFuelTrimTest() {
        listOf("P1174", "P1175", "P1188", "P1189").forEach { assertEquals(FuelTrims, onBmw(it).test, it) }
    }

    @Test
    fun aStuckIdleValveHasATestAndItsCircuitCodesHaveNone() {
        listOf("P1500", "P1501", "P1510").forEach { assertEquals(IdleSpeed, onBmw(it).test, it) }
        listOf("P1502", "P1505", "P1509", "P1550").forEach { assertNull(onBmw(it).test, it) }
    }

    @Test
    fun aSecondaryAirCodeSaysToCheckTheHosesBeforeThePump() {
        listOf("P1421", "P1422", "P1423", "P1432").forEach { own ->
            val causes = onBmw(own).causes.map { it.text }
            assertTrue(causes.indexOfFirst { "vacuum hose" in it } < causes.indexOfFirst { "failed secondary air pump" in it }, own)
        }
    }

    @Test
    fun aMapCoolingCodeIsAboutTheThermostat() {
        listOf("P1619", "P1620", "P1622").forEach { assertTrue("not the MAP sensor" in onBmw(it).fix, it) }
    }

    @Test
    fun aBmwCodeOnAnotherMakeGetsNoBmwPlaybook() {
        listOf("P1421", "P1512", "P1622").forEach { own ->
            listOf("Honda", "Jeep", null).forEach { make -> assertTrue(Playbooks.forCar(code(own), make) !in BMW_PLAYBOOKS, "$own on $make") }
        }
    }
}
