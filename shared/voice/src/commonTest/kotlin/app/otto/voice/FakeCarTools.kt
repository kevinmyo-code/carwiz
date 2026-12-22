package app.otto.voice

import app.otto.model.Units
import kotlinx.coroutines.delay

class FakeCarTools(
    results: Map<String, String> = emptyMap(),
    var snapshot: CarSnapshot = CarSnapshot.NoCar,
    var adapter: AdapterSeen = AdapterSeen.Never,
    private val units: Units = Units.UsCustomary,
    var window: LiveWindow = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList()),
    private val takesMs: Long = 12,
    private val takesMsFor: Map<String, Long> = emptyMap(),
    private val carAfter: Map<String, CarSnapshot> = emptyMap(),
    private val adapterAfter: Map<String, AdapterSeen> = emptyMap(),
    private val windowAfter: Map<String, LiveWindow> = emptyMap(),
    override val fluidLeaks: FluidLeakBook = NoFluidLeaks,
) : CarTools {
    private val results = mapOf(OttoTool.CodePlaybook.toolName to "No checked playbook.") + results
    val ran = mutableListOf<ModelEvent.ToolCall>()
    var quickCheckOffers = 0
        private set

    override suspend fun quickCheckOffered() {
        quickCheckOffers++
    }

    override fun car() = snapshot

    override fun adapter() = adapter

    override fun units() = units

    override fun live() = window

    override suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer {
        ran += call
        delay(takesMsFor[call.name] ?: takesMs)
        carAfter[call.name]?.let { snapshot = it }
        adapterAfter[call.name]?.let { adapter = it }
        windowAfter[call.name]?.let { window = it }
        return ToolAnswer.Told(results.getValue(call.name))
    }
}
