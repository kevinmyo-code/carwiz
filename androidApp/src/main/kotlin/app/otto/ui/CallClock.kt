package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.delay

@Composable
fun rememberCallTime(startedAt: Instant?): String? {
    if (startedAt == null) return null
    val now by produceState(Clock.System.now(), startedAt) {
        while (true) {
            delay(1_000)
            value = Clock.System.now()
        }
    }
    return callTime(now - startedAt)
}
