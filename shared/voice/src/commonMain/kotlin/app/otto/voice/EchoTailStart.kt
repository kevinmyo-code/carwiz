package app.otto.voice

import kotlin.time.Duration

data class EchoTailStart(val onset: Duration, val peak: Int, val floor: Int)
