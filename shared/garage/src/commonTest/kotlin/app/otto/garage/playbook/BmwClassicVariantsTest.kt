package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BmwClassicVariantsTest {
    private fun bmw(model: String, year: Int, liters: Double? = null, cylinders: Int = 6) =
        CarDetails("BMW", model, year, liters?.let { Engine.Combustion(it, cylinders) }, null)

    private val e36Sixes = listOf(bmw("328i", 1997), bmw("328iS", 1999), bmw("328iC", 1999), bmw("323iS", 1998), bmw("323iC", 1999))
    private val e36M3 = bmw("M3", 1998, 3.2)
    private val m44Fours = listOf(bmw("318i", 1997), bmw("318iS", 1996), bmw("318ti", 1999), bmw("Z3", 1997, 1.9, 4))
    private val m52tuCars = listOf(bmw("323i", 1999), bmw("328i", 1999), bmw("328Ci", 2000))
    private val m54Cars = listOf(bmw("325i", 2005), bmw("330xi", 2001), bmw("325Ci", 2006), bmw("330Ci", 2003))
    private val e46M3 = bmw("M3", 2004, 3.2)
    private val e90 = listOf(bmw("325i", 2006, 3.0), bmw("330xi", 2006, 3.0), bmw("328i", 2008, 3.0))

    private fun findings(code: String, car: CarDetails) = Playbooks.variantsFor(DtcCode.parse(code)!!, car)

    private fun ownerFindings(code: String, car: CarDetails) = findings(code, car).filter { it.source is OwnerReports }

    private fun bulletins(code: String, car: CarDetails) = findings(code, car).mapNotNull { (it.source as? Bulletin)?.nhtsaId }

    private fun assertOnlyReport(expected: List<PlaybookVariant>, code: String, car: CarDetails) {
        val found = ownerFindings(code, car)
        assertEquals(1, found.size, "$code on a ${car.year} ${car.model}")
        assertTrue(found.single() in expected, "$code on a ${car.year} ${car.model}")
    }

    @Test
    fun anE36SixGetsE36Reports() {
        (e36Sixes + e36M3).forEach { car ->
            listOf("P0171", "P0302", "P0340", "P0505").forEach { assertOnlyReport(BMW_E36_OWNER_REPORTS, it, car) }
        }
    }

    @Test
    fun anE46SixGetsE46Reports() {
        (m52tuCars + m54Cars).forEach { car ->
            listOf("P0174", "P0011", "P0102", "P0128", "P0303", "P0335", "P0365", "P0456", "P0491", "P0507", "P1083", "P1397", "P1523")
                .forEach { assertOnlyReport(BMW_E46_OWNER_REPORTS, it, car) }
        }
    }

    @Test
    fun a1999SedanIsAnE46AndA1999CoupeIsAnE36() {
        assertTrue(ownerFindings("P0302", bmw("328i", 1999)).single() in BMW_E46_OWNER_REPORTS)
        assertTrue(ownerFindings("P0302", bmw("328iS", 1999)).single() in BMW_E36_OWNER_REPORTS)
    }

    @Test
    fun aFourCylinderE36GetsNoSixCylinderReport() {
        m44Fours.forEach { car ->
            assertEquals(emptyList(), ownerFindings("P0302", car))
            assertEquals(emptyList(), ownerFindings("P0171", car))
            assertTrue(ownerFindings("P0340", car).single().finding.contains("M44"))
        }
    }

    @Test
    fun aZ3WithoutAKnownFourCylinderEngineGetsNoM44Report() {
        assertEquals(emptyList(), findings("P0340", bmw("Z3", 1997)))
        assertEquals(emptyList(), findings("P0340", bmw("Z3", 1997, 2.8)))
    }

    @Test
    fun anE90GetsNoClassicReport() {
        val classic = BMW_E36_OWNER_REPORTS + BMW_E46_OWNER_REPORTS + BMW_CLASSIC_BULLETIN_VARIANTS
        e90.forEach { car -> assertEquals(emptyList(), classic.filter { variant -> variant.cars.any { it.fits(car) } }) }
    }

    @Test
    fun theE46M3GetsItsOwnMisfireReportAndNoneMadeForTheOtherSixes() {
        assertTrue(ownerFindings("P0301", e46M3).single().finding.contains("E46 M3"))
        listOf("P0011", "P0171", "P0335", "P0491").forEach { assertEquals(emptyList(), ownerFindings(it, e46M3), it) }
    }

    @Test
    fun theM3CoilBulletinStopsAfterTheAffectedYears() {
        assertEquals(listOf(10002150), bulletins("P0301", bmw("M3", 2002)))
        assertEquals(emptyList(), bulletins("P0301", e46M3))
        assertEquals(emptyList(), bulletins("P0301", e36M3))
    }

    @Test
    fun theM3CatalystSoftwareRecallIsForTheE46M3() {
        assertEquals(listOf(10032574), bulletins("P0420", e46M3))
        assertEquals(emptyList(), bulletins("P0420", e36M3))
        assertEquals(emptyList(), bulletins("P0420", bmw("330i", 2004)))
    }

    @Test
    fun eachE46EngineGetsItsOwnLeanBulletin() {
        assertEquals(listOf(633492), bulletins("P0171", bmw("328i", 2000)))
        assertEquals(listOf(10032812), bulletins("P0171", bmw("330i", 2001)))
        assertEquals(emptyList(), bulletins("P0171", bmw("328iS", 1999)))
    }

    @Test
    fun theSulevSecondaryAirRecallIsForTheLate325CiOnly() {
        assertEquals(listOf(10024511), bulletins("P0491", bmw("325Ci", 2006)))
        assertEquals(emptyList(), bulletins("P0491", bmw("325Ci", 2003)))
        assertEquals(emptyList(), bulletins("P0491", bmw("330Ci", 2006)))
    }

    @Test
    fun theConverterRecallIsFor1997FourCylinderCars() {
        assertEquals(listOf(619677), bulletins("P0420", bmw("318ti", 1997)))
        assertEquals(emptyList(), bulletins("P0420", bmw("318ti", 1998)))
        assertEquals(emptyList(), bulletins("P0420", bmw("328i", 1997)))
    }

    @Test
    fun eachClassicEngineGetsItsOwnLeakMap() {
        fun enginesFor(car: CarDetails) = VacuumLeakMaps.engines.filter { map -> map.cars.any { it.fits(car) } }.map { it.engine }
        (e36Sixes + e36M3).forEach { assertEquals(listOf("BMW M52 or S52"), enginesFor(it)) }
        m52tuCars.forEach { assertEquals(listOf("BMW M52TU"), enginesFor(it)) }
        m54Cars.forEach { assertEquals(listOf("BMW M54"), enginesFor(it)) }
        (m44Fours + e46M3).forEach { assertEquals(emptyList(), enginesFor(it)) }
    }

    @Test
    fun theE46M3GetsItsSolenoidPackReport() {
        listOf("P0010", "P1525", "P1531").forEach { assertTrue(ownerFindings(it, e46M3).single().finding.contains("solenoid pack"), it) }
        assertEquals(emptyList(), ownerFindings("P1525", bmw("330i", 2004)))
    }

    @Test
    fun theSecondaryAirHoseBulletinIsForTheFirstE46Sedans() {
        assertEquals(listOf(602474), bulletins("P1421", bmw("328i", 1999)))
        assertEquals(emptyList(), bulletins("P1421", bmw("328i", 2000)))
        assertEquals(emptyList(), bulletins("P1421", bmw("328iS", 1999)))
    }

    @Test
    fun theLeakCheckPumpBulletinIsForThe2001M54Cars() {
        assertEquals(listOf(616140), bulletins("P1447", bmw("330Ci", 2001)))
        assertEquals(emptyList(), bulletins("P1447", bmw("330Ci", 2002)))
        assertEquals(emptyList(), bulletins("P1447", bmw("323i", 2000)))
    }
}
