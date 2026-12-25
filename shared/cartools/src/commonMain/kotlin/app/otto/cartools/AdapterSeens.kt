package app.otto.cartools

import app.otto.garage.AdapterPlace
import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.voice.AdapterReads
import app.otto.voice.AdapterSeen

fun adapterSeen(garage: Garage?, link: LinkState, place: AdapterPlace): AdapterSeen = when {
    link is LinkState.Connected -> AdapterSeen.ConnectedNow(link.adapter.name, reads(place))
    garage == null -> AdapterSeen.Unknown
    garage.adapters.isEmpty() -> AdapterSeen.Never
    else -> AdapterSeen.Before
}

internal fun reads(place: AdapterPlace): AdapterReads = when (place) {
    AdapterPlace.PickedCar -> AdapterReads.ThisCar
    AdapterPlace.CarWithoutVin -> AdapterReads.NoVin
    AdapterPlace.NotReadYet -> AdapterReads.NotReadYet
    AdapterPlace.NewCar -> AdapterReads.NewCar
    is AdapterPlace.GarageCar -> AdapterReads.GarageCar(place.car.name)
    AdapterPlace.GuestCar -> AdapterReads.GuestCar
    is AdapterPlace.UnknownCar -> unknownCar(place)
}

internal fun unknownCar(found: AdapterPlace.UnknownCar): AdapterReads.UnknownCar =
    AdapterReads.UnknownCar(found.readAs, found.likely?.name.takeUnless { found.mayBePicked }, found.mayBePicked)
