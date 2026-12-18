package app.otto.voice

import kotlin.time.Instant

class DailyLimitReached(val resetsAt: Instant? = null) : Exception("today's voice limit is reached")
