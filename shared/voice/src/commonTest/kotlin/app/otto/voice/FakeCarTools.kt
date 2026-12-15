package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeCarTools(
    private val results: Map<String, String> = emptyMap(),
    var snapshot: CarSnapshot = CarSnapshot.NoCar,
    var adapter: AdapterSeen = AdapterSeen.Never,
    var window: LiveWindow = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList()),
    private val takesMs: Long = 12,
    private val takesMsFor: Map<String, Long> = emptyMap(),
    private val carAfter: Map<String, CarSnapshot> = emptyMap(),
    private val adapterAfter: Map<String, AdapterSeen> = emptyMap(),
    private val windowAfter: Map<String, LiveWindow> = emptyMap(),
) : CarTools {
    val ran = mutableListOf<ModelEvent.ToolCall>()
    private val raised = MutableSharedFlow<RaisedAlert>(extraBufferCapacity = 8)
    override val alerts: Flow<RaisedAlert> get() = raised
    val unsaid = mutableListOf<Pair<CarAlert, AlertUnsaid>>()

    suspend fun raise(alert: CarAlert) = raised.emit(RaisedAlert(alert) { unsaid += alert to it })
    var quickCheckOffers = 0
        private set

    override suspend fun quickCheckOffered() {
        quickCheckOffers++
    }

    override fun car() = snapshot

    override fun adapter() = adapter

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
