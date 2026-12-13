package app.otto.voice

import kotlin.time.Duration

data class LiveBlock(val text: String, val newestAge: Duration?, val state: LiveState) {
    companion object {
        fun of(live: LiveWindow): LiveBlock = LiveReport.block(live)
    }
}
