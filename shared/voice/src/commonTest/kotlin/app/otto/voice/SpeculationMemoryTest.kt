package app.otto.voice

import app.otto.model.Units
import app.otto.model.UserName
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class SpeculationMemoryTest {
    @Test
    fun aMemoryChangeBetweenTheGuessAndTheFinalWordsDiscardsTheGuessAndAsksWithTheNewMemory() = runTest {
        var held: Recall = remembersOilChanges
        val marks = RecordedMarks()
        val timer = TurnTimer(testScheduler.timeSource, marks).apply { turnEnded(TurnEndReason.Early, 300.milliseconds) }
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("From the guess.")), listOf(ModelEvent.Text("From the final words."))))
        val issues = KnownIssues(FakeVehicleKnowledge())
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.Before)
        val otto = ModelAndTools(model, tools, issues, { held }, timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

        val speculation = otto.speculate(this, ModelMessage.UserSaid("any codes on my car"))
        delay(200)
        held = Recall.Off
        val said = otto.answer(ModelMessage.UserSaid("Any codes on my car?"), speculation).words()

        assertEquals(listOf("From the final words."), said)
        assertEquals(
            listOf(remembersOilChanges, Recall.Off).map { OttoBrief.facts(gtiWithACatalystCode, AdapterSeen.Before, issues.glance(gtiWithACatalystCode), it, Units.UsCustomary, TimeZone.UTC) + "\n" + UserNameTool.line(UserName.Declined) },
            model.asked.map { it.facts },
        )
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(emptyList(), marks.all<TurnMark.SpeculationKept>())
    }
}
