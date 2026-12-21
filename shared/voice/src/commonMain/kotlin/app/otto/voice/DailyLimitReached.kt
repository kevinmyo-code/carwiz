package app.otto.voice

import kotlin.time.Instant

enum class UsageLimit { TodaysTalk, TodaysKeys, ThisMonthsSpend }

class DailyLimitReached(val resetsAt: Instant? = null, val limit: UsageLimit = UsageLimit.TodaysTalk) : Exception("today's voice limit is reached")
