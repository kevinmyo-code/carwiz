package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ModelWordsTest {
    private val rattle = ModelMessage.UserSaid("What's that rattle?")

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel) = ModelAndTools(
        model,
        FakeCarTools(mapOf("read_codes" to "P0420")),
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
        assertEquals(answer, answerer(model(listOf(ModelEvent.Text(answer)))).answer(rattle).words().joinToString(""))
    }

    @Test
    fun theUserAndTheConversationGetThePlainWords() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:relaxed] Not my lane—"), ModelEvent.Text("I'm a *car* mechanic. — Ask me about yours.")))
        val otto = answerer(model)
        val plain = "Not my lane, I'm a car mechanic. Ask me about yours."
        assertEquals(plain, otto.answer(rattle).words().joinToString(""))
        otto.answer(ModelMessage.UserSaid("Okay.")).words()
        assertEquals(plain, model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().single().text)
    }

    @Test
    fun aDashBeforeALookUpIsDropped() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me look — "), ModelEvent.ToolCall("read_codes", emptyMap())), listOf(ModelEvent.Text("— one code.")))
        assertEquals("Let me look\none code.", answerer(model).answer(rattle).words().joinToString(""))
    }
}
