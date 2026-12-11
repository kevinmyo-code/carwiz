package app.otto.background

import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.StateFlow

interface BackgroundHost {
    val background: BackgroundControls
}

class BackgroundControls(
    val work: StateFlow<BackgroundWork>,
    val hangUp: () -> Unit,
    val disconnect: () -> Unit,
    val log: DebugLog,
    val refusal: ForegroundRefusal = ForegroundRefusal(log),
    val gate: LinkGate = LinkGate(),
)
