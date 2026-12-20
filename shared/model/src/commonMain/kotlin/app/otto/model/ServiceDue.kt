package app.otto.model

import kotlin.math.roundToInt

sealed interface ServiceDue {
    val item: ServiceItem

    data class Overdue(override val item: ServiceItem, val milesOver: Miles?, val daysOver: Int?) : ServiceDue {
        init {
            require(milesOver != null || daysOver != null) { "an overdue service is past its miles or its days" }
        }
    }

    data class DueSoon(override val item: ServiceItem, val milesLeft: Miles?, val daysLeft: Int?) : ServiceDue {
        init {
            require(milesLeft != null || daysLeft != null) { "a service due soon has miles or days left" }
        }
    }

    data class NotDue(override val item: ServiceItem, val milesLeft: Miles?, val daysLeft: Int?) : ServiceDue {
        init {
            require(milesLeft != null || daysLeft != null) { "a service not due yet has miles or days left" }
        }
    }

    data class MilesNotKnown(override val item: ServiceItem) : ServiceDue

    data class NoHistory(override val item: ServiceItem) : ServiceDue
}

sealed interface RoughSpan {
    data class Days(val count: Int) : RoughSpan

    data class Months(val count: Int) : RoughSpan

    companion object {
        private const val DAYS_SHOWN_UP_TO = 59

        fun of(days: Int): RoughSpan = if (days <= DAYS_SHOWN_UP_TO) Days(days) else Months((days / DAYS_IN_A_MONTH).roundToInt())
    }
}
