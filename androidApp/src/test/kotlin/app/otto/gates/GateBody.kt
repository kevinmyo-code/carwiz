package app.otto.gates

import app.otto.bedrock.ConverseRequest
import app.otto.model.CarDetails
import app.otto.model.CarId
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
import app.otto.voice.GuestScan
import app.otto.voice.GuestVin
import app.otto.voice.KnownIssues
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelAndTools
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.NameBook
import app.otto.voice.NoKnowledge
import app.otto.voice.OwnCar
import app.otto.voice.OwnCars
import app.otto.voice.RecentTurnMarks
import app.otto.voice.SaveConfirmations
import app.otto.voice.SetupResult
import app.otto.voice.SetupRetry
import app.otto.voice.SetupTrigger
import app.otto.voice.ToolAnswer
import app.otto.voice.TurnTimer
import app.otto.voice.demo.NoOwnCars
import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject

object GateBody {
    private const val CLOSING_WORDS = "The gate case ends here."
    val UNITS = Units.UsCustomary

    fun of(case: GateCase): JsonObject = ConverseRequest.body(asked(case))

    fun asked(case: GateCase): ModelRequest = runBlocking {
        val rounds = case.history.flatMap { it.rounds }.filterIsInstance<GateRound.ByModel>() + case.turn + GateRound.Said(CLOSING_WORDS)
        val model = ScriptedModel(rounds)
        val answers = ArrayDeque((calls(case.history.flatMap { it.rounds }) + case.lookedUp + calls(case.turn)).filter { it.response != null })
        val setup = case.carryOn?.let { ScriptedAdapterSetup(listOf(SetupResult.Stopped(it.stoppedOn), it.then)) }
        val retry = setup?.let(::SetupRetry)
        val car = ReplayedCar(case.car, answers, retry, case.guestRead)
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
            voice = { case.voice },
            now = { CALL_ON },
        )
        answerer.warmUp()
        case.opening.forEach(answerer::said)
        case.history.forEach { turn ->
            checkNoticed(case, answerer, turn.asked)
            val said = answerer.answer(turn.asked).toList().joinToString("") { it.words }
            turn.rounds.filterIsInstance<GateRound.AppSaid>().forEach { app ->
                check(said.endsWith(app.text)) { "case ${case.name}: the app says \"$said\", not \"${app.text}\"" }
            }
            turn.heard?.let { answerer.heard(turn.asked, it) }
        }
        retry?.connect()
        if (case.ask == GateAsk.Allowed) checkNotNull(retry) { "case ${case.name}: a tap on Allow needs carry_on" }.allowed()
        checkNoticed(case, answerer, case.ask.message)
        answerer.answer(case.ask.message).toList()
        check(car.unscripted.isEmpty()) { "case ${case.name}: the app looked up ${car.unscripted.joinToString()} by itself, so script it in \"looked_up\"" }
        check(model.unused == 0 && answers.isEmpty()) { "case ${case.name}: Otto took fewer rounds than the case scripts" }
        check(setup == null || setup.unused == 0) { "case ${case.name}: the app did not run the owed connect" }
        checkNotNull(model.last) { "case ${case.name}: Otto asked the model nothing" }
    }

    private fun checkNoticed(case: GateCase, answerer: ModelAndTools, asked: ModelMessage.FromUser) {
        if (asked == ModelMessage.AppNoticed.CarMoved) check(answerer.answers(ModelMessage.AppNoticed.CarMoved)) { "case ${case.name}: the adapter reads this car, so the app notices no move" }
    }

    private fun calls(rounds: List<GateRound>): List<GateCall> = rounds.filterIsInstance<GateRound.Called>().flatMap { it.calls }

    private class ReplayedCar(
        private val car: GateCar,
        private val answers: ArrayDeque<GateCall>,
        private val retry: SetupRetry?,
        private val guestRead: GateGuestRead?,
    ) : CarTools, GuestReads {
        private var connected: SetupResult.Connected? = null
        private var guestLinked = false
        val unscripted = mutableListOf<String>()

        override val ownCars: OwnCars = GateGarage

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
                is GuestRead.LastInOwnCar, is GuestRead.StillTrying, is GuestRead.Stopped -> Unit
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

        override fun isStillIn(car: GuestScan) = false

        override fun confirmInGuest() = false

        override suspend fun quickCheckOffered() = Unit

        override suspend fun movedToGuest() = Unit

        override suspend fun movedToOwnCar() = Unit
    }
}

private object GateGarage : OwnCars by NoOwnCars {
    private val cars = listOf(
        OwnCar(CarId("2016 Honda Accord"), "2016 Honda Accord", CarDetails("HONDA", "Accord", 2016, null, null)),
        OwnCar(CarId("2019 Toyota Corolla"), "2019 Toyota Corolla", CarDetails("TOYOTA", "Corolla", 2019, null, null)),
    )

    override suspend fun all(): List<OwnCar> = cars
}

private class HeldName(private var held: UserName) : NameBook {
    override suspend fun name(): UserName = held

    override suspend fun save(name: UserName) {
        held = name
    }
}
