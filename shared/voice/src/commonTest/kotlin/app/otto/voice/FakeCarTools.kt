package app.otto.voice

import kotlinx.coroutines.delay

class FakeCarTools(
    private val results: Map<String, String> = emptyMap(),
    var snapshot: CarSnapshot = CarSnapshot.NoCar,
    var adapter: AdapterSeen = AdapterSeen.Never,
    private val takesMs: Long = 12,
    private val takesMsFor: Map<String, Long> = emptyMap(),
    private val carAfter: Map<String, CarSnapshot> = emptyMap(),
    private val adapterAfter: Map<String, AdapterSeen> = emptyMap(),
) : CarTools {
    val ran = mutableListOf<ModelEvent.ToolCall>()

    override fun car() = snapshot

    override fun adapter() = adapter

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): String {
        ran += call
        delay(takesMsFor[call.name] ?: takesMs)
        carAfter[call.name]?.let { snapshot = it }
        adapterAfter[call.name]?.let { adapter = it }
        return results.getValue(call.name)
    }
}
