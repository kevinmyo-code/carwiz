package app.otto.voice

import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class DeleteServiceTest {
    private val log = mutableListOf<String>()
    private val askToDelete = ModelMessage.UserSaid("Take the oil change out of my log.")
    private val yes = ModelMessage.UserSaid("Yes.")
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val oil = NumberedEntry(0, oilInSeptember)
    private val tires = NumberedEntry(1, tiresInNovember)
    private val askAboutOil = LogbookWords.deleteAsk(oil, Units.UsCustomary, TimeZone.UTC)

    private fun delete(entry: String) = listOf(ModelEvent.ToolCall(OttoTool.DeleteService.toolName, mapOf("entry" to entry)))

    private class DeletingCarTools(snapshot: CarSnapshot, private val change: LogChange = LogChange.Saved) : CarTools by FakeCarTools(snapshot = snapshot) {
        val deleted = mutableListOf<NumberedEntry>()

        override suspend fun deleteService(target: NumberedEntry): LogChange = change.also { deleted += target }
    }

    private fun tools(change: LogChange = LogChange.Saved) = DeletingCarTools(gtiLogged(oilInSeptember, tiresInNovember), change)

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel, tools: CarTools) = ModelAndTools(
        model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, log::add,
        SaveConfirmations(Random(1)), FeedbackTool(FakeFeedbackBox(), RecentTurnMarks(), log::add),
        { TimeZone.UTC },
    )

    private fun FakeLanguageModel.toolResults() = asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    @Test
    fun theFirstCallDeletesNothingAndGivesTheEntryToReadBack() = runTest {
        val tools = tools()
        val model = model(delete("1"), okay)
        answerer(model, tools).answer(askToDelete).words()
        assertEquals(emptyList(), tools.deleted)
        assertEquals(listOf(askAboutOil), model.toolResults())
        assertEquals(listOf("delete_service asked"), log)
    }

    @Test
    fun aPlainYesOnTheNextTurnLetsTheSecondCallDeleteThatEntry() = runTest {
        val tools = tools()
        val model = model(delete("1"), okay, delete("1"), okay)
        val answerer = answerer(model, tools)
        answerer.answer(askToDelete).words()
        answerer.answer(yes).words()
        assertEquals(listOf(oil), tools.deleted)
        assertEquals(LogbookWords.deleted(oil, Units.UsCustomary, TimeZone.UTC), model.toolResults().last())
        assertEquals(listOf("delete_service asked", "delete_service outcome=Saved"), log)
    }

    @Test
    fun aSecondCallInTheSameTurnAsksAgainAndDeletesNothing() = runTest {
        val tools = tools()
        val model = model(delete("1"), delete("1"), okay)
        answerer(model, tools).answer(askToDelete).words()
        assertEquals(emptyList(), tools.deleted)
        assertEquals(listOf(askAboutOil, askAboutOil), model.toolResults())
    }

    @Test
    fun aYesThatHoldsBackDeletesNothing() = runTest {
        val tools = tools()
        val answerer = answerer(model(delete("1"), okay, delete("1"), okay), tools)
        answerer.answer(askToDelete).words()
        answerer.answer(ModelMessage.UserSaid("Yes, but wait.")).words()
        assertEquals(emptyList(), tools.deleted)
    }

    @Test
    fun aYesAfterAnotherTurnDeletesNothing() = runTest {
        val tools = tools()
        val answerer = answerer(model(delete("1"), okay, okay, delete("1"), okay), tools)
        answerer.answer(askToDelete).words()
        answerer.answer(ModelMessage.UserSaid("What was the mileage?")).words()
        answerer.answer(yes).words()
        assertEquals(emptyList(), tools.deleted)
    }

    @Test
    fun aYesToOneEntryDoesNotDeleteAnother() = runTest {
        val tools = tools()
        val model = model(delete("1"), okay, delete("2"), okay)
        val answerer = answerer(model, tools)
        answerer.answer(askToDelete).words()
        answerer.answer(yes).words()
        assertEquals(emptyList(), tools.deleted)
        assertEquals(LogbookWords.deleteAsk(tires, Units.UsCustomary, TimeZone.UTC), model.toolResults().last())
    }

    @Test
    fun aBargeInDuringTheReadBackVoidsTheAsk() = runTest {
        val tools = tools()
        val answerer = answerer(model(delete("1"), okay, delete("1"), okay), tools)
        answerer.answer(askToDelete).words()
        answerer.interrupted()
        answerer.answer(yes).words()
        assertEquals(emptyList(), tools.deleted)
        assertEquals(listOf("delete_service asked", "delete_service voided", "delete_service asked"), log)
    }

    @Test
    fun anEntryNumberNotInTheLogIsToldAndNothingIsAsked() = runTest {
        val tools = tools()
        val model = model(delete("7"), okay)
        answerer(model, tools).answer(askToDelete).words()
        assertEquals(listOf("Nothing was deleted: the maintenance log has no entry #7. Its entries are numbered #1 to #2 in the car facts."), model.toolResults())
        assertEquals(emptyList(), log)
    }

    @Test
    fun aLogThatChangedBeforeTheYesIsToldAndNotDeleted() = runTest {
        val model = model(delete("1"), okay, delete("1"), okay)
        val answerer = answerer(model, tools(LogChange.Moved))
        answerer.answer(askToDelete).words()
        answerer.answer(yes).words()
        assertEquals(
            "Nothing was deleted: the maintenance log changed since you read it. Find the entry again in the car facts and send its number now.",
            model.toolResults().last(),
        )
    }

    @Test
    fun aGuestCarHasNoLogToDeleteFrom() = runTest {
        val garage = tools()
        val guest = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails))
        val model = model(delete("1"), okay)
        answerer(model, guest).answer(askToDelete).words()
        assertEquals(listOf("Nothing was deleted: this car has no maintenance log entries."), model.toolResults())
        assertEquals(LogChange.NoCar, guest.deleteService(oil))
        assertEquals(emptyList(), garage.deleted)
    }
}
