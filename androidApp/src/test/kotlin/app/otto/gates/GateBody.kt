package app.otto.gates

import app.otto.gemini.GeminiLanguageModel
import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.FeedbackTool
import app.otto.voice.KnownIssues
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelAndTools
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.NoKnowledge
import app.otto.voice.Recall
import app.otto.voice.RecentTurnMarks
import app.otto.voice.SaveConfirmations
import app.otto.voice.ToolAnswer
import app.otto.voice.TurnTimer
import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GateBody {
    private const val CLOSING_WORDS = "The gate case ends here."

    fun of(case: GateCase): JsonObject = runBlocking {
        val rounds = case.history.flatMap { it.rounds } + case.turn + GateRound.Said(CLOSING_WORDS)
        val stream = ScriptedGeminiStream(rounds.map(::reply))
        val answers = ArrayDeque(rounds.filterIsInstance<GateRound.Called>().map { it.response })
        val answerer = ModelAndTools(
            GeminiLanguageModel(stream, Units.UsCustomary),
            ReplayedCar(case.car, answers),
            KnownIssues(NoKnowledge),
            TurnTimer(TimeSource.Monotonic) {},
            { error("the dumper replays no consult") },
            {},
            SaveConfirmations(Random(1)),
            FeedbackTool({ error("the dumper sends no feedback") }, RecentTurnMarks()) {},
            GateCar.zone,
        )
        answerer.warmUp(Recall(emptyList(), emptyList()))
        (case.history.map { it.user } + case.user).forEach { said -> answerer.answer(ModelMessage.UserSaid(said)).toList() }
        check(stream.unused == 0 && answers.isEmpty()) { "case ${case.name}: Otto took fewer rounds than the case scripts" }
        stream.asked.last()
    }

    private fun reply(round: GateRound): JsonObject = buildJsonObject {
        putJsonArray("candidates") {
            addJsonObject {
                putJsonObject("content") {
                    put("role", "model")
                    putJsonArray("parts") { addJsonObject { part(round) } }
                }
                put("finishReason", "STOP")
            }
        }
    }

    private fun JsonObjectBuilder.part(round: GateRound) {
        when (round) {
            is GateRound.Said -> put("text", round.text)
            is GateRound.Called -> putJsonObject("functionCall") {
                put("name", round.tool)
                put("args", round.args)
            }
        }
    }

    private class ReplayedCar(private val car: GateCar, private val answers: ArrayDeque<String>) : CarTools {
        override fun car(): CarSnapshot = car.snapshot

        override fun adapter(): AdapterSeen = car.adapter

        override fun live() = LiveWindow(TimeSource.Monotonic.markNow(), LiveState.NoAdapter, emptyList())

        override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer =
            ToolAnswer.Told(checkNotNull(answers.removeFirstOrNull()) { "${call.name} was called with no scripted answer" })

        override suspend fun quickCheckOffered() = Unit
    }
}
