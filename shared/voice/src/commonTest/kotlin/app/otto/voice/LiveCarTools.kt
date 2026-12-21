package app.otto.voice

import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class LiveCarTools(private val readings: CarReadings, private val car: CarSnapshot = CarSnapshot.NoCar) : CarTools {
    constructor(live: LiveWindow, car: CarSnapshot = CarSnapshot.NoCar) : this(FakeCarReadings(live), car)

    override val fluidLeaks: FluidLeakBook = NoFluidLeaks

    override fun car() = car

    override fun adapter() = AdapterSeen.ConnectedNow("OBDLink CX")

    override fun units() = Units.UsCustomary

    override fun live() = readings.live()

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer =
        OttoTool.answer(call, toolPorts(readings, car = car, issues = issues), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC)

    override suspend fun quickCheckOffered() = error("this test makes no quick check offer")
}
