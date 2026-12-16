package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SaveBesideRoundTwoTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val gti = CarDetails("VOLKSWAGEN", "Golf GTI", 2019, null, null)
    private val needsOdometerThenEngine = CarSnapshot.NotScanned(
        "GTI",
        CarSetup(gti, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Odometer), CriticalGap.Missing(CriticalDetail.Engine))),
        id = CarId("GTI"),
    )
    private val needsEngine = CarSnapshot.NotScanned("GTI", CarSetup(gti, odometer = null, gaps = listOf(CriticalGap.Missing(CriticalDetail.Engine))), id = CarId("GTI"))
    private val saveOdometer = listOf(ModelEvent.ToolCall("save_car_details", mapOf("odometer_miles" to "48000")))
    private val advice = listOf(ModelEvent.Text("A flashing light means a misfire, so pull over when it's safe."))
    private val flashing = ModelMessage.UserSaid("My check engine light is flashing, and it's at 48,000 miles.")

    private val marks = RecordedMarks()

    private fun TestScope.otto(model: LanguageModel) = ModelAndTools(
        model,
        SavingCarTools(needsOdometerThenEngine, needsEngine, now),
        KnownIssues(FakeVehicleKnowledge()),
        FakeMemory(),
        TurnTimer(testScheduler.timeSource, marks),
        unusedConsultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { TimeZone.UTC },
    )

    @Test
    fun theLineIsSpokenWhileTheSecondRoundIsStillOut() = runTest {
        val model = GatedLanguageModel(listOf(saveOdometer, advice))
        val otto = otto(model)
        val said = mutableListOf<String>()
        val answering = launch { otto.answer(flashing).collect { said += it.words } }
        runCurrent()
        assertEquals(2, model.asked.size)
        assertTrue(said.joinToString("").contains("48,000 miles"), "$said")
        assertTrue(said.none { "pull over" in it }, "$said")
        model.gate.complete(Unit)
        answering.join()
        val reply = said.joinToString("")
        assertTrue(reply.indexOf("48,000 miles") < reply.indexOf("pull over"), reply)
    }

    @Test
    fun aBargeInDuringTheSecondRoundKeepsOnlyTheLineHeardInTheHistory() = runTest {
        val model = GatedLanguageModel(listOf(saveOdometer, advice, listOf(ModelEvent.Text("Sure."))), gatedFrom = 1)
        val otto = otto(model)
        val said = mutableListOf<String>()
        val answering = launch { otto.answer(flashing).collect { said += it.words } }
        runCurrent()
        answering.cancel()
        answering.join()
        assertEquals(listOf(TurnMark.ConfirmFixed(listOf(OttoTool.SaveCarDetails), ConfirmNext.Cut)), marks.all<TurnMark.ConfirmFixed>())
        val line = said.first()
        val heard = line.substringBefore(" ") + " "
        otto.heard(flashing, heard.length)
        model.gate.complete(Unit)
        val next = ModelMessage.UserSaid("Wait, what?")
        otto.answer(next).words()
        val history = model.asked.last().conversation
        val told = history.filterIsInstance<ModelMessage.ToolAnswered>().single()
        assertEquals(heard, told.told)
        assertEquals(listOf(flashing, next), history.filterIsInstance<ModelMessage.UserSaid>())
        assertTrue(history.none { it is ModelMessage.OttoSaid }, "$history")
    }
}
