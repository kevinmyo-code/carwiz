package app.otto.garage

internal enum class RefreshFiling { KeptOut, Filed, NoCarHasItsVin }

internal fun Garage.keepsRefreshOut(scan: Scan, linked: LinkedCar): Boolean =
    (linked == LinkedCar.Guest || selected is SelectedCar.AnotherCar) && !ownsVinOf(scan)

internal fun Garage.refreshFiling(scan: Scan, linked: LinkedCar, firstScanDecode: VinDecode?): Pair<Garage, RefreshFiling> {
    if (keepsRefreshOut(scan, linked)) return this to RefreshFiling.KeptOut
    val after = refresh(scan, linked.own, firstScanDecode)
    return after to if (after.hasNoCarWithVinOf(scan)) RefreshFiling.NoCarHasItsVin else RefreshFiling.Filed
}
