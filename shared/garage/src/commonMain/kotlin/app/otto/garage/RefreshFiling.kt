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
    if (!ownsVinOf(scan) && keepsOut(scan, onAdapter, ask)) return this to RefreshFiling.KeptOut
    if (scan.reads.stored !is Reading.Read) return this to RefreshFiling.CodesNotRead
    val linked = onAdapter.garageCar()
    val target = refreshTarget(scan.vin, linked, ask).takeUnless { onAdapter.linked is LinkedCar.Guest || it is FilingTarget.Selected && onAdapter.isLastReadGone(this) || it != null && !onAdapter.fits(scan, it.car) }
    val owner = filingFor(scan.vin, target)?.car?.id ?: return this to RefreshFiling.NoCarTakesIt
    return refresh(scan, linked, ask) to RefreshFiling.Filed(owner)
}

private fun Garage.keepsOut(scan: Scan, onAdapter: CarOnAdapter, ask: RefreshAsk): Boolean {
    val userMayClaimIt = ask is RefreshAsk.User && scan.vin != null
    return onAdapter.isCallOnGuest || selected is SelectedCar.AnotherCar || onAdapter.linked is LinkedCar.Guest && !userMayClaimIt
}
