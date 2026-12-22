package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

internal class DriveCheckedAtTest : WatchedDriveTest() {
    private fun CarWatch.sinceTheLastCheck() = assertNotNull(driveCheckedAt.value).elapsedNow()

    @Test
    fun aDriveIsCheckedAllTheWayUntilTheCarIsParked() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(20.minutes)
        assertTrue(watch.sinceTheLastCheck() <= WatchIntervals.LIVE_EVERY)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(4.minutes)
        assertTrue(watch.sinceTheLastCheck() <= WatchIntervals.SILENT_CAR_EVERY)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals(null, watch.driveCheckedAt.value)
    }

    @Test
    fun aPausedLinkIsNotCheckedSoTheLastCheckGrowsOld() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        assertTrue(watch.sinceTheLastCheck() >= 10.minutes)
    }

    @Test
    fun aCarThatNeverAnswersIsNotOnADrive() = runTest {
        carSays(*carAsleep, bothBanksSupported, *liveSilent)
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(null, watch.driveCheckedAt.value)
    }
}
