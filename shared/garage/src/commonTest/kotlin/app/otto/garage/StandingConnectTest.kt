package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals

class StandingConnectTest {
    private class FakeCentral : StandingRadio {
        val pending = mutableSetOf<String>()
        val calls = mutableListOf<String>()

        override fun connect(address: String) {
            pending += address
            calls += "connect $address"
        }

        override fun cancel(address: String) {
            pending -= address
            calls += "cancel $address"
        }
    }

    private val central = FakeCentral()
    private val attempts = mutableSetOf<String>()
    private val arrivals = mutableListOf<String>()
    private val standing = StandingConnect(central, attempts::contains, arrivals::add)

    private fun standingForTheDongle() {
        standing.powered(true)
        standing.standFor(setOf(DONGLE))
    }

    private fun attemptThatEnds(inReach: Boolean) {
        attempts += DONGLE
        central.pending -= DONGLE
        attempts -= DONGLE
        standing.attemptEnded(DONGLE, inReach)
    }

    @Test
    fun aHeldAdapterIsWaitedForAndItsArrivalIsTold() {
        standingForTheDongle()
        assertEquals(setOf(DONGLE), central.pending)
        assertEquals(emptyList(), arrivals)
        standing.connected(DONGLE)
        assertEquals(listOf(DONGLE), arrivals)
    }

    @Test
    fun aFailedAttemptThatCancelledTheConnectIsFollowedByANewOne() {
        standingForTheDongle()
        repeat(5) {
            attemptThatEnds(inReach = false)
            assertEquals(setOf(DONGLE), central.pending)
        }
        standing.connected(DONGLE)
        assertEquals(listOf(DONGLE), arrivals)
    }

    @Test
    fun theLinksOwnAttemptTakesTheConnectionAndNoArrivalIsTold() {
        standingForTheDongle()
        attempts += DONGLE
        standing.connected(DONGLE)
        assertEquals(emptyList(), arrivals)
    }

    @Test
    fun anAdapterThatDropsOffTheLinkIsWaitedForAgain() {
        standingForTheDongle()
        attempts += DONGLE
        standing.connected(DONGLE)
        central.calls.clear()
        standing.disconnected(DONGLE)
        assertEquals(emptyList(), central.calls)
        attempts -= DONGLE
        standing.attemptEnded(DONGLE, inReach = false)
        assertEquals(listOf("connect $DONGLE"), central.calls)
    }

    @Test
    fun aReleasedAdapterIsNotLeftConnected() {
        standingForTheDongle()
        standing.connected(DONGLE)
        standing.standFor(emptySet())
        assertEquals("cancel $DONGLE", central.calls.last())
        assertEquals(emptySet(), central.pending)
    }

    @Test
    fun anotherAdapterReplacesTheOneWaitedFor() {
        standingForTheDongle()
        standing.standFor(setOf(OTHER))
        assertEquals(setOf(OTHER), central.pending)
    }

    @Test
    fun aReleaseLeavesARunningAttemptToCloseItsOwnConnection() {
        standingForTheDongle()
        attempts += DONGLE
        central.calls.clear()
        standing.standFor(emptySet())
        assertEquals(emptyList(), central.calls)
        attempts -= DONGLE
        standing.attemptEnded(DONGLE, inReach = true)
        assertEquals(emptyList(), central.calls)
    }

    @Test
    fun nothingIsAskedOfARadioThatIsOffAndTheConnectReturnsWithThePower() {
        standing.standFor(setOf(DONGLE))
        assertEquals(emptyList(), central.calls)
        standing.powered(true)
        assertEquals(listOf("connect $DONGLE"), central.calls)
        standing.powered(false)
        standing.powered(true)
        assertEquals(listOf("connect $DONGLE", "connect $DONGLE"), central.calls)
    }

    @Test
    fun anAdapterInReachThatKeepsFailingIsNotToldAgainUntilItLeavesAndComesBack() {
        standingForTheDongle()
        standing.connected(DONGLE)
        repeat(6) {
            attemptThatEnds(inReach = true)
            standing.connected(DONGLE)
        }
        assertEquals(3, arrivals.size)
        standing.disconnected(DONGLE)
        assertEquals(setOf(DONGLE), central.pending)
        standing.connected(DONGLE)
        assertEquals(4, arrivals.size)
    }

    @Test
    fun aConnectThatKeepsBeingRefusedStopsUntilThePowerReturns() {
        standingForTheDongle()
        repeat(6) { standing.refused(DONGLE) }
        assertEquals(3, central.calls.size)
        standing.powered(false)
        standing.powered(true)
        assertEquals(4, central.calls.size)
    }

    @Test
    fun aConnectionRestoredBeforeTheHoldIsReadIsKeptForIt() {
        standing.restored(DONGLE)
        standing.powered(true)
        standing.connected(DONGLE)
        assertEquals(emptyList(), central.calls)
        standing.standFor(setOf(DONGLE))
        assertEquals(emptyList(), central.calls)
    }

    @Test
    fun aRestoredConnectionThatTheLinkDoesNotHoldIsCancelled() {
        standing.restored(DONGLE)
        standing.powered(true)
        standing.standFor(emptySet())
        assertEquals(listOf("cancel $DONGLE"), central.calls)
    }

    @Test
    fun aConnectionNobodyAskedForIsCancelled() {
        standing.powered(true)
        standing.connected(DONGLE)
        assertEquals(listOf("cancel $DONGLE"), central.calls)
        assertEquals(emptyList(), arrivals)
    }

    @Test
    fun twoAdaptersAreWaitedForAndEachArrivalIsTold() {
        standing.powered(true)
        standing.standFor(setOf(DONGLE, OTHER))
        assertEquals(setOf(DONGLE, OTHER), central.pending)
        standing.connected(OTHER)
        assertEquals(listOf(OTHER), arrivals)
        standing.standFor(setOf(OTHER))
        assertEquals("cancel $DONGLE", central.calls.last())
    }

    private companion object {
        const val DONGLE = "6F1B2C3D-0000-4E5F-8A9B-0C1D2E3F4A5B"
        const val OTHER = "9A8B7C6D-1111-4E5F-8A9B-0C1D2E3F4A5B"
    }
}
