package app.otto.ios

import app.otto.voice.CarSnapshot
import app.otto.voice.CarTools
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import app.otto.voice.ModelEvent
import app.otto.voice.OttoTool
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class NoAdapterCarTools(private val now: () -> Instant) : CarTools {
    override val car: StateFlow<CarSnapshot> = MutableStateFlow(CarSnapshot.NoCar)

    override suspend fun run(call: ModelEvent.ToolCall): String = OttoTool.answer(call, LiveWindow(now(), LiveState.NoAdapter, emptyList()))
}
