package app.otto.voice

import kotlin.time.Duration

data class QuietLimit(val stillThereAfter: Duration, val hangUpAfter: Duration)
