package app.otto.ios

import app.otto.garage.MaintenanceSummary
import app.otto.garage.entryName
import app.otto.garage.fixProblems
import app.otto.garage.intervalForms
import app.otto.garage.mileageText
import app.otto.garage.SavedCar
import app.otto.garage.mostUrgentFirst
import app.otto.garage.serviceDue
import app.otto.garage.shown
import app.otto.garage.summary
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.RoughSpan
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.voice.OttoVoice
import kotlin.time.Instant

class ServiceEntryView internal constructor(
    val work: WorkView,
    val done: DoneView,
    val distance: Int?,
    val symbol: String,
    val stored: StoredEntryView?,
    val costCents: Long?,
    val doneBy: String?,
    val note: String?,
)

class StoredEntryView internal constructor(internal val entry: ServiceEntry) {
    val name: String get() = entry.entryName.value
    val addedOnCall: Boolean get() = entry.source == EntrySource.Call
}

class MaintenanceView internal constructor(
    val log: List<ServiceEntryView>,
    val logbook: LogbookView,
    val due: List<ServiceDueView>,
    val noRecord: List<String>,
    val summary: MaintenanceSummaryView,
    val intervals: List<IntervalFields>,
    val mileageNow: String,
    val fixProblems: List<FixProblemView>,
)

class FixProblemView internal constructor(val code: String, val shown: String, val kinds: List<FixKindView>)

class FixKindView internal constructor(val wire: String, val shown: String)

sealed class MaintenanceSummaryView

object NoRecordsView : MaintenanceSummaryView()

class LoggedSummaryView internal constructor(val overdue: Int, val dueSoon: Int, val next: ServiceDueView) : MaintenanceSummaryView()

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

object MilesNotKnownStateView : DueStateView()

internal fun maintenanceView(car: SavedCar, units: Units, now: Instant): MaintenanceView {
    val due = car.serviceDue(now)
    return MaintenanceView(
        log = car.maintenance.newestFirst().map { entryView(it, units, StoredEntryView(it)) },
        logbook = logbookView(car, units, now),
        due = due.mostUrgentFirst().mapNotNull { dueView(it, units) },
        noRecord = due.filterIsInstance<ServiceDue.NoHistory>().map { it.item.name },
        summary = summaryView(due.summary(), units),
        intervals = intervalFields(car.maintenance.intervalForms(units)),
        mileageNow = mileageText(car.odometers.current?.miles, units),
        fixProblems = car.fixProblems().map { problem -> FixProblemView(problem.code.value, problem.shown, problem.kinds.map { FixKindView(it.wire, it.shown) }) },
    )
}

private fun summaryView(summary: MaintenanceSummary, units: Units): MaintenanceSummaryView = when (summary) {
    MaintenanceSummary.NoRecords -> NoRecordsView
    is MaintenanceSummary.Logged -> LoggedSummaryView(summary.overdue, summary.dueSoon, checkNotNull(dueView(summary.next, units)) { "the next service has a record" })
}

private const val TYRE_ROTATION = "TyreRotation"

internal fun serviceKey(item: ServiceItem, voice: OttoVoice): String =
    if (item == ServiceItem.TireRotation && voice == OttoVoice.Singaporean) TYRE_ROTATION else item.name

internal fun dueView(due: ServiceDue, units: Units, voice: OttoVoice = OttoVoice.Standard): ServiceDueView? = when (due) {
    is ServiceDue.Overdue -> dueView(due.item, OverdueStateView, due.milesOver, due.daysOver, units, voice)
    is ServiceDue.DueSoon -> dueView(due.item, DueSoonStateView, due.milesLeft, due.daysLeft, units, voice)
    is ServiceDue.NotDue -> dueView(due.item, NotDueStateView, due.milesLeft, due.daysLeft, units, voice)
    is ServiceDue.MilesNotKnown -> dueView(due.item, MilesNotKnownStateView, null, null, units, voice)
    is ServiceDue.NoHistory -> null
}

private fun dueView(item: ServiceItem, state: DueStateView, miles: Miles?, days: Int?, units: Units, voice: OttoVoice): ServiceDueView {
    val span = days?.let(RoughSpan::of)
    return ServiceDueView(serviceKey(item, voice), state, miles?.let(units.distance::fromMiles), units.distance.symbol, (span as? RoughSpan.Days)?.count, (span as? RoughSpan.Months)?.count)
}

internal fun entryView(entry: ServiceEntry, units: Units, stored: StoredEntryView? = null, voice: OttoVoice = OttoVoice.Standard): ServiceEntryView = ServiceEntryView(
    workView(entry.work, voice),
    doneView(entry.done),
    entry.mileage?.let(units.distance::fromMiles),
    units.distance.symbol,
    stored,
    entry.details.cost?.cents,
    entry.details.doneBy?.text,
    entry.details.note?.text,
)

internal fun workView(work: ServiceWork, voice: OttoVoice = OttoVoice.Standard): WorkView = when (work) {
    is ServiceWork.Listed -> ListedWorkView(serviceKey(work.item, voice))
    is ServiceWork.Described -> DescribedWorkView(work.text)
}

internal fun doneView(done: DoneWhen): DoneView = when (done) {
    is DoneWhen.On -> DoneOnView(done.day.year, done.day.month.ordinal + 1, done.day.day)
    is DoneWhen.About -> DoneAboutView(epochSeconds(done.roughly))
}
