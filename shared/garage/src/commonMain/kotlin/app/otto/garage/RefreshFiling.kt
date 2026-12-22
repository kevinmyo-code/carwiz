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

internal fun Garage.refreshFiling(scan: Scan, linked: LinkedCar, ask: RefreshAsk): Pair<Garage, RefreshFiling> {
    if (keepsRefreshOut(scan, linked)) return this to RefreshFiling.KeptOut
    if (scan.reads.stored !is Reading.Read) return this to RefreshFiling.CodesNotRead
    val vin = (scan.reads.vin as? Reading.Read)?.value
    val lastRead = carOnLink(linked, vin)
    val owner = filingFor(vin, refreshTarget(vin, lastRead))?.car?.id ?: return this to RefreshFiling.NoCarTakesIt
    return refresh(scan, lastRead, ask) to RefreshFiling.Filed(owner)
}

enum class RefreshRead { OwnCar, OtherCar, VinNotRead }

internal fun Garage.refreshRead(scan: Scan, filing: RefreshFiling): RefreshRead? {
    val vinRead = scan.reads.vin is Reading.Read
    return when {
        filing == RefreshFiling.KeptOut || filing == RefreshFiling.CodesNotRead -> null
        vinRead && filing == RefreshFiling.NoCarTakesIt -> RefreshRead.OtherCar
        !vinRead && ownCar?.let(::car)?.vin != null -> RefreshRead.VinNotRead
        else -> RefreshRead.OwnCar
    }
}
