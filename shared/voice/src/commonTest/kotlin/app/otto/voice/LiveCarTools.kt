package app.otto.voice

import app.otto.model.Units
import kotlinx.coroutines.flow.MutableStateFlow

class LiveCarTools(private val live: LiveWindow, car: CarSnapshot = CarSnapshot.NoCar) : CarTools {
    override val car = MutableStateFlow(car)

    override suspend fun run(call: ModelEvent.ToolCall): String = OttoTool.answer(call, live, NoBook, Units.UsCustomary, live.at)
}
