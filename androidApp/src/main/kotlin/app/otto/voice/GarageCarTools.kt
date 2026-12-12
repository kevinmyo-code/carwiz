package app.otto.voice

import app.otto.car.liveWindow
import app.otto.garage.CallLive
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.coroutines.flow.StateFlow

class GarageCarTools(
    override val car: StateFlow<CarSnapshot>,
    private val live: StateFlow<CallLive>,
    private val book: CarDetailsBook,
    private val units: Units,
    private val now: () -> Instant,
) : CarTools {
    override suspend fun run(call: ModelEvent.ToolCall): String {
        val at = now()
        return OttoTool.answer(call, liveWindow(live.value, at, units), book, units, at)
    }
}
