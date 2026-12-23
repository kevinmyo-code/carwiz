package app.otto.voice

import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.datetime.TimeZone

class TwoChangesOneYesTest {
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val yes = ModelMessage.UserSaid("Yes.")
    private val deleteBoth = listOf(call(OttoTool.DeleteService, "entry" to "1"), call(OttoTool.DeleteService, "entry" to "2"))
    private val changeBoth = listOf(
        call(OttoTool.SetServiceInterval, "item" to "oil_change", "every_miles" to "7500"),
        call(OttoTool.SetServiceInterval, "item" to "tire_rotation", "every_miles" to "8000"),
    )

    private class LogTools(var log: List<ServiceEntry> = listOf(oilInSeptember, tiresInNovember)) : CarTools by FakeCarTools(units = Units.UsCustomary) {
        val intervals = mutableListOf<ServiceItem>()

        override fun car(): CarSnapshot = gtiLogged(*log.toTypedArray())

        override fun onCall(): CarOnCall = CarOnCall(car(), CardOwner.of(car()))

        override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged = Logged.Saved.also { intervals += item }

        override suspend fun deleteService(target: NumberedEntry): LogChange {
            yield()
            if (log.getOrNull(target.at) != target.entry) return LogChange.Moved
            log = log.filterIndexed { at, _ -> at != target.at }
            return LogChange.Saved
        }
    }

    private fun call(tool: OttoTool, vararg arguments: Pair<String, String>) = ModelEvent.ToolCall(tool.toolName, mapOf(*arguments))

    private fun TestScope.answerer(tools: CarTools, vararg rounds: List<ModelEvent>) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList()), tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(),
        TurnTimer(testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, {},
        SaveConfirmations(Random(1)), FeedbackTool(FakeFeedbackBox(), RecentTurnMarks(), {}),
        { TimeZone.UTC },
    )

    @Test
    fun twoIntervalsReadBackTogetherAreBothSavedByOneYes() = runTest {
        val tools = LogTools()
        val answerer = answerer(tools, changeBoth, okay, changeBoth, okay)
        answerer.answer(ModelMessage.UserSaid("Oil every 7,500 miles and tire rotation every 8,000.")).words()
        assertEquals(emptyList(), tools.intervals)
        answerer.answer(yes).words()
        assertEquals(listOf(ServiceItem.OilChange, ServiceItem.TireRotation), tools.intervals)
    }

    @Test
    fun twoEntriesReadBackTogetherAreBothDeletedByOneYesThoughTheSecondMovesUp() = runTest {
        val tools = LogTools(listOf(oilInSeptember, tiresInNovember, oilInSeptember.copy(mileage = null)))
        val answerer = answerer(tools, deleteBoth, okay, deleteBoth, okay)
        answerer.answer(ModelMessage.UserSaid("Delete the oil change and the tires.")).words()
        assertEquals(3, tools.log.size)
        answerer.answer(ModelMessage.UserSaid("Yes, delete them.")).words()
        assertEquals(listOf(oilInSeptember.copy(mileage = null)), tools.log)
    }

    @Test
    fun aYesDeletesNoEntryThatWasNotReadBack() = runTest {
        val tools = LogTools()
        val answerer = answerer(tools, deleteBoth.take(1), okay, deleteBoth, okay)
        answerer.answer(ModelMessage.UserSaid("Delete the oil change.")).words()
        answerer.answer(yes).words()
        assertEquals(listOf(tiresInNovember), tools.log)
    }

    @Test
    fun aQuestionLeftOutOfTheYesIsAskedAgainLater() = runTest {
        val tools = LogTools()
        val answerer = answerer(tools, changeBoth, okay, changeBoth.take(1), okay, changeBoth.drop(1), okay)
        answerer.answer(ModelMessage.UserSaid("Oil every 7,500 miles and tire rotation every 8,000.")).words()
        repeat(2) { answerer.answer(yes).words() }
        assertEquals(listOf(ServiceItem.OilChange), tools.intervals)
    }

    @Test
    fun aBargeInVoidsBothQuestions() = runTest {
        val tools = LogTools()
        val answerer = answerer(tools, deleteBoth, okay, deleteBoth, okay)
        answerer.answer(ModelMessage.UserSaid("Delete the oil change and the tires.")).words()
        answerer.interrupted()
        answerer.answer(yes).words()
        assertEquals(listOf(oilInSeptember, tiresInNovember), tools.log)
    }

    @Test
    fun twoCarsReadBackTogetherAreBothDeletedByOneYes() = runTest {
        val call = ManageCarCall(this)
        val both = arrayOf(call.manageCar("action" to "delete", "car" to "Accord"), call.manageCar("action" to "delete", "car" to "Ford"))
        call.says("Delete the Accord and the truck.", *both)
        assertEquals(listOf(gti, accord, truck), call.cars.cars)
        call.says("Yes.", *both)
        assertEquals(listOf(gti), call.cars.cars)
    }

    @Test
    fun everyNoteAndEveryPastCallGoWithOneYes() = runTest {
        val at = Instant.parse("2026-12-14T15:05:00Z")
        val desk = FakeForgetDesk(listOf(SavedNote(MemoryItem.Note(at), "Has a dog named Rex")), listOf(SavedCall(at, "GTI")))
        val forget = ForgetTool(desk, { TimeZone.UTC }, {})
        for (turn in 1..2) listOf("all_notes", "all_past_calls").forEach { forget.answer(mapOf("what" to it), turn, "Yes.") }
        assertEquals(emptyList<Any>(), desk.notes + desk.calls)
    }

    @Test
    fun theAdapterIsForgottenAndRememberingStopsWithOneYes() = runTest {
        val app = FakeAppControl()
        val control = AppControlTool(app, FakeLineControl(), CallHangUp(), LogTools(), {})
        val both = listOf(mapOf("action" to "forget_adapter"), mapOf("action" to "set_setting", "setting" to "remember", "value" to "off"))
        val told = (1..2).map { turn -> both.map { control.answer(it, turn, "Yes.") } }
        assertEquals(null, app.heldAdapter(), "$told")
        assertEquals(false, app.isOn(AppSwitch.Remembers), "$told")
    }
}
