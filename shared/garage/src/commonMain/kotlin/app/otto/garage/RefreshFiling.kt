package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.Reading

internal sealed interface RefreshFiling {
    data object KeptOut : RefreshFiling

    data class Filed(val car: CarId) : RefreshFiling

    data object CodesNotRead : RefreshFiling

    data object NoCarTakesIt : RefreshFiling
}

internal fun Garage.keepsRefreshOut(scan: Scan, linked: LinkedCar): Boolean =
    (linked == LinkedCar.Guest || selected is SelectedCar.AnotherCar) && !ownsVinOf(scan)

internal fun Garage.refreshFiling(scan: Scan, linked: LinkedCar): Pair<Garage, RefreshFiling> {
    if (keepsRefreshOut(scan, linked)) return this to RefreshFiling.KeptOut
    if (scan.reads.stored !is Reading.Read) return this to RefreshFiling.CodesNotRead
    val vin = (scan.reads.vin as? Reading.Read)?.value
    val owner = filingFor(vin, refreshTarget(vin, linked.own))?.car?.id ?: return this to RefreshFiling.NoCarTakesIt
    return refresh(scan, linked.own) to RefreshFiling.Filed(owner)
}
