package app.otto.ios

import app.otto.garage.ClearEnd
import app.otto.garage.CodeClear
import app.otto.garage.LogbookRow
import app.otto.garage.SavedCar
import app.otto.garage.logbook
import app.otto.garage.scanHistory
import app.otto.model.DoneWhen
import app.otto.model.ServiceEntry
import app.otto.model.Units
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class CodeSightingView internal constructor(val code: String, val firstSeenSeconds: Double, val lastSeenSeconds: Double)

class ServiceEntryView internal constructor(val item: String, val done: DoneView, val distance: Int?, val symbol: String)

sealed class DoneView

class DoneOnView internal constructor(val year: Int, val month: Int, val day: Int) : DoneView()

class DoneAboutView internal constructor(val roughlySeconds: Double) : DoneView()

internal fun historyView(car: SavedCar): List<CodeSightingView> = car.scanHistory()?.codes.orEmpty().map {
    CodeSightingView(it.code.value, epochSeconds(it.firstSeen), epochSeconds(it.lastSeen))
}

internal fun maintenanceView(car: SavedCar, units: Units): List<ServiceEntryView> = car.logbook().map { row ->
    when (row) {
        is LogbookRow.Service -> entryView(row.entry, units)
        is LogbookRow.Clear -> clearView(row.clear, units)
    }
}

private fun entryView(entry: ServiceEntry, units: Units): ServiceEntryView =
    ServiceEntryView(entry.item.name, doneView(entry.done), entry.mileage?.let(units.distance::fromMiles), units.distance.symbol)

private fun clearView(clear: CodeClear, units: Units): ServiceEntryView =
    ServiceEntryView(clearKey(clear.end), doneView(DoneWhen.On(clear.at.toLocalDateTime(TimeZone.currentSystemDefault()).date)), clear.miles?.let(units.distance::fromMiles), units.distance.symbol)

private fun clearKey(end: ClearEnd): String = when (end) {
    ClearEnd.Cleared -> "CodesCleared"
    is ClearEnd.CameBack -> "CodesCameBack"
    ClearEnd.Unconfirmed -> "ClearUnconfirmed"
}

private fun doneView(done: DoneWhen): DoneView = when (done) {
    is DoneWhen.On -> DoneOnView(done.day.year, done.day.month.ordinal + 1, done.day.day)
    is DoneWhen.About -> DoneAboutView(epochSeconds(done.roughly))
}
