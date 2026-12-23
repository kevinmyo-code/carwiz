package app.otto.voice

data class SmogMonitors(val supported: Int, val notComplete: List<String>, val engineLightOn: Boolean) {
    val tally: MonitorTally get() = MonitorTally(incomplete = notComplete.size, supported = supported)
}

internal object SmogFacts {
    private const val NEVER_READY = "Never say it is."

    private const val NOT_READ =
        "- Smog check: the readiness monitors were not read in the last scan, so you cannot tell whether the car is ready. $NEVER_READY"

    private const val NONE_REPORTED = "- Smog check: the car reports no readiness monitors, so you cannot tell whether it is ready. $NEVER_READY"

    private const val LIGHT_ON = "The check engine light is on, which usually fails a smog check."

    private const val RULES_DIFFER = "Each state sets how many may be not complete and what else it checks, so never promise a pass."

    fun line(monitors: SmogMonitors?): String = when {
        monitors == null -> NOT_READ
        monitors.supported == 0 -> NONE_REPORTED
        else -> listOfNotNull(
            "- Smog check: ${PrePurchaseFacts.monitorWords(monitors.tally)} in the last scan${names(monitors.notComplete)}.",
            LIGHT_ON.takeIf { monitors.engineLightOn },
            RULES_DIFFER,
        ).joinToString(" ")
    }

    private fun names(notComplete: List<String>): String = if (notComplete.isEmpty()) "" else notComplete.joinToString(", ", ": ")
}
