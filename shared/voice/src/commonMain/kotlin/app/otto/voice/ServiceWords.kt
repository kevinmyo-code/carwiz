package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

internal object ServiceWords {
    private class Names(val argument: String, val spoken: String)

    private val names = mapOf(
        ServiceItem.OilChange to Names("oil_change", "oil change"),
        ServiceItem.TireRotation to Names("tire_rotation", "tire rotation"),
        ServiceItem.BrakePads to Names("brake_pads", "brake pad replacement"),
    )

    val arguments: List<String> = ServiceItem.entries.map { names.getValue(it).argument }

    fun itemArgued(text: String): ServiceItem? = names.entries.firstOrNull { it.value.argument.equals(text, ignoreCase = true) }?.key

    fun spoken(item: ServiceItem): String = names.getValue(item).spoken

    fun toldNow(item: ServiceItem, done: DoneWhen, mileage: String?): String = words(item, toldNow(done), mileage)

    fun logged(entry: ServiceEntry, units: Units, zone: TimeZone): String =
        words(entry.item, logged(entry.done), entry.mileage?.let { "${units.distance.fromMiles(it)} ${units.distance.spoken}" })

    private fun words(item: ServiceItem, done: String, mileage: String?): String =
        "${spoken(item)} $done" + mileage?.let { ", at $it" }.orEmpty()

    fun toldNow(done: DoneWhen): String = when (done) {
        is DoneWhen.On -> "on ${day(done.day)}"
        is DoneWhen.About -> if (done.monthsAgo == 0) "this month" else "about ${months(done.monthsAgo)} ago"
    }

    private fun logged(done: DoneWhen): String = when (done) {
        is DoneWhen.On -> "on ${day(done.day)}"
        is DoneWhen.About ->
            if (done.monthsAgo == 0) "in the month up to ${day(done.toldAt)}" else "about ${months(done.monthsAgo)} before ${day(done.toldAt)}"
    }

    private fun months(count: Int): String = if (count == 1) "1 month" else "$count months"

    private fun day(at: Instant): String = at.toString().substringBefore('T')
}
