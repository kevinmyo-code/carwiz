package app.otto.gates

import app.otto.bedrock.BedrockKey
import app.otto.bedrock.BedrockKeys
import app.otto.bedrock.BedrockLanguageModel
import app.otto.bedrock.EventFrames
import app.otto.model.Units
import app.otto.model.UserName
import app.otto.model.Vin
import app.otto.voice.AdapterSeen
import app.otto.voice.CallCarTools
import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.FeedbackTool
import app.otto.voice.FluidLeakBook
import app.otto.voice.GuestChecklist
import app.otto.voice.GuestRead
import app.otto.voice.GuestReads
import app.otto.voice.GuestVin
import app.otto.voice.KnownIssues
import app.otto.voice.LanguageModel
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelAndTools
import app.otto.voice.ModelEvent
import app.otto.voice.ModelRequest
import app.otto.voice.NameBook
import app.otto.voice.NoKnowledge
import app.otto.voice.RecentTurnMarks
import app.otto.voice.SaveConfirmations
import app.otto.voice.SetupResult
import app.otto.voice.SetupRetry
import app.otto.voice.SetupTrigger
import app.otto.voice.ToolAnswer
import app.otto.voice.TurnTimer
import app.otto.voice.VoiceLog
import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

object GateBody {
    private const val CLOSING_WORDS = "The gate case ends here."
    val UNITS = Units.UsCustomary

    class Asked(val body: JsonObject, val topics: List<String>)

    fun of(case: GateCase): JsonObject = asked(case).body

    fun asked(case: GateCase): Asked = runBlocking {
        val rounds = case.history.flatMap { it.rounds } + case.turn + GateRound.Said(CLOSING_WORDS)
        val stream = ScriptedConverseStream(rounds.map(::reply))
        val answers = ArrayDeque((calls(case.history.flatMap { it.rounds }) + case.lookedUp + calls(case.turn)).filter { it.response != null })
        val setup = case.carryOn?.let { ScriptedAdapterSetup(listOf(SetupResult.Stopped(it.stoppedOn), it.then)) }
        val retry = setup?.let(::SetupRetry)
        val car = ReplayedCar(case.car, answers, retry, case.guestRead)
        val model = SeenRequests(BedrockLanguageModel(stream, NO_KEY, TimeSource.Monotonic, VoiceLog {}))
        val answerer = ModelAndTools(
            model,
            CallCarTools(car, car, { GateCar.zone }, start = case.start),
            KnownIssues(NoKnowledge),
            { case.recall },
            TurnTimer(TimeSource.Monotonic) {},
            { error("the dumper replays no consult") },
            {},
            SaveConfirmations(Random(1)),
            FeedbackTool({ error("the dumper sends no feedback") }, RecentTurnMarks()) {},
            { GateCar.zone },
            names = HeldName(case.userName),
        )
        answerer.warmUp()
        case.opening.forEach(answerer::said)
        case.history.forEach { turn ->
            answerer.answer(turn.asked).toList()
            turn.heard?.let { answerer.heard(turn.asked, it) }
        }
        retry?.connect()
        if (case.ask == GateAsk.Allowed) checkNotNull(retry) { "case ${case.name}: a tap on Allow needs carry_on" }.allowed()
        answerer.answer(case.ask.message).toList()
        check(car.unscripted.isEmpty()) { "case ${case.name}: the app looked up ${car.unscripted.joinToString()} by itself, so script it in \"looked_up\"" }
        check(stream.unused == 0 && answers.isEmpty()) { "case ${case.name}: Otto took fewer rounds than the case scripts" }
        check(setup == null || setup.unused == 0) { "case ${case.name}: the app did not run the owed connect" }
        Asked(stream.asked.last(), checkNotNull(model.last) { "case ${case.name}: Otto asked the model nothing" }.brief.topics)
    }

    private fun calls(rounds: List<GateRound>): List<GateCall> = rounds.filterIsInstance<GateRound.Called>().flatMap { it.calls }

    private class SeenRequests(private val model: LanguageModel) : LanguageModel by model {
        var last: ModelRequest? = null

