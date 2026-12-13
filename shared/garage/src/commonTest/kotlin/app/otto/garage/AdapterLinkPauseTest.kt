package app.otto.garage

import app.otto.obd.DebugLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class AdapterLinkPauseTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val allowed = MutableStateFlow(true)

    @Test
    fun aPickedAdapterThatWorkedKeepsRetryingAfterAPauseInsteadOfBeingForgotten() = runTest {
        val (radio, link) = openLink(DebugLog.Off, allowed)
        link.scan(obdLink, known = null)
        allowed.value = false
        testScheduler.runCurrent()
        assertEquals(LinkState.Paused(obdLink), link.state.value)
        radio.refuse = ScanProblem.CouldNotConnect
        allowed.value = true
        testScheduler.runCurrent()
        assertEquals(LinkState.Reconnecting(obdLink, attempt = 1), link.state.value)
        assertEquals(obdLink, link.held.first())
    }

    @Test
    fun aScanAskedWhileTheLinkIsPausedFailsAsPausedNotAsADroppedLink() = runTest {
        allowed.value = false
        val (_, link) = openLink(DebugLog.Off, allowed)
        assertEquals(Connection.Failed(ScanProblem.Paused), link.scan(obdLink, known = null))
    }
}

