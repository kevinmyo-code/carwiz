package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
internal class MaybeDrivingTest : WatchedDriveTest() {
    private val seen = mutableListOf<Boolean>()

    private fun TestScope.listenTo(watch: CarWatch) {
        backgroundScope.launch { watch.maybeDriving.collect { seen += it } }
        runCurrent()
    }

    @Test
    fun aPhoneWithNoAdapterIsNotDriving() = runTest {
        listenTo(watch())
        assertEquals(listOf(false), seen)
    }

    @Test
    fun aCarThatAnswersIsDrivingUntilItHasBeenSilentForAWhile() = runTest {
        listenTo(connectedWatch())
        testScheduler.advanceTimeBy(1.minutes)
        assertEquals(listOf(true), seen)
        carSays(*carAsleep)
        testScheduler.advanceTimeBy(7.minutes)
        assertEquals(listOf(true, false), seen)
    }
}
