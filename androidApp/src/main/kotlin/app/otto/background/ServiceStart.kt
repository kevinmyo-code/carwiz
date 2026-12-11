package app.otto.background

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChangedBy

suspend fun keepServiceStarted(work: Flow<BackgroundWork>, start: (BackgroundWork) -> Unit, stopped: () -> Unit) {
    work.distinctUntilChangedBy { it.running }.collect { if (it.running) start(it) else stopped() }
}

fun Context.startOttoService(work: BackgroundWork, controls: BackgroundControls) {
    val started = controls.refusal.tryTwice(work, "background service start") { startService(Intent(this, OttoService::class.java)) }
    if (started) controls.log.write(work, "background service started")
}
