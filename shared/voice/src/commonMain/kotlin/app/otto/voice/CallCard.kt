package app.otto.voice

import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.Units
import kotlin.math.roundToInt

sealed interface CallCard {
    val subject: String
    val ownedByCar: Boolean get() = true

    data class TroubleCode(val code: String, val meaning: String, val pendingOnly: Boolean = false) : CallCard {
        override val subject: String get() = code
    }

    data class Gauge(val name: String, val reading: GaugeReading) : CallCard {
        override val subject: String get() = name
        override val ownedByCar: Boolean get() = false
    }

    data class ServiceHistory(val entries: List<ServiceEntry>, val units: Units, val lit: Int = 0) : CallCard {
        override val subject: String get() = "service history"
    }

    data class Upcoming(val due: List<ServiceDue>, val units: Units, val lit: Int = 0) : CallCard {
        override val subject: String get() = "upcoming service"
    }

    data class Facts(val topic: FactTopic, val title: String, val lines: List<CardLine> = emptyList(), val note: String? = null) : CallCard {
        override val subject: String get() = topic.name
    }

    data class FreezeFrame(val frame: StoredFrame.Frame) : CallCard {
        override val subject: String get() = "freeze frame"
    }

    data class GuidedTest(val code: String, val test: app.otto.voice.GuidedTest) : CallCard {
        override val subject: String get() = code
    }

    data class LeakHunt(val map: LeakMap) : CallCard {
        override val subject: String get() = "leak hunt"
    }

    data class Misfire(val map: MisfireMap) : CallCard {
        override val subject: String get() = "misfire"
    }

    data class WebPages(val pages: List<WebPage>, val linesAbove: Int = 0) : CallCard {
        override val subject: String get() = pages.joinToString(" ") { it.url }
        override val ownedByCar: Boolean get() = false
    }

    data class Adapter(val pick: AdapterPick) : CallCard {
        override val subject: String get() = pick.name
        override val ownedByCar: Boolean get() = false
    }

    data class Report(val type: FeedbackType, val summary: String, val state: ReportState) : CallCard {
        constructor(feedback: Feedback, state: ReportState) : this(feedback.type, feedback.summary.replaceFirstChar { it.titlecase() }, state)

        override val subject: String get() = "report"
        override val ownedByCar: Boolean get() = false

        fun callEnded(): Report = copy(
            state = when (state) {
                ReportState.Asking -> ReportState.NotSent
                ReportState.Sending -> ReportState.Saved
                ReportState.Sent, ReportState.Saved, ReportState.NotSent -> state
            },
        )

        companion object {
            const val SEND_WORDS = "Send it."
        }
    }
}

sealed interface GaugeReading {
    data object NotRead : GaugeReading

    data object CallEnded : GaugeReading

    data class Read(val value: String, val unit: String, val low: String, val high: String, val fill: Double) : GaugeReading {
        fun lit(ticks: Int): Int = (fill.coerceIn(0.0, 1.0) * ticks).roundToInt()
    }
}
