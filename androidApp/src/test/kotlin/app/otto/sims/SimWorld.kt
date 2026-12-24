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
import app.otto.cartools.GarageOwnCars
import app.otto.cartools.GaragePortLocations
import app.otto.cartools.adapterSeen
import app.otto.cartools.carSnapshot
import app.otto.garage.CarDeletion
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
import app.otto.voice.Consultant
import app.otto.voice.FeedbackTool
import app.otto.voice.KnownIssues
import app.otto.voice.LanguageModel
import app.otto.voice.ModelAndTools
import app.otto.voice.NoKnowledge
import app.otto.voice.PhoneKind
import app.otto.voice.Recall
import app.otto.voice.RecentTurnMarks
import app.otto.voice.SaveConfirmations
import app.otto.voice.SetupRetry
import app.otto.voice.TurnTimer
import app.otto.voicetest.checkup
import kotlin.io.path.createTempDirectory
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone

class SimWorld(private val scenario: SimScenario) {
    private val file = HeldText()
    private val saved = SavedGarage(GarageStore(file, setAside = {}))
    private val clock = SimClock()
    private val gauges = SimGauges(scenario.car.live)
    private val scope = CoroutineScope(SupervisorJob() + clock)
    private val drives = DriveBook(DriveFolder(createTempDirectory("sim-drives").toFile()))
    private val radio = SimRadio(scenario.car, gauges, scenario.guestCar, if (scenario.adapter == SimAdapter.Unplugged) SimPlug.Unplugged else SimPlug.InUsersCar)
    private val team = SimTeam()
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val watch = CarWatch(
        scope,
        radio,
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
    private val setup = GarageAdapterSetup(BluetoothRequest(), PhoneKind.Android, { saved.garage.value }, watch.guided::connect)
    private val carTools = GarageCarTools(
        { carSnapshot(saved.garage.value, Clock.System.now(), UNITS) },
        { adapterSeen(saved.garage.value, watch.state.value, watch.adapterPlace()) },
        watch.live,
        GarageDetailsBook(saved, Clock.System::now) { CarId("sim-new-car") },
        GarageMaintenanceBook(saved, Clock.System::now, TimeZone::currentSystemDefault),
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
        ownCars = GarageOwnCars(saved, CarDeletion(saved, drives, forgetNotes = { true }, appFiles = emptyMap()), watch.scanning, { CarId("sim-new-car") }, { UNITS }),
        checkup = checkup(),
    )

    suspend fun call(
        model: LanguageModel,
        owner: Owner = FixedTurns(scenario.turns),
        consultant: Consultant = SimConsultant(scenario.consult),
        afterTurn: suspend (SimRecord) -> Unit = {},
    ): SimRecord = try {
        seed()
        if (scenario.adapter == SimAdapter.Connected) connectBeforeTheCall()
        val recorded = RecordedModel(model)
        val consults = RecordedConsultant(consultant)
        SimTalk(owner, answerer(recorded, consults), recorded, consults, background, ::play).talk(afterTurn).copy(afterFailures = afterFailures())
    } finally {
        background.cancel()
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
        SimDrives.seed(drives, CAR, scenario.drives, Clock.System.now())
    }

    private suspend fun connectBeforeTheCall() {
        val step = watch.guided.connect(CONNECT_WITHIN)
        check(step is GuidedStep.FirstRead) { "the app did not read the simulated car before the call: $step" }
        withTimeoutOrNull(CONNECT_WITHIN) { watch.live.first { it.status is LiveStatus.Sampling && it.samples.isNotEmpty() && it.samples.values.all(List<*>::isNotEmpty) } }
            ?: error("the app took no live sweep of the simulated car within $CONNECT_WITHIN: ${watch.live.value.status}")
    }

    private fun answerer(model: LanguageModel, consultant: Consultant) = ModelAndTools(
        model,
        CallCarTools(carTools, guestReads(), { ZONE }, choice = GarageCarChoice(saved)),
        KnownIssues(NoKnowledge),
        { Recall.Off },
        TurnTimer(TimeSource.Monotonic) {},
        consultant,
        {},
        SaveConfirmations(Random(1)),
        FeedbackTool(team, RecentTurnMarks()) {},
        { ZONE },
        names = GarageNameBook(saved),
    )

    private suspend fun play(steps: List<SimStep>) {
        for (step in steps) {
            step.plug?.let(radio::plug)
            showBetweenSweeps(step.live)
            repeat(step.seconds) { tick() }
        }
        showBetweenSweeps(emptyMap())
    }

    private suspend fun showBetweenSweeps(live: Map<SimPid, List<Double>>) {
        clock.settle(SWEEP_WITHIN)
        gauges.show(live)
    }

    private suspend fun tick() {
        clock.settle(SWEEP_WITHIN)
        val sweepAfter = clock.time.markNow() + LiveRecorder.SAMPLE_EVERY
        clock.skip(LiveRecorder.SAMPLE_EVERY)
        if (radio.plugged == SimPlug.Unplugged || watch.live.value.status !is LiveStatus.Sampling) return
        withTimeoutOrNull(SWEEP_WITHIN) { watch.live.first { live -> live.samples.isNotEmpty() && live.samples.values.all { it.lastOrNull()?.at?.let { at -> at >= sweepAfter } == true } } }
            ?: error("car_does played a second, but the app took no live sweep within $SWEEP_WITHIN: ${watch.live.value.status}")
    }

    private suspend fun afterFailures(): List<String> {
        val reloaded = SavedGarage(GarageStore(file, setAside = {})).load()
        val car = reloaded.car(CAR) ?: return listOf("the garage lost the car")
        val end = SimEnd(car, Clock.System.now(), team.feedback)
        return scenario.after.mapNotNull { it.failure(end) }
    }

    private fun guestReads() = GarageGuestReads(setup, { saved.garage.value }, { UNITS }, watch.guided::readGuest, watch::callOnGuest, watch::callOnOwnCar, watch::confirmInGuest, watch::isInGuest) { VinDecode.UnknownVin }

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
        val SWEEP_WITHIN = 5.seconds
    }
}
