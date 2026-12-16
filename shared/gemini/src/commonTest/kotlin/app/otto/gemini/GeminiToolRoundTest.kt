package app.otto.gemini

import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.FeedbackTool
import app.otto.voice.KnowledgeLookup
import app.otto.voice.KnownIssues
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelAndTools
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.Recall
import app.otto.voice.RecentTurnMarks
import app.otto.voice.SaveConfirmations
import app.otto.voice.ToolAnswer
import app.otto.voice.TurnTimer
import app.otto.voice.VehicleKnowledge
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class GeminiToolRoundTest {
    private val twoReads = object : CarTools {
        private val readings = ArrayDeque(listOf("first read", "second read"))
        override fun car() = CarSnapshot.NoCar
        override fun adapter() = AdapterSeen.Never
        override fun units() = Units.UsCustomary
        override fun live() = LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList())
        override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer = ToolAnswer.Told(readings.removeFirst())
        override suspend fun quickCheckOffered() = error("this test makes no quick check offer")
    }

    @Test
    fun twoToolCallsInOneResponseGoBackAsOneModelTurnOfCallsAndOneUserTurnOfAnswers() = runTest {
        val stream = FakeGeminiStream("text/two-tool-calls-signed.sse", "text/reply.sse")
        val model = GeminiLanguageModel(stream)
        val answerer = ModelAndTools(model, twoReads, KnownIssues(VehicleKnowledge { KnowledgeLookup.Unavailable("this test looks up no vehicle knowledge") }), { Recall.Known.Nothing }, TurnTimer(testScheduler.timeSource) {}, { error("this test runs no consult") }, {}, SaveConfirmations(Random(1)), FeedbackTool({ error("this test sends no feedback") }, RecentTurnMarks()) {}, { TimeZone.UTC })
        answerer.warmUp()
        answerer.answer(ModelMessage.UserSaid("What is my idle?")).toList()
        val toolTurns = stream.asked.last().second.getValue("contents").jsonArray.map { it.jsonObject }.drop(1)
        assertEquals(listOf("model", "user"), toolTurns.map { it.getValue("role").jsonPrimitive.content })
        val (calls, answers) = toolTurns.map { turn -> turn.getValue("parts").jsonArray.map { it.jsonObject } }
        assertEquals(
            listOf(
                Fixtures.parse("""{"functionCall": {"name": "read_freeze_frame", "args": {}}, "thoughtSignature": "Zmlyc3Q="}"""),
                Fixtures.parse("""{"functionCall": {"name": "read_freeze_frame", "args": {}}}"""),
            ),
            calls,
        )
        assertEquals(listOf("first read", "second read"), answers.map(::result))
    }

    private fun result(part: JsonObject) = part.getValue("functionResponse").jsonObject.getValue("response").jsonObject.getValue("result").jsonPrimitive.content
}
