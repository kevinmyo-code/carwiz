package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class KnownIssuesToolTest {
    private val lookUp = ModelEvent.ToolCall("look_up_known_issues", emptyMap())

    private suspend fun TestScope.answer(lookup: KnowledgeLookup, car: CarSnapshot = m3Car, knowledge: FakeVehicleKnowledge = FakeVehicleKnowledge(lookup)): String {
        val issues = KnownIssues(knowledge)
        backgroundScope.launch { issues.keepLooking() }
        return OttoTool.answer(lookUp, toolPorts(car = car, issues = issues), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told
    }

    @Test
    fun aPackCitesEachRecallWithItsCampaignAndRemedyAndOwnerReportsAsCounts() = runTest {
        assertEquals(
            """
            Records for the 2011 BMW M3 from NHTSA, the US safety agency, read on 2026-12-10.
            Recall: 1 safety recall for this model and year, newest first.
            - Campaign 20V017000, reported 2020-01-15, air bags, frontal, driver side, inflator module. Defect: The driver's frontal air bag inflator may explode when the air bag deploys. Risk: An inflator explosion may result in sharp metal fragments striking the driver or other occupants resulting in serious injury or death. Remedy: BMW will notify owners, and dealers will replace the driver air bag, free of charge.
            OwnerReports: owners filed 25 complaints with NHTSA for this model and year. They are not verified and not a diagnosis of the user's car, and one complaint can name several parts. Most commonly reported: engine, 12 complaints, newest filed 2023-09-05, 1 fire; air bags, 7 complaints, newest filed 2021-04-02, 2 crashes, 3 injuries.
            """.trimIndent(),
            answer(KnowledgeLookup.Found(m3Pack)).lines().filterNot { it.startsWith("How to say these: ") }.joinToString("\n"),
        )
    }

    @Test
    fun foundRecordsSayHowToSpeakOfRecallsAndOwnerReports() = runTest {
        val howToSay = answer(KnowledgeLookup.Found(m3Pack)).lines()[1]
        listOf(
            "How to say these: A Recall is a safety recall that the maker filed with the US safety agency.",
            "Name only the recalls the records list, never one from memory.",
            "say that a dealer does the recall repair for free.",
            "check their VIN on the NHTSA recall site or with a dealer. Give the campaign number only if they ask.",
            "With several recalls, lead with the most serious one",
            "Then say how many more there are and offer to go through them, rather than reading them all out at once.",
            "When a recall says not to drive the car or to park it outside, say that before anything else about it.",
            "OwnerReports are complaints that owners filed with the US safety agency, and nobody has verified them.",
            "Say them as what owners commonly report for this model",
            "never as a diagnosis of the user's car.",
        ).forEach { assertTrue(it in howToSay, it) }
    }

    @Test
    fun aModelWithNoRecallsIsNeverGoodNewsAndSendsTheUserToADealerToCheckTheVin() = runTest {
        val answer = answer(KnowledgeLookup.Found(m3Pack.copy(recalls = emptyList(), ownerReports = OwnerReports(0, emptyList()))))
        assertTrue(
            "Recall: NHTSA lists no recalls for this model and year. This does not mean the car has no recalls. Never give this " +
                "as good news. Say that NHTSA lists none for this model and year, and that a dealer can check the VIN to know for " +
                "sure." in answer,
            answer,
        )
        assertTrue("OwnerReports: owners filed no complaints with NHTSA for this model and year." in answer, answer)
    }

    @Test
    fun aRecallThatSaysToParkTheCarSaysItBeforeTheDefect() = runTest {
        val urgent = airBagRecall.copy(parkIt = true, parkOutside = true, overTheAir = true)
        val answer = answer(KnowledgeLookup.Found(m3Pack.copy(recalls = listOf(urgent))))
        val parkIt = answer.indexOf("The maker says not to drive the car until it is repaired.")
        val parkOutside = answer.indexOf("The maker says to park it outside, away from buildings, until it is repaired.")
        assertTrue(parkIt in 0..<parkOutside && parkOutside < answer.indexOf("Defect:"), answer)
        assertTrue("The remedy is an over-the-air software update." in answer, answer)
    }

    @Test
    fun onlyTheNewestRecallsAreListed() = runTest {
        val recalls = (1..12).map { airBagRecall.copy(campaignNumber = "20V0${it}0000") }
        val answer = answer(KnowledgeLookup.Found(m3Pack.copy(recalls = recalls)))
        assertEquals(KnownIssuesReport.MOST_RECALLS, answer.lines().count { it.startsWith("- Campaign") })
        assertTrue("Recall: 12 safety recalls" in answer, answer)
        assertTrue("And 2 older recalls not listed here." in answer, answer)
    }

    @Test
    fun recallsThatSayToParkTheCarAreListedFirstSoTheCutNeverDropsThem() = runTest {
        val routine = (1..11).map { airBagRecall.copy(campaignNumber = "20V0${it}0000") }
        val doNotDrive = airBagRecall.copy(campaignNumber = "15V001000", parkIt = true)
        val parkOutside = airBagRecall.copy(campaignNumber = "14V002000", parkOutside = true)
        val answer = answer(KnowledgeLookup.Found(m3Pack.copy(recalls = routine + doNotDrive + parkOutside)))
        val listed = answer.lines().filter { it.startsWith("- Campaign") }.map { it.removePrefix("- Campaign ").substringBefore(",") }
        assertEquals(listOf("15V001000", "14V002000") + routine.take(8).map { it.campaignNumber }, listed)
        assertTrue("Recall: 13 safety recalls for this model and year, those the maker says to park first, then newest first." in answer, answer)
        assertTrue("And 3 older recalls not listed here." in answer, answer)
    }

    @Test
    fun aMatchAcrossSeveralModelNamesWarnsThatARecordMayBeForARelatedModel() = runTest {
        val f150 = m3Pack.copy(filedUnder = listOf("F-150", "F-150 SUPERCAB"))
        assertTrue(
            "NHTSA files this car under several model names (F-150, F-150 SUPERCAB). Each recall says which of them it was " +
                "filed under, and one filed only under another name may be for a related model rather than the user's exact " +
                "car. The owner reports count all of these names." in answer(KnowledgeLookup.Found(f150)),
        )
        val m3Answer = answer(KnowledgeLookup.Found(m3Pack))
        assertFalse("several model names" in m3Answer, m3Answer)
        assertFalse("Filed under" in m3Answer, m3Answer)
    }

    @Test
    fun aCarFiledUnderSeveralNamesSaysWhichModelsEachRecallWasFiledUnder() = runTest {
        val camry = m3Pack.copy(
            filedUnder = listOf("CAMRY", "CAMRY HYBRID", "CAMRY SOLARA"),
            recalls = listOf(
                airBagRecall.copy(campaignNumber = "20V017000", filedUnder = listOf("CAMRY SOLARA")),
                airBagRecall.copy(campaignNumber = "19V472000", filedUnder = listOf("CAMRY", "CAMRY HYBRID")),
            ),
        )
        val recalls = answer(KnowledgeLookup.Found(camry)).lines().filter { it.startsWith("- Campaign") }
        assertEquals(2, recalls.size, recalls.toString())
        assertTrue(recalls[0].startsWith("- Campaign 20V017000, reported 2020-01-15, air bags, frontal, driver side, inflator module. Filed under CAMRY SOLARA. Defect:"), recalls[0])
        assertTrue(recalls[1].startsWith("- Campaign 19V472000, reported 2020-01-15, air bags, frontal, driver side, inflator module. Filed under CAMRY and CAMRY HYBRID. Defect:"), recalls[1])
    }

    @Test
    fun staleRecordsSayTheyAreOutOfDateAndWhenTheyWereRead() = runTest {
        val answer = answer(KnowledgeLookup.Found(m3Pack.copy(stale = true)))
        assertTrue("read on 2026-12-10." in answer, answer)
        assertTrue("These records are out of date: NHTSA did not answer the last refresh, so a newer recall may be missing." in answer, answer)
        assertFalse("out of date" in answer(KnowledgeLookup.Found(m3Pack)))
    }

    @Test
    fun aModelNhtsaDoesNotListIsNotACarWithNoRecalls() = runTest {
        val answer = answer(KnowledgeLookup.NotMatched)
        assertTrue(answer.startsWith("No match: NHTSA, the US safety agency, lists no 2011 BMW M3"), answer)
        assertTrue("This does not mean the car has no recalls." in answer, answer)
        assertTrue("answer only from GeneralKnowledge." in answer, answer)
    }

    @Test
    fun unavailableRecordsSayWhyAndNeverReadAsNoRecalls() = runTest {
        val answer = answer(KnowledgeLookup.Unavailable("NHTSA did not answer and the backend has no copy"))
        assertTrue(answer.startsWith("Not available: the recall and complaint records for the 2011 BMW M3 could not be loaded just now (NHTSA did not answer and the backend has no copy)."), answer)
        assertTrue("Call this again in a moment to try again. If it still fails, say you cannot check them right now" in answer, answer)
        assertTrue("This does not mean the car has no recalls." in answer, answer)
        assertFalse("lists no recalls" in answer, answer)
    }

    @Test
    fun aCarWithoutItsMakeModelAndYearIsNotLookedUp() = runTest {
        val knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack))
        assertEquals(
            "Not looked up: the car's make, model, and year are not known yet. Ask for it, save it with save_car_details, then call this again.",
            answer(KnowledgeLookup.Found(m3Pack), car = gtiNotSetUp, knowledge = knowledge),
        )
        assertEquals(emptyList(), knowledge.asked)
    }
}