        override fun stream(request: ModelRequest): Flow<ModelEvent> = model.stream(request).also { last = request }
    }

    private val NO_KEY = BedrockKeys { BedrockKey(key = "", region = "us-east-2") }

    private fun reply(round: GateRound): ByteArray = when (round) {
        is GateRound.Said -> event("contentBlockDelta", block(0, "delta", buildJsonObject { put("text", round.text) })) + stop("end_turn")
        is GateRound.Called -> round.calls.withIndex().fold(ByteArray(0)) { frames, (index, call) -> frames + called(index, call) } + stop("tool_use")
    }

    private fun called(index: Int, call: GateCall): ByteArray {
        val start = buildJsonObject {
            putJsonObject("toolUse") {
                put("toolUseId", "tooluse_$index")
                put("name", call.tool)
            }
        }
        val input = buildJsonObject { putJsonObject("toolUse") { put("input", call.args.toString()) } }
        return event("contentBlockStart", block(index, "start", start)) + event("contentBlockDelta", block(index, "delta", input))
    }

    private fun block(index: Int, field: String, content: JsonObject): JsonObject = buildJsonObject {
        put("contentBlockIndex", index)
        put(field, content)
    }

    private fun stop(reason: String): ByteArray = event("messageStop", buildJsonObject { put("stopReason", reason) })

    private fun event(type: String, payload: JsonObject): ByteArray = EventFrames.event(type, payload.toString())

    private class ReplayedCar(
        private val car: GateCar,
        private val answers: ArrayDeque<GateCall>,
        private val retry: SetupRetry?,
        private val guestRead: GateGuestRead?,
    ) : CarTools, GuestReads {
        private var connected: SetupResult.Connected? = null
        private var guestLinked = false
        val unscripted = mutableListOf<String>()

        override val fluidLeaks: FluidLeakBook get() = error("the dumper looks up no leak spots")

        override fun car(): CarSnapshot = connected?.let { car.scannedOnTheCall(it.codes) } ?: car.snapshot

        override fun adapter(): AdapterSeen =
            connected?.let { AdapterSeen.ConnectedNow(it.adapter) } ?: AdapterSeen.ConnectedNow(GateGuestRead.ADAPTER).takeIf { guestLinked } ?: car.adapter

        override fun units(): Units = UNITS

        override fun live(): LiveWindow {
            val now = TimeSource.Monotonic.markNow()
            return if (connected == null && !guestLinked) car.live(now) else LiveWindow(now, LiveState.Starting, emptyList())
        }

        override suspend fun lookUp(vin: Vin): GuestVin = error("the case looks up no VIN")

        override suspend fun read(checklist: GuestChecklist): GuestRead = checkNotNull(guestRead) { "the case reads no guest car" }.read.also { read ->
            when (read) {
                is GuestRead.Read -> guestLinked = true
                is GuestRead.OwnCar -> connected = SetupResult.Connected(GateGuestRead.ADAPTER, read.codes.orEmpty())
                is GuestRead.StillTrying, is GuestRead.Stopped -> Unit
            }
        }

        override fun setupDue(trigger: SetupTrigger): Boolean = retry?.due(trigger) == true

        override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? =
            retry?.owed(trigger)?.also { result -> (result as? SetupResult.Connected)?.let { connected = it } }

        override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
            val scripted = checkNotNull(answers.removeFirstOrNull()) {
                unscripted += call.name
                "${call.name} was called with no scripted answer"
            }
            check(scripted.tool == call.name) { "${call.name} ran where the case scripts ${scripted.tool}" }
            return ToolAnswer.Told(checkNotNull(scripted.response) { "the app answers ${call.name} itself" })
        }

        override suspend fun quickCheckOffered() = Unit

        override suspend fun movedToGuest() = Unit

        override suspend fun movedToOwnCar() = Unit
    }
}

private class HeldName(private var held: UserName) : NameBook {
    override suspend fun name(): UserName = held

    override suspend fun save(name: UserName) {
        held = name
    }
}
