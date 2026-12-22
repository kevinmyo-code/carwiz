package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChryslerVariantsTest {
    private fun car(make: String, model: String, year: Int, liters: Double? = null, cylinders: Int = 6) =
        CarDetails(make, model, year, liters?.let { Engine.Combustion(it, cylinders) }, null)

    private fun sourcesFor(code: String, car: CarDetails) =
        CHRYSLER_VARIANTS.filter { it.covers(DtcCode.parse(code)!!, car) }.mapNotNull { (it.source as? Bulletin)?.number }

    @Test
    fun aFanCodeOnARecalledGrandCherokeeWarnsAboutTheBladesFirst() {
        listOf(2000, 2002).forEach { year ->
            val fanRecall = CHRYSLER_VARIANTS.single { it.covers(DtcCode.parse("P1491")!!, car("Jeep", "Grand Cherokee", year)) }
            assertTrue(fanRecall.finding.startsWith("Keep the hood shut"), "$year")
        }
        assertEquals(emptyList(), sourcesFor("P1491", car("Jeep", "Grand Cherokee", 2001)))
        assertEquals(emptyList(), sourcesFor("P1491", car("Jeep", "Cherokee", 2000)))
    }

    @Test
    fun aLostCrankSignalNamesTheFreeRecallOnlyOnTheCarsItCovers() {
        assertEquals(listOf("Safety Recall D13"), sourcesFor("P1391", car("Jeep", "Grand Cherokee", 2004, 4.0)))
        assertEquals(emptyList(), sourcesFor("P1391", car("Jeep", "Grand Cherokee", 2004, 4.7, 8)))
        assertEquals(listOf("Safety Recall 00V-299"), sourcesFor("P1391", car("Chrysler", "Sebring", 2001)))
        listOf("P0320", "P0335", "P1391").forEach {
            assertEquals(listOf("Safety Recall 00V-299"), sourcesFor(it, car("Dodge", "Stratus", 2001)), it)
        }
        assertEquals(emptyList(), sourcesFor("P1391", car("Dodge", "Stratus", 2002)))
    }

    @Test
    fun aLowChargeCodeNamesTheFireRecallForALooseAlternatorCable() {
        assertEquals(listOf("Safety Recall 98V-019"), sourcesFor("P1682", car("Dodge", "Durango", 1998)))
        assertEquals(listOf("Safety Recall B04"), sourcesFor("P1682", car("Dodge", "Ram 1500", 2001)))
        assertEquals(emptyList(), sourcesFor("P1682", car("Dodge", "Ram 1500", 2002)))
    }

    @Test
    fun aMinivanGetsTheBulletinForItsYearsAndEngine() {
        val townAndCountry = listOf("Town & Country", "Town and Country")
        townAndCountry.forEach { assertEquals(listOf("18-023-03"), sourcesFor("P1594", car("Chrysler", it, 2002, 3.8)), it) }
        assertEquals(listOf("18-023-03"), sourcesFor("P1594", car("Dodge", "Grand Caravan", 2001, 3.3)))
        assertEquals(emptyList(), sourcesFor("P1594", car("Dodge", "Caravan", 2001, 2.4, 4)))
        assertEquals(emptyList(), sourcesFor("P1594", car("Dodge", "Caravan", 2004, 3.3)))
        assertEquals(listOf("Customer Satisfaction Notification 771"), sourcesFor("P1491", car("Plymouth", "Voyager", 1998, 3.3)))
        assertEquals(emptyList(), sourcesFor("P1491", car("Plymouth", "Voyager", 1998, 3.0)))
    }

    @Test
    fun aFalseCodeBulletinStaysOnItsOwnCar() {
        listOf("P0645", "P1282", "P1489", "P1490", "P1495").forEach {
            assertEquals(listOf("18-07-00"), sourcesFor(it, car("Chrysler", "PT Cruiser", 2001, 2.4, 4)), it)
            assertEquals(emptyList(), sourcesFor(it, car("Chrysler", "PT Cruiser", 2002, 2.4, 4)), it)
        }
        assertEquals(listOf("18-004-05"), sourcesFor("P1494", car("Dodge", "Viper", 2004)))
        assertEquals(listOf("18-004-05"), sourcesFor("P1494", car("Dodge", "Ram", 2004, 8.3, 10)))
        assertEquals(emptyList(), sourcesFor("P1494", car("Dodge", "Ram", 2004, 5.7, 8)))
    }

    @Test
    fun aTransmissionCodeSaysWhatItMeansOnTheOtherAutomaticsBeforeItNamesASolenoid() {
        fun causeAndFix(code: String) = Playbooks.forCar(DtcCode.parse(code)!!, "Dodge")!!.let { it.causes.first().text to it.fix }
        val (cvtCause, cvtFix) = causeAndFix("P1744")
        assertTrue(cvtCause.contains("CVT") && cvtFix.contains("let it cool"))
        val (pressureCause, pressureFix) = causeAndFix("P1745")
        assertTrue(pressureCause.contains("line pressure") && pressureFix.contains("Don't keep driving"))
        assertTrue(causeAndFix("P1749").first.contains("Ram diesel"))
        assertTrue(causeAndFix("P1746").second.contains("shift solenoid B"))
    }
}
