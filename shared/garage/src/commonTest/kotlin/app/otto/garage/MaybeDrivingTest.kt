package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class MaybeDrivingTest : WatchedDriveTest() {
    @Test
    fun aPhoneWithNoAdapterIsNotDriving() = runTest {
        val watch = watch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(false, watch.maybeDriving.value)
    }

    @Test
    fun aCarThatAnswersIsDrivingUntilItHasBeenSilentForAWhile() = runTest {
        val watch = connectedWatch()
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(true, watch.maybeDriving.value)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(7.minutes)
        assertEquals(false, watch.maybeDriving.value)
    }

    @Test
    fun aCarThatNeverAnswersHoldsForTwentySecondsEachTimeTheLinkConnects() = runTest {
        carSays(*carAsleep, bothBanksSupported, *liveSilent)
        val watch = connectedWatch()
        assertEquals(true, watch.maybeDriving.value)
        testScheduler.advanceTimeBy(21.seconds)
        assertEquals(false, watch.maybeDriving.value)
        foreground.value = false
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(false, watch.maybeDriving.value)
        foreground.value = true
        runCurrent()
        assertEquals(true, watch.maybeDriving.value)
        testScheduler.advanceTimeBy(21.seconds)
        assertEquals(false, watch.maybeDriving.value)
    }
}
