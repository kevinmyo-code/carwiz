package app.otto.voice

import app.otto.car.liveWindow
import app.otto.garage.CallLive
import app.otto.model.Units
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.StateFlow

class GarageCarTools(
    override val car: StateFlow<CarSnapshot>,
    private val live: StateFlow<CallLive>,
    private val book: CarDetailsBook,
    private val units: Units,
    private val time: TimeSource.WithComparableMarks,
    private val now: () -> Instant,
) : CarTools {
    override suspend fun run(call: ModelEvent.ToolCall): String =
        OttoTool.answer(call, liveWindow(live.value, time.markNow(), units), book, units, now())
}
