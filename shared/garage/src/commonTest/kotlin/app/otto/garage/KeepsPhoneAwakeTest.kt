package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

internal class KeepsPhoneAwakeTest : WatchedDriveTest() {
    @Test
    fun aPhoneWithNoAdapterMaySleep() = runTest {
        val watch = watch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(false, watch.keepsPhoneAwake.value)
    }

    @Test
    fun aDriveKeepsThePhoneAwakeAndAShortStopDoesToo() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(60.minutes)
        assertEquals(true, watch.keepsPhoneAwake.value)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(9.minutes)
        assertEquals(true, watch.keepsPhoneAwake.value)
        testScheduler.advanceTimeBy(7.minutes)
        assertEquals(false, watch.keepsPhoneAwake.value)
    }

    @Test
    fun aDongleThatConnectsBeforeTheCarStartsKeepsThePhoneAwakeForFifteenMinutes() = runTest {
        carSays(*carAsleep, bothBanksSupported, *liveSilent)
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(14.minutes)
        assertEquals(true, watch.keepsPhoneAwake.value)
        testScheduler.advanceTimeBy(2.minutes)
        assertEquals(false, watch.keepsPhoneAwake.value)
    }

    @Test
    fun aLinkThatDropsOnADriveKeepsThePhoneAwakeUntilTheTripEnds() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(10.minutes)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().drop()
        testScheduler.advanceTimeBy(4.minutes)
        assertEquals(true, watch.keepsPhoneAwake.value)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals(false, watch.keepsPhoneAwake.value)
    }

    @Test
    fun aDeadLinkThatStillSaysConnectedLetsThePhoneSleep() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(10.minutes)
        radio.refuse = ScanProblem.CouldNotConnect
        radio.links.last().refusesWrites = true
        testScheduler.advanceTimeBy(4.minutes)
        assertEquals(true, watch.keepsPhoneAwake.value)
        testScheduler.advanceTimeBy(12.minutes)
        assertEquals(false, watch.keepsPhoneAwake.value)
    }
}
