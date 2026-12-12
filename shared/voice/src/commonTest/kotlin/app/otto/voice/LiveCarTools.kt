package app.otto.voice

import kotlinx.coroutines.flow.MutableStateFlow

class LiveCarTools(private val readings: CarReadings, car: CarSnapshot = CarSnapshot.NoCar) : CarTools {
    constructor(live: LiveWindow, car: CarSnapshot = CarSnapshot.NoCar) : this(FakeCarReadings(live), car)

    override val car = MutableStateFlow(car)

    override suspend fun run(call: ModelEvent.ToolCall): String = OttoTool.answer(call, readings)
}
