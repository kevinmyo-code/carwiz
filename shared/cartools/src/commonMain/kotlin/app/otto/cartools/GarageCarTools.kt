package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.ClearsCodes
import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.leak.checkedFluidLeaks
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.ScanHistory
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.MonitorTests
import app.otto.voice.AdapterReads
import app.otto.voice.AdapterSeen
import app.otto.voice.AdapterSetup
import app.otto.voice.AppCheckup
import app.otto.voice.CarDetailsBook
import app.otto.voice.CarReadings
import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.ClearStart
import app.otto.voice.ClearOutcome
import app.otto.voice.DriveHistoryBook
import app.otto.voice.FluidLeakBook
import app.otto.voice.CardOwner
import app.otto.voice.KnownIssues
import app.otto.voice.LeakMap
import app.otto.voice.LiveWindow
import app.otto.voice.LogChange
import app.otto.voice.Logged
import app.otto.voice.MaintenanceBook
import app.otto.voice.ModelEvent
import app.otto.voice.NumberedEntry
import app.otto.voice.OttoTool
import app.otto.voice.OwnCars
import app.otto.voice.PortLocations
import app.otto.voice.SetupResult
import app.otto.voice.SetupTrigger
import app.otto.voice.StoredFrame
import app.otto.voice.TOOL_TIMEOUT_MS
import app.otto.voice.TestResults
import app.otto.voice.ToolAnswer
import app.otto.voice.ToolPorts
import app.otto.voice.details
import app.otto.voice.whyNotThisCar
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.TimeZone

class GarageCarTools(
    private val snapshot: () -> CarSnapshot,
    private val adapterSeen: () -> AdapterSeen,
    private val live: StateFlow<CallLive>,
    private val book: CarDetailsBook,
    private val maintenance: MaintenanceBook,
    private val setup: AdapterSetup,
    private val locations: PortLocations,
    private val unitsNow: () -> Units,
    private val time: TimeSource.WithComparableMarks,
    private val frame: suspend (within: Duration) -> CallRead<FreezeFrame>,
    private val tests: suspend (within: Duration, fresh: Boolean) -> CallRead<MonitorTests>,
    private val now: () -> Instant,
    private val zone: () -> TimeZone,
    private val ownCar: () -> CarId?,
    private val clearing: ClearsCodes,
    private val history: DriveHistoryBook,
    override val ownCars: OwnCars,
    private val checkup: AppCheckup,
) : CarTools, CarReadings {
    override fun car(): CarSnapshot = snapshot()

    override fun cardOwner(): CardOwner = ownCar()?.let(CardOwner::Own) ?: CardOwner.NoCar

    override fun adapter(): AdapterSeen = adapterSeen()

    override fun units(): Units = unitsNow()

    override fun leakMap(car: CarDetails): LeakMap = GarageLeakMaps.of(car)

    private val playbooks = GarageCodePlaybooks({ snapshot().details }, { snapshot().codeHistory }, { live.value }, tests, unitsNow, ::whyNotThisCar)

    private val guides = GarageRepairGuideBook(checkedRepairGuides)

    override val fluidLeaks: FluidLeakBook = GarageFluidLeakBook(checkedFluidLeaks, checkedRepairGuides)

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer =
        OttoTool.answer(call, ToolPorts(this, book, maintenance, setup, locations, issues, playbooks, guides, fluidLeaks, history, checkup, snapshot), units(), now(), zone())

    override fun live(): LiveWindow = liveOf(snapshot().details)

    override fun guestLive(guest: CarDetails): LiveWindow = liveOf(guest)

    private fun liveOf(car: CarDetails): LiveWindow = liveWindow(live.value, time.markNow(), units(), car).unlessHeldBack(adapterReads())

    override suspend fun quickCheckOffered() {
        maintenance.quickCheckOffered()
    }

    override suspend fun deleteService(target: NumberedEntry): LogChange = maintenance.delete(target)

    override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged = maintenance.setInterval(item, interval)

    override fun setupDue(trigger: SetupTrigger): Boolean = setup.due(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = setup.owed(trigger)

    override suspend fun clearCheck(): ClearStart = clearCheck(clearing.check())

    override suspend fun clearCodes(): ClearOutcome = clearOutcome(clearing.clear())

    override suspend fun freezeFrame(): StoredFrame =
        storedFrame(frame(READ_WITHIN), units(), snapshot().details.make).unlessHeldBack(StoredFrame::Unavailable)

    override suspend fun monitorTests(): TestResults =
        testResults(tests(READ_WITHIN, false), units()).unlessHeldBack(TestResults::Unavailable)

    private fun adapterReads(): AdapterReads? = (adapterSeen() as? AdapterSeen.ConnectedNow)?.reads

    private fun whyNotThisCar(): String? = adapterReads()?.whyNotThisCar

    private fun <T> T.unlessHeldBack(heldBack: (String) -> T): T = whyNotThisCar()?.let(heldBack) ?: this
}

private val CarSnapshot.codeHistory: ScanHistory<DtcCode>?
    get() = (this as? CarSnapshot.Scanned)?.history?.withCodes { checkNotNull(DtcCode.parse(it.code)) { "${it.code} came from a scan" } }

internal val READ_WITHIN = (TOOL_TIMEOUT_MS - 2_000).milliseconds
