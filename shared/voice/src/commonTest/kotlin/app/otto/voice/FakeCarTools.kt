package app.otto.voice

import kotlinx.coroutines.delay

class FakeCarTools(
    private val results: Map<String, String> = emptyMap(),
    var snapshot: CarSnapshot = CarSnapshot.NoCar,
    private val takesMs: Long = 12,
    private val takesMsFor: Map<String, Long> = emptyMap(),
    private val carAfter: Map<String, CarSnapshot> = emptyMap(),
) : CarTools {
    val ran = mutableListOf<ModelEvent.ToolCall>()

    override fun car() = snapshot

    override suspend fun run(call: ModelEvent.ToolCall): String {
        ran += call
        delay(takesMsFor[call.name] ?: takesMs)
        carAfter[call.name]?.let { snapshot = it }
        return results.getValue(call.name)
    }
}
