package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JeepVariantsTest {
    private fun jeep(year: Int, liters: Double? = 4.0, model: String = "Cherokee") =
        CarDetails("Jeep", model, year, liters?.let { Engine.Combustion(it, if (it > 3.0) 6 else 4) }, null)

    private fun variantsFor(code: String, car: CarDetails) = JEEP_VARIANTS.filter { it.covers(DtcCode.parse(code)!!, car) }

    private fun bulletinsFor(code: String, car: CarDetails) = variantsFor(code, car).mapNotNull { (it.source as? Bulletin)?.number }

    private fun ownerReportsFor(code: String, car: CarDetails) = variantsFor(code, car).mapNotNull { (it.source as? OwnerReports)?.links?.first() }

    @Test
    fun aMisfireGetsTheBulletinsForItsYears() {
        assertEquals(listOf("18-22-98"), bulletinsFor("P0303", jeep(1998)))
        assertEquals(listOf("09-003-03"), bulletinsFor("P0303", jeep(1999)))
        assertEquals(listOf("09-003-03", "18-031-03", "18-039-03"), bulletinsFor("P0303", jeep(2000)))
        assertEquals(listOf("09-003-03"), bulletinsFor("P0302", jeep(2001)))
    }

    @Test
    fun theFourCylinderGetsNoneOfTheSixCylinderEntries() {
        val fourCylinder = jeep(2000, liters = 2.5)
        listOf("P0300", "P0303", "P0320", "P0340", "P0133", "P1494").forEach { assertEquals(emptyList(), variantsFor(it, fourCylinder), it) }
        assertEquals(listOf("25-004-01"), bulletinsFor("P0455", fourCylinder))
    }

    @Test
    fun anEntryForTheFourLiterStaysSilentUntilTheEngineIsKnown() {
        assertEquals(emptyList(), variantsFor("P0303", jeep(2000, liters = null)))
        assertEquals(listOf("25-004-01"), bulletinsFor("P0442", jeep(2000, liters = null)))
    }

    @Test
    fun onlyThe2000And2001GetTheCrackedHeadReport() {
        val crackedHead = "https://www.cherokeeforum.com/f2/00-01-xj-cracked-cylinder-head-overview-118922/"
        assertEquals(emptyList(), ownerReportsFor("P0303", jeep(1999)))
        assertEquals(listOf(crackedHead), ownerReportsFor("P0303", jeep(2000)))
        assertEquals(listOf(crackedHead), ownerReportsFor("P0304", jeep(2001)))
        assertEquals(emptyList(), ownerReportsFor("P0301", jeep(2001)))
    }

    @Test
    fun onlyTheDistributorYearsGetTheCamPickupReport() {
        assertEquals(1, ownerReportsFor("P0340", jeep(1999)).size)
        assertEquals(emptyList(), ownerReportsFor("P0340", jeep(2000)))
    }

    @Test
    fun onlyTheYearsWithFactoryAw4ChartsGetTheGearboxReports() {
        listOf("P0715", "P0720", "P0740", "P0751", "P0756").forEach { code ->
            assertEquals(1, variantsFor(code, jeep(1999)).size, code)
            assertEquals(1, variantsFor(code, jeep(2001)).size, code)
            assertEquals(emptyList(), variantsFor(code, jeep(1998)), code)
            assertEquals(emptyList(), variantsFor(code, jeep(2000, liters = 2.5)), code)
        }
        assertEquals(emptyList(), variantsFor("P0750", jeep(2000)))
    }

    @Test
    fun aGearboxCodeKnownOnlyFromTheFactoryChartIsNotGivenAsAnOwnerReport() {
        listOf("P0740", "P0751", "P0756").forEach { code ->
            assertEquals("the 1999 Jeep Cherokee service manual", variantsFor(code, jeep(2000)).single().source.said, code)
        }
        assertEquals("the 1999 to 2001 Jeep Cherokee service manuals", variantsFor("P0720", jeep(2000)).single().source.said)
    }

    @Test
    fun aGearFaultGetsTheFactoryTestDriveBeforeThePanComesOff() {
        listOf("P0740", "P0751", "P0756").forEach { code ->
            val finding = variantsFor(code, jeep(2000)).single().finding
            assertTrue(finding.indexOf("55 mph") in 0..<finding.indexOf("drop the pan"), code)
        }
    }

    @Test
    fun aBulletinStaysWithinItsModelYears() {
        assertEquals(listOf("21-04-00"), bulletinsFor("P1763", jeep(1998)))
        assertEquals(emptyList(), bulletinsFor("P1763", jeep(2000)))
        assertEquals(listOf("18-08-00"), bulletinsFor("P0107", jeep(1998)))
        assertEquals(emptyList(), bulletinsFor("P0107", jeep(1999)))
        assertEquals(listOf("18-09-99"), bulletinsFor("P0135", jeep(1999)))
        assertEquals(emptyList(), bulletinsFor("P0135", jeep(1998)))
        assertEquals(listOf("25-003-01"), bulletinsFor("P1398", jeep(1997)))
        assertEquals(emptyList(), bulletinsFor("P1398", jeep(1998)))
    }

    @Test
    fun aGrandCherokeeAndTheLaterCherokeeGetNoXjEntry() {
        val codes = JEEP_VARIANTS.flatMap { it.codes }.distinct()
        listOf(jeep(2000, model = "Grand Cherokee"), jeep(2015, liters = 2.4), jeep(2015, liters = 3.2)).forEach { neighbor ->
            assertEquals(emptyList(), codes.flatMap { variantsFor(it.value, neighbor) }, "${neighbor.year} ${neighbor.model}")
        }
    }
}
