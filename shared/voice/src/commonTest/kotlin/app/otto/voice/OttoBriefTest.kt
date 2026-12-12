package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Engine
import app.otto.model.Miles
import app.otto.model.OdometerReading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class OttoBriefTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())

    @Test
    fun aScannedCarListsEachCodeWithItsMeaning() {
        assertEquals(
            """
            Car facts for this call:
            - Car: GTI.
            - Details: 2019 VOLKSWAGEN Golf GTI, 2.0 L engine with 4 cylinders, gasoline.
            - Odometer: 41200 miles on 2026-12-01.
            - Last scan: 2026-12-11T08:00:00Z.
            - Trouble codes: P0420 (Catalyst efficiency below threshold, bank 1).
            """.trimIndent(),
            OttoBrief.facts(gtiWithACatalystCode, nothingRemembered),
        )
    }

    @Test
    fun aCleanScanSaysNoCodesAndWhatItCouldNotRead() {
        val facts = OttoBrief.facts(gtiClearAfterARepair.copy(notRead = listOf("readiness monitors")), nothingRemembered)
        assertTrue("- Trouble codes: none." in facts)
        assertTrue("- Not read in that scan: readiness monitors." in facts)
    }

    @Test
    fun aCarWithNoScanSaysSo() {
        assertTrue("- Car: GTI. It has not been scanned yet." in OttoBrief.facts(gtiNotSetUp, nothingRemembered))
    }

    @Test
    fun withNoCarOttoSetsUpTheFirstCarAndNeedsEveryDetail() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, nothingRemembered)
        assertTrue("- The user has no car in the app yet. This call sets up their first car." in facts, facts)
        assertTrue("- Details you still need: make, model, year, engine, fuel type, odometer reading." in facts, facts)
    }

    @Test
    fun aCarWithNoDetailsListsEveryDetailOttoStillNeeds() {
        val facts = OttoBrief.facts(gtiNotSetUp, nothingRemembered)
        assertTrue("- Details you still need: make, model, year, engine, fuel type, odometer reading." in facts, facts)
        assertTrue("- Details:" !in facts.replace("- Details you", ""), facts)
    }

    @Test
    fun anOldOdometerReadingIsNamedAsOutOfDate() {
        val old = OdometerReading(Miles(38_000), Instant.parse("2026-10-01T09:00:00Z"))
        val car = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(odometer = old, gaps = listOf(CriticalGap.StaleOdometer(old))))
        val facts = OttoBrief.facts(car, nothingRemembered)
        assertTrue("- Details you still need: a new odometer reading (the last, 38000 miles on 2026-10-01, is out of date)." in facts, facts)
    }

    @Test
    fun aPartlyKnownCarListsOnlyWhatIsKnownAndWhatIsMissing() {
        val setup = CarSetup(CarDetails(null, "Outback", 2016, Engine.ElectricMotor, null), null, listOf(CriticalGap.Missing(CriticalDetail.Make)))
        val facts = OttoBrief.facts(CarSnapshot.NotScanned("Moose", setup), nothingRemembered)
        assertTrue("- Details: 2016 Outback, electric motor." in facts, facts)
        assertTrue("- Details you still need: make." in facts, facts)
        assertTrue("- Odometer" !in facts, facts)
    }

    @Test
    fun theInstructionsTellOttoToAskForMissingDetailsFirst() {
        assertTrue("ask for them before you help with anything else" in OttoBrief.INSTRUCTIONS)
        assertTrue("\"Before we start\"" in OttoBrief.INSTRUCTIONS)
        assertTrue("\"That's all I need\"" in OttoBrief.INSTRUCTIONS)
        assertTrue("Save each detail with save_car_details as soon as you hear it" in OttoBrief.INSTRUCTIONS)
    }

    @Test
    fun whatOttoRemembersFollowsTheCar() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, Recall(listOf("does their own oil changes"), listOf("vibration on the GTI")))
        assertTrue(facts.endsWith("What you remember about the user:\n- does their own oil changes\nOpen issues:\n- vibration on the GTI"))
    }

    @Test
    fun theInstructionsNeverCarryTheCarSoTheyStayTheSameForEveryCall() {
        assertTrue("GTI" !in OttoBrief.INSTRUCTIONS)
        assertTrue(OttoBrief.INSTRUCTIONS.isNotBlank())
    }

    @Test
    fun theInstructionsTellOttoHowToAnswerAPhoto() {
        assertTrue("say what you see, how sure you are, and what to do next" in OttoBrief.INSTRUCTIONS)
    }

    @Test
    fun theInstructionsNameEveryToolOttoIsGiven() {
        OttoTool.entries.forEach { assertTrue(it.toolName in OttoBrief.INSTRUCTIONS, it.toolName) }
    }

    @Test
    fun theInstructionsLetOttoOfferARoadTestWithoutPolicingTheDriver() {
        assertTrue("offer a short road test by voice" in OttoBrief.INSTRUCTIONS)
        assertTrue("never end or refuse the call" in OttoBrief.INSTRUCTIONS)
        assertTrue("never ask them to look at or touch the phone" in OttoBrief.INSTRUCTIONS)
        assertTrue("at most once" in OttoBrief.INSTRUCTIONS)
    }

    @Test
    fun theInstructionsGiveSpeedsInMilesPerHourForUsUsers() {
        assertTrue("miles per hour" in OttoBrief.INSTRUCTIONS)
    }
}
