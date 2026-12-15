package app.otto.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

enum class ServiceItem { OilChange, TireRotation, BrakePads }

enum class EntrySource { Call, App }

private const val DAYS_IN_A_MONTH = 30.44

sealed interface DoneWhen {
    val roughly: Instant

    data class On(val day: LocalDate) : DoneWhen {
        override val roughly get() = day.atStartOfDayIn(TimeZone.UTC)
    }

    data class About(val monthsAgo: Int, val toldAt: Instant) : DoneWhen {
        override val roughly get() = toldAt - (monthsAgo * DAYS_IN_A_MONTH).days
    }
}

data class ServiceEntry(val item: ServiceItem, val done: DoneWhen, val mileage: Miles?, val source: EntrySource)

fun List<ServiceEntry>.newestFirst(): List<ServiceEntry> = sortedByDescending { it.done.roughly }
