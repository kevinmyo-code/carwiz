package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MitsubishiVariantsTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    private fun car(model: String, year: Int, liters: Double? = null, turbo: Boolean = false) = CarDetails(
        "Mitsubishi",
        model,
        year,
        liters?.let { Engine.Combustion(it, 4, induction = if (turbo) Induction.Turbocharged else null) },
        Fuel.Gasoline,
    )

    private fun bulletins(code: String, car: CarDetails): List<Int> =
        MITSUBISHI_VARIANTS.filter { it.covers(code(code), car) }.mapNotNull { (it.source as? Bulletin)?.nhtsaId }

    private fun bulletinNumbers(code: String, car: CarDetails): List<String> =
        MITSUBISHI_VARIANTS.filter { it.covers(code(code), car) }.mapNotNull { (it.source as? Bulletin)?.number }

    private fun ownerReports(code: String, car: CarDetails): Int =
        MITSUBISHI_VARIANTS.count { it.covers(code(code), car) && it.source is OwnerReports }

    @Test
    fun theTimingChainKnowledgeReachesTheEvoXUnderEachNameAPersonTypes() {
        listOf("Lancer Evolution", "Lancer Evolution X", "Evo X", "evo 10").forEach { name ->
            assertEquals(listOf(10170691), bulletins("P0012", car(name, 2010)), name)
            assertEquals(1, ownerReports("P0012", car(name, 2010)), name)
        }
    }

    @Test
    fun theTimingChainKnowledgeStaysOffTheOldEvoAndThePlainLancer() {
        assertEquals(0, ownerReports("P0012", car("Lancer Evolution", 2006, 2.0, turbo = true)))
        assertEquals(0, ownerReports("P0012", car("Lancer", 2010, 2.0)))
        assertEquals(emptyList(), bulletins("P0012", car("Lancer", 2010, 2.0)))
    }

    @Test
    fun aRalliartIsKnownByItsTypedNameOrItsTurbo() {
        assertEquals(1, ownerReports("P0012", car("Lancer Ralliart", 2011)))
        assertEquals(1, ownerReports("P0012", car("Lancer", 2011, 2.0, turbo = true)))
    }

    @Test
    fun theAwcPumpBulletinIsForTheEvoXOnly() {
        assertEquals(listOf(10057510), bulletins("C161E", car("Lancer Evolution", 2012)))
        assertEquals(emptyList(), bulletins("C161E", car("Lancer Evolution", 2006)))
        assertEquals(emptyList(), bulletins("C161E", car("Outlander", 2012, 3.0)))
    }

    @Test
    fun theColdWeatherSoftwareFixForTheAwcPumpCodeStopsAt2011() {
        assertEquals(listOf("TSB-14-22-005", "TSB-11-22-002"), bulletinNumbers("C161E", car("Lancer Evolution", 2010)))
        assertEquals(listOf("TSB-14-22-005"), bulletinNumbers("C161E", car("Lancer Evolution", 2012)))
    }

    @Test
    fun theFalseMisfireBulletinIsForTheOldEvoAndNotThePlainLancer() {
        listOf("Lancer Evolution", "Evo VIII", "evo 8").forEach { name ->
            assertEquals(listOf("TSB-06-13-004"), bulletinNumbers("P0302", car(name, 2004)), name)
        }
        assertEquals(emptyList(), bulletinNumbers("P0300", car("Lancer", 2004, 2.0)))
        assertEquals(emptyList(), bulletinNumbers("P0300", car("Lancer Evolution", 2006)))
    }

    @Test
    fun theIdleLearningBulletinIsForTheTurboCarsOnly() {
        assertEquals(listOf("TSB-08-13-006REVIII"), bulletinNumbers("P1320", car("Lancer Evolution", 2009)))
        assertEquals(listOf("TSB-08-13-006REVIII"), bulletinNumbers("P1320", car("Lancer", 2009, 2.0, turbo = true)))
        assertEquals(emptyList(), bulletinNumbers("P1320", car("Lancer", 2008, 2.0)))
    }

    @Test
    fun theCamshaftSensorSupportIsForTheTwoLiterLancerOnly() {
        assertEquals(listOf("TSB-07-11-001", "TSB-06-13-006REV"), bulletinNumbers("P0335", car("Lancer", 2004, 2.0)))
        assertEquals(listOf("TSB-06-13-006REV"), bulletinNumbers("P0335", car("Lancer", 2005, 2.4)))
    }

    @Test
    fun theOxygenSensorSoftwareIsForTheLargerLancerOnly() {
        assertEquals(listOf("TSB-06-13-007"), bulletinNumbers("P0134", car("Lancer", 2006, 2.4)))
        assertEquals(emptyList(), bulletinNumbers("P0134", car("Lancer", 2006, 2.0)))
        assertEquals(listOf("TSB-06-13-007"), bulletinNumbers("P0134", car("Outlander", 2006)))
    }

    @Test
    fun theRelayRecallIsForTheCarsBuiltFromLate2014() {
        val recall = "Safety Recall SR-17-005"
        assertTrue(recall in bulletinNumbers("U0100", car("Outlander", 2017, 3.0)))
        assertTrue(recall in bulletinNumbers("U0100", car("Lancer Evolution", 2015)))
        assertFalse(recall in bulletinNumbers("U0100", car("Outlander", 2014, 3.0)))
        assertFalse(recall in bulletinNumbers("U0100", car("Outlander Sport", 2017)))
    }

    @Test
    fun eachOutlanderGenerationGetsItsOwnBulletins() {
        assertEquals(listOf(10020043), bulletins("P0335", car("Outlander", 2005, 2.4)))
        assertEquals(listOf(10052273), bulletins("P2100", car("Outlander", 2011, 3.0)))
        assertEquals(emptyList(), bulletins("P2100", car("Outlander", 2011, 2.4)))
        assertEquals(listOf(10252691), bulletins("P0776", car("Outlander", 2018, 2.4)))
        assertEquals(emptyList(), bulletins("P0776", car("Outlander", 2018, 3.0)))
        assertEquals(listOf(11013874), bulletins("P0401", car("Outlander", 2023, 2.5)))
        assertEquals(emptyList(), bulletins("P0401", car("Outlander", 2021, 2.4)))
        assertEquals(listOf(11037166), bulletins("P0128", car("Outlander", 2026)))
    }

    @Test
    fun a2020OutlanderGetsItsEngineBulletinsOnlyOnceTheEngineSizeIsKnown() {
        assertEquals(listOf(10246268), bulletins("P0302", car("Outlander", 2020, 2.4)))
        assertEquals(listOf(10252691), bulletins("P084A", car("Outlander", 2020, 2.4)))
        assertEquals(emptyList(), bulletins("P0302", car("Outlander", 2020)))
        assertEquals(emptyList(), bulletins("P084A", car("Outlander", 2020)))
    }

    @Test
    fun theLargerOutlanderSportJoinsTheCvtBulletinIn2018() {
        assertEquals(listOf(10252691), bulletins("P0776", car("Outlander Sport", 2016, 2.0)))
        assertEquals(emptyList(), bulletins("P0776", car("Outlander Sport", 2016, 2.4)))
        assertEquals(listOf(10252691), bulletins("P0776", car("Outlander Sport", 2018, 2.4)))
    }

    @Test
    fun theRevisedCoilsAreForTheCarsTheBulletinNames() {
        assertEquals(listOf(10246268), bulletins("P0302", car("Outlander Sport", 2020)))
        assertEquals(emptyList(), bulletins("P0302", car("Outlander Sport", 2017)))
        assertEquals(emptyList(), bulletins("P0302", car("Outlander", 2020, 3.0)))
    }

    @Test
    fun theMakerPlaybooksAnswerForMitsubishiOnly() {
        assertNotNull(Playbooks.forCar(code("C161E"), "Mitsubishi"))
        assertNotNull(Playbooks.forCar(code("P1235"), "Mitsubishi"))
        assertNull(Playbooks.forCar(code("C161E"), "Honda"))
    }

    @Test
    fun theBoostCodesAnswerForMitsubishiAndP0299StaysSilent() {
        listOf("P0234", "P2263", "P0243", "P0247").forEach { assertNotNull(Playbooks.forCar(code(it), "Mitsubishi"), it) }
        assertNull(Playbooks.forCar(code("P2263"), "BMW"))
        assertNull(Playbooks.forCar(code("P0299"), "Mitsubishi"))
    }

    @Test
    fun theBoostCodesSendACarWithoutACheckedManualToItsOwn() {
        listOf("P2263", "P0243", "P0247").forEach { assertTrue("its own manual" in Playbooks.forCar(code(it), "Mitsubishi")!!.fix, it) }
    }

    @Test
    fun theSlowOxygenSensorSoftwareIsForTheFirstTurboYearsOnly() {
        assertEquals(listOf("TSB-10-13-012"), bulletinNumbers("P0133", car("Lancer Evolution", 2009)))
        assertEquals(listOf("TSB-10-13-012"), bulletinNumbers("P0133", car("Lancer", 2009, 2.0, turbo = true)))
        assertEquals(emptyList(), bulletinNumbers("P0133", car("Lancer Evolution", 2010)))
        assertEquals(emptyList(), bulletinNumbers("P0133", car("Lancer", 2009, 2.0)))
    }

    @Test
    fun theOldMirageGetsItsOwnBulletins() {
        assertEquals(listOf("TSB-99-13-007"), bulletinNumbers("P0120", car("Mirage", 1998, 1.5)))
        assertEquals(emptyList(), bulletinNumbers("P0120", car("Mirage", 2000, 1.5)))
        assertEquals(listOf("TSB-10-13-007"), bulletinNumbers("P0301", car("Mirage", 2001, 1.8)))
        assertEquals(listOf("TT-124-15-001"), bulletinNumbers("P0172", car("Mirage", 2001, 1.8)))
        assertEquals(emptyList(), bulletinNumbers("P0301", car("Mirage", 2015, 1.2)))
    }

    @Test
    fun theBoostLeakMapIsForTheTurboCarsOnly() {
        assertTrue(VacuumLeakMaps.of(car("Evo X", 2013)).drawing.plan.turbo)
        assertTrue(VacuumLeakMaps.of(car("Lancer", 2012, 2.0, turbo = true)).drawing.plan.turbo)
        assertFalse(VacuumLeakMaps.of(car("Lancer", 2012, 2.0)).drawing.plan.turbo)
        assertEquals("Mitsubishi 3.0 V6 6B31", VacuumLeakMaps.of(car("Outlander", 2010, 3.0)).engine)
        assertEquals("Mitsubishi 2.4 4B12", VacuumLeakMaps.of(car("Outlander", 2010, 2.4)).engine)
    }
}
