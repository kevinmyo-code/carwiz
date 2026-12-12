package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OttoBriefTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())
    private val instructions = OttoBrief.instructions(Units.UsCustomary)

    @Test
    fun aScannedCarListsEachCodeWithItsMeaning() {
        assertEquals(
            """
            Car facts for this call:
            - Car: GTI.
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
    fun aCarWithNoScanOrNoCarSaysSo() {
        assertTrue("- Car: GTI. It has not been scanned yet." in OttoBrief.facts(CarSnapshot.NotScanned("GTI"), nothingRemembered))
        assertTrue("- The user has not picked a car." in OttoBrief.facts(CarSnapshot.NoCar, nothingRemembered))
    }

    @Test
    fun whatOttoRemembersFollowsTheCar() {
        val facts = OttoBrief.facts(CarSnapshot.NoCar, Recall(listOf("does their own oil changes"), listOf("vibration on the GTI")))
        assertTrue(facts.endsWith("What you remember about the user:\n- does their own oil changes\nOpen issues:\n- vibration on the GTI"))
    }

    @Test
    fun theInstructionsNeverCarryTheCarSoTheyStayTheSameForEveryCall() {
        Units.entries.forEach { units ->
            assertTrue("GTI" !in OttoBrief.instructions(units))
            assertTrue(OttoBrief.instructions(units).isNotBlank())
        }
    }

    @Test
    fun theInstructionsTellOttoHowToAnswerAPhoto() {
        assertTrue("say what you see, how sure you are, and what to do next" in instructions)
    }

    @Test
    fun theInstructionsNameEveryToolOttoIsGiven() {
        OttoTool.entries.forEach { assertTrue(it.toolName in instructions, it.toolName) }
    }

    @Test
    fun theInstructionsLetOttoOfferARoadTestWithoutPolicingTheDriver() {
        assertTrue("offer a short road test by voice" in instructions)
        assertTrue("never end or refuse the call" in instructions)
        assertTrue("never ask them to look at or touch the phone" in instructions)
        assertTrue("at most once" in instructions)
    }

    @Test
    fun aUsPhoneTellsOttoToUseMilesMilesPerHourAndFahrenheit() {
        assertTrue("Give distances in miles, speeds in miles per hour, and temperatures in degrees Fahrenheit." in instructions, instructions)
    }

    @Test
    fun aPhoneElsewhereTellsOttoToUseKilometresKilometresPerHourAndCelsius() {
        val metric = OttoBrief.instructions(Units.Metric)
        assertTrue("Give distances in kilometres, speeds in kilometres per hour, and temperatures in degrees Celsius." in metric, metric)
        assertTrue("miles" !in metric, metric)
        assertTrue("Fahrenheit" !in metric, metric)
    }

    @Test
    fun theInstructionsNoLongerAssumeTheUserIsInTheUs() {
        Units.entries.forEach { assertTrue("in the US" !in OttoBrief.instructions(it)) }
    }
}
