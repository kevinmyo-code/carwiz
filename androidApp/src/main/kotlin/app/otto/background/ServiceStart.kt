package app.otto.background

import android.content.Context
import android.content.Intent
import app.otto.obd.DebugLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter

suspend fun keepServiceStarted(work: Flow<BackgroundWork>, start: (BackgroundWork) -> Unit) {
    work.distinctUntilChangedBy { it.running }.filter { it.running }.collect(start)
}

fun Context.startOttoService(work: BackgroundWork, log: DebugLog) {
    try {
        startService(Intent(this, OttoService::class.java))
        log.write(work, "background service started")
    } catch (e: IllegalStateException) {
        log.write(work, "background service not started: $e")
    }
}
