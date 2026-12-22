package app.otto.background

import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.StateFlow

interface BackgroundHost {
    val background: BackgroundControls
}

class BackgroundControls(
    val workOnceKnown: StateFlow<BackgroundWork?>,
    val keepsPhoneAwake: StateFlow<Boolean>,
    val hangUp: () -> Unit,
    val disconnect: () -> Unit,
    val adapterNearby: (String) -> Unit,
    val log: DebugLog,
    val gate: LinkGate,
    val refusal: ForegroundRefusal = ForegroundRefusal(log),
)
