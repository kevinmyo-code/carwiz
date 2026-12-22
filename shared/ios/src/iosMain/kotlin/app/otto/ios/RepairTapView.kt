package app.otto.ios

import app.otto.garage.RepairTap
import app.otto.garage.SavedCar
import app.otto.garage.repairToTap
import app.otto.model.RepairWork
import kotlin.time.Instant

class RepairTapView internal constructor(internal val tap: RepairTap) {
    val repair: String get() = tap.kind.said
    val work: RepairWork get() = tap.kind.work
    val about: String get() = tap.about
    val hasCodes: Boolean get() = tap.diagnosis.codes.isNotEmpty()
}

internal fun repairTapView(car: SavedCar, now: Instant): RepairTapView? = car.repairToTap(now)?.let(::RepairTapView)
