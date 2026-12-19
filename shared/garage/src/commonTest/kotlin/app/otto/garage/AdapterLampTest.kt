package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals

class AdapterLampTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")

    @Test
    fun eachLinkStateLightsTheLampItMeans() {
        val lamps = mapOf(
            LinkState.Idle to AdapterLamp.NoAdapter,
            LinkState.Connecting(obdLink) to AdapterLamp.Waiting,
            LinkState.Reconnecting(obdLink, attempt = 1) to AdapterLamp.Waiting,
            LinkState.Paused(obdLink) to AdapterLamp.Waiting,
            LinkState.Connected(obdLink) to AdapterLamp.Connected,
            LinkState.Asleep(obdLink) to AdapterLamp.Stopped,
            LinkState.Lost(obdLink, ScanProblem.NotAllowed) to AdapterLamp.Stopped,
        )
        assertEquals(lamps, lamps.keys.associateWith { it.lamp })
    }
}
