package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals

class PeerRoutesTest {
    private class Heard {
        val events = mutableListOf<String>()

        fun connected(yes: Boolean) {
            events += if (yes) "connected" else "refused"
        }

        fun dropped() {
            events += "dropped"
        }
    }

    @Test
    fun aLateDisconnectForAClosedPeerLeavesTheNextPeerOnTheSameAddress() {
        val routes = PeerRoutes<Heard>(Heard::connected, Heard::dropped)
        val first = Heard()
        val next = Heard()
        routes.attach(ADDRESS, first)
        routes.connected(ADDRESS)
        routes.detach(ADDRESS, first)
        routes.attach(ADDRESS, next)
        routes.disconnected(ADDRESS)
        routes.connected(ADDRESS)
        assertEquals(listOf("connected"), first.events)
        assertEquals(listOf("connected"), next.events)
    }

    @Test
    fun aDisconnectAfterTheConnectDropsThePeer() {
        val routes = PeerRoutes<Heard>(Heard::connected, Heard::dropped)
        val peer = Heard()
        routes.attach(ADDRESS, peer)
        routes.connected(ADDRESS)
        routes.disconnected(ADDRESS)
        assertEquals(listOf("connected", "dropped"), peer.events)
    }

    @Test
    fun aRefusalReachesOnlyAPeerStillConnecting() {
        val routes = PeerRoutes<Heard>(Heard::connected, Heard::dropped)
        val waiting = Heard()
        routes.attach(ADDRESS, waiting)
        routes.refused(ADDRESS)
        val up = Heard()
        routes.attach(OTHER, up)
        routes.connected(OTHER)
        routes.refused(OTHER)
        assertEquals(listOf("refused"), waiting.events)
        assertEquals(listOf("connected"), up.events)
    }

    @Test
    fun aDetachedPeerHearsNothing() {
        val routes = PeerRoutes<Heard>(Heard::connected, Heard::dropped)
        val peer = Heard()
        routes.attach(ADDRESS, peer)
        routes.detach(ADDRESS, peer)
        routes.connected(ADDRESS)
        routes.dropAll()
        assertEquals(emptyList(), peer.events)
    }

    @Test
    fun theRadioGoingOffDropsEveryAttachedPeer() {
        val routes = PeerRoutes<Heard>(Heard::connected, Heard::dropped)
        val connecting = Heard()
        val up = Heard()
        routes.attach(ADDRESS, connecting)
        routes.attach(OTHER, up)
        routes.connected(OTHER)
        routes.dropAll()
        assertEquals(listOf("dropped"), connecting.events)
        assertEquals(listOf("connected", "dropped"), up.events)
    }

    @Test
    fun aPeerLeavesInReachOnlyWhenItsConnectionWasStillUp() {
        val routes = PeerRoutes<Heard>(Heard::connected, Heard::dropped)
        val waiting = Heard()
        routes.attach(ADDRESS, waiting)
        assertEquals(false, routes.detach(ADDRESS, waiting))
        val up = Heard()
        routes.attach(ADDRESS, up)
        routes.connected(ADDRESS)
        assertEquals(true, routes.holds(ADDRESS))
        assertEquals(true, routes.detach(ADDRESS, up))
        assertEquals(false, routes.holds(ADDRESS))
        val dropped = Heard()
        routes.attach(ADDRESS, dropped)
        routes.connected(ADDRESS)
        routes.disconnected(ADDRESS)
        assertEquals(false, routes.detach(ADDRESS, dropped))
    }

    private companion object {
        const val ADDRESS = "6F1B2C3D-0000-4E5F-8A9B-0C1D2E3F4A5B"
        const val OTHER = "9A8B7C6D-1111-4E5F-8A9B-0C1D2E3F4A5B"
    }
}
