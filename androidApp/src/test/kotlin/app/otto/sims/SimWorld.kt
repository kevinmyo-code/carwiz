package app.otto.sims

import app.otto.cartools.BluetoothRequest
import app.otto.cartools.GarageAdapterSetup
import app.otto.cartools.GarageCarChoice
import app.otto.cartools.GarageCarTools
import app.otto.cartools.GarageDriveHistory
import app.otto.cartools.GarageDetailsBook
import app.otto.cartools.GarageGuestReads
import app.otto.cartools.GarageMaintenanceBook
import app.otto.cartools.GarageNameBook
import app.otto.cartools.GaragePortLocations
import app.otto.cartools.adapterSeen
import app.otto.cartools.carSnapshot
import app.otto.garage.CarWatch
import app.otto.garage.DriveBook
import app.otto.garage.GarageStore
import app.otto.garage.GuidedStep
import app.otto.garage.LiveRecorder
import app.otto.garage.LiveStatus
import app.otto.garage.SavedGarage
import app.otto.garage.SavedHold
import app.otto.garage.TextFile
import app.otto.garage.VinDecode
import app.otto.garage.checkedPorts
import app.otto.garage.diagnosed
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.storage.DriveFolder
import app.otto.voice.CallCarTools
import app.otto.voice.FeedbackTool
import app.otto.voice.KnownIssues
import app.otto.voice.LanguageModel
import app.otto.voice.ModelAndTools
import app.otto.voice.ModelEvent
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.NoKnowledge
import app.otto.voice.Opening
import app.otto.voice.Recall
import app.otto.voice.RecentTurnMarks
import app.otto.voice.SaveConfirmations
import app.otto.voice.SetupRetry
import app.otto.voice.TurnTimer
import app.otto.voice.demo.NoConsultant
import app.otto.voice.demo.NoFeedbackBox
import kotlin.io.path.createTempDirectory
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone

class SimWorld(private val scenario: SimScenario) {
    private val file = HeldText()
    private val saved = SavedGarage(GarageStore(file, setAside = {}))
    private val clock = SimClock()
    private val gauges = SimGauges(scenario.car.live)
    private val scope = CoroutineScope(SupervisorJob() + clock)
    private val drives = DriveBook(DriveFolder(createTempDirectory("sim-drives").toFile()))
    private val watch = CarWatch(
        scope,
        SimRadio(scenario.car, gauges, pluggedIn = scenario.adapter != SimAdapter.Unplugged),
        saved,
        SavedHold(HeldText()),
        MutableStateFlow(true),
        MutableStateFlow(true),
        MutableStateFlow(true),
        Clock.System::now,
        clock.time,
        { CarId("sim-new-car") },
        { VinDecode.UnknownVin },
        drives,
    )
    private val setup = GarageAdapterSetup(BluetoothRequest(), { saved.garage.value }, watch.guided::connect)
    private val carTools = GarageCarTools(
        { carSnapshot(saved.garage.value, Clock.System.now(), UNITS) },
        { adapterSeen(saved.garage.value, watch.state.value, watch.scanning.lastRefresh.value) },
        watch.live,
        GarageDetailsBook(saved, Clock.System::now) { CarId("sim-new-car") },
        GarageMaintenanceBook(saved, Clock.System::now),
        SetupRetry(setup),
        GaragePortLocations(checkedPorts),
        { UNITS },
        clock.time,
        watch.reads::freezeFrame,
        watch.reads::monitorTests,
        Clock.System::now,
        { ZONE },
        ownCar = { saved.garage.value?.ownCar },
        clearing = watch.clearing,
        history = GarageDriveHistory(drives, { saved.garage.value?.ownCar }, { UNITS }, Clock.System::now) { ZONE },
    )

    suspend fun call(model: LanguageModel): SimRecord = try {
        seed()
        if (scenario.adapter == SimAdapter.Connected) connectBeforeTheCall()
        talk(RecordedModel(model))
    } finally {
        scope.cancel()
        clock.close()
    }

    private suspend fun seed() {
        val garage = scenario.garage
        saved.update { before ->
            val added = before.add(CAR, garage.name, Vin.parse(scenario.car.vin).takeIf { garage.vinSaved }).tell(CAR, garage.details)
            val read = garage.odometerMiles?.let { added.readOdometer(CAR, OdometerReading(Miles(it), Clock.System.now() - TOLD_BEFORE, OdometerSource.Told)) } ?: added
            garage.diagnosis?.let { read.diagnosed(CAR, Clock.System.now() - TOLD_BEFORE, it.codes, it.kinds) } ?: read
        }
    }

