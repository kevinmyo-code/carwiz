package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaybookVariantsTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    private fun car(
        make: String?,
        model: String?,
        year: Int?,
        liters: Double? = null,
        fuel: Fuel? = null,
        induction: Induction? = Induction.Turbocharged,
    ) = CarDetails(make, model, year, liters?.let { Engine.Combustion(it, 6, induction = induction) }, fuel)

    private fun bulletinsFor(code: String, car: CarDetails): List<Int> =
        Playbooks.variantsFor(code(code), car).mapNotNull { (it.source as? Bulletin)?.nhtsaId }

    private fun bulletinNumbers(code: String, car: CarDetails): List<String> =
        Playbooks.variantsFor(code(code), car).mapNotNull { (it.source as? Bulletin)?.number }

    private fun ownerReportsFor(code: String, car: CarDetails): List<String> =
        Playbooks.variantsFor(code(code), car).mapNotNull { (it.source as? OwnerReports)?.links?.first() }

    @Test
    fun everyVariantCodeHasAMeaningOnEachCarItNames() {
        Playbooks.variants.forEach { variant ->
            variant.cars.map { it.make }.distinct().forEach { make ->
                variant.codes.forEach { code ->
                    val meaning = CodeMeanings.of(code, make)
                    assertTrue(meaning is CodeMeaning.Known || meaning is CodeMeaning.MakerKnown, "${code.value} on a $make has no meaning")
                }
            }
        }
    }

    @Test
    fun everyVariantCitesItsNhtsaCommunicationOnce() {
        val cited = Playbooks.variants.map { it.source to it.codes }
        assertEquals(cited, cited.distinct())
    }

    @Test
    fun aCarMatchesIgnoringCaseSpacesAndDashesWithinTheYears() {
        val match = CarMatch("Ford", setOf("F-150"), 2018..2020, liters = 2.7)
        assertTrue(match.fits(car("FORD", "f150", 2018, 2.7)))
        assertTrue(match.fits(car("ford", " F 150 ", 2020, 2.7)))
        assertEquals(false, match.fits(car("Ford", "F-150", 2021, 2.7)))
        assertEquals(false, match.fits(car("Ford", "F-250", 2019, 2.7)))
        assertEquals(false, match.fits(car("Ford", "F-150", 2019, 3.5)))
    }

    @Test
    fun aDetailTheMatchNamesMustBeKnown() {
        val match = CarMatch("Ford", setOf("F-150"), 2021..2021, liters = 3.5, fuel = Fuel.Gasoline)
        assertEquals(false, match.fits(car("Ford", "F-150", null, 3.5, Fuel.Gasoline)))
        assertEquals(false, match.fits(car("Ford", "F-150", 2021, null, Fuel.Gasoline)))
        assertEquals(false, match.fits(car("Ford", "F-150", 2021, 3.5, null)))
        assertEquals(false, match.fits(CarDetails.None))
    }

    @Test
    fun a2021EcoBoostGetsFordsSoftwareBulletinForItsCatalystCodesAndAHybridGetsTheRecall() {
        assertEquals(listOf(10189792), bulletinsFor("P0420", car("Ford", "F-150", 2021, 3.5, Fuel.Gasoline)))
        assertEquals(listOf(10189792), bulletinsFor("P0430", car("Ford", "F-150", 2021, 3.5, Fuel.Gasoline)))
        assertEquals(listOf(11009829), bulletinsFor("P0420", car("Ford", "F-150", 2022, 3.5, Fuel.Hybrid)))
    }

    @Test
    fun aCarWithoutABulletinForTheCodeGetsNone() {
        assertEquals(emptyList(), bulletinsFor("P0171", car("Ford", "F-150", 2021, 3.5, Fuel.Gasoline)))
        assertEquals(emptyList(), bulletinsFor("P0420", car("BMW", "330i", 2019, 2.0, Fuel.Gasoline)))
    }

    @Test
    fun oneBulletinCanCoverTwoModelsWithTheirOwnYears() {
        assertEquals(listOf(10170690), bulletinsFor("P0420", car("Mitsubishi", "Outlander", 2008, 2.4)))
        assertEquals(listOf(10170690), bulletinsFor("P0420", car("Mitsubishi", "Lancer", 2010, 2.4)))
        assertEquals(emptyList(), bulletinsFor("P0420", car("Mitsubishi", "Lancer", 2008, 2.4)))
        assertEquals(emptyList(), bulletinsFor("P0420", car("Mitsubishi", "Lancer Evolution", 2010, 2.0)))
    }

    @Test
    fun aFlexFuelFiveLiterGetsBothItsBulletins() {
        assertEquals(listOf(10225455, 10179316), bulletinsFor("P0172", car("Ford", "F-150", 2019, 5.0, Fuel.FlexFuel)))
    }

    @Test
    fun anE46SixGetsTheVacuumLeakReportsByModelNameOrAsA3Series() {
        val e46 = "https://catatwo.github.io/e46vault/problems/vacuum-leaks"
        assertEquals(listOf(e46), ownerReportsFor("P0174", car("BMW", "330i", 2003)))
        assertEquals(listOf(e46), ownerReportsFor("P0171", car("BMW", "3 Series", 2002)))
        assertEquals(emptyList(), ownerReportsFor("P0171", car("BMW", "M3", 2003)))
        assertEquals(emptyList(), ownerReportsFor("P0171", car("BMW", "3 Series", 2006)))
    }

    @Test
    fun anEarlyEcoBoostWithAMisfireGetsFordsChargeAirCoolerBulletinCitedByItsNumber() {
        val truck = car("Ford", "F-150", 2012, 3.5, Fuel.Gasoline)
        val bulletins = { code: String -> Playbooks.variantsFor(code(code), truck).map { it.source }.filterIsInstance<Bulletin>() }
        assertEquals(listOf("Ford TSB 13-8-1"), bulletins("P0305").map { it.said })
        assertEquals(emptyList(), bulletins("P0301"))
    }

    @Test
    fun aBulletinIdNamesBothTheMakersNumberAndNhtsa() {
        assertEquals("Ford TSB 21-2087, NHTSA manufacturer communication 10189792", Bulletin("Ford", "TSB 21-2087", 10189792).said)
        assertEquals("Mazda, NHTSA manufacturer communication 10032546", Bulletin("Mazda", null, 10032546).said)
    }

    @Test
    fun anEcoBoostTruckWithLeanCodesGetsTheRailPressureSensorReport() {
        assertEquals(listOf("https://diag.net/discussion/sej4e9hfyzzfp2kpjcpkkoiqei"), ownerReportsFor("P0174", car("Ford", "F-150", 2015, 3.5, Fuel.Gasoline)))
    }

    @Test
    fun aFordThreePointFiveWithoutTurbosGetsNoEcoBoostReportWhereTheVinTellsThemApart() {
        val truck = car("Ford", "F-150", 2017, 3.5, Fuel.Gasoline, induction = null)
        val explorer = car("Ford", "Explorer", 2016, 3.5, Fuel.Gasoline, induction = null)
        listOf("P0171", "P0420", "P0302").forEach { code ->
            assertEquals(emptyList(), ownerReportsFor(code, truck), "2017 F-150 on $code")
            assertEquals(emptyList(), ownerReportsFor(code, explorer), "2016 Explorer on $code")
        }
    }

    @Test
    fun a2016F150HearsEcoBoostReportsWithTheQuestionThatSettlesTheEngine() {
        val truck = car("Ford", "F-150", 2016, 3.5, Fuel.Gasoline, induction = null)
        listOf("P0171", "P0420", "P0302").forEach { code ->
            val report = Playbooks.variantsFor(code(code), truck).single { it.source is OwnerReports }
            assertTrue("without turbos" in report.finding, "$code does not ask which 3.5 it is")
        }
    }

    @Test
    fun anEcoBoostTruckGetsTheConverterReportAlongsideItsBulletin() {
        val truck = car("Ford", "F-150", 2021, 3.5, Fuel.Gasoline)
        assertEquals(listOf(10189792), bulletinsFor("P0420", truck))
        assertEquals(emptyList(), ownerReportsFor("P0420", truck))
        assertEquals(listOf("https://diag.net/discussion/s0znxesjtw4jtpsdgf0xwotfqb"), ownerReportsFor("P0430", car("Ford", "F-150", 2016, 3.5, Fuel.Gasoline)))
    }

    @Test
    fun anEvoXMisfireGetsThePlugReportButAPlainLancerDoesNot() {
        val cobb = "https://cobbtuning.atlassian.net/wiki/spaces/PRS/pages/557514764/Evolution+X+Spark+Plug+Failure"
        assertEquals(listOf(cobb), ownerReportsFor("P0302", car("Mitsubishi", "Lancer Evolution", 2012, 2.0)))
        assertEquals(emptyList(), ownerReportsFor("P0302", car("Mitsubishi", "Lancer", 2012, 2.0)))
    }

    @Test
    fun onlyThe2003HondasWithTheFaultySoftwareAreToldAboutIt() {
        assertEquals(listOf("03-063"), bulletinNumbers("P0420", car("Honda", "Accord", 2003, 2.4)))
        assertEquals(listOf("03-031"), bulletinNumbers("P0420", car("Honda", "Element", 2003, 2.4)))
        assertEquals(emptyList(), bulletinNumbers("P0420", car("Honda", "Accord", 2003, 3.0)))
    }

    @Test
    fun aCrvWithAnyOfTheFourSensorCodesHearsAboutTheGreaseInTheConnector() {
        listOf("P0134", "P0135", "P0171", "P1157").forEach { code ->
            assertEquals(listOf("08-067"), bulletinNumbers(code, car("Honda", "CR-V", 2009, 2.4)), code)
        }
    }

    @Test
    fun onlyTheCherokeesInChryslersConverterRecallAreSentToTheDealerForIt() {
        val recall = listOf("Emissions Recall E22")
        assertEquals(recall, bulletinNumbers("P0420", car("Jeep", "Cherokee", 1996, 4.0)))
        assertEquals(recall, bulletinNumbers("P0420", car("Jeep", "Cherokee", 1998, 2.5)))
        assertEquals(emptyList(), bulletinNumbers("P0420", car("Jeep", "Cherokee", 1998, 4.0)))
    }

    @Test
    fun anN52SixWithAMisfireGetsBmwsIgnitionCoilBulletin() {
        assertEquals(listOf(10147237), bulletinsFor("P0302", car("BMW", "328i", 2008, 3.0, Fuel.Gasoline)))
        assertEquals(listOf(10147237), bulletinsFor("P0306", car("BMW", "528i", 2009, 3.0, Fuel.Gasoline)))
    }

    @Test
    fun anN52SixInTheBuildWindowWithACamTimingCodeGetsBmwsVanosBoltBulletin() {
        assertEquals(listOf(10149287), bulletinsFor("P0014", car("BMW", "328i", 2010, 3.0, Fuel.Gasoline)))
        assertEquals(emptyList(), bulletinsFor("P0014", car("BMW", "328i", 2008, 3.0, Fuel.Gasoline)))
    }

    @Test
    fun everySixThatBmwRecalledForItsVanosBoltsHearsAboutTheFreeRecall() {
        val recalled = listOf(
            car("BMW", "128i", 2012, 3.0, Fuel.Gasoline),
            car("BMW", "135i", 2012, 3.0, Fuel.Gasoline),
            car("BMW", "528i", 2010, 3.0, Fuel.Gasoline),
            car("BMW", "535i", 2012, 3.0, Fuel.Gasoline),
            car("BMW", "640i", 2012, 3.0, Fuel.Gasoline),
            car("BMW", "X3", 2010, 3.0, Fuel.Gasoline),
            car("BMW", "X5", 2012, 3.0, Fuel.Gasoline),
            car("BMW", "X6", 2011, 3.0, Fuel.Gasoline),
            car("BMW", "Z4", 2010, 3.0, Fuel.Gasoline),
        )
        recalled.forEach { bmw ->
            val bolts = Playbooks.variantsFor(code("P0017"), bmw).single { (it.source as? Bulletin)?.nhtsaId == 10149287 }
            assertTrue("free" in bolts.finding && "23V-707" in bolts.finding, "${bmw.year} ${bmw.model}")
        }
    }

    @Test
    fun aTwoPointSevenEcoBoostWithP0128GetsTheRepairFordGivesItsYears() {
        assertEquals(listOf(10177705), bulletinsFor("P0128", car("Ford", "F-150", 2016, 2.7, Fuel.Gasoline)))
        assertEquals(listOf(10198582), bulletinsFor("P0128", car("Ford", "F-150", 2019, 2.7, Fuel.Gasoline)))
    }

    @Test
    fun anEarlyMiataWithAnEvapLeakGetsOneAnswerAboutItsFuelCap() {
        assertEquals(listOf(10129576), bulletinsFor("P0455", car("Mazda", "MX-5", 2006)))
    }

    @Test
    fun aTurboFourOrADieselSoldUnderAnN52ModelNameGetsNoN52Variant() {
        val f30 = car("BMW", "328i", 2012, 2.0, Fuel.Gasoline)
        val x5Diesel = car("BMW", "X5", 2010, 3.0, Fuel.Diesel)
        listOf("P0302", "P0171", "P0128", "P0014").forEach { code ->
            assertEquals(emptyList(), Playbooks.variantsFor(code(code), f30), "2012 328i 2.0 on $code")
            assertEquals(emptyList(), Playbooks.variantsFor(code(code), x5Diesel), "2010 X5 diesel on $code")
        }
    }

    @Test
    fun anN52SixGetsTheOwnerReportsForItsLeanMisfireCamAndThermostatCodes() {
        val e90 = car("BMW", "328i", 2008, 3.0, Fuel.Gasoline)
        val n52Problems = "https://bmwtuning.co/bmw-n52-engine-problems/"
        assertTrue(ownerReportsFor("P0171", e90).single().startsWith("https://www.turnermotorsport.com/p-22176-valve-cover-kit"))
        assertEquals(listOf(n52Problems), ownerReportsFor("P0302", e90))
        assertEquals(listOf(n52Problems), ownerReportsFor("P0014", e90))
        assertEquals(listOf("https://rmeuropean.com/bmw-e90-thermostat-replacement.aspx"), ownerReportsFor("P0128", car("BMW", "X3", 2008, 3.0, Fuel.Gasoline)))
    }

    @Test
    fun anE46SixStillGetsItsThermostatReportAndNoN52Report() {
        assertEquals(listOf("https://catatwo.github.io/e46vault/problems/thermostat"), ownerReportsFor("P0128", car("BMW", "325i", 2004)))
    }
}
