package app.otto.voice

import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class SavingCarTools(
    private var snapshot: CarSnapshot,
    private val after: CarSnapshot,
    private val now: Instant,
    private val book: CarDetailsBook = RecordingBook(),
    private val maintenance: MaintenanceBook = RecordingMaintenance(),
) : CarTools {
    override val fluidLeaks: FluidLeakBook = NoFluidLeaks

    override fun car() = snapshot

    override fun adapter() = AdapterSeen.Never

    override fun units() = Units.UsCustomary

    override fun live() = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues) =
        OttoTool.answer(call, toolPorts(book = book, maintenance = maintenance, car = snapshot, issues = issues), Units.UsCustomary, now, TimeZone.UTC)
            .also { snapshot = after }

    override suspend fun quickCheckOffered() {
        maintenance.quickCheckOffered()
    }
}
