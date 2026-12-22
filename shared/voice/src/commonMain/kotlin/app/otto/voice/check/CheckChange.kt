package app.otto.voice.check

import app.otto.model.CarDetails
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.GuestVin
import app.otto.voice.VehicleKey

internal val CarCheck.guestTold: GuestCar
    get() = when (this) {
        is CarCheck.Asking -> if (reasonSaid) GuestCar(CarDetails.None, reason) else GuestCar.NoDetails
        is CarCheck.Known -> guest
    }

internal val CarCheck.guestChecked: GuestCar
    get() = when (this) {
        is CarCheck.Asking -> GuestCar(CarDetails.None, reason)
        is CarCheck.Known -> guest
    }

internal fun CarCheck.newTurn(guest: GuestCar): CarCheck = CarCheck.Asking(turn + 1).holding(guest)

internal fun CarCheck.learned(guest: GuestCar): CarCheck {
    val sameVin = guest.given == guestTold.given
    val sameScan = guest.scan == guestTold.scan
    val goesOn = sameScan && (sameVin || step == CheckStep.Reading)
    return holding(guest, entry.takeIf { sameVin && sameScan }, if (goesOn) step else CheckStep.Waiting)
}

internal fun CarCheck.lookedUp(found: GuestVin.LookedUp): CarCheck {
    val before = guestChecked
    val carsOwn = before.scan?.takeIf { before.given == null && it.vin?.vin == found.vin }
    return holding(if (carsOwn != null) before.copy(scan = carsOwn.copy(vin = found)) else before.copy(given = found))
}

internal fun CarCheck.holding(guest: GuestCar, entry: VinEntry? = null, step: CheckStep = CheckStep.Waiting): CarCheck {
    if (!guest.holdsACar) {
        val said = guest.reason != GuestReason.Other
        return CarCheck.Asking(turn, if (said) guest.reason else GuestReason.Buying, said, entry ?: VinEntry(), step)
    }
    val model = (this as? CarCheck.Known)?.model ?: ModelRecord.CarUnknown
    val hasVin = guest.given != null || guest.scan?.vin != null
    return CarCheck.Known(turn, guest, model.about(VehicleKey.of(guest.details)), if (hasVin) entry else entry ?: VinEntry(), step)
}

internal fun CarCheck.typing(entry: VinEntry): CarCheck = when (this) {
    is CarCheck.Asking -> copy(entry = entry)
    is CarCheck.Known -> copy(entry = entry)
}

internal fun CarCheck.doing(step: CheckStep): CarCheck = when (this) {
    is CarCheck.Asking -> copy(step = step)
    is CarCheck.Known -> copy(step = step)
}
