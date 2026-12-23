package app.otto.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

enum class ServiceItem(val canCureAnEngineProblem: Boolean) {
    OilChange(canCureAnEngineProblem = false),
    TireRotation(canCureAnEngineProblem = false),
    BrakePads(canCureAnEngineProblem = false),
}

enum class EntrySource { Call, App }

const val DAYS_IN_A_MONTH = 30.44

sealed interface DoneWhen {
    val roughly: Instant

    data class On(val day: LocalDate) : DoneWhen {
        override val roughly get() = day.atStartOfDayIn(TimeZone.UTC)
    }

    data class About(val monthsAgo: Int, val toldAt: Instant) : DoneWhen {
        override val roughly get() = toldAt - (monthsAgo * DAYS_IN_A_MONTH).days
    }
}

sealed interface ServiceWork {
    val canCureAnEngineProblem: Boolean

    data class Listed(val item: ServiceItem) : ServiceWork {
        override val canCureAnEngineProblem: Boolean get() = item.canCureAnEngineProblem
    }

    @ConsistentCopyVisibility
    data class Described private constructor(val text: String) : ServiceWork {
        override val canCureAnEngineProblem: Boolean get() = true

        companion object {
            const val MOST_CHARS = 200

            fun of(words: String): Described? = words.trim().takeIf { it.isNotEmpty() && it.length <= MOST_CHARS }?.let(::Described)
        }
    }
}

data class ServiceEntry(
    val work: ServiceWork,
    val done: DoneWhen,
    val mileage: Miles?,
    val source: EntrySource,
    val details: EntryDetails = EntryDetails(),
) {
    val listedItem: ServiceItem? get() = (work as? ServiceWork.Listed)?.item
}

fun List<ServiceEntry>.newestFirst(): List<ServiceEntry> = sortedByDescending { it.done.roughly }
