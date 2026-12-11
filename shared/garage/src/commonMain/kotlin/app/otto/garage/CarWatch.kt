package app.otto.garage

import app.otto.obd.DebugLog
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CarWatch(
    scope: CoroutineScope,
    radio: AdapterRadio,
    garage: SavedGarage,
    now: () -> Instant,
    newId: () -> CarId,
    log: DebugLog = DebugLog.Off,
) {
    private val link = AdapterLink(radio, log)

    val scanning = Scanning(radio, garage, now, newId, link::scan, link::scanOpenLink, log)

    val state: StateFlow<LinkState> = link.state

    init {
        scope.launch { link.run() }
        scope.launch { keepFresh(link.state, scanning::refresh) }
    }

    fun disconnect() = link.release()
}
