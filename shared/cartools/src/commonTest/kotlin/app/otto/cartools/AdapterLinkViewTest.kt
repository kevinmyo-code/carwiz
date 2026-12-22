package app.otto.cartools

import app.otto.garage.LinkDrop
import app.otto.garage.LinkDrops
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.garage.ScanProblem
import app.otto.obd.LinkEnd
import app.otto.voice.LinkBreak
import app.otto.voice.LinkBreakCause
import app.otto.voice.LinkFailure
import app.otto.voice.LinkNow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class AdapterLinkViewTest {
    private val adapter = NearbyAdapter("00:11", "V-LINK")
    private val noon = Instant.parse("2026-12-22T12:00:00Z")

    @Test
    fun aStoppedLinkKeepsItsReason() {
        assertEquals(LinkNow.Stopped(LinkFailure.BluetoothOff), adapterLinkSeen(LinkState.Lost(adapter, ScanProblem.BluetoothOff), emptyList()).now)
    }

    @Test
    fun aSleepingLinkGaveUpForNow() {
        assertEquals(LinkNow.GaveUpForNow, adapterLinkSeen(LinkState.Asleep(adapter), emptyList()).now)
    }

    @Test
    fun aDropKeepsItsCauseItsNextTryAndWhenItCameBack() {
        val drop = LinkDrop(noon, LinkEnd.AdapterStoppedAnswering, ScanProblem.AdapterSilent, noon + 2.minutes)
        assertEquals(
            listOf(LinkBreak(noon, LinkBreakCause.AdapterStoppedAnswering, LinkFailure.AdapterSilent, noon + 2.minutes)),
            adapterLinkSeen(LinkState.Connected(adapter), listOf(drop)).breaks,
        )
    }

    @Test
    fun aFullListMayHaveForgottenOlderDrops() {
        val drops = List(LinkDrops.KEPT) { LinkDrop(noon + it.minutes, LinkEnd.BluetoothBroke) }
        assertTrue(adapterLinkSeen(LinkState.Connected(adapter), drops).olderForgotten)
        assertFalse(adapterLinkSeen(LinkState.Connected(adapter), drops.drop(1)).olderForgotten)
    }
}
