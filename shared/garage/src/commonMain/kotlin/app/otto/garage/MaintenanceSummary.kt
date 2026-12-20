package app.otto.garage

import app.otto.model.ServiceDue

sealed interface MaintenanceSummary {
    data object NoRecords : MaintenanceSummary

    data class Logged(val overdue: Int, val dueSoon: Int, val next: ServiceDue) : MaintenanceSummary
}

fun List<ServiceDue>.mostUrgentFirst(): List<ServiceDue> = filterNot { it is ServiceDue.NoHistory }.sortedWith(compareBy(::rank, ::daysToGo))

fun List<ServiceDue>.summary(): MaintenanceSummary {
    val logged = mostUrgentFirst()
    val next = logged.firstOrNull() ?: return MaintenanceSummary.NoRecords
    return MaintenanceSummary.Logged(logged.count { it is ServiceDue.Overdue }, logged.count { it is ServiceDue.DueSoon }, next)
}

private fun rank(due: ServiceDue): Int = when (due) {
    is ServiceDue.Overdue -> 0
    is ServiceDue.DueSoon -> 1
    is ServiceDue.NotDue -> 2
    is ServiceDue.MilesNotKnown -> 3
    is ServiceDue.NoHistory -> 4
}

private fun daysToGo(due: ServiceDue): Int = when (due) {
    is ServiceDue.Overdue -> -(due.daysOver ?: 0)
    is ServiceDue.DueSoon -> due.daysLeft ?: Int.MAX_VALUE
    is ServiceDue.NotDue -> due.daysLeft ?: Int.MAX_VALUE
    is ServiceDue.MilesNotKnown, is ServiceDue.NoHistory -> Int.MAX_VALUE
}
