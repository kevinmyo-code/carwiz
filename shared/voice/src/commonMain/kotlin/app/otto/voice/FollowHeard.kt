package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

internal suspend fun TalkCount.followHeard(replying: Job, playing: () -> Boolean, heard: () -> Int, tell: (Int) -> Unit) {
    var told: Int? = null
    while (true) {
        val last = isFrozen || replying.isCancelled || (!replying.isActive && (heardChars >= handedChars || !playing()))
        val now = heard()
        if (now != told) {
            tell(now)
            told = now
        }
        if (last) return
        delay(HEARD_TICK)
    }
}

private val HEARD_TICK = 100.milliseconds
