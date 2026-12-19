package app.otto.ios

import app.otto.garage.LogbookFilter
import app.otto.garage.LogbookShare
import app.otto.garage.SavedCar
import app.otto.garage.sharedLogbook
import app.otto.model.Units
import kotlin.time.Instant

class SharedLogbookView internal constructor(val vin: String?, val distance: Int?, val entries: Int, val table: LogbookTableView)

internal fun sharedLogbookView(car: SavedCar, share: LogbookShare, units: Units, now: Instant): SharedLogbookView {
    val shared = car.sharedLogbook(share)
    return SharedLogbookView(
        vin = shared.vin?.value,
        distance = shared.miles?.let(units.distance::fromMiles),
        entries = shared.entries,
        table = logbookTableView(shared.rows, LogbookFilter.All, units, now) { null },
    )
}
