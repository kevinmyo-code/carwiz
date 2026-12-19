package app.otto.ios

import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.LogbookRow
import app.otto.garage.SavedCar
import app.otto.garage.logbook
import app.otto.garage.scanHistory
import app.otto.garage.serviceDue
import app.otto.model.DoneWhen
import app.otto.model.Miles
import app.otto.model.RoughSpan
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class CodeSightingView internal constructor(val code: String, val meaning: String?, val lastSeenSeconds: Double)

class ServiceEntryView internal constructor(val work: WorkView, val done: DoneView, val distance: Int?, val symbol: String)

sealed class WorkView

class ListedWorkView internal constructor(val key: String) : WorkView()

class DescribedWorkView internal constructor(val text: String) : WorkView()

sealed class DoneView

class DoneOnView internal constructor(val year: Int, val month: Int, val day: Int) : DoneView()

class DoneAboutView internal constructor(val roughlySeconds: Double) : DoneView()

class ServiceDueView internal constructor(val item: String, val state: DueStateView, val distance: Int?, val symbol: String, val days: Int?, val months: Int?)

sealed class DueStateView

object OverdueStateView : DueStateView()

object DueSoonStateView : DueStateView()

object NotDueStateView : DueStateView()

internal fun historyView(car: SavedCar): List<CodeSightingView> = car.scanHistory()?.codes.orEmpty().map {
    CodeSightingView(it.code.value, meaningOf(it.code), epochSeconds(it.lastSeen))
}

internal fun maintenanceView(car: SavedCar, units: Units): List<ServiceEntryView> = car.logbook().map { row ->
    when (row) {
        is LogbookRow.Service -> entryView(row.entry, units)
        is LogbookRow.Clear -> clearView(row.clear, units)
    }
}

internal fun dueView(car: SavedCar, units: Units, now: Instant): List<ServiceDueView> = car.serviceDue(now).mapNotNull { due ->
    when (due) {
        is ServiceDue.Overdue -> dueView(due.item, OverdueStateView, due.milesOver, due.daysOver, units)
        is ServiceDue.DueSoon -> dueView(due.item, DueSoonStateView, due.milesLeft, due.daysLeft, units)
        is ServiceDue.NotDue -> dueView(due.item, NotDueStateView, due.milesLeft, due.daysLeft, units)
        is ServiceDue.NoHistory -> null
    }
}

private fun dueView(item: ServiceItem, state: DueStateView, miles: Miles?, days: Int?, units: Units): ServiceDueView {
    val span = days?.let(RoughSpan::of)
    return ServiceDueView(item.name, state, miles?.let(units.distance::fromMiles), units.distance.symbol, (span as? RoughSpan.Days)?.count, (span as? RoughSpan.Months)?.count)
}

internal fun entryView(entry: ServiceEntry, units: Units): ServiceEntryView =
    ServiceEntryView(workView(entry.work), doneView(entry.done), entry.mileage?.let(units.distance::fromMiles), units.distance.symbol)

private fun clearView(clear: CodeClear, units: Units): ServiceEntryView =
    ServiceEntryView(ListedWorkView(clearKey(clear.end)), doneView(DoneWhen.On(clear.at.toLocalDateTime(TimeZone.currentSystemDefault()).date)), clear.miles?.let(units.distance::fromMiles), units.distance.symbol)

private fun workView(work: ServiceWork): WorkView = when (work) {
    is ServiceWork.Listed -> ListedWorkView(work.item.name)
    is ServiceWork.Described -> DescribedWorkView(work.text)
}

private fun clearKey(end: ClearEnd): String = when (end) {
    ClearEnd.Cleared -> "CodesCleared"
    is ClearEnd.CameBack -> "CodesCameBack"
    ClearEnd.Unconfirmed -> "ClearUnconfirmed"
}

private fun doneView(done: DoneWhen): DoneView = when (done) {
    is DoneWhen.On -> DoneOnView(done.day.year, done.day.month.ordinal + 1, done.day.day)
    is DoneWhen.About -> DoneAboutView(epochSeconds(done.roughly))
}
