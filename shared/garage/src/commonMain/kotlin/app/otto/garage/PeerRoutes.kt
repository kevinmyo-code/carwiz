package app.otto.garage

class PeerRoutes<P : Any>(private val tellConnected: (P, Boolean) -> Unit, private val tellDropped: (P) -> Unit) {
    private val routes = mutableMapOf<String, Route<P>>()

    fun attach(address: String, peer: P) {
        routes[address] = Route(peer)
    }

    fun detach(address: String, peer: P) {
        if (routes[address]?.peer === peer) routes.remove(address)
    }

    fun connected(address: String) {
        val route = routes[address] ?: return
        route.up = true
        tellConnected(route.peer, true)
    }

    fun refused(address: String) {
        val route = routes[address] ?: return
        if (!route.up) tellConnected(route.peer, false)
    }

    fun disconnected(address: String) {
        val route = routes[address] ?: return
        if (route.up) tellDropped(route.peer)
    }

    fun dropAll() {
        routes.values.toList().forEach { tellDropped(it.peer) }
    }

    private class Route<P>(val peer: P) {
        var up = false
    }
}
