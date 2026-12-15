package app.otto.voice

import app.otto.car.liveWindow
import app.otto.car.storedFrame
import app.otto.car.testResults
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.obd.FreezeFrame
import app.otto.obd.MonitorTests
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
    private val units: Units,
    private val time: TimeSource.WithComparableMarks,
    private val frame: suspend (within: Duration) -> CallRead<FreezeFrame>,
    private val tests: suspend (within: Duration) -> CallRead<MonitorTests>,
    private val now: () -> Instant,
    private val zone: () -> TimeZone,
    private val ownCar: () -> CarId?,
) : CarTools, CarReadings {
    override fun car(): CarSnapshot = snapshot()

    override fun cardOwner(): CardOwner = ownCar()?.let(CardOwner::Own) ?: CardOwner.NoCar

    override fun adapter(): AdapterSeen = adapterSeen()

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer =
        OttoTool.answer(call, ToolPorts(this, book, maintenance, setup, locations, issues, snapshot), units, now(), zone())

    override fun live(): LiveWindow = liveWindow(live.value, time.markNow(), units)

    override suspend fun quickCheckOffered() {
        maintenance.quickCheckOffered()
    }

    override fun setupDue(trigger: SetupTrigger): Boolean = setup.due(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = setup.owed(trigger)

    override suspend fun freezeFrame(): StoredFrame = storedFrame(frame(READ_WITHIN), units)

    override suspend fun monitorTests(): TestResults = testResults(tests(READ_WITHIN), units)
}

internal val READ_WITHIN = (TOOL_TIMEOUT_MS - 2_000).milliseconds
