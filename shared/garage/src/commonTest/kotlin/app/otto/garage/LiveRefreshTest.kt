package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LiveRefreshTest {
    private val obdLink = NearbyAdapter("00:11", "OBDLink CX")
    private val link = MutableStateFlow<LinkState>(LinkState.Connecting(obdLink))
    private val refreshedAtMinute = mutableListOf<Long>()
    private val awake = MutableStateFlow(false)
    private val hearsUnreadCar = MutableStateFlow(false)
    private var car = CarAnswered.Yes

    private fun TestScope.keepingFresh() {
        val start = testScheduler.timeSource.markNow()
        backgroundScope.launch {
            keepFresh(link, awake, hearsUnreadCar) { adapter ->
                assertEquals(obdLink, adapter)
                refreshedAtMinute += start.elapsedNow().inWholeMinutes
                car
            }
        }
        testScheduler.runCurrent()
    }

    @Test
    fun whileConnectedTheCarIsReadEveryFiveMinutes() = runTest {
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(listOf(5L, 10L, 15L), refreshedAtMinute)
    }

    @Test
    fun nothingIsReadWhileTheLinkIsNotConnected() = runTest {
        keepingFresh()
        testScheduler.advanceTimeBy(16.minutes)
        link.value = LinkState.Reconnecting(obdLink, attempt = 3)
        testScheduler.advanceTimeBy(16.minutes)
        link.value = LinkState.Lost(obdLink, ScanProblem.NotAnAdapter)
        testScheduler.advanceTimeBy(16.minutes)
        assertEquals(emptyList(), refreshedAtMinute)
    }

    @Test
    fun aDropStopsTheReadsUntilTheLinkIsBack() = runTest {
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(6.minutes)
        link.value = LinkState.Reconnecting(obdLink, attempt = 1)
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(listOf(5L), refreshedAtMinute)
    }

    @Test
    fun aReconnectReadsTheCarAtOnce() = runTest {
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(2.minutes)
        link.value = LinkState.Reconnecting(obdLink, attempt = 1)
        testScheduler.advanceTimeBy(5.seconds)
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(6.minutes)
        assertEquals(listOf(2L, 7L), refreshedAtMinute)
    }

    @Test
    fun aResumeAfterAPauseReadsTheCarAtOnce() = runTest {
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(2.minutes)
        link.value = LinkState.Paused(obdLink)
        testScheduler.advanceTimeBy(60.minutes)
        link.value = LinkState.Connecting(obdLink)
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(6.minutes)
        assertEquals(listOf(62L, 67L), refreshedAtMinute)
    }

    @Test
    fun aSilentCarIsAskedEveryMinuteWhileThePhoneIsKeptAwakeUntilItAnswers() = runTest {
        car = CarAnswered.No
        awake.value = true
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(150.seconds)
        car = CarAnswered.Yes
        testScheduler.advanceTimeBy(10.minutes)
        assertEquals(listOf(1L, 2L, 3L, 8L), refreshedAtMinute)
    }

    @Test
    fun aSilentCarIsAskedAMinuteAfterThePhoneStartsToBeKeptAwake() = runTest {
        car = CarAnswered.No
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(150.seconds)
        awake.value = true
        testScheduler.advanceTimeBy(61.seconds)
        assertEquals(listOf(3L), refreshedAtMinute)
    }

    @Test
    fun aSilentCarIsAskedEveryFiveMinutesWhenThePhoneIsNotKeptAwake() = runTest {
        car = CarAnswered.No
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(11.minutes)
        assertEquals(listOf(5L, 10L), refreshedAtMinute)
    }

    @Test
    fun aSilentCarIsReadAsSoonAsTheLiveReadsHearIt() = runTest {
        car = CarAnswered.No
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(2.minutes)
        car = CarAnswered.Yes
        hearsUnreadCar.value = true
        testScheduler.advanceTimeBy(1.seconds)
        hearsUnreadCar.value = false
        testScheduler.advanceTimeBy(6.minutes)
        assertEquals(listOf(2L, 7L), refreshedAtMinute)
    }

    @Test
    fun aCarThatTheLiveReadsHearButNoScanReadsIsAskedEveryTenSeconds() = runTest {
        car = CarAnswered.No
        hearsUnreadCar.value = true
        keepingFresh()
        link.value = LinkState.Connected(obdLink)
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(5, refreshedAtMinute.size)
    }

    @Test
    fun aNewLinkAfterALostOneIsNotReadTwice() = runTest {
        keepingFresh()
        for (state in listOf(
            LinkState.Reconnecting(obdLink, attempt = 1),
            LinkState.Lost(obdLink, ScanProblem.NotAnAdapter),
            LinkState.Connecting(obdLink),
            LinkState.Connected(obdLink),
        )) {
            link.value = state
            testScheduler.runCurrent()
        }
        testScheduler.advanceTimeBy(6.minutes)
        assertEquals(listOf(5L), refreshedAtMinute)
    }
}
