package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

private val CHECK_IN_AFTER = 300.milliseconds

internal suspend fun checkInIfSlow(wait: suspend () -> Unit, checkIn: suspend () -> Unit) {
    if (withTimeoutOrNull(CHECK_IN_AFTER) { wait() } == null) checkIn()
}
