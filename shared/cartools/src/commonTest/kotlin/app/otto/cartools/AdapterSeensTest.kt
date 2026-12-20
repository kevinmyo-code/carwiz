package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.RefreshRead
import app.otto.garage.ScanProblem
import app.otto.obd.AdapterProfile
import app.otto.voice.AdapterReads
import app.otto.voice.AdapterSeen
import kotlin.test.Test
import kotlin.test.assertEquals

class AdapterSeensTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val unnamed = NearbyAdapter("00:22", null)
    private val remembered = Garage(adapters = mapOf("00:11" to AdapterProfile(identity = "STN2255", stnIdentity = null, replies = emptyMap())))

    @Test
    fun anEmptyAdapterListWithNoLinkMeansNoAdapterHasEverConnected() {
        assertEquals(AdapterSeen.Never, adapterSeen(Garage(), LinkState.Idle, RefreshRead.OwnCar))
    }

    @Test
    fun aGarageNotLoadedYetIsNotKnownRatherThanNever() {
        assertEquals(AdapterSeen.Unknown, adapterSeen(null, LinkState.Idle, RefreshRead.OwnCar))
    }

    @Test
    fun aRememberedAdapterThatIsNotConnectedNowMeansOneConnectedBefore() {
        listOf(LinkState.Idle, LinkState.Connecting(obdLink), LinkState.Reconnecting(obdLink, 2), LinkState.Paused(obdLink), LinkState.Lost(obdLink, ScanProblem.LinkLost))
            .forEach { assertEquals(AdapterSeen.Before, adapterSeen(remembered, it, RefreshRead.OwnCar), "$it") }
    }

    @Test
    fun aConnectedLinkNamesTheAdapter() {
        assertEquals(AdapterSeen.ConnectedNow("OBDLink CX"), adapterSeen(remembered, LinkState.Connected(obdLink), RefreshRead.OwnCar))
        assertEquals(AdapterSeen.ConnectedNow(null), adapterSeen(Garage(), LinkState.Connected(unnamed), RefreshRead.OwnCar))
    }

    @Test
    fun aConnectedAdapterThatReadAnotherCarsVinSaysSo() {
        assertEquals(AdapterSeen.ConnectedNow("OBDLink CX", AdapterReads.AnotherCar), adapterSeen(remembered, LinkState.Connected(obdLink), RefreshRead.OtherCar))
    }
}
