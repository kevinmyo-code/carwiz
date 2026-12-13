package app.otto.garage

class LimitAlerts {
    private val tripped = mutableSetOf<LiveLimit>()

    fun hear(limit: LiveLimit, value: Double): DriveAlert.TooHigh? = when {
        limit in tripped -> {
            if (value < limit.clearBelow) tripped -= limit
            null
        }
        value >= limit.tooHighFrom -> {
            tripped += limit
            DriveAlert.TooHigh(limit, value)
        }
        else -> null
    }
}