    private suspend fun connectBeforeTheCall() {
        val step = watch.guided.connect(CONNECT_WITHIN)
        check(step is GuidedStep.FirstRead) { "the app did not read the simulated car before the call: $step" }
        withTimeoutOrNull(CONNECT_WITHIN) { watch.live.first { it.status is LiveStatus.Sampling && it.samples.isNotEmpty() && it.samples.values.all(List<*>::isNotEmpty) } }
            ?: error("the app took no live sweep of the simulated car within $CONNECT_WITHIN: ${watch.live.value.status}")
    }

    private suspend fun talk(model: RecordedModel): SimRecord {
        val answerer = ModelAndTools(
            model,
            CallCarTools(carTools, guestReads(), { ZONE }, choice = GarageCarChoice(saved)),
            KnownIssues(NoKnowledge),
            { Recall.Off },
            TurnTimer(TimeSource.Monotonic) {},
            NoConsultant,
            {},
            SaveConfirmations(Random(1)),
            FeedbackTool(NoFeedbackBox, RecentTurnMarks()) {},
            { ZONE },
            names = GarageNameBook(saved),
        )
        answerer.warmUp()
        val opening = (answerer.opening() as? Opening.OttoAsks)?.question?.also(answerer::said)
        val turns = mutableListOf<SimTurnRecord>()
        for (turn in scenario.turns) {
            play(turn.carDoes)
            model.turnStarted()
            val reply = withTimeout(TURN_WITHIN) { answerer.answer(ModelMessage.UserSaid(turn.user)).toList() }.joinToString("") { it.words }.trim()
            val calls = model.calls()
            turns += SimTurnRecord(turn.user, reply, calls, model.answers(), turn.expect.failure(reply, calls.map { it.name }))
        }
        return SimRecord(opening, turns, afterFailures())
    }

    private suspend fun play(steps: List<SimStep>) {
        for (step in steps) {
            gauges.show(step.live)
            repeat(step.seconds) { tick() }
        }
        gauges.show(emptyMap())
    }

    private suspend fun tick() {
        clock.settle(SWEEP_WITHIN)
        val sweepAfter = clock.time.markNow() + LiveRecorder.SAMPLE_EVERY
        clock.skip(LiveRecorder.SAMPLE_EVERY)
        withTimeoutOrNull(SWEEP_WITHIN) { watch.live.first { live -> live.samples.isNotEmpty() && live.samples.values.all { it.lastOrNull()?.at?.let { at -> at >= sweepAfter } == true } } }
            ?: error("car_does played a second, but the app took no live sweep within $SWEEP_WITHIN: ${watch.live.value.status}")
    }

    private suspend fun afterFailures(): List<String> {
        val reloaded = SavedGarage(GarageStore(file, setAside = {})).load()
        val car = reloaded.car(CAR) ?: return listOf("the garage lost the car")
        return scenario.after.mapNotNull { it.failure(car, Clock.System.now()) }
    }

    private fun guestReads() = GarageGuestReads(setup, { saved.garage.value }, { UNITS }, watch.guided::readGuest, watch::callOnGuest, watch::callOnOwnCar)

    private class RecordedModel(private val model: LanguageModel) : LanguageModel by model {
        private val calls = mutableListOf<SimToolCall>()
        private var answers = emptyList<String>()
        private var answersBefore = 0
        private var asked = false

        fun turnStarted() = synchronized(this) {
            calls.clear()
            answersBefore = answers.size
            asked = false
        }

        fun calls(): List<SimToolCall> = synchronized(this) { calls.toList() }

        fun answers(): List<String> = synchronized(this) { answers.drop(answersBefore) }

        override fun stream(request: ModelRequest): Flow<ModelEvent> {
            val told = request.conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { "${it.tool}: ${it.result}" }
            synchronized(this) {
                if (told.size >= answers.size) answers = told
                if (!asked) calls += calledAhead(request)
                asked = true
            }
            return model.stream(request).onEach { event ->
                if (event is ModelEvent.ToolCall) synchronized(this) { calls += SimToolCall(event.name, event.arguments) }
            }
        }

        private fun calledAhead(request: ModelRequest) =
            request.conversation.takeLastWhile { it !is ModelMessage.FromUser }.filterIsInstance<ModelMessage.ToolCalled>().map { SimToolCall(it.call.name, it.call.arguments) }
    }

    private class HeldText : TextFile {
        @Volatile private var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }

    private companion object {
        val CAR = CarId("sim-car")
        val UNITS = Units.UsCustomary
        val ZONE: TimeZone = TimeZone.of("America/Los_Angeles")
        val TOLD_BEFORE = 7.days
        val CONNECT_WITHIN = 30.seconds
        val TURN_WITHIN = 120.seconds
        val SWEEP_WITHIN = 5.seconds
    }
}
