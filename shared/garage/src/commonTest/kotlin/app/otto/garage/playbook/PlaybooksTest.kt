package app.otto.garage.playbook

import app.otto.obd.CodeMeaning
import app.otto.obd.DtcCode
import app.otto.obd.SaeCodeMeanings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaybooksTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    @Test
    fun eachCodeHasAtMostOnePlaybook() {
        val codes = Playbooks.all.flatMap { it.codes }
        assertEquals(codes, codes.distinct())
    }

    @Test
    fun everyPlaybookCodeIsAGenericSaeCode() {
        Playbooks.all.flatMap { it.codes }.forEach { assertTrue(SaeCodeMeanings.of(it) is CodeMeaning.Known, it.value) }
    }

    @Test
    fun leanAndRichCodesUseTheFuelTrimTestAndCatalystCodesTheCatalystTest() {
        listOf("P0171", "P0174", "P0172", "P0175").forEach { assertEquals(FuelTrims, Playbooks.of(code(it))?.test, it) }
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
    fun aCodeWithoutAPlaybookFindsNone() {
        assertNull(Playbooks.of(code("P0500")))
    }
}
