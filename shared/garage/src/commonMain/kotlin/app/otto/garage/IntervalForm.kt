package app.otto.garage

import app.otto.model.Miles
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.model.Units

data class IntervalForm(val every: String, val orEvery: String) {
    companion object {
        fun of(interval: ServiceInterval, units: Units): IntervalForm =
            IntervalForm(interval.miles?.let { units.distance.fromMiles(it).toString() }.orEmpty(), interval.months?.toString().orEmpty())
    }
}

enum class IntervalField { Every, OrEvery }

sealed interface IntervalFormRead {
    data class Ready(val interval: ServiceInterval) : IntervalFormRead

    data object Empty : IntervalFormRead

    data class Wrong(val fields: Set<IntervalField>) : IntervalFormRead
}

fun IntervalForm.read(units: Units): IntervalFormRead {
    val miles = typed(every) { text -> typedDistance(text)?.let(units.distance::toMiles)?.takeIf { it.value in ServiceInterval.MILES } }
    val months = typed(orEvery) { text -> text.trim().toIntOrNull()?.takeIf { it in ServiceInterval.MONTHS } }
    if (miles !is Typed.Read || months !is Typed.Read) {
        return IntervalFormRead.Wrong(setOfNotNull(IntervalField.Every.takeIf { miles == Typed.Wrong }, IntervalField.OrEvery.takeIf { months == Typed.Wrong }))
    }
    return ServiceInterval.of(miles.value, months.value)?.let(IntervalFormRead::Ready) ?: IntervalFormRead.Empty
}

fun MaintenanceLog.intervalForms(units: Units): Map<ServiceItem, IntervalForm> = ServiceItem.entries.associateWith { IntervalForm.of(interval(it), units) }

fun Map<ServiceItem, IntervalForm>.intervals(units: Units): Map<ServiceItem, ServiceInterval>? =
    mapValues { (_, form) -> (form.read(units) as? IntervalFormRead.Ready)?.interval ?: return null }

fun intervalDistances(units: Units): IntRange = ServiceInterval.MILES.let { units.distance.fromMiles(Miles(it.first))..units.distance.fromMiles(Miles(it.last)) }
