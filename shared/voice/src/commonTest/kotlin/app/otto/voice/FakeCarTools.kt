package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class FakeCarTools(
    private val results: Map<String, String> = emptyMap(),
    car: CarSnapshot = CarSnapshot.NoCar,
    private val takesMs: Long = 12,
    private val takesMsFor: Map<String, Long> = emptyMap(),
) : CarTools {
    val ran = mutableListOf<ModelEvent.ToolCall>()

    override val car = MutableStateFlow(car)

    override suspend fun run(call: ModelEvent.ToolCall): String {
        ran += call
        delay(takesMsFor[call.name] ?: takesMs)
        return results.getValue(call.name)
    }
}
