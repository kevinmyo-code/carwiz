package app.otto.ble

import android.content.IntentSender
import app.otto.garage.NearbyAdapter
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
    private val kept = mutableListOf<Set<String>>()
    private val link = MutableSharedFlow<List<NearbyAdapter>>()
    private val companion = object : DongleCompanion {
        override fun ask(address: String, onAsk: (IntentSender) -> Unit, onSkip: () -> Unit) = error("the link asks for no dongle")

        override fun keepOnly(addresses: Set<String>) {
            kept += addresses
        }
    }

    private suspend fun TestScope.linkGoes(vararg uses: List<NearbyAdapter>) {
        backgroundScope.launch { companion.keepOnlyTheUsedDongles(link) }
        runCurrent()
        uses.forEach { link.emit(it) }
        runCurrent()
    }

    @Test
    fun theDonglesInUseAreKeptUntilTheUserLetsThemGo() = runTest {
        linkGoes(listOf(obdLink), listOf(obdLink), emptyList())
        assertEquals(listOf(setOf("00:11"), emptySet()), kept)
    }

    @Test
    fun aSecondDongleIsKeptBesideTheFirst() = runTest {
        linkGoes(listOf(obdLink), listOf(vgate, obdLink), listOf(obdLink, vgate))
        assertEquals(listOf(setOf("00:11"), setOf("00:11", "00:22")), kept)
    }

    @Test
    fun aStartWithNoSavedDongleLetsAnOldOneGo() = runTest {
        linkGoes(emptyList())
        assertEquals(listOf(emptySet()), kept)
    }
}
