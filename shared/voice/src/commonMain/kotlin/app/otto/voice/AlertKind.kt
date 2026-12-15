package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

enum class AlertKind(val spokenUnasked: Boolean, val staleAfter: Duration?) {
    Heat(spokenUnasked = true, staleAfter = 2.minutes),
    Codes(spokenUnasked = false, staleAfter = null),
    Trim(spokenUnasked = false, staleAfter = 2.minutes),
    Silence(spokenUnasked = false, staleAfter = 2.minutes),
}
