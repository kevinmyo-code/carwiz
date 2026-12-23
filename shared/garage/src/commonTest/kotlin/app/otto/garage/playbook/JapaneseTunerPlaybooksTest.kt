package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JapaneseTunerPlaybooksTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    private fun car(make: String, model: String, year: Int, liters: Double? = null, induction: Induction? = null) =
        CarDetails(make, model, year, liters?.let { Engine.Combustion(it, 4, induction = induction) }, Fuel.Gasoline)

    private fun bulletinsFor(code: String, car: CarDetails) =
        Playbooks.variantsFor(code(code), car).map { it.source }.filterIsInstance<Bulletin>().map { it.number }

    private fun ownerReportsFor(code: String, car: CarDetails) =
        Playbooks.variantsFor(code(code), car).map { it.source }.filterIsInstance<OwnerReports>()

    private val fd2TypeR = car("Honda", "Civic Type R", 2008)
    private val ekCivic = car("Honda", "Civic", 1999, 1.6)

    @Test
    fun aHondaVtecCodeHasAPlaybookThatStartsWithTheOilLevel() {
        val playbook = assertNotNull(Playbooks.forCar(code("P1259"), "Honda"))
        assertTrue(playbook.fix.startsWith("Check the engine oil level"))
        assertEquals(playbook, Playbooks.forCar(code("P1259"), "Acura"))
    }

    @Test
    fun aMakersCodeHasNoPlaybookOnAnotherMake() {
        assertNotNull(Playbooks.forCar(code("P1631"), "Mazda"))
        assertNull(Playbooks.forCar(code("P1631"), "Honda"))
        assertNull(Playbooks.forCar(code("P1259"), "Suzuki"))
    }

    @Test
    fun anFd2TypeRGetsItsVtecAndCamTimingReportsBeforeItsEngineSizeIsKnown() {
        assertEquals(1, ownerReportsFor("P2646", fd2TypeR).size)
        assertEquals(1, ownerReportsFor("P1009", fd2TypeR).size)
    }

    @Test
    fun aTurboTypeRBulletinStaysOffTheOlderTypeR() {
        assertEquals(listOf("24-070"), bulletinsFor("P0011", car("Honda", "Civic Type R", 2023)))
        assertEquals(emptyList(), bulletinsFor("P0011", fd2TypeR))
    }

    @Test
    fun aTurboTypeRWithLowFuelPressureIsSentToTheRecallOnlyInTheYearsItCovers() {
        val withRecall = (2017..2021).filter { bulletinsFor("P0087", car("Honda", "Civic Type R", it)) == listOf("24-029") }
        assertEquals(listOf(2018, 2019, 2020), withRecall)
    }

    @Test
    fun aCrVWithP1009GetsTheSoftwareBulletinInEveryYearItCovers() {
        val withBulletin = (2003..2010).filter { "08-089" in bulletinsFor("P1009", car("Honda", "CR-V", it, 2.4)) }
        assertEquals(listOf(2005, 2006, 2007, 2008, 2009), withBulletin)
    }

    @Test
    fun theOilPressureSwitchBulletinAnswersOnlyTheSwitchCodes() {
        val crV = car("Honda", "CR-V", 2004, 2.4)
        assertEquals(1, bulletinsFor("P2646", crV).size)
        assertEquals(emptyList(), bulletinsFor("P2649", crV))
    }

    @Test
    fun anEkCivicWithADistributorCodeGetsHondasNoiseCheckThenTheOwnersReport() {
        val variants = Playbooks.variantsFor(code("P1381"), ekCivic)
        assertEquals(listOf(Bulletin::class, OwnerReports::class), variants.map { it.source::class })
    }

    @Test
    fun aCrankSensorBulletinForTheFourCylinderAccordStaysOffTheV6() {
        assertEquals(listOf("16-011"), bulletinsFor("P0335", car("Honda", "Accord", 2014, 2.4)))
        assertEquals(emptyList(), bulletinsFor("P0335", car("Honda", "Accord", 2014, 3.5)))
    }

    @Test
    fun aMiataGetsTheReportsOfItsOwnGeneration() {
        assertEquals(1, ownerReportsFor("P0012", car("Mazda", "MX-5 Miata", 2003, 1.8)).size)
        assertEquals(emptyList(), ownerReportsFor("P0012", car("Mazda", "MX-5 Miata", 1999, 1.8)))
        assertEquals(emptyList(), ownerReportsFor("P0011", car("Mazda", "MX-5 Miata", 2003, 1.8)))
        assertEquals(1, ownerReportsFor("P2009", car("Mazda", "MX-5", 2008, 2.0)).size)
    }

    @Test
    fun aMiataGetsMazdasBulletinOnlyInTheYearsItCovers() {
        fun yearsWith(number: String, code: String) = (1996..2023).filter { number in bulletinsFor(code, car("Mazda", "MX-5 Miata", it)) }
        assertEquals(listOf(1996), yearsWith("012/96", "P1794"))
        assertEquals(listOf(2004, 2005), yearsWith("01-055/06", "P2004"))
        assertEquals(listOf(2006), yearsWith("01-037/06", "P2407"))
        assertEquals(listOf(2006, 2007, 2008), yearsWith("01-003/09", "P0441"))
        assertEquals(emptyList(), bulletinsFor("P2407", car("Mazda", "Mazda3", 2006)))
    }

    @Test
    fun aMiataWithTheFuelPumpRecallHearsAboutTheLongerWarrantyToo() {
        val finding = Playbooks.variantsFor(code("P061B"), car("Mazda", "MX-5 Miata", 2019)).first().finding
        assertTrue("21V-875" in finding && "15 years" in finding)
    }

    @Test
    fun aZc31SwiftSportWithACatalystCodeIsToldTheConverterIsMostlyNotTheAnswer() {
        val findings = Playbooks.variantsFor(code("P0420"), car("Suzuki", "Swift Sport", 2008)).map { it.finding }
        assertTrue(findings.single().contains("a new catalytic converter is mostly not the answer"))
        assertEquals(emptyList(), Playbooks.variantsFor(code("P0420"), car("Suzuki", "Swift", 2008, 1.3)))
    }

    @Test
    fun aSuzukiPowerFeedOrDataLineCodeHasAPlaybookOnSuzukisOnly() {
        assertTrue(assertNotNull(Playbooks.forCar(code("P1510"), "Suzuki")).fix.contains("RADIO fuse"))
        assertEquals(Playbooks.forCar(code("P1674"), "Suzuki"), Playbooks.forCar(code("P1685"), "Suzuki"))
        assertNull(Playbooks.forCar(code("P1674"), "Honda"))
    }

    @Test
    fun onlyASwiftSportBuiltInTheCvtExtensionYearsHearsAboutTheValveBody() {
        val withExtension = (2011..2020).filter { bulletinsFor("P0841", car("Suzuki", "Swift Sport", it)).isNotEmpty() }
        assertEquals(listOf(2013, 2014, 2015, 2016), withExtension)
        assertEquals(1, bulletinsFor("P0965", car("Suzuki", "Swift", 2014, 1.6)).size)
        assertEquals(emptyList(), bulletinsFor("P0965", car("Suzuki", "Swift", 2014, 1.2)))
    }

    @Test
    fun aLeanCodeOnAZc31SwiftSportPointsToTheAirFlowSensor() {
        assertEquals(1, ownerReportsFor("P0171", car("Suzuki", "Swift Sport", 2008)).size)
        assertEquals(emptyList(), ownerReportsFor("P0171", car("Suzuki", "Swift Sport", 2014)))
        assertEquals(emptyList(), ownerReportsFor("P0171", car("Suzuki", "Swift", 2008, 1.3)))
        assertEquals(emptyList(), ownerReportsFor("P0171", car("Suzuki", "Swift+", 2008, 1.6)))
    }

    @Test
    fun theTesterCarsGetTheLeakMapOfTheirEngine() {
        assertEquals("Honda K20 or K24", VacuumLeakMaps.of(fd2TypeR).engine)
        assertEquals("Honda B-series or D-series 1.6 or 1.8", VacuumLeakMaps.of(ekCivic).engine)
        assertEquals("Mazda BP 1.8, second generation Miata", VacuumLeakMaps.of(car("Mazda", "MX-5 Miata", 2001, 1.8)).engine)
    }
}
