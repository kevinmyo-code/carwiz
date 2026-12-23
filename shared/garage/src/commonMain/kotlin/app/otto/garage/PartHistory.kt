package app.otto.garage

import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import kotlin.time.Instant

data class PartHistory(val due: List<ServiceDue>, val done: List<ServiceEntry>)

fun SavedCar.partHistory(part: CarPart, now: Instant): PartHistory =
    PartHistory(due = serviceDue(now).filter { it.item in part.items }, done = maintenance.newestFirst().filter(part::holds))

val ServiceDue.needsWork: Boolean get() = this is ServiceDue.Overdue || this is ServiceDue.DueSoon
