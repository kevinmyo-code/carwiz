package app.otto.background

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy

suspend fun keepServiceStarted(work: Flow<BackgroundWork>, appShown: Flow<Boolean>, start: (BackgroundWork) -> Unit, stopped: () -> Unit) {
    var before = false to false
    combine(work, appShown, ::Pair).distinctUntilChangedBy { (work, shown) -> Triple(work.running, work.needsServiceWhile(shown), shown) }.collect { (work, shown) ->
        val needed = work.needsServiceWhile(shown)
        val (wasNeeded, wasShown) = before
        before = needed to shown
        when {
            !work.running -> stopped()
            needed && (!wasNeeded || (shown && !wasShown)) -> start(work)
        }
    }
}

fun Context.startOttoService(work: BackgroundWork, controls: BackgroundControls) {
    val started = controls.refusal.tryTwice(work, "background service start") { startService(Intent(this, OttoService::class.java)) }
    if (started) controls.log.write(work, "background service started")
}
