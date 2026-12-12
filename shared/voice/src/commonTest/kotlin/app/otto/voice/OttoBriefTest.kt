package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OttoBriefTest {
    private val nothingRemembered = Recall(facts = emptyList(), openIssues = emptyList())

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
