package app.otto.model

import kotlin.time.Instant

enum class AnsweredBy(val wire: String) {
    Voice("voice"),
    Tap("tap"),
    ;

    companion object {
        fun ofWire(wire: String): AnsweredBy? = entries.firstOrNull { it.wire == wire }
    }
}

data class DriverAnswer(val worked: RepairWorked, val at: Instant, val by: AnsweredBy)
