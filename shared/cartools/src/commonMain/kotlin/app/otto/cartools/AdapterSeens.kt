package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.RefreshRead
import app.otto.voice.AdapterReads
import app.otto.voice.AdapterSeen

fun adapterSeen(garage: Garage?, link: LinkState, read: RefreshRead): AdapterSeen = when {
    link is LinkState.Connected -> AdapterSeen.ConnectedNow(link.adapter.name, read.reads())
    garage == null -> AdapterSeen.Unknown
    garage.adapters.isEmpty() -> AdapterSeen.Never
    else -> AdapterSeen.Before
}

private fun RefreshRead.reads(): AdapterReads = when (this) {
    RefreshRead.OwnCar -> AdapterReads.ThisCar
    RefreshRead.OtherCar -> AdapterReads.AnotherCar
    RefreshRead.VinNotRead -> AdapterReads.NoVin
}
