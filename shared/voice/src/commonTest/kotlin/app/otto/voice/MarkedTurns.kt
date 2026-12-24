package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.flow.onEach

internal fun TurnDetection.markedBy(timer: TurnTimer, silence: Duration) = TurnDetection { windows, playing ->
    events(windows, playing).onEach {
        when (it) {
            TurnEvent.UserPaused -> timer.userPaused(silence)
            is TurnEvent.UserFinished -> timer.turnEnded(it.reason, silence)
            else -> Unit
        }
    }
}
