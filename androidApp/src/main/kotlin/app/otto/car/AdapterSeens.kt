package app.otto.car

import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.voice.AdapterSeen

fun adapterSeen(garage: Garage?, link: LinkState): AdapterSeen = when {
    link is LinkState.Connected -> AdapterSeen.ConnectedNow(link.adapter.label)
    garage?.adapters.isNullOrEmpty() -> AdapterSeen.Never
    else -> AdapterSeen.Before
}
