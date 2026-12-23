package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.toList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class LengthStopTurnTest {
    private val marks = RecordedMarks()
    private val rattle = ModelMessage.UserSaid("What's that rattle?")
    private val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())
    private val reply = "It's probably the heat shield, a thin metal plate over the exhaust that rusts at its bolts and starts to buzz. "
    private val lastKept = "It's loud and annoying, but you can keep driving it for now with no trouble at all. "
    private val dropped = "A clamp fixes it. They cost a few dollars. "

    private fun TestScope.answerer(model: LanguageModel, tools: CarTools = FakeCarTools(mapOf("read_codes" to "P0420"))) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun FakeLanguageModel.lastOttoSaid() = asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>().map { it.text }

    @Test
    fun aReplyThatRunsOnIsStoppedAndTheTurnSaysHowManyWordsWereDropped() = runTest {
        val model = model(listOf(ModelEvent.Text("[tone:advisor] $reply$lastKept$dropped")), listOf(ModelEvent.Text("Sure.")))
        val otto = answerer(model)
        assertEquals("$reply$lastKept", otto.answer(rattle).words().joinToString(""))
        assertEquals(listOf(TurnMark.ReplyStopped(round = 1, droppedWords = 9)), marks.all<TurnMark.ReplyStopped>())
        otto.answer(ModelMessage.UserSaid("Okay.")).words()
        assertEquals(listOf("$reply$lastKept"), model.lastOttoSaid())
    }

    @Test
    fun aReplyUnderTheLimitLeavesNoMark() = runTest {
        assertEquals(listOf(reply), answerer(model(listOf(ModelEvent.Text(reply)))).answer(rattle).words())
        assertEquals(emptyList(), marks.all<TurnMark.ReplyStopped>())
    }

    @Test
    fun aToolCallAfterTheDroppedWordsStillRuns() = runTest {
        val model = model(listOf(ModelEvent.Text("$reply$lastKept$dropped"), readCodes), listOf(ModelEvent.Text("One code.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420"))
        assertEquals("$reply$lastKept\nOne code.", answerer(model, tools).answer(rattle).words().joinToString(""))
        assertEquals(listOf(readCodes), tools.ran)
        assertEquals(listOf("$reply$lastKept"), model.lastOttoSaid())
    }

    @Test
    fun aWarningPastTheLimitStaysWithItsWordsWhenAToolCallFollows() = runTest {
        val warning = "Never touch it while it's hot."
        val model = model(listOf(ModelEvent.Text("$reply$lastKept$warning"), readCodes), listOf(ModelEvent.Text("One code.")))
        assertEquals("$reply$lastKept$warning\nOne code.", answerer(model).answer(rattle).words().joinToString(""))
        assertEquals(listOf("$reply$lastKept$warning"), model.lastOttoSaid())
    }

    @Test
    fun aClaimInTheDroppedWordsIsNeverCheckedSoTheModelIsNotAskedAgain() = runTest {
        val model = model(listOf(ModelEvent.Text("$reply${lastKept}I saved that for you.")))
        assertEquals("$reply$lastKept", answerer(model).answer(rattle).words().joinToString(""))
        assertEquals(1, model.asked.size)
    }

    @Test
    fun aTurnTheAppStartedIsNeverStopped() = runTest {
        val drive = ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)))
        assertEquals(listOf("$reply$lastKept$dropped"), answerer(model(listOf(ModelEvent.Text("$reply$lastKept$dropped")))).answer(drive).words())
    }

    @Test
    fun theLastKeptSentenceReachesTheVoiceWhileTheModelStillWritesTheDroppedWords() = runTest {
        val finish = CompletableDeferred<Unit>()
        val model = object : LanguageModel by model(emptyList()) {
            override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
                emit(ModelEvent.Text(reply))
                emit(ModelEvent.Text(lastKept.trimEnd()))
                emit(ModelEvent.Text(" A clamp"))
                finish.await()
                emit(ModelEvent.Text(" fixes it."))
            }
        }
        val spoken = ReplySentences(ToneGuard()) { _, _ -> }.of(this, answerer(model).answer(rattle))
        val sentences = spoken.receive().sentences.produceIn(this)
        val toLastKept = mutableListOf<String>()
        while (toLastKept.lastOrNull() != lastKept.trimEnd()) toLastKept += sentences.receive()
        assertEquals(0L, testScheduler.currentTime)
        assertFalse(finish.isCompleted)
        finish.complete(Unit)
        assertEquals(emptyList(), sentences.toList())
        assertEquals(null, spoken.receiveCatching().getOrNull())
        assertEquals(listOf(TurnMark.ReplyStopped(round = 1, droppedWords = 4)), marks.all<TurnMark.ReplyStopped>())
    }
}
