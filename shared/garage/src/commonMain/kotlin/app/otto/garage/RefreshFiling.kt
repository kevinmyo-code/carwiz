package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.Reading

internal sealed interface RefreshFiling {
    data object KeptOut : RefreshFiling

    data class Filed(val car: CarId) : RefreshFiling

    data object CodesNotRead : RefreshFiling

    data object NoCarTakesIt : RefreshFiling
}

internal fun Garage.refreshFiling(scan: Scan, onAdapter: CarOnAdapter, ask: RefreshAsk): Pair<Garage, RefreshFiling> {
    if ((onAdapter.mayBeGuests || selected is SelectedCar.AnotherCar) && !ownsVinOf(scan)) return this to RefreshFiling.KeptOut
    if (scan.reads.stored !is Reading.Read) return this to RefreshFiling.CodesNotRead
    val linked = onAdapter.garageCar()
    val owner = filingFor(scan.vin, refreshTarget(scan.vin, linked, ask))?.car?.id ?: return this to RefreshFiling.NoCarTakesIt
    return refresh(scan, linked, ask) to RefreshFiling.Filed(owner)
}
