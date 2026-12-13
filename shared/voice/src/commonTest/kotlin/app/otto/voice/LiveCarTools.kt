package app.otto.voice

import app.otto.model.Units
import kotlin.time.Instant

class LiveCarTools(private val readings: CarReadings, private val car: CarSnapshot = CarSnapshot.NoCar) : CarTools {
    constructor(live: LiveWindow, car: CarSnapshot = CarSnapshot.NoCar) : this(FakeCarReadings(live), car)

    override fun car() = car

    override fun adapter() = AdapterSeen.ConnectedNow("OBDLink CX")

    override suspend fun run(call: ModelEvent.ToolCall): String = OttoTool.answer(call, toolPorts(readings), Units.UsCustomary, Instant.DISTANT_PAST)
}
