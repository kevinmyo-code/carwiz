package app.otto.ble

import android.content.IntentSender
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class HeldDongleCompanionTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val vgate = NearbyAdapter("00:22", "Vgate iCar")
    private val kept = mutableListOf<String?>()
    private val link = MutableSharedFlow<LinkState>()
    private val companion = object : DongleCompanion {
        override fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit) = error("the link asks for no dongle")

        override fun keepOnly(address: String?) {
            kept += address
        }
    }

    private suspend fun TestScope.linkGoes(vararg states: LinkState) {
        backgroundScope.launch { companion.keepOnlyTheHeldDongle(link) }
        runCurrent()
        states.forEach { link.emit(it) }
        runCurrent()
    }

    @Test
    fun aHeldDongleIsKeptUntilTheUserLetsItGo() = runTest {
        linkGoes(LinkState.Paused(obdLink), LinkState.Connecting(obdLink), LinkState.Connected(obdLink), LinkState.Reconnecting(obdLink, 1), LinkState.Asleep(obdLink), LinkState.Idle)
        assertEquals(listOf("00:11", null), kept)
    }

    @Test
    fun anotherPickKeepsOnlyTheNewDongle() = runTest {
        linkGoes(LinkState.Connected(obdLink), LinkState.Connecting(vgate))
        assertEquals(listOf<String?>("00:11", "00:22"), kept)
    }

    @Test
    fun aDongleThatDidNotConnectStaysAllowedForTheNextTry() = runTest {
        linkGoes(LinkState.Idle, LinkState.Connecting(obdLink), LinkState.Lost(obdLink, ScanProblem.AdapterSilent), LinkState.Connecting(obdLink))
        assertEquals(listOf(null, "00:11"), kept)
    }

    @Test
    fun aStartWithNoSavedDongleLetsAnOldOneGo() = runTest {
        linkGoes(LinkState.Idle)
        assertEquals(listOf<String?>(null), kept)
    }
}
