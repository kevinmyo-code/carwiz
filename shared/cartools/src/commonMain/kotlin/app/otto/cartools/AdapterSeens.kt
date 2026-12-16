package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.voice.AdapterSeen

fun adapterSeen(garage: Garage?, link: LinkState): AdapterSeen = when {
    link is LinkState.Connected -> AdapterSeen.ConnectedNow(link.adapter.name)
    garage == null -> AdapterSeen.Unknown
    garage.adapters.isEmpty() -> AdapterSeen.Never
    else -> AdapterSeen.Before
}
