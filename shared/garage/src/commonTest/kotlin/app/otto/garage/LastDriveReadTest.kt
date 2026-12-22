package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class LastDriveReadTest : WatchedDriveTest() {
    private fun CarWatch.lastReadAge() = assertNotNull(lastDriveRead.value).elapsedNow()

    @Test
    fun aDriveSaysWhenTheCarWasLastReadUntilTheCarIsParked() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(20.minutes)
        assertTrue(watch.lastReadAge() <= WatchIntervals.LIVE_EVERY)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(4.minutes)
        assertTrue(watch.lastReadAge() <= WatchIntervals.SILENT_CAR_EVERY)
        testScheduler.advanceTimeBy(3.minutes)
        assertEquals(null, watch.lastDriveRead.value)
    }

    @Test
    fun aPausedLinkReadsNothingSoTheLastReadGrowsOld() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        foreground.value = false
        testScheduler.advanceTimeBy(10.minutes)
        assertTrue(watch.lastReadAge() >= 10.minutes)
    }

    @Test
    fun aCarThatNeverAnswersIsNotOnADrive() = runTest {
        carSays(*carAsleep, bothBanksSupported, *liveSilent)
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(null, watch.lastDriveRead.value)
    }
}
