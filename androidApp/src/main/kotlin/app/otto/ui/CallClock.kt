package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlin.time.Duration
import kotlinx.coroutines.delay

@Composable
fun rememberCallTime(length: () -> Duration): String {
    val time by produceState(callTime(length()), length) {
        while (true) {
            value = callTime(length())
            delay(1_000)
        }
    }
    return time
}
