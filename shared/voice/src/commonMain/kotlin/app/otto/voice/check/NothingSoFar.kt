package app.otto.voice.check

import app.otto.voice.GuestReason

enum class NothingSoFar { ReadBuying, ReadHelping, PartlyRead, VinOnly, PartlyVin }

fun CheckHeadline.NothingFound.soFar(reason: GuestReason): NothingSoFar = when {
    carRead && complete -> if (reason == GuestReason.Buying) NothingSoFar.ReadBuying else NothingSoFar.ReadHelping
    carRead -> NothingSoFar.PartlyRead
    complete -> NothingSoFar.VinOnly
    else -> NothingSoFar.PartlyVin
}
