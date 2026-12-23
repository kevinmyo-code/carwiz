package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ModelWordsTest {
    private val rattle = ModelMessage.UserSaid("What's that rattle?")

    private fun TestScope.answererOf(vararg written: String) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(written.map { ModelEvent.Text(it) })),
        FakeCarTools(),
        KnownIssues(FakeVehicleKnowledge()),
        FakeMemory(),
        TurnTimer(testScheduler.timeSource, RecordedMarks()),
        unusedConsultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { TimeZone.UTC },
    )

    @Test
    fun aLongAnswerKeepsEveryStepAndItsWarnings() = runTest {
        val answer = "That's most likely the heat shield, the thin metal plate that sits over the exhaust and keeps its heat off the floor of the car. " +
            "Its bolts rust, the plate comes loose, and then it buzzes whenever the engine idles. " +
            "Slide a wide clamp around it and tighten that up. Support the car on stands before you go under it."
        assertEquals(answer, answererOf(answer).answer(rattle).words().joinToString(""))
    }
}
