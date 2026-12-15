package app.otto.voice

sealed interface CallCard {
    val subject: String

    data class TroubleCode(val code: String, val meaning: String) : CallCard {
        override val subject: String get() = code
    }

    data class Gauge(val name: String, val reading: GaugeReading) : CallCard {
        override val subject: String get() = name
    }
}

sealed interface GaugeReading {
    data object NotRead : GaugeReading

    data object CallEnded : GaugeReading

    data class Read(val value: String, val unit: String, val low: String, val high: String, val fill: Double) : GaugeReading
}
