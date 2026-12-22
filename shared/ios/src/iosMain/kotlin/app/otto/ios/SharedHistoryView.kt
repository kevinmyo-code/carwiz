package app.otto.ios

import app.otto.garage.HistoryShare
import app.otto.garage.LogbookFilter
import app.otto.garage.SavedCar
import app.otto.garage.SavedScans
import app.otto.garage.SharedVin
import app.otto.garage.sharedHistory
import app.otto.model.Units
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class SharedHistoryView internal constructor(
    val vin: SharedVinView,
    val odometer: SharedOdometerView?,
    val scans: SavedScansView?,
    val health: HealthTimelineView?,
    val table: LogbookTableView,
    val leftOut: List<String>,
    val fromEarlierOwnerSeconds: Double?,
)

sealed class SharedVinView

class VinShownView internal constructor(val vin: String, val readFromCar: Boolean) : SharedVinView()

object VinHiddenView : SharedVinView()

object VinMissingView : SharedVinView()

class SavedScansView internal constructor(val count: Int, val firstSeconds: Double)

internal fun sharedHistoryView(car: SavedCar, share: HistoryShare, units: Units, now: Instant): SharedHistoryView {
    val shared = car.sharedHistory(share, now, TimeZone.currentSystemDefault())
    return SharedHistoryView(
        vin = vinView(car, shared.vin),
        odometer = shared.odometer?.let { odometerView(it, units) },
        scans = shared.scans?.let(::scansView),
        health = shared.health?.let { timelineView(it, car.details.make) },
        table = logbookTableView(shared.rows, LogbookFilter.All, units, now) { null },
        leftOut = shared.leftOut.sorted().map { it.name },
        fromEarlierOwnerSeconds = shared.fromEarlierOwner?.let(::epochSeconds),
    )
}

private fun vinView(car: SavedCar, shared: SharedVin?): SharedVinView = when {
    shared != null -> VinShownView(shared.vin.value, shared.readFromCar)
    car.vin == null -> VinMissingView
    else -> VinHiddenView
}

private fun scansView(scans: SavedScans) = SavedScansView(scans.count, epochSeconds(scans.first))
