package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import app.otto.voice.callTime
import kotlin.time.Duration
import kotlinx.coroutines.delay

@Composable
fun rememberCallTime(length: () -> Duration): () -> String {
    val time = produceState(callTime(length()), length) {
        while (true) {
            value = callTime(length())
            delay(1_000)
        }
    }
    return remember(time) { { time.value } }
}
