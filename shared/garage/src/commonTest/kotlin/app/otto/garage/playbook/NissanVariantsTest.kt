package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Induction
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals

class NissanVariantsTest {
    private fun nissan(year: Int, model: String = "240SX", liters: Double = 2.4) =
        CarDetails("Nissan", model, year, Engine.Combustion(liters, 4), null)

    private fun variantsFor(code: String, car: CarDetails) = NISSAN_VARIANTS.filter { it.covers(DtcCode.parse(code)!!, car) }

    private fun bulletinsFor(code: String, car: CarDetails) = variantsFor(code, car).mapNotNull { (it.source as? Bulletin)?.number }

    @Test
    fun onlyThe1997GetsTheFalseMisfireAndAirflowBulletins() {
        assertEquals(listOf("NTB97-025"), bulletinsFor("P0300", nissan(1997)))
        assertEquals(listOf("NTB97-059A"), bulletinsFor("P0100", nissan(1997)))
        listOf(1996, 1998).forEach { year ->
            assertEquals(emptyList(), bulletinsFor("P0300", nissan(year)), "$year")
            assertEquals(emptyList(), bulletinsFor("P0100", nissan(year)), "$year")
        }
    }

    @Test
    fun aVaporCodeGetsTheBulletinsThatNameItForThatYear() {
        assertEquals(listOf("NTB97-078"), bulletinsFor("P0440", nissan(1996)))
        assertEquals(listOf("NTB97-078", "NTB98-029A", "NTB97-027"), bulletinsFor("P0446", nissan(1997)))
        assertEquals(listOf("NTB98-029A"), bulletinsFor("P0450", nissan(1998)))
        assertEquals(listOf("NTB98-029A"), bulletinsFor("P1444", nissan(1998)))
        assertEquals(listOf("NTB02-033"), bulletinsFor("P1491", nissan(1998)))
        assertEquals(emptyList(), bulletinsFor("P1444", nissan(1997)))
    }

    @Test
    fun aGearCodeSendsTheDriverToTheThrottleSensorFirst() {
        assertEquals(listOf("NTB98-024a", "NTB97-028", "NTB99-053b"), bulletinsFor("P0731", nissan(1996)))
        assertEquals(listOf("NTB97-028", "NTB99-053b"), bulletinsFor("P0731", nissan(1998)))
        assertEquals(listOf("NTB98-024a", "NTB99-053b"), bulletinsFor("P0120", nissan(1995)))
        assertEquals(listOf("NTB99-053b"), bulletinsFor("P0120", nissan(1997)))
        assertEquals(listOf("NTB99-053b"), bulletinsFor("P1705", nissan(1997)))
    }

    @Test
    fun anObd2CarGetsNissansOwnChecksForItsCommonCodes() {
        fun manualsFor(code: String, year: Int) = variantsFor(code, nissan(year)).mapNotNull { (it.source as? FactoryManual)?.book }
        assertEquals(listOf("1995 to 1998 Nissan 240SX service manuals"), manualsFor("P0325", 1995))
        listOf("P0400", "P0171").forEach { code ->
            assertEquals(listOf("1996 to 1998 Nissan 240SX service manuals"), manualsFor(code, 1996), code)
            assertEquals(emptyList(), variantsFor(code, nissan(1995)), code)
        }
    }

    @Test
    fun anS13AndAnotherNissanGetNoCodeEntry() {
        val codes = NISSAN_VARIANTS.flatMap { it.codes }.distinct()
        listOf(nissan(1993), nissan(1997, "Altima"), nissan(1993, "Silvia", 2.0)).forEach { neighbor ->
            assertEquals(emptyList(), codes.flatMap { variantsFor(it.value, neighbor) }, "${neighbor.year} ${neighbor.model}")
        }
    }

    @Test
    fun eachNissanEngineGetsItsOwnLeakMap() {
        assertEquals("Nissan KA24DE", VacuumLeakMaps.of(nissan(1992)).engine)
        assertEquals("Nissan SR20DET", VacuumLeakMaps.of(nissan(1992, liters = 2.0)).engine)
        assertEquals("Any engine", VacuumLeakMaps.of(nissan(1990)).engine)
        assertEquals("Any engine", VacuumLeakMaps.of(nissan(1996)).engine)
        assertEquals("Any engine", VacuumLeakMaps.of(nissan(1996, "Altima")).engine)
    }

    @Test
    fun aSilviaGetsTheTurboLeakMapOnlyOnceItsTurboIsKnown() {
        fun silvia(induction: Induction?) = CarDetails("Nissan", "Silvia", 1992, Engine.Combustion(2.0, 4, induction = induction), null)
        assertEquals("Nissan SR20DET", VacuumLeakMaps.of(silvia(Induction.Turbocharged)).engine)
        assertEquals("Any engine", VacuumLeakMaps.of(silvia(null)).engine)
    }
}
