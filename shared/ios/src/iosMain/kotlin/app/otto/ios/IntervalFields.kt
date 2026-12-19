package app.otto.ios

import app.otto.garage.IntervalForm
import app.otto.model.ServiceItem

class IntervalFields(val item: String, val every: String, val orEvery: String) {
    internal fun serviceItem(): ServiceItem = checkNotNull(ServiceItem.entries.firstOrNull { it.name == item }) { "no service item named $item" }

    internal fun form(): IntervalForm = IntervalForm(every, orEvery)
}

internal fun intervalFields(forms: Map<ServiceItem, IntervalForm>): List<IntervalFields> =
    forms.map { (item, form) -> IntervalFields(item.name, form.every, form.orEvery) }
