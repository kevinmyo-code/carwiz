package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaybookVariantsTest {
    private fun code(text: String) = DtcCode.parse(text)!!

    private fun car(make: String?, model: String?, year: Int?, liters: Double? = null, fuel: Fuel? = null) =
        CarDetails(make, model, year, liters?.let { Engine.Combustion(it, 6, induction = Induction.Turbocharged) }, fuel)

    private fun bulletinsFor(code: String, car: CarDetails): List<Int> = Playbooks.variantsFor(code(code), car).map { it.source.nhtsaId }

    @Test
    fun everyVariantCodeHasAPlaybook() {
        Playbooks.variants.flatMap { it.codes }.forEach { assertTrue(Playbooks.of(it) != null, "${it.value} has no playbook") }
    }

    @Test
    fun everyVariantCitesItsNhtsaCommunicationOnce() {
        val cited = Playbooks.variants.map { it.source.nhtsaId to it.codes }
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
        assertEquals(listOf(10225455, 10171964), bulletinsFor("P0172", car("Ford", "F-150", 2019, 5.0, Fuel.FlexFuel)))
    }
}
