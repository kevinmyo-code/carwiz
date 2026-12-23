package app.otto.voice

import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class RecallEachTurnTest {
    private val friday = Instant.parse("2026-12-11T17:00:00Z")

    @Test
    fun eachRequestCarriesWhatMemoryHoldsWhenItIsAskedSoAMidCallForgetReachesTheNextTurn() = runTest {
        var held: Recall = remembersOilChanges
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("One code."))))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.Before)
        val issues = KnownIssues(FakeVehicleKnowledge())
        val otto = ModelAndTools(model, tools, issues, { held }, TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }, now = { friday })
        otto.answer(ModelMessage.UserSaid("Any codes?")).words()
        held = Recall.Off
        otto.answer(ModelMessage.UserSaid("And now?")).words()
        assertEquals(
            listOf(remembersOilChanges, Recall.Off).map { OttoBrief.facts(gtiWithACatalystCode, AdapterSeen.Before, issues.glance(gtiWithACatalystCode), it, Units.UsCustomary, TimeZone.UTC) + "\n- Today is Friday, 2026-12-11." },
            model.asked.map { it.facts },
        )
    }
}
