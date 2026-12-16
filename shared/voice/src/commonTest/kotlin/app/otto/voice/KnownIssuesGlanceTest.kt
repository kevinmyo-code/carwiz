package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class KnownIssuesGlanceTest {
    private fun TestScope.lookedUp(answer: KnowledgeLookup): KnownIssues = KnownIssues(FakeVehicleKnowledge(answer)).also { issues ->
        backgroundScope.launch { issues.keepLooking() }
        issues.want(m3Car)
        runCurrent()
    }

    @Test
    fun foundRecordsAreCountedInOneLineThatPointsToTheTool() = runTest {
        assertEquals(
            "- Recalls and owner reports for the 2011 BMW M3, from NHTSA: 1 safety recall and 25 owner complaints. " +
                "Call look_up_known_issues before you name or describe any of them.",
            lookedUp(KnowledgeLookup.Found(m3Pack)).glance(m3Car),
        )
    }

    @Test
    fun aRecallThatSaysToParkTheCarIsCountedAndOutOfDateRecordsSaySo() = runTest {
        val parked = m3Pack.copy(stale = true, recalls = listOf(airBagRecall, airBagRecall.copy(campaignNumber = "21V001000", parkIt = true)))
        assertEquals(
            "- Recalls and owner reports for the 2011 BMW M3, from NHTSA: 2 safety recalls, 1 of them says to park the car " +
                "until it is repaired, and 25 owner complaints. The records are out of date. " +
                "Call look_up_known_issues before you name or describe any of them.",
            lookedUp(KnowledgeLookup.Found(parked)).glance(m3Car),
        )
    }

    @Test
    fun noRecordsListedIsNeverGoodNews() = runTest {
        val empty = m3Pack.copy(recalls = emptyList(), ownerReports = OwnerReports(0, emptyList()))
        assertEquals(
            "- Recalls and owner reports for the 2011 BMW M3, from NHTSA: no safety recalls listed for this model and year, " +
                "which does not mean the car has none, and no owner complaints. " +
                "Call look_up_known_issues before you name or describe any of them.",
            lookedUp(KnowledgeLookup.Found(empty)).glance(m3Car),
        )
    }

    @Test
    fun recordsStillLoadingNeverReadAsNoRecalls() = runTest {
        assertEquals(
            "- Recalls and owner reports for the 2011 BMW M3: still loading. Do not say the car has no recalls.",
            KnownIssues(FakeVehicleKnowledge()).glance(m3Car),
        )
    }

    @Test
    fun recordsTheBackendIsStillFetchingReadAsStillLoading() = runTest {
        assertEquals(
            "- Recalls and owner reports for the 2011 BMW M3: still loading. Do not say the car has no recalls.",
            lookedUp(KnowledgeLookup.Loading).glance(m3Car),
        )
    }

    @Test
    fun recordsThatCouldNotLoadSaySoAndSendOttoToTryAgain() = runTest {
        assertEquals(
            "- Recalls and owner reports for the 2011 BMW M3: could not be loaded yet. Call look_up_known_issues to try again. " +
                "Do not say the car has no recalls.",
            lookedUp(KnowledgeLookup.Unavailable("the backend could not be reached")).glance(m3Car),
        )
    }

    @Test
    fun aCarNhtsaDoesNotListSaysThereIsNothingToCheck() = runTest {
        assertEquals(
            "- Recalls and owner reports: NHTSA lists no 2011 BMW M3, so there are no records to check.",
            lookedUp(KnowledgeLookup.NotMatched).glance(m3Car),
        )
    }

    @Test
    fun aCarWithoutItsMakeModelAndYearIsNotLookedUp() {
        assertEquals(
            "- Recalls and owner reports: not looked up, because the car's make, model, and year are not known yet.",
            KnownIssues(FakeVehicleKnowledge()).glance(CarSnapshot.NoCar),
        )
    }

    @Test
    fun eachModelRoundCarriesTheGlanceInItsCarFacts() = runTest {
        val issues = lookedUp(KnowledgeLookup.Found(m3Pack))
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("One recall."))))
        ModelAndTools(model, FakeCarTools(snapshot = m3Car), issues, FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
            .answer(ModelMessage.UserSaid("Any recalls?")).words()
        assertTrue(issues.glance(m3Car) in model.asked.single().facts)
    }
}
