package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import app.otto.model.Money
import app.otto.model.RoughSpan
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlinx.datetime.TimeZone

internal object ServiceWords {
    private class Names(val argument: String, val spoken: String, val due: String)

    private val names = mapOf(
        ServiceItem.OilChange to Names("oil_change", "oil change", "oil change"),
        ServiceItem.TireRotation to Names("tire_rotation", "tire rotation", "tire rotation"),
        ServiceItem.BrakePads to Names("brake_pads", "brake pad replacement", "brake pad check"),
    )

    val arguments: List<String> = ServiceItem.entries.map { names.getValue(it).argument }

    fun itemArgued(text: String): ServiceItem? = names.entries.firstOrNull { it.value.argument.equals(text, ignoreCase = true) }?.key

    fun spoken(item: ServiceItem): String = names.getValue(item).spoken

    fun due(item: ServiceItem): String = names.getValue(item).due

    fun spoken(work: ServiceWork): String = when (work) {
        is ServiceWork.Listed -> spoken(work.item)
        is ServiceWork.Described -> work.text
    }

    fun toldNow(work: ServiceWork, done: DoneWhen, mileage: String?, details: EntryDetails): String = words(spoken(work), toldNow(done), mileage, details)

    fun logged(entry: ServiceEntry, units: Units, zone: TimeZone): String =
        words(spoken(entry.work), logged(entry.done, zone), entry.mileage?.let { "${units.distance.fromMiles(it)} ${units.distance.spoken}" }, entry.details)

    fun words(work: String, done: String, mileage: String?): String =
        "$work $done" + mileage?.let { ", at $it" }.orEmpty()

    private fun words(work: String, done: String, mileage: String?, details: EntryDetails): String = listOfNotNull(
        words(work, done, mileage),
        details.cost?.let { "cost ${amount(it)}" },
        details.doneBy?.let { "done by ${it.text}" },
        details.note?.let { "note: ${it.text}" },
    ).joinToString(", ")

    private fun amount(cost: Money): String {
        val whole = "${cost.cents / CENTS_IN_A_UNIT}"
        val cents = cost.cents % CENTS_IN_A_UNIT
        return if (cents == 0L) whole else "$whole.${cents.toString().padStart(2, '0')}"
    }

    private const val CENTS_IN_A_UNIT = 100L

    fun toldNow(done: DoneWhen): String = when (done) {
        is DoneWhen.On -> "on ${done.day}"
        is DoneWhen.About -> if (done.monthsAgo == 0) "this month" else "about ${months(done.monthsAgo)} ago"
    }

    private fun logged(done: DoneWhen, zone: TimeZone): String = when (done) {
        is DoneWhen.On -> "on ${done.day}"
        is DoneWhen.About -> {
            val told = CalendarDay.onPhone(done.toldAt, zone)
            if (done.monthsAgo == 0) "in the month up to $told" else "about ${months(done.monthsAgo)} before $told"
        }
    }

    fun span(days: Int): String = when (val span = RoughSpan.of(days)) {
        is RoughSpan.Days -> if (span.count == 1) "1 day" else "${span.count} days"
        is RoughSpan.Months -> months(span.count)
    }

    fun months(count: Int): String = if (count == 1) "1 month" else "$count months"
}
