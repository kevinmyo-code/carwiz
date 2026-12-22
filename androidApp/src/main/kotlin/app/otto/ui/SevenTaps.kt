package app.otto.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

private const val TAPS = 7
private const val WITHIN_MS = 5_000L

fun Modifier.onSevenTaps(action: () -> Unit): Modifier = pointerInput(action) {
    val taps = ArrayDeque<Long>()
    awaitEachGesture {
        awaitFirstDown()
        val lifted = waitForUpOrCancellation() ?: return@awaitEachGesture
        taps.addLast(lifted.uptimeMillis)
        if (taps.size > TAPS) taps.removeFirst()
        if (taps.size == TAPS && taps.last() - taps.first() <= WITHIN_MS) {
            taps.clear()
            action()
        }
    }
}
