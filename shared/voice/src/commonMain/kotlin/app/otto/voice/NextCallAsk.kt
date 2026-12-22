package app.otto.voice

import kotlin.time.Instant

data class NextCallAsk(val question: String, val call: Instant)
