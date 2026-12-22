package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals

class BmwE46BulletinVariantsTest {
    private fun bmw(model: String, year: Int, liters: Double? = null) =
        CarDetails("BMW", model, year, liters?.let { Engine.Combustion(it, 6) }, null)

    private fun bulletinNumbers(code: String, car: CarDetails) =
        Playbooks.variantsFor(DtcCode.parse(code)!!, car).mapNotNull { (it.source as? Bulletin)?.number }

    private fun assertBulletins(expected: List<String>, code: String, vararg cars: CarDetails) =
        cars.forEach { assertEquals(expected, bulletinNumbers(code, it), "$code on a ${it.year} ${it.model}") }

    @Test
    fun theOxygenSensorSoftwareIsForTheM54AndS54UntilTheNewSoftware() {
        assertBulletins(listOf("SI B12 07 04"), "P0135", bmw("330i", 2001), bmw("325Ci", 2003), bmw("530iA", 2002), bmw("X5", 2003, 3.0))
        assertBulletins(listOf("SI B12 07 04"), "P0132", bmw("M3", 2002), bmw("Z3", 2002, 3.2))
        assertBulletins(emptyList(), "P0132", bmw("330i", 2004), bmw("328i", 2000), bmw("M3", 2004))
        assertBulletins(emptyList(), "P0135", bmw("M3", 2002))
    }

    @Test
    fun theThrottleBulletinIsForTheM54WithTheEarlyThrottle() {
        listOf("P0121", "P0222", "P1634").forEach { code ->
            assertBulletins(listOf("SI B12 10 02"), code, bmw("325xi", 2002), bmw("330Ci", 2003), bmw("525i", 2001), bmw("Z3", 2002, 3.0))
            assertBulletins(emptyList(), code, bmw("330i", 2004), bmw("323i", 2000), bmw("M3", 2002))
        }
    }

    @Test
    fun aFalseRedGaugeIsSoftwareInTheColdOnTheM54AndAThermostatRecallOnTheM52tu() {
        assertBulletins(listOf("SI B11 11 06"), "P0125", bmw("330i", 2002), bmw("530i", 2003))
        assertBulletins(listOf("SI 11 07 01"), "P0125", bmw("328i", 1999))
        assertBulletins(emptyList(), "P0125", bmw("330i", 2004), bmw("M3", 2002))
    }

    @Test
    fun theCoolantSensorSoftwareRunsLongerOnAllWheelDrive() {
        assertBulletins(listOf("SI B12 45 06"), "P0117", bmw("325i", 2003), bmw("330xi", 2005), bmw("X5", 2005, 3.0))
        assertBulletins(emptyList(), "P0117", bmw("330i", 2001), bmw("330i", 2004), bmw("328i", 2000), bmw("M3", 2003))
    }

    @Test
    fun theM3GetsItsIntakeBulletinAndA2001M3TheAirflowSensorToo() {
        assertBulletins(listOf("SI B12 12 07", "SI B12 23 05"), "P0171", bmw("M3", 2001))
        assertBulletins(listOf("SI B12 12 07"), "P0174", bmw("M3", 2002), bmw("M3", 2006))
        assertBulletins(listOf("SI B12 23 05"), "P0102", bmw("M3", 2001), bmw("Z3", 2001, 3.2))
        assertBulletins(emptyList(), "P0171", bmw("M3", 1998), bmw("Z3", 2002, 3.2))
        assertBulletins(emptyList(), "P0102", bmw("M3", 2002), bmw("330i", 2001))
    }

    @Test
    fun theConverterSealBulletinSkipsTheCarsWithoutTheZfAutomatic() {
        assertBulletins(listOf("SI B24 03 06"), "P0741", bmw("323i", 2000), bmw("325Ci", 2006), bmw("330Ci", 2001), bmw("330i", 2003), bmw("530i", 2002), bmw("Z4", 2004))
        assertBulletins(emptyList(), "P0741", bmw("323Ci", 2000), bmw("325Ci", 2000), bmw("330xi", 2003), bmw("M3", 2003), bmw("325i", 2006))
    }
}
